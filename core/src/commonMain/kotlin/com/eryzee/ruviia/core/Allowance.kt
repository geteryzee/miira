package com.eryzee.ruviia.core

/** Key `setting.changed` untuk jatah harian (`docs/SYNC-FORMAT.md` §4, PRD F2). */
object AllowanceSettings {
    const val DAILY = "allowance.daily"
    const val CARRY_POLICY = "allowance.carryPolicy"
    const val CARRY_CAP = "allowance.carryCap"

    /** Tanggal mulai jatah `YYYY-MM-DD`; carry dihitung mulai tanggal ini (ADR-022 butir 4). */
    const val START_DATE = "allowance.startDate"
}

fun MergedState.carryPolicy(): CarryPolicy =
    when ((settings[AllowanceSettings.CARRY_POLICY] as? SettingValue.Text)?.value) {
        "disabled" -> CarryPolicy.Disabled
        "capped" -> CarryPolicy.Capped(
            ((settings[AllowanceSettings.CARRY_CAP] as? SettingValue.Amount)?.rupiah ?: 0L).coerceAtLeast(0L),
        )
        else -> CarryPolicy.Enabled
    }

/** Tanggal mulai jatah yang valid, atau `null` untuk data lama tanpa tanggal mulai. */
fun MergedState.allowanceStartDate(): String? =
    (settings[AllowanceSettings.START_DATE] as? SettingValue.Text)?.value
        ?.takeIf { epochDayOf(it) != null }

/**
 * Sisa jatah untuk [date] (`YYYY-MM-DD`, tanggal lokal pengguna), PRD F2:
 * `sisa = jatah_dasar + carry_kemarin − terpakai_hari_ini`.
 *
 * Carry berantai dari hari ke hari: pengeluaran yang melebihi jatah mengurangi jatah hari
 * berikutnya, sisa jatah menambahnya, mengikuti [carryPolicy]. Rantai dimulai dari
 * `allowance.startDate` bila ada; bila tidak, dari tanggal transaksi pertama (perilaku lama,
 * ADR-022 butir 4). Transaksi sebelum titik mulai tidak memengaruhi carry.
 *
 * Pengeluaran dikelompokkan per hari sekali saja, sehingga biayanya O(hari + transaksi).
 */
fun MergedState.dailyAllowance(date: String, dailyCategoryIds: Set<String>): DailyAllowance {
    val today = requireNotNull(epochDayOf(date)) { "Tanggal jatah tidak valid: $date" }
    val base = ((settings[AllowanceSettings.DAILY] as? SettingValue.Amount)?.rupiah ?: 0L).coerceAtLeast(0L)
    val policy = carryPolicy()

    val spentByDay = HashMap<Long, Long>()
    var firstDay: Long? = null
    transactions.values.forEach { transaction ->
        val day = epochDayOf(transaction.occurredAt.take(DATE_LENGTH)) ?: return@forEach
        if (day < today && (firstDay == null || day < firstDay!!)) firstDay = day
        if (transaction.kind == TransactionKind.EXPENSE &&
            transaction.category in dailyCategoryIds &&
            !SystemCategories.isSystem(transaction.category)
        ) {
            spentByDay[day] = safeAdd(spentByDay[day] ?: 0L, transaction.amount)
        }
    }

    var carry = 0L
    var day = allowanceStartDate()?.let(::epochDayOf) ?: firstDay
    while (day != null && day < today) {
        // Carry ke hari berikutnya = sisa jatah hari ini (hemat → positif, lewat jatah → negatif).
        carry = calculateDailyAllowance(base, carry, spentByDay[day] ?: 0L, policy).remaining
        day += 1
    }
    return calculateDailyAllowance(base, carry, spentByDay[today] ?: 0L, policy)
}

/**
 * Nomor hari sejak 1970-01-01 untuk tanggal kalender `YYYY-MM-DD`, atau `null` bila tidak valid.
 * Algoritma `days_from_civil` (kalender Gregorian proleptik), tanpa library tanggal.
 */
internal fun epochDayOf(date: String): Long? {
    if (date.length != DATE_LENGTH || date[4] != '-' || date[7] != '-') return null
    val digits = date.substring(0, 4) + date.substring(5, 7) + date.substring(8, 10)
    if (!digits.all(Char::isDigit)) return null
    val year = date.substring(0, 4).toLong()
    val month = date.substring(5, 7).toInt()
    val dayOfMonth = date.substring(8, 10).toInt()
    if (month !in 1..12 || dayOfMonth !in 1..daysInMonth(year, month)) return null

    val y = if (month <= 2) year - 1 else year
    val era = (if (y >= 0) y else y - 399) / 400
    val yearOfEra = y - era * 400
    val shiftedMonth = (month + 9) % 12
    val dayOfYear = (153 * shiftedMonth + 2) / 5 + dayOfMonth - 1
    val dayOfEra = yearOfEra * 365 + yearOfEra / 4 - yearOfEra / 100 + dayOfYear
    return era * 146_097L + dayOfEra - 719_468L
}

private fun daysInMonth(year: Long, month: Int): Int = when (month) {
    2 -> if ((year % 4 == 0L && year % 100 != 0L) || year % 400 == 0L) 29 else 28
    4, 6, 9, 11 -> 30
    else -> 31
}

private const val DATE_LENGTH = 10
