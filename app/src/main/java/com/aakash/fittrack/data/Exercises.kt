package com.aakash.fittrack.data

/**
 * Static catalogue. Bundled in code rather than a database table or JSON asset:
 * fewer moving parts, no parsing, no migration when the list changes.
 */
object Exercises {

    val ALL: List<Exercise> = listOf(
        // ---- Chest ----
        Exercise("bench_press", "Bench Press", "Chest", "Barbell"),
        Exercise("incline_bench", "Incline Bench Press", "Chest", "Barbell"),
        Exercise("db_bench", "Dumbbell Bench Press", "Chest", "Dumbbell"),
        Exercise("db_incline", "Incline Dumbbell Press", "Chest", "Dumbbell"),
        Exercise("db_fly", "Dumbbell Fly", "Chest", "Dumbbell"),
        Exercise("cable_fly", "Cable Fly", "Chest", "Cable"),
        Exercise("chest_press_machine", "Chest Press Machine", "Chest", "Machine"),
        Exercise("pec_deck", "Pec Deck", "Chest", "Machine"),
        Exercise("pushup", "Push-up", "Chest", "Bodyweight"),
        Exercise("dip", "Chest Dip", "Chest", "Bodyweight"),

        // ---- Back ----
        Exercise("deadlift", "Deadlift", "Back", "Barbell"),
        Exercise("barbell_row", "Barbell Row", "Back", "Barbell"),
        Exercise("db_row", "Dumbbell Row", "Back", "Dumbbell"),
        Exercise("tbar_row", "T-Bar Row", "Back", "Machine"),
        Exercise("lat_pulldown", "Lat Pulldown", "Back", "Cable"),
        Exercise("seated_row", "Seated Cable Row", "Back", "Cable"),
        Exercise("pullup", "Pull-up", "Back", "Bodyweight"),
        Exercise("chinup", "Chin-up", "Back", "Bodyweight"),
        Exercise("face_pull", "Face Pull", "Back", "Cable"),
        Exercise("shrug", "Shrug", "Back", "Dumbbell"),

        // ---- Legs ----
        Exercise("squat", "Back Squat", "Legs", "Barbell"),
        Exercise("front_squat", "Front Squat", "Legs", "Barbell"),
        Exercise("goblet_squat", "Goblet Squat", "Legs", "Dumbbell"),
        Exercise("leg_press", "Leg Press", "Legs", "Machine"),
        Exercise("lunge", "Walking Lunge", "Legs", "Dumbbell"),
        Exercise("bulgarian", "Bulgarian Split Squat", "Legs", "Dumbbell"),
        Exercise("rdl", "Romanian Deadlift", "Legs", "Barbell"),
        Exercise("leg_curl", "Leg Curl", "Legs", "Machine"),
        Exercise("leg_extension", "Leg Extension", "Legs", "Machine"),
        Exercise("calf_raise", "Calf Raise", "Legs", "Machine"),
        Exercise("hip_thrust", "Hip Thrust", "Legs", "Barbell"),

        // ---- Shoulders ----
        Exercise("ohp", "Overhead Press", "Shoulders", "Barbell"),
        Exercise("db_shoulder_press", "Dumbbell Shoulder Press", "Shoulders", "Dumbbell"),
        Exercise("lateral_raise", "Lateral Raise", "Shoulders", "Dumbbell"),
        Exercise("front_raise", "Front Raise", "Shoulders", "Dumbbell"),
        Exercise("rear_delt_fly", "Rear Delt Fly", "Shoulders", "Dumbbell"),
        Exercise("arnold_press", "Arnold Press", "Shoulders", "Dumbbell"),
        Exercise("upright_row", "Upright Row", "Shoulders", "Barbell"),

        // ---- Arms ----
        Exercise("barbell_curl", "Barbell Curl", "Arms", "Barbell"),
        Exercise("db_curl", "Dumbbell Curl", "Arms", "Dumbbell"),
        Exercise("hammer_curl", "Hammer Curl", "Arms", "Dumbbell"),
        Exercise("preacher_curl", "Preacher Curl", "Arms", "Machine"),
        Exercise("cable_curl", "Cable Curl", "Arms", "Cable"),
        Exercise("tricep_pushdown", "Tricep Pushdown", "Arms", "Cable"),
        Exercise("skullcrusher", "Skullcrusher", "Arms", "Barbell"),
        Exercise("overhead_tricep", "Overhead Tricep Extension", "Arms", "Dumbbell"),
        Exercise("tricep_dip", "Tricep Dip", "Arms", "Bodyweight"),
        Exercise("wrist_curl", "Wrist Curl", "Arms", "Dumbbell"),

        // ---- Core ----
        Exercise("plank", "Plank", "Core", "Bodyweight"),
        Exercise("crunch", "Crunch", "Core", "Bodyweight"),
        Exercise("hanging_leg_raise", "Hanging Leg Raise", "Core", "Bodyweight"),
        Exercise("cable_crunch", "Cable Crunch", "Core", "Cable"),
        Exercise("russian_twist", "Russian Twist", "Core", "Dumbbell"),
        Exercise("ab_wheel", "Ab Wheel Rollout", "Core", "Bodyweight"),
        Exercise("mountain_climber", "Mountain Climber", "Core", "Bodyweight"),

        // ---- Conditioning ----
        Exercise("treadmill", "Treadmill", "Cardio", "Machine"),
        Exercise("cycling", "Stationary Bike", "Cardio", "Machine"),
        Exercise("rowing", "Rowing Machine", "Cardio", "Machine"),
        Exercise("elliptical", "Elliptical", "Cardio", "Machine"),
        Exercise("burpee", "Burpee", "Cardio", "Bodyweight"),
        Exercise("jump_rope", "Jump Rope", "Cardio", "Bodyweight"),
        Exercise("kettlebell_swing", "Kettlebell Swing", "Cardio", "Kettlebell"),
    )

    val EQUIPMENT: List<String> = listOf(
        "Barbell", "Dumbbell", "Machine", "Cable", "Bodyweight", "Kettlebell", "Band", "Smith"
    )

    val MUSCLES: List<String> = listOf("Chest", "Back", "Legs", "Shoulders", "Arms", "Core", "Cardio")

    private val index: Map<String, Exercise> = ALL.associateBy { it.id }

    fun byId(id: String): Exercise =
        index[id] ?: Exercise(id, id.replace('_', ' ').replaceFirstChar { it.uppercase() }, "Other", "Barbell")

    fun search(query: String): List<Exercise> {
        if (query.isBlank()) return ALL
        val q = query.trim().lowercase()
        return ALL.filter { it.name.lowercase().contains(q) || it.muscle.lowercase().contains(q) }
    }
}
