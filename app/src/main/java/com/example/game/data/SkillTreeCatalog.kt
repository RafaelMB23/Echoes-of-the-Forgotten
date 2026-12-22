package com.example.game.data

import com.example.game.core.AppLanguage

enum class SkillBranch {
    WARRIOR,
    WRAITH,
    MEMORY_KEEPER,
}

data class SkillNodeDef(
    val id: String,
    val branch: SkillBranch,
    val tier: Int,
    val cost: Int,
    val requiresId: String? = null,
    val namePt: String,
    val nameEn: String,
    val descPt: String,
    val descEn: String,
    val meleeDamageMult: Float = 1f,
    val heavyDamageMult: Float = 1f,
    val parryWindowBonusSec: Float = 0f,
    val parryEchoBonus: Float = 0f,
    val dashCooldownMult: Float = 1f,
    val moveSpeedMult: Float = 1f,
    val dashInvulnBonusSec: Float = 0f,
    val echoRegenMult: Float = 1f,
    val memoryDurationMult: Float = 1f,
    val healBonusHp: Int = 0,
    val maxHpBonus: Int = 0,
) {
    fun name(language: AppLanguage): String = if (language == AppLanguage.EN) nameEn else namePt
    fun description(language: AppLanguage): String = if (language == AppLanguage.EN) descEn else descPt
}

data class SkillModifiers(
    val meleeDamageMult: Float = 1f,
    val heavyDamageMult: Float = 1f,
    val parryWindowBonusSec: Float = 0f,
    val parryEchoBonus: Float = 0f,
    val dashCooldownMult: Float = 1f,
    val moveSpeedMult: Float = 1f,
    val dashInvulnBonusSec: Float = 0f,
    val echoRegenMult: Float = 1f,
    val memoryDurationMult: Float = 1f,
    val healBonusHp: Int = 0,
    val maxHpBonus: Int = 0,
) {
    companion object {
        fun compute(unlockedSkillIds: Set<String>): SkillModifiers {
            var melee = 1f
            var heavy = 1f
            var parryWin = 0f
            var parryEcho = 0f
            var dashCd = 1f
            var speed = 1f
            var dashInv = 0f
            var echoReg = 1f
            var memDur = 1f
            var healHp = 0
            var maxHp = 0
            for (node in SkillTreeCatalog.nodes) {
                if (node.id !in unlockedSkillIds) continue
                melee *= node.meleeDamageMult
                heavy *= node.heavyDamageMult
                parryWin += node.parryWindowBonusSec
                parryEcho += node.parryEchoBonus
                dashCd *= node.dashCooldownMult
                speed *= node.moveSpeedMult
                dashInv += node.dashInvulnBonusSec
                echoReg *= node.echoRegenMult
                memDur *= node.memoryDurationMult
                healHp += node.healBonusHp
                maxHp += node.maxHpBonus
            }
            return SkillModifiers(
                meleeDamageMult = melee,
                heavyDamageMult = heavy,
                parryWindowBonusSec = parryWin.coerceAtMost(0.20f),
                parryEchoBonus = parryEcho,
                dashCooldownMult = dashCd.coerceIn(0.55f, 1f),
                moveSpeedMult = speed.coerceIn(1f, 1.35f),
                dashInvulnBonusSec = dashInv.coerceAtMost(0.18f),
                echoRegenMult = echoReg,
                memoryDurationMult = memDur,
                healBonusHp = healHp,
                maxHpBonus = maxHp,
            )
        }
    }
}

object SkillTreeCatalog {
    const val KILLS_PER_SKILL_POINT = 4
    const val POINTS_PER_MEMORY = 1
    const val POINTS_PER_BOSS = 2
    const val STARTER_SKILL_POINTS = 1

    val nodes: List<SkillNodeDef> = listOf(
        // WARRIOR
        SkillNodeDef(
            id = "war_edge",
            branch = SkillBranch.WARRIOR,
            tier = 1,
            cost = 1,
            namePt = "Gume Ancestral",
            nameEn = "Ancestral Edge",
            descPt = "+15% de dano corpo a corpo em todos os ataques.",
            descEn = "+15% melee damage on all strikes.",
            meleeDamageMult = 1.15f,
        ),
        SkillNodeDef(
            id = "war_stance",
            branch = SkillBranch.WARRIOR,
            tier = 2,
            cost = 1,
            requiresId = "war_edge",
            namePt = "Postura Inabalável",
            nameEn = "Unyielding Stance",
            descPt = "Janela de Aparar ampliada em +0.08s e +10 de Eco ao aparar.",
            descEn = "+0.08s Parry window and +10 bonus Echo on parry.",
            parryWindowBonusSec = 0.08f,
            parryEchoBonus = 10f,
        ),
        SkillNodeDef(
            id = "war_cleave",
            branch = SkillBranch.WARRIOR,
            tier = 3,
            cost = 2,
            requiresId = "war_stance",
            namePt = "Impacto Brutal",
            nameEn = "Brutal Cleave",
            descPt = "+30% de dano em Golpes Pesados e +20 Vida Máxima.",
            descEn = "+30% Heavy attack damage and +20 Max HP.",
            heavyDamageMult = 1.30f,
            maxHpBonus = 20,
        ),

        // WRAITH
        SkillNodeDef(
            id = "wraith_step",
            branch = SkillBranch.WRAITH,
            tier = 1,
            cost = 1,
            namePt = "Passo Etéreo",
            nameEn = "Ethereal Step",
            descPt = "Recarga da Esquiva reduzida em 18%.",
            descEn = "Dash cooldown reduced by 18%.",
            dashCooldownMult = 0.82f,
        ),
        SkillNodeDef(
            id = "wraith_veil",
            branch = SkillBranch.WRAITH,
            tier = 2,
            cost = 1,
            requiresId = "wraith_step",
            namePt = "Véu da Sombra",
            nameEn = "Shadow Veil",
            descPt = "+8% de velocidade de movimento e +0.06s de invulnerabilidade na Esquiva.",
            descEn = "+8% movement speed and +0.06s Dash i-frames.",
            moveSpeedMult = 1.08f,
            dashInvulnBonusSec = 0.06f,
        ),
        SkillNodeDef(
            id = "wraith_dance",
            branch = SkillBranch.WRAITH,
            tier = 3,
            cost = 2,
            requiresId = "wraith_veil",
            namePt = "Dança Espectral",
            nameEn = "Spectral Dance",
            descPt = "Recarga adicional de −15% na Esquiva e +10% velocidade.",
            descEn = "Additional −15% Dash cooldown and +10% speed.",
            dashCooldownMult = 0.85f,
            moveSpeedMult = 1.10f,
        ),

        // MEMORY KEEPER
        SkillNodeDef(
            id = "mem_flow",
            branch = SkillBranch.MEMORY_KEEPER,
            tier = 1,
            cost = 1,
            namePt = "Fluxo de Eco",
            nameEn = "Echo Flow",
            descPt = "Regeneração de Energia de Eco aumentada em +30%.",
            descEn = "Echo Energy regeneration increased by +30%.",
            echoRegenMult = 1.30f,
        ),
        SkillNodeDef(
            id = "mem_resonance",
            branch = SkillBranch.MEMORY_KEEPER,
            tier = 2,
            cost = 1,
            requiresId = "mem_flow",
            namePt = "Ressonância Longa",
            nameEn = "Lingering Resonance",
            descPt = "Estende a Alteração de Realidade das Memórias em +40%.",
            descEn = "Extends Memory Reality Shift duration by +40%.",
            memoryDurationMult = 1.40f,
        ),
        SkillNodeDef(
            id = "mem_bells",
            branch = SkillBranch.MEMORY_KEEPER,
            tier = 3,
            cost = 2,
            requiresId = "mem_resonance",
            namePt = "Voz dos Sinos",
            nameEn = "Voice of the Bells",
            descPt = "Cura +18 de Vida extra e +25% de regeneração de Eco.",
            descEn = "Heal restores +18 bonus HP and +25% Echo regen.",
            healBonusHp = 18,
            echoRegenMult = 1.25f,
        ),
    )

    fun nodeById(id: String): SkillNodeDef? = nodes.firstOrNull { it.id == id }

    fun nodesByBranch(branch: SkillBranch): List<SkillNodeDef> =
        nodes.filter { it.branch == branch }.sortedBy { it.tier }

    fun branchName(branch: SkillBranch, language: AppLanguage): String = when (branch) {
        SkillBranch.WARRIOR -> if (language == AppLanguage.EN) "WARRIOR" else "GUERREIRO"
        SkillBranch.WRAITH -> if (language == AppLanguage.EN) "WRAITH" else "ESPECTRO"
        SkillBranch.MEMORY_KEEPER -> if (language == AppLanguage.EN) "MEMORY KEEPER" else "GUARDIÃO DA MEMÓRIA"
    }

    fun earnedSkillPoints(
        totalEnemiesDefeated: Int,
        collectedMemories: Int,
        defeatedBosses: Int,
    ): Int = STARTER_SKILL_POINTS +
        (totalEnemiesDefeated / KILLS_PER_SKILL_POINT) +
        (collectedMemories * POINTS_PER_MEMORY) +
        (defeatedBosses * POINTS_PER_BOSS)

    fun spentSkillPoints(unlockedSkillIds: Set<String>): Int =
        nodes.filter { it.id in unlockedSkillIds }.sumOf { it.cost }

    fun canUnlock(
        node: SkillNodeDef,
        unlockedSkillIds: Set<String>,
        availablePoints: Int,
    ): Boolean {
        if (node.id in unlockedSkillIds) return false
        if (node.requiresId != null && node.requiresId !in unlockedSkillIds) return false
        return availablePoints >= node.cost
    }
}
