package com.example.game.core

/**
 * Centralized tunable configuration for physics, camera, controls, and rendering.
 * Keeps all gameplay feel parameters adjustable from one place.
 */
object GameConfig {
    // Simulation timing
    const val FIXED_DT = 1f / 60f
    const val MAX_FRAME_DT = 0.05f

    // Player collision hull (world units — 1 world unit ≈ 1 virtual px at 720p base height)
    const val PLAYER_WIDTH = 34f
    const val PLAYER_HEIGHT = 68f

    // Horizontal movement
    const val MOVE_WALK_SPEED = 185f
    const val MOVE_RUN_SPEED = 320f
    const val GROUND_ACCEL = 2250f
    const val GROUND_DECEL = 2500f
    const val AIR_ACCEL = 1550f
    const val AIR_DECEL = 720f

    // Vertical movement & jumping
    const val GRAVITY_RISE = 1320f
    const val GRAVITY_FALL = 1880f
    const val MAX_FALL_SPEED = 780f
    const val JUMP_VELOCITY = -565f
    const val DOUBLE_JUMP_VELOCITY = -515f
    const val JUMP_CUT_MULTIPLIER = 0.46f
    const val COYOTE_TIME = 0.12f
    const val JUMP_BUFFER_TIME = 0.14f

    // Dash
    const val DASH_SPEED = 760f
    const val DASH_DURATION = 0.18f
    const val DASH_COOLDOWN = 0.52f

    // Combat timings & mechanics (Etapa B)
    const val ATTACK_DURATION = 0.24f
    const val ATTACK_COOLDOWN = 0.16f
    const val AIR_ATTACK_DURATION = 0.22f
    const val COMBO_WINDOW_TIME = 0.58f
    const val HEAVY_CHARGE_TIME = 0.34f
    const val POGO_BOUNCE_VELOCITY = -495f
    const val PARRY_DURATION = 0.26f
    const val PARRY_COOLDOWN = 0.48f
    const val PARRY_ECHO_REWARD = 26f
    const val HEAL_DURATION = 0.48f
    const val HEAL_ECHO_COST = 35f
    const val HEAL_HP_AMOUNT = 32
    const val PLAYER_HURT_DURATION = 0.26f
    const val PLAYER_HURT_INVULN = 0.92f
    const val LANDING_RECOVERY_TIME = 0.11f
    const val HEAVY_LAND_VELOCITY = 520f
    const val SPECIAL_PULSE_DURATION = 0.42f
    const val SPECIAL_ECHO_COST = 25f

    // One-way platform drop-through
    const val DROP_THROUGH_DURATION = 0.22f

    // Player stats
    const val MAX_HP = 100
    const val MAX_ECHO = 100f
    const val ECHO_REGEN_PER_SEC = 5.5f

    // Camera (virtual viewport height in world units)
    const val VIRTUAL_VIEW_HEIGHT = 640f
    const val CAMERA_LOOK_AHEAD_X = 92f
    const val CAMERA_LOOK_AHEAD_SPEED = 3.8f
    const val CAMERA_SMOOTH_X = 7.5f
    const val CAMERA_SMOOTH_Y = 5.2f
    const val CAMERA_VERTICAL_DEADZONE = 44f
    const val CAMERA_TARGET_OFFSET_Y = -68f

    // Wall climb / slide / wall-jump
    const val WALL_SLIDE_MAX_SPEED = 140f
    const val WALL_JUMP_VELOCITY_X = 345f
    const val WALL_JUMP_VELOCITY_Y = -548f
    const val WALL_JUMP_LOCK_TIME = 0.14f

    // World bounds (The Forgotten Woods + Rootbound Sanctum + Sunken Belfry + Catacombs + Canopy)
    const val WORLD_WIDTH = 7200f
    const val WORLD_HEIGHT = 1220f

    // Spawn point (Cripta dos Esquecidos)
    const val SPAWN_X = 240f
    const val SPAWN_Y = 690f
}
