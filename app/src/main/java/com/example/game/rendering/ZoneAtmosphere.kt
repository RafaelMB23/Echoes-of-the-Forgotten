package com.example.game.rendering

import androidx.compose.ui.graphics.Color
import com.example.game.core.ZoneId
import kotlin.math.exp

/**
 * Defines cohesive visual mood, fog density, lighting tint, and weather profile
 * for each biome inside The Forgotten Woods.
 */
data class ZoneAtmospherePalette(
    val skyTint: Color,
    val fogColor: Color,
    val fogAlpha: Float,
    val godRayColor: Color,
    val godRayAlpha: Float,
    val sporeColor: Color,
    val hasMoon: Boolean,
    val rainIntensity: Float,
    val leafIntensity: Float,
    val vignetteAlpha: Float,
)

object ZoneAtmosphereLibrary {
    val CRYPT = ZoneAtmospherePalette(
        skyTint = Color(0xFF0A0F18),
        fogColor = Color(0xFF141E2B),
        fogAlpha = 0.34f,
        godRayColor = Color(0xFF8CC5E3),
        godRayAlpha = 0.065f,
        sporeColor = Color(0xFF9AC8E0),
        hasMoon = false,
        rainIntensity = 0f,
        leafIntensity = 0f,
        vignetteAlpha = 0.58f,
    )

    val GLADE = ZoneAtmospherePalette(
        skyTint = Color(0xFF0E1D27),
        fogColor = Color(0xFF1B3A42),
        fogAlpha = 0.28f,
        godRayColor = Color(0xFF7CE8FF),
        godRayAlpha = 0.115f,
        sporeColor = Color(0xFF7CE8FF),
        hasMoon = true,
        rainIntensity = 0f,
        leafIntensity = 0.75f,
        vignetteAlpha = 0.42f,
    )

    val RUINS = ZoneAtmospherePalette(
        skyTint = Color(0xFF121A28),
        fogColor = Color(0xFF213142),
        fogAlpha = 0.26f,
        godRayColor = Color(0xFFD8D0B8),
        godRayAlpha = 0.095f,
        sporeColor = Color(0xFFE6C580),
        hasMoon = true,
        rainIntensity = 0.82f,
        leafIntensity = 0.25f,
        vignetteAlpha = 0.46f,
    )

    val UNDERCRYPT = ZoneAtmospherePalette(
        skyTint = Color(0xFF050B11),
        fogColor = Color(0xFF0D2832),
        fogAlpha = 0.40f,
        godRayColor = Color(0xFF4FD1C5),
        godRayAlpha = 0.055f,
        sporeColor = Color(0xFF6EE7B7),
        hasMoon = false,
        rainIntensity = 0.30f,
        leafIntensity = 0f,
        vignetteAlpha = 0.64f,
    )

    val BOSS_SANCTUM = ZoneAtmospherePalette(
        skyTint = Color(0xFF0A1416),
        fogColor = Color(0xFF152926),
        fogAlpha = 0.32f,
        godRayColor = Color(0xFFE6B566),
        godRayAlpha = 0.125f,
        sporeColor = Color(0xFF9BE7C4),
        hasMoon = true,
        rainIntensity = 0.22f,
        leafIntensity = 0.45f,
        vignetteAlpha = 0.56f,
    )

    val SUNKEN_BELFRY = ZoneAtmospherePalette(
        skyTint = Color(0xFF0B1024),
        fogColor = Color(0xFF1A2242),
        fogAlpha = 0.30f,
        godRayColor = Color(0xFFC4D1F7),
        godRayAlpha = 0.115f,
        sporeColor = Color(0xFFD8DDF8),
        hasMoon = true,
        rainIntensity = 0.60f,
        leafIntensity = 0f,
        vignetteAlpha = 0.50f,
    )

    val BELFRY_ARENA = ZoneAtmospherePalette(
        skyTint = Color(0xFF0A0D1E),
        fogColor = Color(0xFF211C3D),
        fogAlpha = 0.34f,
        godRayColor = Color(0xFFE0C8F5),
        godRayAlpha = 0.135f,
        sporeColor = Color(0xFFE6C580),
        hasMoon = true,
        rainIntensity = 0.45f,
        leafIntensity = 0f,
        vignetteAlpha = 0.58f,
    )

    val CRYPT_UNDERGROUND = ZoneAtmospherePalette(
        skyTint = Color(0xFF040910),
        fogColor = Color(0xFF0D2330),
        fogAlpha = 0.42f,
        godRayColor = Color(0xFF4ADAD8),
        godRayAlpha = 0.050f,
        sporeColor = Color(0xFF68E8DF),
        hasMoon = false,
        rainIntensity = 0.18f,
        leafIntensity = 0f,
        vignetteAlpha = 0.66f,
    )

    val HIGH_CANOPY = ZoneAtmospherePalette(
        skyTint = Color(0xFF0C2029),
        fogColor = Color(0xFF1A4244),
        fogAlpha = 0.24f,
        godRayColor = Color(0xFF9DF2FF),
        godRayAlpha = 0.145f,
        sporeColor = Color(0xFF99F6E4),
        hasMoon = true,
        rainIntensity = 0f,
        leafIntensity = 0.92f,
        vignetteAlpha = 0.36f,
    )

    fun forZone(zone: ZoneId): ZoneAtmospherePalette = when (zone) {
        ZoneId.CRYPT -> CRYPT
        ZoneId.CRYPT_UNDERGROUND -> CRYPT_UNDERGROUND
        ZoneId.GLADE -> GLADE
        ZoneId.HIGH_CANOPY -> HIGH_CANOPY
        ZoneId.RUINS -> RUINS
        ZoneId.UNDERCRYPT -> UNDERCRYPT
        ZoneId.BOSS_SANCTUM -> BOSS_SANCTUM
        ZoneId.SUNKEN_BELFRY -> SUNKEN_BELFRY
        ZoneId.BELFRY_ARENA -> BELFRY_ARENA
    }
}

/**
 * Smoothly interpolates environmental lighting, fog, god-ray tint, and weather
 * across zone boundaries so transitions feel painterly and seamless.
 */
class AtmosphereBlender {
    var skyTint: Color = ZoneAtmosphereLibrary.CRYPT.skyTint
        private set
    var fogColor: Color = ZoneAtmosphereLibrary.CRYPT.fogColor
        private set
    var fogAlpha: Float = ZoneAtmosphereLibrary.CRYPT.fogAlpha
        private set
    var godRayColor: Color = ZoneAtmosphereLibrary.CRYPT.godRayColor
        private set
    var godRayAlpha: Float = ZoneAtmosphereLibrary.CRYPT.godRayAlpha
        private set
    var sporeColor: Color = ZoneAtmosphereLibrary.CRYPT.sporeColor
        private set
    var moonVisibility: Float = 0f
        private set
    var rainIntensity: Float = 0f
        private set
    var leafIntensity: Float = 0f
        private set
    var vignetteAlpha: Float = ZoneAtmosphereLibrary.CRYPT.vignetteAlpha
        private set

    fun snapTo(zone: ZoneId) {
        val t = ZoneAtmosphereLibrary.forZone(zone)
        skyTint = t.skyTint
        fogColor = t.fogColor
        fogAlpha = t.fogAlpha
        godRayColor = t.godRayColor
        godRayAlpha = t.godRayAlpha
        sporeColor = t.sporeColor
        moonVisibility = if (t.hasMoon) 1f else 0f
        rainIntensity = t.rainIntensity
        leafIntensity = t.leafIntensity
        vignetteAlpha = t.vignetteAlpha
    }

    fun update(dt: Float, zone: ZoneId) {
        val target = ZoneAtmosphereLibrary.forZone(zone)
        val f = (1f - exp(-2.1f * dt)).coerceIn(0f, 1f)
        skyTint = lerpColor(skyTint, target.skyTint, f)
        fogColor = lerpColor(fogColor, target.fogColor, f)
        fogAlpha += (target.fogAlpha - fogAlpha) * f
        godRayColor = lerpColor(godRayColor, target.godRayColor, f)
        godRayAlpha += (target.godRayAlpha - godRayAlpha) * f
        sporeColor = lerpColor(sporeColor, target.sporeColor, f)
        val moonTarget = if (target.hasMoon) 1f else 0f
        moonVisibility += (moonTarget - moonVisibility) * f
        rainIntensity += (target.rainIntensity - rainIntensity) * f
        leafIntensity += (target.leafIntensity - leafIntensity) * f
        vignetteAlpha += (target.vignetteAlpha - vignetteAlpha) * f
    }

    private fun lerpColor(a: Color, b: Color, t: Float): Color = Color(
        red = a.red + (b.red - a.red) * t,
        green = a.green + (b.green - a.green) * t,
        blue = a.blue + (b.blue - a.blue) * t,
        alpha = a.alpha + (b.alpha - a.alpha) * t,
    )
}
