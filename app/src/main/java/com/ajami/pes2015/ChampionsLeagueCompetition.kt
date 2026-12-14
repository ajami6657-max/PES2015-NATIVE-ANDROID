package com.ajami.pes2015

/**
 * Complete offline Champions League season flow:
 * league phase -> eight two-legged play-offs -> round of 16 bracket.
 *
 * Match results are supplied by the match layer; this class owns tournament
 * progression and validates that a stage is complete before advancing.
 */
data class ChampionsLeaguePlayOffResult(
    val tie: ChampionsLeaguePlayOffTie,
    val firstLegHomeGoals: Int? = null,
    val firstLegAwayGoals: Int? = null,
    val secondLegHomeGoals: Int? = null,
    val secondLegAwayGoals: Int? = null,
    val penaltyWinnerId: String? = null
) {
    val isComplete: Boolean
        get() = secondLegHomeGoals != null && secondLegAwayGoals != null

    fun winner(): ChampionsLeagueTeam? {
        if (!isComplete) return null
        // Leg one: lower seed hosts; leg two: higher seed hosts.
        val highSeedGoals = firstLegAwayGoals!! + secondLegHomeGoals!!
        val lowSeedGoals = firstLegHomeGoals!! + secondLegAwayGoals!!
        return when {
            highSeedGoals > lowSeedGoals -> tie.secondLegHome
            lowSeedGoals > highSeedGoals -> tie.secondLegAway
            penaltyWinnerId == tie.secondLegHome.id -> tie.secondLegHome
            penaltyWinnerId == tie.secondLegAway.id -> tie.secondLegAway
            else -> null
        }
    }
}

class ChampionsLeagueCompetition(teams: List<ChampionsLeagueTeam>) {
    val league = ChampionsLeagueSeason(teams)
    private var playOffResults: List<ChampionsLeaguePlayOffResult>? = null
    private var knockout: ChampionsLeagueKnockout? = null

    @Synchronized
    fun beginPlayOffs(): List<ChampionsLeaguePlayOffResult> {
        require(league.isLeaguePhaseComplete()) {
            "Complete all 144 league-phase matches first"
        }
        check(playOffResults == null) { "Play-offs have already started" }
        return league.playOffPairings().map(::ChampionsLeaguePlayOffResult)
            .also { playOffResults = it }
    }

    @Synchronized
    fun recordPlayOffLeg(
        tieIndex: Int,
        leg: Int,
        homeGoals: Int,
        awayGoals: Int,
        penaltyHomeGoals: Int? = null,
        penaltyAwayGoals: Int? = null
    ) {
        require(homeGoals >= 0 && awayGoals >= 0) { "Goals cannot be negative" }
        val current = playOffResults ?: error("Begin the play-offs first")
        require(tieIndex in current.indices) { "Unknown play-off tie" }
        require(leg in 1..2) { "Play-offs have two legs" }
        val result = current[tieIndex]
        if (leg == 1) {
            require(result.firstLegHomeGoals == null) { "First leg already recorded" }
            require(penaltyHomeGoals == null && penaltyAwayGoals == null) {
                "Penalties are only allowed after a tied aggregate"
            }
            playOffResults = current.toMutableList().also {
                it[tieIndex] = result.copy(
                    firstLegHomeGoals = homeGoals,
                    firstLegAwayGoals = awayGoals
                )
            }
            return
        }

        require(result.firstLegHomeGoals != null) { "Record first leg first" }
        require(!result.isComplete) { "Tie already completed" }
        // Aggregate is expressed from the second-leg home/away clubs' perspective.
        val highSeedAggregate = result.firstLegAwayGoals!! + homeGoals
        val lowSeedAggregate = result.firstLegHomeGoals + awayGoals
        val tied = highSeedAggregate == lowSeedAggregate
        if (tied) {
            require(penaltyHomeGoals != null && penaltyAwayGoals != null &&
                penaltyHomeGoals >= 0 && penaltyAwayGoals >= 0 &&
                penaltyHomeGoals != penaltyAwayGoals) {
                "A tied play-off requires a valid penalty shoot-out"
            }
        } else {
            require(penaltyHomeGoals == null && penaltyAwayGoals == null) {
                "Penalties are only allowed after a tied aggregate"
            }
        }
        val penaltyWinner = if (!tied) null else if (penaltyHomeGoals!! > penaltyAwayGoals!!) {
            result.tie.secondLegHome.id
        } else {
            result.tie.secondLegAway.id
        }
        playOffResults = current.toMutableList().also {
            it[tieIndex] = result.copy(
                secondLegHomeGoals = homeGoals,
                secondLegAwayGoals = awayGoals,
                penaltyWinnerId = penaltyWinner
            )
        }
    }

    @Synchronized
    fun playOffTable(): List<ChampionsLeaguePlayOffResult>? =
        playOffResults?.toList()

    @Synchronized
    fun beginKnockout(): ChampionsLeagueKnockout {
        val results = playOffResults ?: error("Begin and complete the play-offs first")
        require(results.all { it.isComplete && it.winner() != null }) {
            "Complete all eight play-off ties first"
        }
        check(knockout == null) { "Knockout stage has already started" }
        val qualification = league.qualification()
        return ChampionsLeagueKnockout(
            directQualifiers = qualification.directRoundOf16,
            playOffWinners = results.map { it.winner()!! }
        ).also { knockout = it }
    }

    @Synchronized
    fun knockout(): ChampionsLeagueKnockout? = knockout
}
