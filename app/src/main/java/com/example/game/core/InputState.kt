package com.example.game.core

import kotlin.math.abs

/**
 * Hardware-independent input snapshot separating game logic from touch/keyboard sources.
 */
data class InputState(
    val moveX: Float = 0f,
    val moveY: Float = 0f,
    val jumpHeld: Boolean = false,
    val jumpJustPressed: Boolean = false,
    val dashJustPressed: Boolean = false,
    val attackHeld: Boolean = false,
    val attackJustPressed: Boolean = false,
    val skillJustPressed: Boolean = false,
    val parryJustPressed: Boolean = false,
    val healJustPressed: Boolean = false,
    val interactJustPressed: Boolean = false,
) {
    val isMovingHorizontally: Boolean get() = abs(moveX) > 0.08f
    val isPressingDown: Boolean get() = moveY > 0.55f

    fun clearOneShot(): InputState = copy(
        jumpJustPressed = false,
        dashJustPressed = false,
        attackJustPressed = false,
        skillJustPressed = false,
        parryJustPressed = false,
        healJustPressed = false,
        interactJustPressed = false,
    )

    companion object {
        fun merge(touch: InputState, keyboard: InputState): InputState {
            val moveX = if (abs(touch.moveX) >= abs(keyboard.moveX)) touch.moveX else keyboard.moveX
            val moveY = if (abs(touch.moveY) >= abs(keyboard.moveY)) touch.moveY else keyboard.moveY
            return InputState(
                moveX = moveX.coerceIn(-1f, 1f),
                moveY = moveY.coerceIn(-1f, 1f),
                jumpHeld = touch.jumpHeld || keyboard.jumpHeld,
                jumpJustPressed = touch.jumpJustPressed || keyboard.jumpJustPressed,
                dashJustPressed = touch.dashJustPressed || keyboard.dashJustPressed,
                attackHeld = touch.attackHeld || keyboard.attackHeld,
                attackJustPressed = touch.attackJustPressed || keyboard.attackJustPressed,
                skillJustPressed = touch.skillJustPressed || keyboard.skillJustPressed,
                parryJustPressed = touch.parryJustPressed || keyboard.parryJustPressed,
                healJustPressed = touch.healJustPressed || keyboard.healJustPressed,
                interactJustPressed = touch.interactJustPressed || keyboard.interactJustPressed,
            )
        }
    }
}
