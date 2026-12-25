package com.example.game.player

/**
 * Finite State Machine states for The Warden.
 * Etapa A implements locomotion, jump/air, landing, dash, and preview action transitions;
 * Etapa B expands full combat hitboxes, parry, healing, hitstop, and death loops.
 */
enum class WardenState {
    IDLE,
    WALK,
    RUN,
    JUMP,
    DOUBLE_JUMP,
    FALL,
    LAND,
    DASH,
    DODGE,
    ATTACK,
    AIR_ATTACK,
    DOWN_ATTACK,
    HEAVY_ATTACK,
    PARRY,
    SPECIAL_PULSE,
    HIT,
    HEAL,
    DEATH,
}

sealed interface WardenEvent {
    data class Footstep(val x: Float, val y: Float, val running: Boolean) : WardenEvent
    data class Jumped(val x: Float, val y: Float, val isDoubleJump: Boolean) : WardenEvent
    data class Landed(val x: Float, val y: Float, val heavy: Boolean) : WardenEvent
    data class Dashed(val x: Float, val y: Float, val dir: Float) : WardenEvent
    data class Attacked(val x: Float, val y: Float, val dir: Float, val isAir: Boolean, val comboStep: Int, val isHeavy: Boolean) : WardenEvent
    data class EchoPulse(val x: Float, val y: Float) : WardenEvent
    data class ParryRaised(val x: Float, val y: Float) : WardenEvent
    data class Healed(val x: Float, val y: Float, val amount: Int) : WardenEvent
    data class Hurt(val x: Float, val y: Float, val damage: Int) : WardenEvent
    data object Died : WardenEvent
    data object Respawned : WardenEvent
}
