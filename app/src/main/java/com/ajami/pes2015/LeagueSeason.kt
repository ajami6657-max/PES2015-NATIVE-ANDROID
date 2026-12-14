package com.ajami.pes2015

/**
 * Offline round-robin season engine.
 * Generates a complete fixture list and maintains a reproducible league table.
 */
data class LeagueTeam(val id: String, val name: String) {
    init {
        require(id.isNotBlank()) { "Team id must not be blank" }
        require(name.isNotBlank()) { "Team name must not be blank" }
    }
}

data class LeagueFixture(
    val id: String,
    val round: Int,
    val homeTeamId: String,
    val awayTeamId: String,
    val homeGoals: Int? = null,
    val awayGoals: Int? = null
) {
    val isPlayed: Boolean get() = homeGoals != null && awayGoals != null
}

data class LeagueStanding(
    val team: LeagueTeam,
    val played: Int,
    val wins: Int,
    val draws: Int,
    val losses: Int,
    val goalsFor: Int,
    val goalsAgainst: Int,
    val points: Int
) {
    val goalDifference: Int get() = goalsFor - goalsAgainst
}

class LeagueSeason(
    teams: List<LeagueTeam>,
    private val legs: Int = 2
) {
    val teams: List<LeagueTeam> = teams.toList()
    var fixtures: List<LeagueFixture> = emptyList()
        private set

    init {
        require(this.teams.size >= 2) { "A league needs at least two teams" }
        require(this.teams.map { it.id }.distinct().size == this.teams.size) {
            "Team ids must be unique"
        }
        require(legs in 1..2) { "Only single or home-and-away seasons are supported" }
        fixtures = createFixtures(this.teams, legs)
    }

    @Synchronized
    fun recordResult(fixtureId: String, homeGoals: Int, awayGoals: Int) {
        require(homeGoals >= 0 && awayGoals >= 0) { "Goals cannot be negative" }
        val index = fixtures.indexOfFirst { it.id == fixtureId }
        require(index >= 0) { "Unknown fixture: $fixtureId" }
        fixtures = fixtures.toMutableList().also { list ->
            val old = list[index]
            list[index] = old.copy(homeGoals = homeGoals, awayGoals = awayGoals)
        }
    }

    @Synchronized
    fun table(): List<LeagueStanding> {
        val totals = teams.associate { team ->
            team.id to intArrayOf(0, 0, 0, 0, 0, 0, 0)
        }.toMutableMap()

        fixtures.filter { it.isPlayed }.forEach { fixture ->
            val home = totals.getValue(fixture.homeTeamId)
            val away = totals.getValue(fixture.awayTeamId)
            val hg = fixture.homeGoals!!
            val ag = fixture.awayGoals!!

            home[0]++; away[0]++
            home[4] += hg; home[5] += ag
            away[4] += ag; away[5] += hg
            when {
                hg > ag -> { home[1]++; home[6] += 3; away[3]++ }
                hg < ag -> { away[1]++; away[6] += 3; home[3]++ }
                else -> { home[2]++; away[2]++; home[6]++; away[6]++ }
            }
        }

        return teams.map { team ->
            val row = totals.getValue(team.id)
            LeagueStanding(team, row[0], row[1], row[2], row[3], row[4], row[5], row[6])
        }.sortedWith(
            compareByDescending<LeagueStanding> { it.points }
                .thenByDescending { it.goalDifference }
                .thenByDescending { it.goalsFor }
                .thenBy { it.team.name.lowercase() }
        )
    }

    fun completedFixtures(): Int = fixtures.count { it.isPlayed }

    fun totalRounds(): Int = fixtures.maxOfOrNull { it.round } ?: 0

    private fun createFixtures(input: List<LeagueTeam>, legs: Int): List<LeagueFixture> {
        val slots = input.map { it.id }.toMutableList()
        if (slots.size % 2 != 0) slots.add(BYE)
        val count = slots.size
        val roundsPerLeg = count - 1
        val firstLeg = mutableListOf<LeagueFixture>()
        var roundSlots = slots.toList()

        for (round in 0 until roundsPerLeg) {
            for (pair in 0 until count / 2) {
                val first = roundSlots[pair]
                val second = roundSlots[count - 1 - pair]
                if (first != BYE && second != BYE) {
                    val home = if ((round + pair) % 2 == 0) first else second
                    val away = if (home == first) second else first
                    firstLeg.add(
                        LeagueFixture(
                            id = "R${round + 1}-${home}-${away}",
                            round = round + 1,
                            homeTeamId = home,
                            awayTeamId = away
                        )
                    )
                }
            }
            roundSlots = listOf(roundSlots.first()) +
                listOf(roundSlots.last()) + roundSlots.subList(1, count - 1)
        }

        if (legs == 1) return firstLeg
        val secondLeg = firstLeg.map { fixture ->
            fixture.copy(
                id = "R${fixture.round + roundsPerLeg}-${fixture.awayTeamId}-${fixture.homeTeamId}",
                round = fixture.round + roundsPerLeg,
                homeTeamId = fixture.awayTeamId,
                awayTeamId = fixture.homeTeamId
            )
        }
        return firstLeg + secondLeg
    }

    private companion object {
        const val BYE = "__BYE__"
    }
}
