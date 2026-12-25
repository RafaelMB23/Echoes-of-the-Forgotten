package com.example.game.data

import androidx.annotation.DrawableRes
import com.example.R
import com.example.game.core.AppLanguage

/**
 * Unlockable Metroidvania traversal abilities ordered by intended progression.
 * Icons are extracted directly from the user's ornate cyan-gem reference sheet.
 */
enum class TraversalAbility(
    val id: String,
    val order: Int,
    @DrawableRes val iconRes: Int,
    val namePt: String,
    val nameEn: String,
    val subtitlePt: String,
    val subtitleEn: String,
    val lorePt: String,
    val loreEn: String,
    val howToUseTouchPt: String,
    val howToUseTouchEn: String,
    val howToUseKeyPt: String,
    val howToUseKeyEn: String,
    val unlockHintPt: String,
    val unlockHintEn: String,
) {
    DOUBLE_JUMP(
        id = "double_jump",
        order = 1,
        iconRes = R.drawable.ic_ability_double_jump,
        namePt = "ASAS DO ECO",
        nameEn = "ECHO WINGS",
        subtitlePt = "Pulo Duplo",
        subtitleEn = "Double Jump",
        lorePt = "Ecos alados se manifestam sob seus pés, concedendo um segundo impulso no ar para alcançar balcões elevados e cruzar fendas antigas.",
        loreEn = "Winged echoes bloom beneath your boots, granting a second mid-air leap to reach high balconies and cross ancient chasms.",
        howToUseTouchPt = "Toque em Pulo novamente no ar",
        howToUseTouchEn = "Tap Jump again while airborne",
        howToUseKeyPt = "Pressione Espaço ou W no ar",
        howToUseKeyEn = "Press Space or W while airborne",
        unlockHintPt = "Altar na Clareira Nebulosa",
        unlockHintEn = "Altar in the Misty Glade",
    ),
    SPECTRAL_DASH(
        id = "spectral_dash",
        order = 2,
        iconRes = R.drawable.ic_ability_spectral_dash,
        namePt = "PASSO ESPECTRAL",
        nameEn = "SPECTRAL DASH",
        subtitlePt = "Dash Espectral",
        subtitleEn = "Spectral Dash",
        lorePt = "Seu corpo se dissolve em névoa ciano por um instante, cruzando abismos largos e atravessando golpes inimigos com invulnerabilidade.",
        loreEn = "Dissolve into cyan mist for a heartbeat, crossing wide chasms and phasing through enemy strikes with invulnerability.",
        howToUseTouchPt = "Toque no botão Esquiva",
        howToUseTouchEn = "Tap the Dash button",
        howToUseKeyPt = "Pressione Shift ou K",
        howToUseKeyEn = "Press Shift or K",
        unlockHintPt = "Santuário nas Ruínas Ancestrais",
        unlockHintEn = "Shrine in the Ancient Ruins",
    ),
    WALL_CLIMB(
        id = "wall_climb",
        order = 3,
        iconRes = R.drawable.ic_ability_wall_climb,
        namePt = "GARRAS DE RAIZ",
        nameEn = "ROOTBOUND CLAWS",
        subtitlePt = "Escalada de Parede",
        subtitleEn = "Wall Climb & Jump",
        lorePt = "Garras espectrais agarram pedra e raízes antigas, permitindo deslizar devagar pelas paredes verticais e saltar entre elas.",
        loreEn = "Spectral claws grip stone and ancient roots, letting you slide gently down sheer walls and vault between them.",
        howToUseTouchPt = "Mova contra a parede e toque em Pulo",
        howToUseTouchEn = "Push against a wall and tap Jump",
        howToUseKeyPt = "Segure A/D na parede + Espaço/W",
        howToUseKeyEn = "Hold A/D on a wall + Space/W",
        unlockHintPt = "Derrote The Rootbound Guardian",
        unlockHintEn = "Defeat The Rootbound Guardian",
    ),
    DOWN_STRIKE(
        id = "down_strike",
        order = 4,
        iconRes = R.drawable.ic_ability_down_strike,
        namePt = "GOLPE DESCENDENTE",
        nameEn = "DOWNWARD RECKONING",
        subtitlePt = "Ataque Descendente (Pogo)",
        subtitleEn = "Down Strike (Pogo)",
        lorePt = "Desfere uma estocada glacial para baixo que ricocheteia em inimigos e estilhaça pisos e tetos de pedra rachada.",
        loreEn = "Unleash a glacial downward thrust that pogo-bounces off foes and shatters cracked stone floors.",
        howToUseTouchPt = "No ar, segure Baixo + toque em Ataque",
        howToUseTouchEn = "In mid-air, hold Down + tap Attack",
        howToUseKeyPt = "No ar, segure S/↓ + J",
        howToUseKeyEn = "In mid-air, hold S/↓ + J",
        unlockHintPt = "Altar na Copa Esquecida",
        unlockHintEn = "Altar in the Forgotten Canopy",
    );

    fun title(lang: AppLanguage): String = if (lang == AppLanguage.PT_BR) namePt else nameEn
    fun subtitle(lang: AppLanguage): String = if (lang == AppLanguage.PT_BR) subtitlePt else subtitleEn
    fun lore(lang: AppLanguage): String = if (lang == AppLanguage.PT_BR) lorePt else loreEn
    fun howToTouch(lang: AppLanguage): String = if (lang == AppLanguage.PT_BR) howToUseTouchPt else howToUseTouchEn
    fun howToKey(lang: AppLanguage): String = if (lang == AppLanguage.PT_BR) howToUseKeyPt else howToUseKeyEn
    fun unlockHint(lang: AppLanguage): String = if (lang == AppLanguage.PT_BR) unlockHintPt else unlockHintEn

    companion object {
        fun fromId(id: String?): TraversalAbility? = entries.firstOrNull { it.id == id }
    }
}
