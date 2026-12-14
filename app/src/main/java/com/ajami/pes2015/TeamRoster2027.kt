package com.ajami.pes2015

/** Player and club data model for the 2026/27 season. No fabricated player identities. */
enum class PlayerPosition { GK, RB, CB, LB, RWB, LWB, DM, CM, AM, RW, LW, SS, CF }

data class Player2027(
    val id: String,
    val name: String,
    val shirtNumber: Int,
    val position: PlayerPosition,
    val age: Int? = null,
    val overall: Int? = null,
    val isCaptain: Boolean = false
)

data class TeamRoster2027(
    val id: String,
    val nameFa: String,
    val nameEn: String,
    val competitionIds: Set<String>,
    val season: String = "2026/27",
    val players: List<Player2027> = emptyList(),
    val dataVerified: Boolean = false
) {
    val startingEleven: List<Player2027>
        get() = players.take(11)

    val substitutes: List<Player2027>
        get() = players.drop(11)

    fun byPosition(position: PlayerPosition): List<Player2027> =
        players.filter { it.position == position }
}

/**
 * Verified club directory seed. Player lists are populated from season-specific
 * squad registrations; empty lists are deliberately not filled with invented names.
 */
object TeamRosterCatalog2027 {
    val uefaChampionsLeague: List<TeamRoster2027> = listOf(
        team("aek", "آ.ا.ک آتن", "AEK Athens"),
        team("arsenal", "آرسنال", "Arsenal"),
        team("aston_villa", "استون ویلا", "Aston Villa"),
        team("atletico", "اتلتیکو مادرید", "Atlético de Madrid"),
        team("dortmund", "بوروسیا دورتموند", "Borussia Dortmund"),
        team("barcelona", "بارسلونا", "Barcelona"),
        team("bayern", "بایرن مونیخ", "Bayern München"),
        team("bodo_glimt", "بودو/گلیمت", "Bodø/Glimt"),
        team("club_brugge", "کلوب بروژ", "Club Brugge"),
        team("como", "کومو", "Como"),
        team("fenerbahce", "فنرباغچه", "Fenerbahçe"),
        team("feyenoord", "فاینورد", "Feyenoord"),
        team("galatasaray", "گالاتاسرای", "Galatasaray"),
        team("inter", "اینتر", "Inter"),
        team("lask", "لاسک", "LASK"),
        team("leipzig", "لایپزیگ", "Leipzig"),
        team("lens", "لانس", "Lens"),
        team("lille", "لیل", "Lille"),
        team("liverpool", "لیورپول", "Liverpool"),
        team("man_city", "منچسترسیتی", "Manchester City"),
        team("man_united", "منچستریونایتد", "Manchester United"),
        team("napoli", "ناپولی", "Napoli"),
        team("paris", "پاری سن ژرمن", "Paris"),
        team("porto", "پورتو", "Porto"),
        team("psv", "پی‌اس‌وی", "PSV"),
        team("real_betis", "رئال بتیس", "Real Betis"),
        team("real_madrid", "رئال مادرید", "Real Madrid"),
        team("roma", "آ.اس. رم", "Roma"),
        team("sabah", "صباح", "Sabah"),
        team("shakhtar", "شاختار دونتسک", "Shakhtar"),
        team("slavia_prague", "اسلاویا پراگ", "Slavia Praha"),
        team("slovan", "اسلوان براتیسلاوا", "Slovan Bratislava"),
        team("sporting", "اسپورتینگ", "Sporting CP"),
        team("stuttgart", "اشتوتگارت", "Stuttgart"),
        team("viking", "وایکینگ", "Viking"),
        team("villarreal", "ویارئال", "Villarreal")
    )

    val iranianLeague: List<TeamRoster2027> = listOf(
        team("esteghlal", "استقلال", "Esteghlal FC", setOf("iran_persian_gulf")),
        team("persepolis", "پرسپولیس", "Persepolis FC", setOf("iran_persian_gulf")),
        team("tractor", "تراکتور", "Tractor FC", setOf("iran_persian_gulf")),
        team("sepahan", "سپاهان", "Sepahan FC", setOf("iran_persian_gulf")),
        team("aluminium_ar", "آلومینیوم اراک", "Aluminium Arak FC", setOf("iran_persian_gulf")),
        team("zob_ahan", "ذوب‌آهن", "Zob Ahan", setOf("iran_persian_gulf")),
        team("foolad", "فولاد", "Foolad FC", setOf("iran_persian_gulf")),
        team("paykan", "پیکان", "Paykan FC", setOf("iran_persian_gulf")),
        team("malavan", "ملوان", "Malavan", setOf("iran_persian_gulf")),
        team("gol_gohar", "گل‌گهر سیرجان", "Gol Gohar Sirjan", setOf("iran_persian_gulf")),
        team("kheybar", "خیبر خرم‌آباد", "Kheybar Khorramabad", setOf("iran_persian_gulf")),
        team("chadormalu", "چادرملو اردکان", "Chadormalu", setOf("iran_persian_gulf")),
        team("fajr_sepasi", "فجر سپاسی", "Fajr Sepasi", setOf("iran_persian_gulf")),
        team("shams_azar", "شمس‌آذر قزوین", "Shams Azar", setOf("iran_persian_gulf")),
        team("mes_rafsanjan", "مس رفسنجان", "Mes Rafsanjan", setOf("iran_persian_gulf")),
        team("esteghlal_kh", "استقلال خوزستان", "Esteghlal Khuzestan", setOf("iran_persian_gulf"))
    )

    val all: List<TeamRoster2027> = uefaChampionsLeague + iranianLeague

    fun find(id: String): TeamRoster2027? = all.firstOrNull { it.id == id }

    fun search(query: String): List<TeamRoster2027> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return all
        return all.filter { it.nameEn.lowercase().contains(q) || it.nameFa.contains(q) || it.id.contains(q) }
    }

    private fun team(
        id: String,
        fa: String,
        en: String,
        competitions: Set<String> = setOf("uefa_champions")
    ) = TeamRoster2027(id, fa, en, competitions)
}
