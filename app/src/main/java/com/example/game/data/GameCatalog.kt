package com.example.game.data

import com.example.game.core.AppLanguage

/**
 * Data-driven progression catalog (weapons, relics, items, memory fragments).
 * Keeps stats and localized PT-BR/EN lore cleanly separated from simulation and UI layers.
 */
data class WeaponDef(
    val id: String,
    val name: String,
    val description: String,
    val damageMultiplier: Float,
    val isCyanGlow: Boolean = true,
)

data class RelicDef(
    val id: String,
    val name: String,
    val description: String,
    val maxHpBonus: Int = 0,
    val damageReduction: Float = 0f,
    val echoRegenMult: Float = 1f,
    val dashCooldownMult: Float = 1f,
    val moveSpeedMult: Float = 1f,
    val memoryDurationMult: Float = 1f,
    val parryCooldownMult: Float = 1f,
    val parryEchoBonus: Float = 0f,
)

data class MemoryDef(
    val id: String,
    val title: String,
    val zoneLabel: String,
    val loreQuote: String,
)

data class ItemDef(
    val id: String,
    val name: String,
    val description: String,
    val consumable: Boolean = false,
)

object GameCatalog {
    const val MAX_EQUIPPED_RELICS = 2
    const val BASE_MEMORY_SHIFT_DURATION = 12f

    val weapons: List<WeaponDef> = listOf(
        WeaponDef(
            id = "blade_ancestral",
            name = "Lâmina Ancestral",
            description = "Espada cerimonial equilibrada forjada nos salões da Cripta.",
            damageMultiplier = 1.0f,
            isCyanGlow = true,
        ),
        WeaponDef(
            id = "blade_mossbound",
            name = "Lâmina do Musgo",
            description = "Forjada com raízes vivas. Causa +30% de dano corpo a corpo.",
            damageMultiplier = 1.30f,
            isCyanGlow = false,
        ),
        WeaponDef(
            id = "blade_lunar",
            name = "Lâmina Lunar",
            description = "Forjada no bronze do campanário. Causa +45% de dano com corte prata-violeta.",
            damageMultiplier = 1.45f,
            isCyanGlow = false,
        ),
    )

    val relics: List<RelicDef> = listOf(
        RelicDef(
            id = "relic_echo_heart",
            name = "Coração de Eco",
            description = "Acelera a regeneração de Eco em +45%.",
            echoRegenMult = 1.45f,
        ),
        RelicDef(
            id = "relic_iron_ward",
            name = "Selo do Guardião",
            description = "+25 de Vida Máxima e reduz dano recebido em 15%.",
            maxHpBonus = 25,
            damageReduction = 0.15f,
        ),
        RelicDef(
            id = "relic_wind_cloak",
            name = "Manto do Vento",
            description = "Recarga da Esquiva 25% menor e +12% de velocidade.",
            dashCooldownMult = 0.75f,
            moveSpeedMult = 1.12f,
        ),
        RelicDef(
            id = "relic_memory_lens",
            name = "Lente da Memória",
            description = "Estende a Alteração de Realidade das Memórias em +50%.",
            memoryDurationMult = 1.50f,
        ),
        RelicDef(
            id = "relic_guardian_crown",
            name = "Coroa das Raízes",
            description = "Troféu do Guardião. +40 Vida Máxima, -15% dano e +30% regen. de Eco.",
            maxHpBonus = 40,
            damageReduction = 0.15f,
            echoRegenMult = 1.30f,
        ),
        RelicDef(
            id = "relic_warden_bell",
            name = "Sino do Vigia",
            description = "Recarga de Defesa 30% menor e +15 de Eco extra em Aparar.",
            parryCooldownMult = 0.70f,
            parryEchoBonus = 15f,
        ),
        RelicDef(
            id = "relic_belfry_heart",
            name = "Coração do Campanário",
            description = "Troféu do Sineiro Oco. +60% regen. de Eco e -15% recarga de Esquiva.",
            echoRegenMult = 1.60f,
            dashCooldownMult = 0.85f,
        ),
        RelicDef(
            id = "relic_depths_prism",
            name = "Prisma das Catacumbas",
            description = "Encontrado sob a Cripta. +30 Vida Máxima e +20% de velocidade.",
            maxHpBonus = 30,
            moveSpeedMult = 1.20f,
        ),
        RelicDef(
            id = "relic_canopy_feather",
            name = "Pluma da Copa",
            description = "Encontrada na Copa Esquecida. -20% recarga de Esquiva e +25% regen. de Eco.",
            dashCooldownMult = 0.80f,
            echoRegenMult = 1.25f,
        ),
    )

    val memories: List<MemoryDef> = listOf(
        MemoryDef(
            id = "memory_balcony",
            title = "Eco da Lua Partida",
            zoneLabel = "Clareira Nebulosa",
            loreQuote = "“Quando a lua partiu, as pontes de luz se desfizeram em silêncio — apenas os ecos ainda recordam o caminho.”",
        ),
        MemoryDef(
            id = "memory_undercrypt",
            title = "Eco do Guardião",
            zoneLabel = "Galeria Subterrânea",
            loreQuote = "“O Guardião entre as raízes não protege um tesouro. Ele vigia uma lembrança antiga demais para despertar.”",
        ),
        MemoryDef(
            id = "memory_belfry_bell",
            title = "Eco do Sino Partido",
            zoneLabel = "Campanário Afundado",
            loreQuote = "“Os sinos dobraram uma última vez antes que a torre afundasse. Quem escuta seu som lembra quem foi esquecido.”",
        ),
        MemoryDef(
            id = "memory_rootbound_guardian",
            title = "Eco das Raízes Ancestrais",
            zoneLabel = "Santuário das Raízes",
            loreQuote = "“Sob a lua pálida da Floresta Esquecida, o guardião de pedra e raízes descansou — confiando suas runas ao próximo vigia.”",
        ),
        MemoryDef(
            id = "memory_crypt_depths",
            title = "Eco das Catacumbas",
            zoneLabel = "Catacumbas Inferiores",
            loreQuote = "“Abaixo da pedra rachada repousam os primeiros vigias que juraram manter os atalhos vivos para quem ousar descer.”",
        ),
        MemoryDef(
            id = "memory_canopy",
            title = "Eco da Copa Alta",
            zoneLabel = "Copa Esquecida",
            loreQuote = "“Acima das nuvens da floresta, o vento sussurra a arte de cravar a lâmina para baixo e quebrar a própria rocha.”",
        ),
    )

    val items: List<ItemDef> = listOf(
        ItemDef(
            id = "item_echo_vial",
            name = "Frasco de Eco",
            description = "Restaura 40 de Vida e 50 de Energia de Eco imediatamente.",
            consumable = true,
        ),
        ItemDef(
            id = "item_ancient_ember",
            name = "Brasa Ancestral",
            description = "Cinza morna coletada dos altares da floresta.",
            consumable = false,
        ),
    )

    fun weaponById(id: String): WeaponDef = weapons.firstOrNull { it.id == id } ?: weapons.first()
    fun relicById(id: String): RelicDef? = relics.firstOrNull { it.id == id }
    fun memoryById(id: String): MemoryDef? = memories.firstOrNull { it.id == id }
    fun itemById(id: String): ItemDef? = items.firstOrNull { it.id == id }

    fun weaponName(id: String, language: AppLanguage): String = when (language) {
        AppLanguage.PT_BR -> weaponById(id).name
        AppLanguage.EN -> when (id) {
            "blade_mossbound" -> "Mossbound Blade"
            "blade_lunar" -> "Lunar Blade"
            else -> "Ancestral Blade"
        }
    }

    fun weaponDesc(id: String, language: AppLanguage): String = when (language) {
        AppLanguage.PT_BR -> weaponById(id).description
        AppLanguage.EN -> when (id) {
            "blade_mossbound" -> "Forged from living roots. Deals +30% melee damage."
            "blade_lunar" -> "Tempered in belfry bronze. Deals +45% damage with a silver-violet arc."
            else -> "Balanced ceremonial blade forged in the halls of the Crypt."
        }
    }

    fun relicName(id: String, language: AppLanguage): String = when (language) {
        AppLanguage.PT_BR -> relicById(id)?.name ?: id
        AppLanguage.EN -> when (id) {
            "relic_echo_heart" -> "Echo Heart"
            "relic_iron_ward" -> "Guardian Seal"
            "relic_wind_cloak" -> "Wind Cloak"
            "relic_memory_lens" -> "Memory Lens"
            "relic_guardian_crown" -> "Rootbound Crown"
            "relic_warden_bell" -> "Warden's Bell"
            "relic_belfry_heart" -> "Belfry Heart"
            "relic_depths_prism" -> "Catacomb Prism"
            "relic_canopy_feather" -> "Canopy Feather"
            else -> id
        }
    }

    fun relicDesc(id: String, language: AppLanguage): String = when (language) {
        AppLanguage.PT_BR -> relicById(id)?.description.orEmpty()
        AppLanguage.EN -> when (id) {
            "relic_echo_heart" -> "Accelerates Echo regeneration by +45%."
            "relic_iron_ward" -> "+25 Max HP and reduces incoming damage by 15%."
            "relic_wind_cloak" -> "Dash cooldown reduced by 25% and +12% movement speed."
            "relic_memory_lens" -> "Extends Memory Reality Shift duration by +50%."
            "relic_guardian_crown" -> "Guardian trophy. +40 Max HP, −15% damage taken, +30% Echo regen."
            "relic_warden_bell" -> "Parry cooldown reduced by 30% and +15 bonus Echo on Parry."
            "relic_belfry_heart" -> "Bellkeeper trophy. +60% Echo regen and −15% Dash cooldown."
            "relic_depths_prism" -> "Found beneath the Crypt. +30 Max HP and +20% movement speed."
            "relic_canopy_feather" -> "Found in the Forgotten Canopy. −20% Dash cooldown and +25% Echo regen."
            else -> ""
        }
    }

    fun memoryTitle(id: String, language: AppLanguage): String = when (language) {
        AppLanguage.PT_BR -> memoryById(id)?.title ?: id
        AppLanguage.EN -> when (id) {
            "memory_balcony" -> "Echo of the Shattered Moon"
            "memory_undercrypt" -> "Echo of the Guardian"
            "memory_belfry_bell" -> "Echo of the Broken Bell"
            "memory_rootbound_guardian" -> "Echo of the Ancient Roots"
            "memory_crypt_depths" -> "Echo of the Catacombs"
            "memory_canopy" -> "Echo of the High Canopy"
            else -> id
        }
    }

    fun memoryZone(id: String, language: AppLanguage): String = when (language) {
        AppLanguage.PT_BR -> memoryById(id)?.zoneLabel.orEmpty()
        AppLanguage.EN -> when (id) {
            "memory_balcony" -> "Misty Glade"
            "memory_undercrypt" -> "Subterranean Gallery"
            "memory_belfry_bell" -> "Sunken Belfry"
            "memory_rootbound_guardian" -> "Rootbound Sanctum"
            "memory_crypt_depths" -> "Lower Catacombs"
            "memory_canopy" -> "Forgotten Canopy"
            else -> ""
        }
    }

    fun memoryQuote(id: String, language: AppLanguage): String = when (language) {
        AppLanguage.PT_BR -> memoryById(id)?.loreQuote.orEmpty()
        AppLanguage.EN -> when (id) {
            "memory_balcony" -> "“When the moon fractured, the bridges of light dissolved into silence — only echoes still remember the path.”"
            "memory_undercrypt" -> "“The Guardian among the roots protects no treasure. It watches over a memory too ancient to wake.”"
            "memory_belfry_bell" -> "“The bells tolled one final time before the tower sank. Whoever hears their ring remembers the forgotten.”"
            "memory_rootbound_guardian" -> "“Beneath the pale moon of the Forgotten Woods, the guardian of stone and roots rested — entrusting its runes to the next watcher.”"
            "memory_crypt_depths" -> "“Beneath the cracked stone rest the first wardens who swore to keep shortcuts open for those brave enough to descend.”"
            "memory_canopy" -> "“Above the forest clouds, the wind whispers how to drive a blade downward and shatter solid stone.”"
            else -> ""
        }
    }

    fun itemName(id: String, language: AppLanguage): String = when (language) {
        AppLanguage.PT_BR -> itemById(id)?.name ?: id
        AppLanguage.EN -> when (id) {
            "item_echo_vial" -> "Echo Vial"
            "item_ancient_ember" -> "Ancient Ember"
            else -> id
        }
    }

    fun itemDesc(id: String, language: AppLanguage): String = when (language) {
        AppLanguage.PT_BR -> itemById(id)?.description.orEmpty()
        AppLanguage.EN -> when (id) {
            "item_echo_vial" -> "Immediately restores 40 HP and 50 Echo Energy."
            "item_ancient_ember" -> "Warm ash gathered from the ancient forest shrines."
            else -> ""
        }
    }
}

/**
 * Aggregated stat modifiers calculated from equipped weapon and relics.
 */
data class EquipmentModifiers(
    val damageMultiplier: Float = 1f,
    val maxHpBonus: Int = 0,
    val damageReduction: Float = 0f,
    val echoRegenMult: Float = 1f,
    val dashCooldownMult: Float = 1f,
    val moveSpeedMult: Float = 1f,
    val memoryDurationMult: Float = 1f,
    val parryCooldownMult: Float = 1f,
    val parryEchoBonus: Float = 0f,
) {
    companion object {
        fun compute(equippedWeaponId: String, equippedRelicIds: List<String>): EquipmentModifiers {
            val weapon = GameCatalog.weaponById(equippedWeaponId)
            var hpBonus = 0
            var dmgRed = 0f
            var echoRegen = 1f
            var dashMult = 1f
            var speedMult = 1f
            var memMult = 1f
            var parryCdMult = 1f
            var parryEcho = 0f

            for (rid in equippedRelicIds.take(GameCatalog.MAX_EQUIPPED_RELICS)) {
                val r = GameCatalog.relicById(rid) ?: continue
                hpBonus += r.maxHpBonus
                dmgRed += r.damageReduction
                echoRegen *= r.echoRegenMult
                dashMult *= r.dashCooldownMult
                speedMult *= r.moveSpeedMult
                memMult *= r.memoryDurationMult
                parryCdMult *= r.parryCooldownMult
                parryEcho += r.parryEchoBonus
            }

            return EquipmentModifiers(
                damageMultiplier = weapon.damageMultiplier,
                maxHpBonus = hpBonus,
                damageReduction = dmgRed.coerceIn(0f, 0.55f),
                echoRegenMult = echoRegen,
                dashCooldownMult = dashMult.coerceIn(0.45f, 1.0f),
                moveSpeedMult = speedMult.coerceIn(1.0f, 1.4f),
                memoryDurationMult = memMult,
                parryCooldownMult = parryCdMult.coerceIn(0.45f, 1.0f),
                parryEchoBonus = parryEcho,
            )
        }
    }
}
