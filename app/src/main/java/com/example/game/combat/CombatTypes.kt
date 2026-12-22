package com.example.game.combat

import com.example.game.core.RectF2D

enum class CombatTeam {
    PLAYER,
    ENEMY,
}

enum class AttackId {
    COMBO_1,
    COMBO_2,
    COMBO_3,
    AIR_SLASH,
    DOWN_POGO,
    HEAVY_CLEAVE,
    ECHO_PULSE,
    ENEMY_LUNGE,
    ENEMY_SLAM,
    ENEMY_BOLT,
}

/**
 * Pure data definition for an attack (decoupled from rendering and entity logic).
 */
data class AttackData(
    val id: AttackId,
    val damage: Int,
    val knockbackX: Float,
    val knockbackY: Float,
    val echoGain: Float,
    val duration: Float,
    val activeStart: Float,
    val activeEnd: Float,
    val rangeX: Float,
    val height: Float,
    val offsetY: Float,
    val hitstopSec: Float,
    val cameraTrauma: Float,
    val isHeavy: Boolean = false,
    val isDownward: Boolean = false,
)

object AttackLibrary {
    val COMBO_1 = AttackData(
        id = AttackId.COMBO_1,
        damage = 16,
        knockbackX = 165f,
        knockbackY = -60f,
        echoGain = 8f,
        duration = 0.24f,
        activeStart = 0.05f,
        activeEnd = 0.17f,
        rangeX = 68f,
        height = 56f,
        offsetY = -36f,
        hitstopSec = 0.042f,
        cameraTrauma = 0.12f,
    )

    val COMBO_2 = AttackData(
        id = AttackId.COMBO_2,
        damage = 20,
        knockbackX = 195f,
        knockbackY = -85f,
        echoGain = 9f,
        duration = 0.25f,
        activeStart = 0.05f,
        activeEnd = 0.18f,
        rangeX = 76f,
        height = 64f,
        offsetY = -38f,
        hitstopSec = 0.048f,
        cameraTrauma = 0.16f,
    )

    val COMBO_3 = AttackData(
        id = AttackId.COMBO_3,
        damage = 30,
        knockbackX = 320f,
        knockbackY = -180f,
        echoGain = 14f,
        duration = 0.34f,
        activeStart = 0.08f,
        activeEnd = 0.24f,
        rangeX = 94f,
        height = 72f,
        offsetY = -40f,
        hitstopSec = 0.075f,
        cameraTrauma = 0.28f,
        isHeavy = true,
    )

    val AIR_SLASH = AttackData(
        id = AttackId.AIR_SLASH,
        damage = 17,
        knockbackX = 150f,
        knockbackY = -75f,
        echoGain = 9f,
        duration = 0.22f,
        activeStart = 0.04f,
        activeEnd = 0.16f,
        rangeX = 70f,
        height = 60f,
        offsetY = -34f,
        hitstopSec = 0.042f,
        cameraTrauma = 0.12f,
    )

    val DOWN_POGO = AttackData(
        id = AttackId.DOWN_POGO,
        damage = 18,
        knockbackX = 60f,
        knockbackY = 80f,
        echoGain = 11f,
        duration = 0.24f,
        activeStart = 0.04f,
        activeEnd = 0.19f,
        rangeX = 56f,
        height = 64f,
        offsetY = 14f,
        hitstopSec = 0.055f,
        cameraTrauma = 0.16f,
        isDownward = true,
    )

    val HEAVY_CLEAVE = AttackData(
        id = AttackId.HEAVY_CLEAVE,
        damage = 44,
        knockbackX = 410f,
        knockbackY = -220f,
        echoGain = 18f,
        duration = 0.40f,
        activeStart = 0.08f,
        activeEnd = 0.26f,
        rangeX = 116f,
        height = 82f,
        offsetY = -42f,
        hitstopSec = 0.095f,
        cameraTrauma = 0.36f,
        isHeavy = true,
    )

    val ECHO_PULSE = AttackData(
        id = AttackId.ECHO_PULSE,
        damage = 28,
        knockbackX = 340f,
        knockbackY = -160f,
        echoGain = 0f,
        duration = 0.42f,
        activeStart = 0.06f,
        activeEnd = 0.32f,
        rangeX = 160f,
        height = 160f,
        offsetY = -38f,
        hitstopSec = 0.065f,
        cameraTrauma = 0.28f,
        isHeavy = true,
    )
}

data class ActiveHitbox(
    val ownerId: String,
    val team: CombatTeam,
    val rect: RectF2D,
    val damage: Int,
    val knockbackDirX: Float,
    val knockbackX: Float,
    val knockbackY: Float,
    val hitstopSec: Float,
    val cameraTrauma: Float,
    val echoGain: Float = 0f,
    val isHeavy: Boolean = false,
    val isDownward: Boolean = false,
    val canBeParried: Boolean = true,
)

enum class PopupKind {
    NORMAL,
    HEAVY,
    PLAYER_HURT,
    PARRY,
    HEAL,
}

data class CombatPopup(
    val text: String,
    var x: Float,
    var y: Float,
    var vy: Float,
    var life: Float,
    val maxLife: Float,
    val kind: PopupKind,
)

/**
 * Reusable Health component shared by The Warden, enemies, and future bosses.
 */
class HealthComponent(
    maxHp: Int,
    private val defaultInvulnSec: Float = 0.08f,
) {
    var maxHp: Int = maxHp
        private set
    var hp: Int = maxHp
        private set
    var invulnTimer: Float = 0f
        private set
    var flashTimer: Float = 0f
        private set

    val isAlive: Boolean get() = hp > 0
    val isInvulnerable: Boolean get() = invulnTimer > 0f
    val fraction: Float get() = (hp.toFloat() / maxHp.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)

    fun tick(dt: Float) {
        if (invulnTimer > 0f) invulnTimer = (invulnTimer - dt).coerceAtLeast(0f)
        if (flashTimer > 0f) flashTimer = (flashTimer - dt).coerceAtLeast(0f)
    }

    fun grantInvulnerability(duration: Float) {
        invulnTimer = maxOf(invulnTimer, duration)
    }

    fun takeDamage(amount: Int, invulnOverride: Float? = null): Boolean {
        if (!isAlive || isInvulnerable || amount <= 0) return false
        hp = (hp - amount).coerceAtLeast(0)
        invulnTimer = invulnOverride ?: defaultInvulnSec
        flashTimer = 0.16f
        return true
    }

    fun heal(amount: Int): Int {
        if (!isAlive || amount <= 0) return 0
        val before = hp
        hp = (hp + amount).coerceAtMost(maxHp)
        return hp - before
    }

    fun resetFull() {
        hp = maxHp
        invulnTimer = 0f
        flashTimer = 0f
    }

    fun setMaxHp(newMax: Int) {
        val safeMax = newMax.coerceAtLeast(1)
        if (safeMax == maxHp) return
        val delta = safeMax - maxHp
        maxHp = safeMax
        hp = if (delta > 0 && hp > 0) (hp + delta).coerceAtMost(maxHp) else hp.coerceAtMost(maxHp)
    }
}
