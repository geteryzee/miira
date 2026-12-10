package com.eryzee.ruviia.core

/**
 * Kategori sistem (ADR-022 butir 5). Dipakai aplikasi sendiri untuk saldo awal dan penyesuaian;
 * tidak ditawarkan di pemilih kategori pengeluaran dan tidak pernah masuk jatah harian.
 * Di format sync ini hanya nilai `category` biasa, jadi klien lama tetap bisa membacanya.
 */
object SystemCategories {
    const val OPENING_BALANCE = "saldo-awal"
    const val BALANCE_ADJUSTMENT = "penyesuaian-saldo"
    const val UNRECORDED_CASH = "tunai-tak-tercatat"

    val ids: Set<String> = setOf(OPENING_BALANCE, BALANCE_ADJUSTMENT, UNRECORDED_CASH)

    fun isSystem(categoryId: String): Boolean = categoryId in ids

    /** Catatan otomatis yang tersimpan di event (bukan teks UI), sama untuk Android dan web. */
    internal fun noteFor(categoryId: String): String = when (categoryId) {
        OPENING_BALANCE -> "Saldo awal"
        BALANCE_ADJUSTMENT -> "Penyesuaian saldo"
        UNRECORDED_CASH -> "Saldo tunai tak tercatat"
        else -> throw IllegalArgumentException("Bukan kategori sistem: $categoryId")
    }
}

/** ID akun tunai bawaan; tetap tunai walau belum pernah di-upsert. */
internal const val DEFAULT_CASH_ACCOUNT_ID = "tunai"

/** Pemasukan penyesuaian yang menutup kekurangan saldo sebelum pengeluaran disimpan (ADR-022 butir 2). */
data class BalanceAdjustment(
    val account: String,
    val amount: Long,
    val category: String,
)

fun MergedState.isCashAccount(accountId: String): Boolean =
    accounts[accountId]?.let { it.kind == AccountKind.CASH } ?: (accountId == DEFAULT_CASH_ACCOUNT_ID)

/**
 * Penyesuaian sebesar kekurangan saldo [account], atau `null` bila saldo cukup.
 * Akun tunai memakai `tunai-tak-tercatat` (sama dengan hitung ulang tunai, PRD F3);
 * akun lain memakai `penyesuaian-saldo`.
 */
fun MergedState.balanceAdjustmentFor(account: String, check: BalanceCheckResult): BalanceAdjustment? {
    val insufficient = check as? BalanceCheckResult.Insufficient ?: return null
    if (insufficient.shortfall <= 0L) return null
    return BalanceAdjustment(
        account = account,
        amount = insufficient.shortfall,
        category = if (isCashAccount(account)) {
            SystemCategories.UNRECORDED_CASH
        } else {
            SystemCategories.BALANCE_ADJUSTMENT
        },
    )
}

/**
 * Akun yang saldonya bisa kurang saat [existing] diubah ke [newAccount]: untuk pengeluaran
 * akun barunya, untuk pemasukan akun lamanya (yang kehilangan atau berkurang pemasukannya).
 * Sama dengan akun yang diperiksa [validateTransactionUpdate].
 */
fun balanceCheckAccount(existing: Transaction, newAccount: String): String =
    if (existing.kind == TransactionKind.EXPENSE) newAccount else existing.account
