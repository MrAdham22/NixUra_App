package com.adhamelgendy.nixura.presentation.components.themeanim

/**
 * The workout card's "logged" scenes (`files/workout_card_*.json`, made from `tools/cavalry/card_*.js`). Every scene
 * walks in over frames 0..52 and walks off over the 44 frames from [walkOutStart], so they share one layout
 * ([WorkoutCardSceneLayout]). They take turns in this order, one per log.
 */
internal enum class WorkoutCardScene(val file: String, val frames: Float, val walkOutStart: Int) {
    BARBELL("files/workout_card_barbell.json", 237f, 192),
    DUMBBELLS("files/workout_card_dumbbells.json", 285f, 240),
    BENCH("files/workout_card_bench.json", 297f, 252),
    DUMBBELLS_QUICK("files/workout_card_dumbbells_quick.json", 243f, 198),
    ROPE("files/workout_card_rope.json", 285f, 240);

    companion object {
        /**
         * The scene for the log that brought the habit's all-time total to [timesDone]. Derived from the stored total,
         * so the turn order survives restarts and needs no saved state; undoing a log and logging again replays the
         * same scene.
         */
        fun forLog(timesDone: Int): WorkoutCardScene = entries[(timesDone - 1).mod(entries.size)]
    }
}
