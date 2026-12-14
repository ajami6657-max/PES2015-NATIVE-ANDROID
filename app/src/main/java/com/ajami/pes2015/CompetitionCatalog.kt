package com.ajami.pes2015

/**
 * Offline competition database seed for Football 2027 Update.
 * Names and structures are editable data; official crests, kits and broadcast assets
 * must be supplied under appropriate licences or replaced with original artwork.
 */
enum class CompetitionCategory {
    IRANIAN_LEAGUE,
    IRANIAN_CUP,
    ASIAN_CLUB,
    INTERNATIONAL_CLUB,
    NATIONAL_TEAM,
    DOMESTIC_CUP,
    LEAGUE_TEMPLATE
}

enum class CompetitionFormat {
    LEAGUE,
    KNOCKOUT,
    GROUP_AND_KNOCKOUT,
    SUPER_CUP
}

data class CompetitionDefinition(
    val id: String,
    val nameFa: String,
    val nameEn: String,
    val category: CompetitionCategory,
    val format: CompetitionFormat,
    val defaultTeamCount: Int,
    val legs: Int = 1,
    val isPlayableOffline: Boolean = true
)

object CompetitionCatalog {
    val all: List<CompetitionDefinition> = listOf(
        CompetitionDefinition("iran_persian_gulf", "لیگ برتر خلیج فارس ایران", "Persian Gulf Pro League", CompetitionCategory.IRANIAN_LEAGUE, CompetitionFormat.LEAGUE, 16, 2),
        CompetitionDefinition("iran_azadegan", "لیگ آزادگان ایران", "Azadegan League", CompetitionCategory.IRANIAN_LEAGUE, CompetitionFormat.LEAGUE, 18, 2),
        CompetitionDefinition("iran_hazfi", "جام حذفی ایران", "Hazfi Cup", CompetitionCategory.IRANIAN_CUP, CompetitionFormat.KNOCKOUT, 64),
        CompetitionDefinition("iran_super_cup", "سوپرجام ایران", "Iranian Super Cup", CompetitionCategory.IRANIAN_CUP, CompetitionFormat.SUPER_CUP, 2),

        CompetitionDefinition("afc_elite", "لیگ نخبگان آسیا", "AFC Champions League Elite", CompetitionCategory.ASIAN_CLUB, CompetitionFormat.GROUP_AND_KNOCKOUT, 24),
        CompetitionDefinition("afc_two", "لیگ قهرمانان آسیا ۲", "AFC Champions League Two", CompetitionCategory.ASIAN_CLUB, CompetitionFormat.GROUP_AND_KNOCKOUT, 32),
        CompetitionDefinition("afc_challenge", "لیگ چلنج آسیا", "AFC Challenge League", CompetitionCategory.ASIAN_CLUB, CompetitionFormat.GROUP_AND_KNOCKOUT, 20),
        CompetitionDefinition("asean_club", "قهرمانی باشگاه‌های آسه‌آن", "ASEAN Club Championship", CompetitionCategory.ASIAN_CLUB, CompetitionFormat.GROUP_AND_KNOCKOUT, 14),
        CompetitionDefinition("afc_super_cup_legacy", "سوپرجام باشگاهی آسیا (حالت کلاسیک)", "Asian Club Super Cup Classic", CompetitionCategory.ASIAN_CLUB, CompetitionFormat.SUPER_CUP, 2),

        CompetitionDefinition("fifa_club_world_cup", "جام جهانی باشگاه‌ها", "FIFA Club World Cup", CompetitionCategory.INTERNATIONAL_CLUB, CompetitionFormat.GROUP_AND_KNOCKOUT, 32),
        CompetitionDefinition("fifa_intercontinental", "جام بین‌قاره‌ای فیفا", "FIFA Intercontinental Cup", CompetitionCategory.INTERNATIONAL_CLUB, CompetitionFormat.KNOCKOUT, 6),
        CompetitionDefinition("uefa_champions", "لیگ قهرمانان اروپا", "UEFA Champions League", CompetitionCategory.INTERNATIONAL_CLUB, CompetitionFormat.GROUP_AND_KNOCKOUT, 36),
        CompetitionDefinition("uefa_europa", "لیگ اروپا", "UEFA Europa League", CompetitionCategory.INTERNATIONAL_CLUB, CompetitionFormat.GROUP_AND_KNOCKOUT, 36),
        CompetitionDefinition("uefa_conference", "لیگ کنفرانس اروپا", "UEFA Conference League", CompetitionCategory.INTERNATIONAL_CLUB, CompetitionFormat.GROUP_AND_KNOCKOUT, 36),
        CompetitionDefinition("uefa_super_cup", "سوپرجام اروپا", "UEFA Super Cup", CompetitionCategory.INTERNATIONAL_CLUB, CompetitionFormat.SUPER_CUP, 2),
        CompetitionDefinition("copa_libertadores", "کوپا لیبرتادورس", "Copa Libertadores", CompetitionCategory.INTERNATIONAL_CLUB, CompetitionFormat.GROUP_AND_KNOCKOUT, 47),
        CompetitionDefinition("copa_sudamericana", "کوپا سودامریکانا", "Copa Sudamericana", CompetitionCategory.INTERNATIONAL_CLUB, CompetitionFormat.GROUP_AND_KNOCKOUT, 56),
        CompetitionDefinition("recopa_sudamericana", "ریکوپا سودامریکانا", "Recopa Sudamericana", CompetitionCategory.INTERNATIONAL_CLUB, CompetitionFormat.SUPER_CUP, 2, 2),
        CompetitionDefinition("concacaf_champions", "جام قهرمانان کونکاکاف", "CONCACAF Champions Cup", CompetitionCategory.INTERNATIONAL_CLUB, CompetitionFormat.KNOCKOUT, 27, 2),
        CompetitionDefinition("caf_champions", "لیگ قهرمانان آفریقا", "CAF Champions League", CompetitionCategory.INTERNATIONAL_CLUB, CompetitionFormat.GROUP_AND_KNOCKOUT, 32),
        CompetitionDefinition("caf_confederation", "جام کنفدراسیون آفریقا", "CAF Confederation Cup", CompetitionCategory.INTERNATIONAL_CLUB, CompetitionFormat.GROUP_AND_KNOCKOUT, 32),
        CompetitionDefinition("caf_super_cup", "سوپرجام آفریقا", "CAF Super Cup", CompetitionCategory.INTERNATIONAL_CLUB, CompetitionFormat.SUPER_CUP, 2),
        CompetitionDefinition("ofc_champions", "لیگ قهرمانان اقیانوسیه", "OFC Champions League", CompetitionCategory.INTERNATIONAL_CLUB, CompetitionFormat.GROUP_AND_KNOCKOUT, 16),

        CompetitionDefinition("fifa_world_cup", "جام جهانی", "FIFA World Cup", CompetitionCategory.NATIONAL_TEAM, CompetitionFormat.GROUP_AND_KNOCKOUT, 48),
        CompetitionDefinition("afc_asian_cup", "جام ملت‌های آسیا", "AFC Asian Cup", CompetitionCategory.NATIONAL_TEAM, CompetitionFormat.GROUP_AND_KNOCKOUT, 24),
        CompetitionDefinition("uefa_euro", "جام ملت‌های اروپا", "UEFA European Championship", CompetitionCategory.NATIONAL_TEAM, CompetitionFormat.GROUP_AND_KNOCKOUT, 24),
        CompetitionDefinition("copa_america", "کوپا آمریکا", "Copa América", CompetitionCategory.NATIONAL_TEAM, CompetitionFormat.GROUP_AND_KNOCKOUT, 16),
        CompetitionDefinition("afcon", "جام ملت‌های آفریقا", "Africa Cup of Nations", CompetitionCategory.NATIONAL_TEAM, CompetitionFormat.GROUP_AND_KNOCKOUT, 24),
        CompetitionDefinition("concacaf_gold_cup", "جام طلایی کونکاکاف", "CONCACAF Gold Cup", CompetitionCategory.NATIONAL_TEAM, CompetitionFormat.GROUP_AND_KNOCKOUT, 16),
        CompetitionDefinition("afc_nations", "لیگ ملت‌های آسیا (حالت سفارشی)", "Asian Nations League Custom", CompetitionCategory.NATIONAL_TEAM, CompetitionFormat.LEAGUE, 24),
        CompetitionDefinition("uefa_nations", "لیگ ملت‌های اروپا", "UEFA Nations League", CompetitionCategory.NATIONAL_TEAM, CompetitionFormat.LEAGUE, 55),
        CompetitionDefinition("olympic_football", "فوتبال المپیک", "Olympic Football Tournament", CompetitionCategory.NATIONAL_TEAM, CompetitionFormat.GROUP_AND_KNOCKOUT, 16),

        CompetitionDefinition("eng_fa_cup", "جام حذفی انگلیس", "FA Cup", CompetitionCategory.DOMESTIC_CUP, CompetitionFormat.KNOCKOUT, 64),
        CompetitionDefinition("eng_league_cup", "جام اتحادیه انگلیس", "EFL Cup", CompetitionCategory.DOMESTIC_CUP, CompetitionFormat.KNOCKOUT, 92),
        CompetitionDefinition("esp_copa_del_rey", "جام حذفی اسپانیا", "Copa del Rey", CompetitionCategory.DOMESTIC_CUP, CompetitionFormat.KNOCKOUT, 64),
        CompetitionDefinition("ger_dfb_pokal", "جام حذفی آلمان", "DFB-Pokal", CompetitionCategory.DOMESTIC_CUP, CompetitionFormat.KNOCKOUT, 64),
        CompetitionDefinition("ita_coppa_italia", "جام حذفی ایتالیا", "Coppa Italia", CompetitionCategory.DOMESTIC_CUP, CompetitionFormat.KNOCKOUT, 44),
        CompetitionDefinition("fra_coupe", "جام حذفی فرانسه", "Coupe de France", CompetitionCategory.DOMESTIC_CUP, CompetitionFormat.KNOCKOUT, 64),
        CompetitionDefinition("ned_knvb", "جام حذفی هلند", "KNVB Cup", CompetitionCategory.DOMESTIC_CUP, CompetitionFormat.KNOCKOUT, 64),
        CompetitionDefinition("por_taca", "جام حذفی پرتغال", "Taça de Portugal", CompetitionCategory.DOMESTIC_CUP, CompetitionFormat.KNOCKOUT, 64),
        CompetitionDefinition("sco_cup", "جام حذفی اسکاتلند", "Scottish Cup", CompetitionCategory.DOMESTIC_CUP, CompetitionFormat.KNOCKOUT, 64),
        CompetitionDefinition("tur_cup", "جام حذفی ترکیه", "Turkish Cup", CompetitionCategory.DOMESTIC_CUP, CompetitionFormat.KNOCKOUT, 32),
        CompetitionDefinition("ksa_kings_cup", "جام پادشاهی عربستان", "King's Cup", CompetitionCategory.DOMESTIC_CUP, CompetitionFormat.KNOCKOUT, 32),
        CompetitionDefinition("jpn_emperor", "جام امپراتوری ژاپن", "Emperor's Cup", CompetitionCategory.DOMESTIC_CUP, CompetitionFormat.KNOCKOUT, 88),
        CompetitionDefinition("kor_fa", "جام حذفی کره جنوبی", "Korean FA Cup", CompetitionCategory.DOMESTIC_CUP, CompetitionFormat.KNOCKOUT, 32),

        CompetitionDefinition("custom_league_16", "لیگ سفارشی ۱۶ تیمی", "Custom 16-Team League", CompetitionCategory.LEAGUE_TEMPLATE, CompetitionFormat.LEAGUE, 16, 2),
        CompetitionDefinition("custom_league_18", "لیگ سفارشی ۱۸ تیمی", "Custom 18-Team League", CompetitionCategory.LEAGUE_TEMPLATE, CompetitionFormat.LEAGUE, 18, 2),
        CompetitionDefinition("custom_league_20", "لیگ سفارشی ۲۰ تیمی", "Custom 20-Team League", CompetitionCategory.LEAGUE_TEMPLATE, CompetitionFormat.LEAGUE, 20, 2),
        CompetitionDefinition("custom_cup_32", "جام حذفی سفارشی ۳۲ تیمی", "Custom 32-Team Cup", CompetitionCategory.LEAGUE_TEMPLATE, CompetitionFormat.KNOCKOUT, 32),
        CompetitionDefinition("custom_cup_64", "جام حذفی سفارشی ۶۴ تیمی", "Custom 64-Team Cup", CompetitionCategory.LEAGUE_TEMPLATE, CompetitionFormat.KNOCKOUT, 64)
    )

    fun byCategory(category: CompetitionCategory): List<CompetitionDefinition> =
        all.filter { it.category == category }

    fun find(id: String): CompetitionDefinition? =
        all.firstOrNull { it.id == id }

    fun search(query: String): List<CompetitionDefinition> {
        val normalized = query.trim().lowercase()
        if (normalized.isEmpty()) return all
        return all.filter {
            it.id.contains(normalized) ||
                it.nameFa.contains(normalized) ||
                it.nameEn.lowercase().contains(normalized)
        }
    }
}
