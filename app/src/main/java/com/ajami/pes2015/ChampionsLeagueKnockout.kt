package com.ajami.pes2015

/**
 * Offline knockout bracket for the Champions League season.
 * Two-legged ties are used through the semi-finals; the final is one match.
 * Away goals are not used. If aggregate scores are level, a penalty shoot-out
 * result must be supplied for the deciding match.
 */
enum class ChampionsLeagueRound(val titleFa: String, val legs: Int) {
    ROUND_OF_16("یک‌هشتم نهایی", 2),
    QUARTER_FINAL("یک‌چهارم نهایی", 2),
    SEMI_FINAL("نیمه‌نهایی", 2),
    FINAL("فینال", 1)
}

data class ChampionsLeagueTie(
    val homeTeam: ChampionsLeagueTeam,
    val awayTeam: ChampionsLeagueTeam,
    val firstLegHomeGoals: Int? = null,
    val firstLegAwayGoals: Int? = null,
    val secondLegHomeGoals: Int? = null,
    val secondLegAwayGoals: Int? = null,
    val penaltyWinnerId: String? = null
)

data class ChampionsLeagueRoundState(
    val round: ChampionsLeagueRound,
    val ties: List<ChampionsLeagueTie>
)

class ChampionsLeagueKnockout(
    directQualifiers: List<ChampionsLeagueTeam>,
    playOffWinners: List<ChampionsLeagueTeam>
) {
    private val rounds = linkedMapOf<ChampionsLeagueRound, MutableList<ChampionsLeagueTie>>()
    private var champion: ChampionsLeagueTeam? = null

    init {
        require(directQualifiers.size == 8) { "Eight clubs must qualify directly" }
        require(playOffWinners.size == 8) { "Eight play-off winners are required" }
        val participants = directQualifiers + playOffWinners
        require(participants.map { it.id }.distinct().size == 16) {
            "All round-of-16 clubs must be unique"
        }
        // Seeded bracket: top-ranked direct qualifiers face play-off winners.
        rounds[ChampionsLeagueRound.ROUND_OF_16] =
            (0 until 8).map { index ->
                ChampionsLeagueTie(
                    homeTeam = directQualifiers[index],
                    awayTeam = playOffWinners[7 - index]
                )
            }.toMutableList()
    }

    @Synchronized
    fun state(round: ChampionsLeagueRound): ChampionsLeagueRoundState? =
        rounds[round]?.let { ChampionsLeagueRoundState(round, it.toList()) }

    @Synchronized
    fun recordLeg(
        round: ChampionsLeagueRound,
        tieIndex: Int,
        leg: Int,
        homeGoals: Int,
        awayGoals: Int,
        penaltyHomeGoals: Int? = null,
        penaltyAwayGoals: Int? = null
    ) {
        require(homeGoals >= 0 && awayGoals >= 0) { "Goals cannot be negative" }
        val ties = rounds[round] ?: error("Round is not available yet")
        require(tieIndex in ties.indices) { "Unknown tie index" }
        val tie = ties[tieIndex]
        require(leg in 1..round.legs) { "Invalid leg number" }
        if (round.legs == 1) {
            require(leg == 1) { "The final has only one match" }
            require(tie.firstLegHomeGoals == null) { "Final already recorded" }
            val tied = homeGoals == awayGoals
            if (tied) {
                require(penaltyHomeGoals != null && penaltyAwayGoals != null) {
                    "A tied final requires penalty shoot-out scores"
                }
                require(penaltyHomeGoals >= 0 && penaltyAwayGoals >= 0 &&
                    penaltyHomeGoals != penaltyAwayGoals) {
                    "Penalty shoot-out must have a winner"
                }
            } else {
                require(penaltyHomeGoals == null && penaltyAwayGoals == null) {
                    "Penalties are only valid after a tied final"
                }
            }
            val penaltyWinner = if (tied) {
                if (penaltyHomeGoals!! > penaltyAwayGoals!!) tie.homeTeam.id else tie.awayTeam.id
            } else null
            ties[tieIndex] = tie.copy(
                firstLegHomeGoals = homeGoals,
                firstLegAwayGoals = awayGoals,
                penaltyWinnerId = penaltyWinner
            )
            return
        }

        if (leg == 1) {
            require(tie.firstLegHomeGoals == null) { "First leg already recorded" }
            ties[tieIndex] = tie.copy(
                firstLegHomeGoals = homeGoals,
                firstLegAwayGoals = awayGoals
            )
            return
        }

        if (round.legs == 2) {
            require(tie.firstLegHomeGoals != null) { "Record first leg first" }
            require(tie.secondLegHomeGoals == null) { "Second leg already recorded" }
            val aggregateHome = tie.firstLegHomeGoals + awayGoals
            val aggregateAway = tie.firstLegAwayGoals!! + homeGoals
            val tied = aggregateHome == aggregateAway
            val penaltiesProvided = penaltyHomeGoals != null || penaltyAwayGoals != null
            if (tied) {
                require(penaltyHomeGoals != null && penaltyAwayGoals != null) {
                    "A tied aggregate requires penalty shoot-out scores"
                }
                require(penaltyHomeGoals >= 0 && penaltyAwayGoals >= 0 &&
                    penaltyHomeGoals != penaltyAwayGoals) {
                    "Penalty shoot-out must have a winner"
                }
            } else {
                require(!penaltiesProvided) { "Penalties are only valid after a tied aggregate" }
            }
            val penaltyWinner = if (tied) {
                if (penaltyHomeGoals!! > penaltyAwayGoals!!) tie.homeTeam.id else tie.awayTeam.id
            } else null
            ties[tieIndex] = tie.copy(
                secondLegHomeGoals = homeGoals,
                secondLegAwayGoals = awayGoals,
                penaltyWinnerId = penaltyWinner
            )
        } else {
            require(tie.firstLegHomeGoals == null) { "Final already recorded" }
            val tied = homeGoals == awayGoals
            if (tied) {
                require(penaltyHomeGoals != null && penaltyAwayGoals != null) {
                    "A tied final requires penalty shoot-out scores"
                }
                require(penaltyHomeGoals >= 0 && penaltyAwayGoals >= 0 &&
                    penaltyHomeGoals != penaltyAwayGoals) {
                    "Penalty shoot-out must have a winner"
                }
            } else {
                require(penaltyHomeGoals == null && penaltyAwayGoals == null) {
                    "Penalties are only valid after a tied final"
                }
            }
            val penaltyWinner = if (tied) {
                if (penaltyHomeGoals!! > penaltyAwayGoals!!) tie.homeTeam.id else tie.awayTeam.id
            } else null
            ties[tieIndex] = tie.copy(
                firstLegHomeGoals = homeGoals,
                firstLegAwayGoals = awayGoals,
                penaltyWinnerId = penaltyWinner
            )
        }
    }

    @Synchronized
    fun advance(round: ChampionsLeagueRound): List<ChampionsLeagueTeam> {
        val ties = rounds[round] ?: error("Round is not available")
        require(ties.size == 8 / (1 shl round.ordinal)) { "Unexpected tie count" }
        val winners = ties.map { winnerOf(round, it) ?: error("Every tie must be completed") }
        when (round) {
            ChampionsLeagueRound.ROUND_OF_16 ->
                rounds[ChampionsLeagueRound.QUARTER_FINAL] = pair(winners).toMutableList()
            ChampionsLeagueRound.QUARTER_FINAL ->
                rounds[ChampionsLeagueRound.SEMI_FINAL] = pair(winners).toMutableList()
            ChampionsLeagueRound.SEMI_FINAL ->
                rounds[ChampionsLeagueRound.FINAL] = mutableListOf(ChampionsLeagueTie(winners[0], winners[1]))
            ChampionsLeagueRound.FINAL -> champion = winners.single()
        }
        return winners
    }

    @Synchronized
    fun champion(): ChampionsLeagueTeam? = champion

    private fun winnerOf(round: ChampionsLeagueRound, tie: ChampionsLeagueTie): ChampionsLeagueTeam? {
        if (round == ChampionsLeagueRound.FINAL) {
            val home = tie.firstLegHomeGoals ?: return null
            val away = tie.firstLegAwayGoals ?: return null
            if (home > away) return tie.homeTeam
            if (away > home) return tie.awayTeam
            return when (tie.penaltyWinnerId) {
                tie.homeTeam.id -> tie.homeTeam
                tie.awayTeam.id -> tie.awayTeam
                else -> null
            }
        }
        val firstHome = tie.firstLegHomeGoals ?: return null
        val firstAway = tie.firstLegAwayGoals ?: return null
        val secondHome = tie.secondLegHomeGoals ?: return null
        val secondAway = tie.secondLegAwayGoals ?: return null
        val aggregateHome = firstHome + secondAway
        val aggregateAway = firstAway + secondHome
        if (aggregateHome > aggregateAway) return tie.homeTeam
        if (aggregateAway > aggregateHome) return tie.awayTeam
        return when (tie.penaltyWinnerId) {
            tie.homeTeam.id -> tie.homeTeam
            tie.awayTeam.id -> tie.awayTeam
            else -> null
        }
    }

    private fun pair(teams: List<ChampionsLeagueTeam>): List<ChampionsLeagueTie> {
        require(teams.size % 2 == 0) { "An even number of clubs is required" }
        return teams.chunked(2).map { ChampionsLeagueTie(it[0], it[1]) }
    }
}
