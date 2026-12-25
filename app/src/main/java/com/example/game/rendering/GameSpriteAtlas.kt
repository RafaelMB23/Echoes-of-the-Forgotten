package com.example.game.rendering

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import com.example.R

/**
 * Holds all pre-extracted painted PNG sprites from the art direction reference sheets.
 * Loaded via [rememberGameSpriteAtlas] in Compose and passed optionally into Canvas renderers
 * so headless unit tests remain completely decoupled from Android Resources.
 */
data class GameSpriteAtlas(
    // Warden Showcase & Animations
    val wardenShowcaseFront: ImageBitmap,
    val wardenIdle: ImageBitmap,
    val wardenWalk: ImageBitmap,
    val wardenRun: ImageBitmap,
    val wardenJump: ImageBitmap,
    val wardenFall: ImageBitmap,
    val wardenLand: ImageBitmap,
    val wardenAttack1: ImageBitmap,
    val wardenAttack2: ImageBitmap,
    val wardenAirAttack: ImageBitmap,
    val wardenDash: ImageBitmap,
    val wardenDodge: ImageBitmap,
    val wardenParry: ImageBitmap,
    val wardenHurt: ImageBitmap,
    val wardenHeal: ImageBitmap,
    val wardenSpecial: ImageBitmap,
    val wardenDeath1: ImageBitmap,
    val wardenDeath2: ImageBitmap,
    val wardenStrides: List<ImageBitmap>,
    // Enemies
    val soldierIdle: ImageBitmap,
    val soldierWalk1: ImageBitmap,
    val soldierWalk2: ImageBitmap,
    val soldierGuard: ImageBitmap,
    val soldierAttack: ImageBitmap,
    val wispIdle: ImageBitmap,
    val wispHover: ImageBitmap,
    val wispAttack: ImageBitmap,
    val spiderIdle: ImageBitmap,
    val spiderWalk: ImageBitmap,
    val spiderAttack: ImageBitmap,
    // Boss - The Rootbound Guardian
    val bossIdle: ImageBitmap,
    val bossF1Stalk: ImageBitmap,
    val bossF1Slam: ImageBitmap,
    val bossF2Charge: ImageBitmap,
    val bossF2Sweep: ImageBitmap,
    val bossRootboundRef: ImageBitmap,
    // VFX & Props
    val vfxSoulFlame: ImageBitmap,
    val vfxCyanSlash: ImageBitmap,
    val propLantern: ImageBitmap,
    val propMushrooms: ImageBitmap,
    val propCrystal: ImageBitmap,
    val propChest: ImageBitmap,
)

@Composable
fun rememberGameSpriteAtlas(): GameSpriteAtlas {
    val showcase = ImageBitmap.imageResource(R.drawable.spr_warden_showcase_front)
    val idle = ImageBitmap.imageResource(R.drawable.spr_warden_idle)
    val walk = ImageBitmap.imageResource(R.drawable.spr_warden_walk)
    val run = ImageBitmap.imageResource(R.drawable.spr_warden_run)
    val jump = ImageBitmap.imageResource(R.drawable.spr_warden_jump)
    val fall = ImageBitmap.imageResource(R.drawable.spr_warden_fall)
    val land = ImageBitmap.imageResource(R.drawable.spr_warden_land)
    val atk1 = ImageBitmap.imageResource(R.drawable.spr_warden_attack_1)
    val atk2 = ImageBitmap.imageResource(R.drawable.spr_warden_attack_2)
    val airAtk = ImageBitmap.imageResource(R.drawable.spr_warden_air_attack)
    val dash = ImageBitmap.imageResource(R.drawable.spr_warden_dash)
    val dodge = ImageBitmap.imageResource(R.drawable.spr_warden_dodge)
    val parry = ImageBitmap.imageResource(R.drawable.spr_warden_parry)
    val hurt = ImageBitmap.imageResource(R.drawable.spr_warden_hurt)
    val heal = ImageBitmap.imageResource(R.drawable.spr_warden_heal)
    val special = ImageBitmap.imageResource(R.drawable.spr_warden_special)
    val death1 = ImageBitmap.imageResource(R.drawable.spr_warden_death_1)
    val death2 = ImageBitmap.imageResource(R.drawable.spr_warden_death_2)
    val s1 = ImageBitmap.imageResource(R.drawable.spr_warden_stride_1)
    val s2 = ImageBitmap.imageResource(R.drawable.spr_warden_stride_2)
    val s3 = ImageBitmap.imageResource(R.drawable.spr_warden_stride_3)
    val s4 = ImageBitmap.imageResource(R.drawable.spr_warden_stride_4)

    val solIdle = ImageBitmap.imageResource(R.drawable.spr_enemy_soldier_idle)
    val solW1 = ImageBitmap.imageResource(R.drawable.spr_enemy_soldier_walk_1)
    val solW2 = ImageBitmap.imageResource(R.drawable.spr_enemy_soldier_walk_2)
    val solGuard = ImageBitmap.imageResource(R.drawable.spr_enemy_soldier_guard)
    val solAtk = ImageBitmap.imageResource(R.drawable.spr_enemy_soldier_attack)
    val wispIdle = ImageBitmap.imageResource(R.drawable.spr_enemy_wisp_idle)
    val wispHover = ImageBitmap.imageResource(R.drawable.spr_enemy_wisp_hover)
    val wispAtk = ImageBitmap.imageResource(R.drawable.spr_enemy_wisp_attack)
    val spiIdle = ImageBitmap.imageResource(R.drawable.spr_enemy_spider_idle)
    val spiWalk = ImageBitmap.imageResource(R.drawable.spr_enemy_spider_walk)
    val spiAtk = ImageBitmap.imageResource(R.drawable.spr_enemy_spider_attack)

    val bossIdle = ImageBitmap.imageResource(R.drawable.spr_boss_guardian_idle)
    val bossF1Stalk = ImageBitmap.imageResource(R.drawable.spr_boss_guardian_f1_stalk)
    val bossF1Slam = ImageBitmap.imageResource(R.drawable.spr_boss_guardian_f1_slam)
    val bossF2Charge = ImageBitmap.imageResource(R.drawable.spr_boss_guardian_f2_charge)
    val bossF2Sweep = ImageBitmap.imageResource(R.drawable.spr_boss_guardian_f2_sweep)
    val bossRootboundRef = ImageBitmap.imageResource(R.drawable.spr_boss_rootbound_ref)

    val flame = ImageBitmap.imageResource(R.drawable.spr_vfx_soul_flame)
    val slash = ImageBitmap.imageResource(R.drawable.spr_vfx_cyan_slash)
    val lantern = ImageBitmap.imageResource(R.drawable.spr_prop_lantern)
    val mushrooms = ImageBitmap.imageResource(R.drawable.spr_prop_mushrooms)
    val crystal = ImageBitmap.imageResource(R.drawable.spr_prop_crystal)
    val chest = ImageBitmap.imageResource(R.drawable.spr_prop_chest)

    return remember(showcase) {
        GameSpriteAtlas(
            wardenShowcaseFront = showcase,
            wardenIdle = idle,
            wardenWalk = walk,
            wardenRun = run,
            wardenJump = jump,
            wardenFall = fall,
            wardenLand = land,
            wardenAttack1 = atk1,
            wardenAttack2 = atk2,
            wardenAirAttack = airAtk,
            wardenDash = dash,
            wardenDodge = dodge,
            wardenParry = parry,
            wardenHurt = hurt,
            wardenHeal = heal,
            wardenSpecial = special,
            wardenDeath1 = death1,
            wardenDeath2 = death2,
            wardenStrides = listOf(s1, s2, s3, s4),
            soldierIdle = solIdle,
            soldierWalk1 = solW1,
            soldierWalk2 = solW2,
            soldierGuard = solGuard,
            soldierAttack = solAtk,
            wispIdle = wispIdle,
            wispHover = wispHover,
            wispAttack = wispAtk,
            spiderIdle = spiIdle,
            spiderWalk = spiWalk,
            spiderAttack = spiAtk,
            bossIdle = bossIdle,
            bossF1Stalk = bossF1Stalk,
            bossF1Slam = bossF1Slam,
            bossF2Charge = bossF2Charge,
            bossF2Sweep = bossF2Sweep,
            bossRootboundRef = bossRootboundRef,
            vfxSoulFlame = flame,
            vfxCyanSlash = slash,
            propLantern = lantern,
            propMushrooms = mushrooms,
            propCrystal = crystal,
            propChest = chest,
        )
    }
}
