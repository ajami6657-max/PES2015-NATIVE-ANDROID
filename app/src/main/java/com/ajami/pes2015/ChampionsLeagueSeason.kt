package com.ajami.pes2015

/**
 * Offline UEFA Champions League-style league phase engine.
 *
 * Uses a 36-club single league table. Every club plays eight different opponents
 * (four home and four away). The first eight qualify directly for the round of 16,
 * places 9-24 enter the knockout play-offs, and places 25-36 are eliminated.
 *
 * Team names, crests and branded presentation assets remain replaceable data.
 */
data class ChampionsLeagueTeam(val id: String, val name: String) {
    init {
        require(id.isNotBlank()) { "Team id must not be blank" }
        require(name.isNotBlank()) { "Team name must not be blank" }
    }
}

data class ChampionsLeagueFixture(
    val id: String,
    val round: Int,
    val homeTeamId: String,
    val awayTeamId: String,
    val homeGoals: Int? = null,
    val awayGoals: Int? = null
) {
    val isPlayed: Boolean get() = homeGoals != null && awayGoals != null
}

data class ChampionsLeagueStanding(
    val team: ChampionsLeagueTeam,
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

data class ChampionsLeagueQualification(
    val directRoundOf16: List<ChampionsLeagueTeam>,
    val playOffs: List<ChampionsLeagueTeam>,
    val eliminated: List<ChampionsLeagueTeam>
)

data class ChampionsLeaguePlayOffTie(
    val firstLegHome: ChampionsLeagueTeam,
    val firstLegAway: ChampionsLeagueTeam,
    val secondLegHome: ChampionsLeagueTeam,
    val secondLegAway: ChampionsLeagueTeam
)

class ChampionsLeagueSeason(teams: List<ChampionsLeagueTeam>) {
    val teams: List<ChampionsLeagueTeam> = teams.toList()
    var fixtures: List<ChampionsLeagueFixture> = emptyList()
        private set

    init {
        require(this.teams.size == 36) { "The league phase requires exactly 36 clubs" }
        require(this.teams.map { it.id }.distinct().size == 36) {
            "Club ids must be unique"
        }
        fixtures = buildLeaguePhase(this.teams)
    }

    @Synchronized
    fun recordResult(fixtureId: String, homeGoals: Int, awayGoals: Int) {
        require(homeGoals >= 0 && awayGoals >= 0) { "Goals cannot be negative" }
        val index = fixtures.indexOfFirst { it.id == fixtureId }
        require(index >= 0) { "Unknown fixture: $fixtureId" }
        val current = fixtures[index]
        require(!current.isPlayed) { "This fixture already has a result" }
        fixtures = fixtures.toMutableList().also { list ->
            list[index] = current.copy(homeGoals = homeGoals, awayGoals = awayGoals)
        }
    }

    @Synchronized
    fun table(): List<ChampionsLeagueStanding> {
        val totals = teams.associate { it.id to IntArray(7) }.toMutableMap()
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
            ChampionsLeagueStanding(team, row[0], row[1], row[2], row[3], row[4], row[5], row[6])
        }.sortedWith(
            compareByDescending<ChampionsLeagueStanding> { it.points }
                .thenByDescending { it.goalDifference }
                .thenByDescending { it.goalsFor }
                .thenBy { it.team.name.lowercase() }
        )
    }

    fun playedMatches(): Int = fixtures.count { it.isPlayed }
    fun totalMatches(): Int = fixtures.size
    fun isLeaguePhaseComplete(): Boolean = fixtures.all { it.isPlayed }

    fun qualification(): ChampionsLeagueQualification {
        require(isLeaguePhaseComplete()) { "Complete all league-phase matches first" }
        val ranked = table().map { it.team }
        return ChampionsLeagueQualification(
            directRoundOf16 = ranked.take(8),
            playOffs = ranked.drop(8).take(16),
            eliminated = ranked.drop(24)
        )
    }

    /**
     * Pair positions 9/10 against 23/24, 11/12 against 21/22,
     * 13/14 against 19/20 and 15/16 against 17/18.
     * Higher-ranked clubs host the second leg.
     */
    fun playOffPairings(): List<ChampionsLeaguePlayOffTie> {
        val qualified = qualification().playOffs
        return (0 until 8).map { index ->
            val highSeed = qualified[index]
            val lowSeed = qualified[15 - index]
            ChampionsLeaguePlayOffTie(
                firstLegHome = lowSeed,
                firstLegAway = highSeed,
                secondLegHome = highSeed,
                secondLegAway = lowSeed
            )
        }
    }

    private fun buildLeaguePhase(input: List<ChampionsLeagueTeam>): List<ChampionsLeagueFixture> {
        // Circle-method schedule: eight rounds, 18 fixtures per round,
        // with no club facing the same opponent twice.
        val rotation = input.map { it.id }.toMutableList()
        val raw = mutableListOf<Pair<Int, Pair<String, String>>>()
        for (roundIndex in 0 until 8) {
            for (pairIndex in 0 until 18) {
                raw += roundIndex + 1 to (rotation[pairIndex] to rotation[35 - pairIndex])
            }
            val last = rotation.removeAt(rotation.lastIndex)
            rotation.add(1, last)
        }

        // Every club has degree eight in this schedule. Orient each connected
        // component along an Euler circuit so every club gets exactly four home
        // and four away fixtures.
        val edges = raw.map { it.second }
        val adjacency = Array(36) { mutableListOf<Int>() }
        edges.forEachIndexed { edgeIndex, edge ->
            adjacency[input.indexOfFirst { it.id == edge.first }].add(edgeIndex)
            adjacency[input.indexOfFirst { it.id == edge.second }].add(edgeIndex)
        }
        val used = BooleanArray(edges.size)
        val directedHome = arrayOfNulls<String>(edges.size)
        for (start in input.indices) {
            if (adjacency[start].none { !used[it] }) continue
            val vertexStack = mutableListOf(start)
            val incomingEdges = mutableListOf<Int>()
            while (vertexStack.isNotEmpty()) {
                val vertex = vertexStack.last()
                val edgeIndex = adjacency[vertex].firstOrNull { !used[it] }
                if (edgeIndex != null) {
                    used[edgeIndex] = true
                    val edge = edges[edgeIndex]
                    val nextId = if (edge.first == input[vertex].id) edge.second else edge.first
                    val nextVertex = input.indexOfFirst { it.id == nextId }
                    vertexStack.add(nextVertex)
                    incomingEdges.add(edgeIndex)
                } else {
                    vertexStack.removeAt(vertexStack.lastIndex)
                    if (incomingEdges.isNotEmpty()) {
                        val traversedEdge = incomingEdges.removeAt(incomingEdges.lastIndex)
                        directedHome[traversedEdge] = input[vertexStack.last()].id
                    }
                }
            }
        }

        return raw.mapIndexed { index, item ->
            val (round, pair) = item
            val home = directedHome[index] ?: pair.first
            val away = if (home == pair.first) pair.second else pair.first
            ChampionsLeagueFixture(
                id = "UCL-R${round}-${home}-${away}",
                round = round,
                homeTeamId = home,
                awayTeamId = away
            )
        }
    }
}
