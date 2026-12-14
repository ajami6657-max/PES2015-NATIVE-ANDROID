package com.ajami.pes2015

/** Editable offline team instructions inspired by classic football game-plan screens. */
data class GamePlanSettings(
    val formationIndex: Int = 0,
    val attackLevel: Int = 6,
    val defensiveLine: Int = 5,
    val supportRange: Int = 5,
    val compactness: Int = 5,
    val buildUpIndex: Int = 0,
    val pressingIndex: Int = 1,
    val customPositions: List<Pair<Float, Float>> = emptyList()
)

data class FormationPreset(
    val name: String,
    val controlled: Pair<Float, Float>,
    val teammates: List<Pair<Float, Float>>
)

object GamePlanPresets {
    val formations = listOf(
        FormationPreset("4-3-3", Pair(-0.08f, 0f), listOf(
            Pair(-0.48f, -0.58f), Pair(-0.48f, 0.58f),
            Pair(0.28f, -0.52f), Pair(0.28f, 0.52f)
        )),
        FormationPreset("4-4-2", Pair(-0.12f, 0f), listOf(
            Pair(-0.48f, -0.55f), Pair(-0.48f, 0.55f),
            Pair(0.20f, -0.55f), Pair(0.20f, 0.55f)
        )),
        FormationPreset("4-2-3-1", Pair(-0.18f, 0f), listOf(
            Pair(-0.48f, -0.52f), Pair(-0.48f, 0.52f),
            Pair(0.10f, -0.48f), Pair(0.38f, 0.48f)
        )),
        FormationPreset("3-5-2", Pair(-0.05f, 0f), listOf(
            Pair(-0.38f, -0.66f), Pair(-0.38f, 0.66f),
            Pair(0.28f, -0.62f), Pair(0.28f, 0.62f)
        )),
        FormationPreset("4-1-4-1", Pair(-0.24f, 0f), listOf(
            Pair(-0.50f, -0.50f), Pair(-0.50f, 0.50f),
            Pair(0.12f, -0.62f), Pair(0.12f, 0.62f)
        )),
        FormationPreset("5-3-2", Pair(-0.28f, 0f), listOf(
            Pair(-0.58f, -0.46f), Pair(-0.58f, 0.46f),
            Pair(0.20f, -0.48f), Pair(0.20f, 0.48f)
        ))
    )

    val buildUpStyles = listOf("پاس‌کاری کوتاه", "بازی از کناره‌ها", "پاس مستقیم و بلند")
    val pressingStyles = listOf("پرس از جلو", "پرس متعادل", "عقب‌نشینی و بستن فضا")
}
