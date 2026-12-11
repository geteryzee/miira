package com.eryzee.ruviia.ui

import com.eryzee.ruviia.core.AccountDefinition
import com.eryzee.ruviia.core.AccountKind
import com.eryzee.ruviia.core.Category
import com.eryzee.ruviia.core.CategoryDefinition
import com.eryzee.ruviia.core.CategoryGuesser
import com.eryzee.ruviia.core.DailyAllowance
import com.eryzee.ruviia.core.FuelPrice
import com.eryzee.ruviia.core.MergedState
import com.eryzee.ruviia.core.SettingValue
import com.eryzee.ruviia.core.SystemCategories
import com.eryzee.ruviia.core.dailyAllowance
import com.eryzee.ruviia.core.fuelPriceAt
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime

internal fun MergedState.accountsForUi(): List<AccountDefinition> {
    val definitions = accounts.toMutableMap()
    val referencedAccounts = buildSet {
        add("tunai")
        transactions.values.forEach { add(it.account) }
        transfers.values.forEach {
            add(it.from)
            add(it.to)
        }
    }
    referencedAccounts.filter(String::isNotBlank).forEach { accountId ->
        definitions.putIfAbsent(
            accountId,
            AccountDefinition(
                id = accountId,
                name = accountId,
                kind = if (accountId == "tunai") AccountKind.CASH else AccountKind.OTHER,
                aliases = listOfNotNull(accountId.takeIf { accountAliasPattern.matches(it) }),
            ),
        )
    }
    return definitions.values.sortedBy(AccountDefinition::name)
}

internal fun MergedState.managedAccountsForUi(): List<AccountDefinition> =
    accountsForUi().filter { it.id == "tunai" || it.id in accounts }

internal fun MergedState.defaultAccountId(accounts: List<AccountDefinition>): String {
    val configured = (settings[DEFAULT_ACCOUNT_SETTING] as? SettingValue.Text)?.value
    return configured?.takeIf { id -> accounts.any { it.id == id } } ?: "tunai"
}

internal fun MergedState.categoriesForUi(): List<Category> {
    val categories = CategoryGuesser.defaultCategories.associateBy(Category::id).toMutableMap()
    categories.putAll(
        this.categories.mapValues { (_, category) ->
            Category(category.id, category.name, category.keywords, category.daily)
        },
    )
    return categories.values
        .filterNot { SystemCategories.isSystem(it.id) }
        .sortedBy(Category::name)
}

internal fun MergedState.categoryDefinitions(): List<CategoryDefinition> {
    val defaults = CategoryGuesser.defaultCategories.associate { category ->
        category.id to CategoryDefinition(category.id, category.name, category.keywords, category.daily)
    }.toMutableMap()
    defaults.putAll(categories)
    return defaults.values
        .filterNot { SystemCategories.isSystem(it.id) }
        .sortedBy(CategoryDefinition::name)
}

internal fun MergedState.dailyAllowanceFor(date: LocalDate): DailyAllowance =
    dailyAllowance(
        date.toString(),
        categoryDefinitions().filter(CategoryDefinition::daily).map(CategoryDefinition::id).toSet(),
    )

/** Milidetik sampai pukul 00:00 berikutnya di zona [now] (#28); minimal 1 agar timer selalu maju. */
internal fun millisUntilNextDay(now: ZonedDateTime): Long =
    Duration.between(now, now.toLocalDate().plusDays(1).atStartOfDay(now.zone)).toMillis().coerceAtLeast(1L)

internal fun MergedState.fuelPrices(): List<FuelPrice> =
    settings.mapNotNull { (key, value) ->
        if (!key.startsWith(FUEL_PRICE_PREFIX)) return@mapNotNull null
        val amount = (value as? SettingValue.Amount)?.rupiah ?: return@mapNotNull null
        val effectiveFrom = key.removePrefix(FUEL_PRICE_PREFIX)
        if (effectiveFrom.toLocalDateOrNull() == null) return@mapNotNull null
        FuelPrice(effectiveFrom, amount)
    }

internal fun MergedState.fuelPriceFor(date: String): Long? =
    fuelPriceAt(date, fuelPrices())

internal fun MergedState.settingAmount(key: String): Long? =
    (settings[key] as? SettingValue.Amount)?.rupiah

internal fun String.toLocalDateOrNull(): LocalDate? =
    try {
        LocalDate.parse(this)
    } catch (_: java.time.format.DateTimeParseException) {
        null
    }

private const val FUEL_PRICE_PREFIX = "fuel.pricePerLiter:"
private const val DEFAULT_ACCOUNT_SETTING = "account.default"
private val accountAliasPattern = Regex("""[A-Za-z0-9_-]+""")
