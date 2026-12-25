package com.example.game.data

import com.example.game.boss.BellkeeperBoss
import com.example.game.boss.BossGuardian
import com.example.game.core.AppLanguage
import com.example.game.enemies.EnemyKind

data class BestiaryEntry(
    val id: String,
    val isBoss: Boolean,
    val namePt: String,
    val nameEn: String,
    val zonePt: String,
    val zoneEn: String,
    val threatPt: String,
    val threatEn: String,
    val lorePt: String,
    val loreEn: String,
    val weaknessPt: String,
    val weaknessEn: String,
    val maxHp: Int,
) {
    fun name(language: AppLanguage): String = if (language == AppLanguage.EN) nameEn else namePt
    fun zone(language: AppLanguage): String = if (language == AppLanguage.EN) zoneEn else zonePt
    fun threat(language: AppLanguage): String = if (language == AppLanguage.EN) threatEn else threatPt
    fun lore(language: AppLanguage): String = if (language == AppLanguage.EN) loreEn else lorePt
    fun weakness(language: AppLanguage): String = if (language == AppLanguage.EN) weaknessEn else weaknessPt
}

object BestiaryCatalog {
    val entries: List<BestiaryEntry> = listOf(
        BestiaryEntry(
            id = EnemyKind.HOLLOW_CRAWLER.name,
            isBoss = false,
            namePt = "Rastejante Oco",
            nameEn = "Hollow Crawler",
            zonePt = "Cripta & Clareira",
            zoneEn = "Crypt & Glade",
            threatPt = "Besta Quitina",
            threatEn = "Chitin Beast",
            lorePt = "Criatura encouraçada tomada por musgo e fungos pálidos. Investe em linha reta assim que detecta movimento.",
            loreEn = "An armored husk overgrown with moss and pale fungi. Lunges headlong once disturbed.",
            weaknessPt = "Aparar sua investida abre espaço para um combo completo.",
            weaknessEn = "Parry its lunge to open it to a full counter-combo.",
            maxHp = EnemyKind.HOLLOW_CRAWLER.maxHp,
        ),
        BestiaryEntry(
            id = EnemyKind.ASH_SENTINEL.name,
            isBoss = false,
            namePt = "Sentinela de Cinzas",
            nameEn = "Ash Sentinel",
            zonePt = "Ruínas & Campanário",
            zoneEn = "Ruins & Belfry",
            threatPt = "Guarda Blindado",
            threatEn = "Armored Guard",
            lorePt = "Antigos defensores da ordem esquecida. Suas alabardas pesadas ecoam mesmo após séculos em silêncio.",
            loreEn = "Ancient defenders of a forgotten order. Their heavy halberds echo across silent halls.",
            weaknessPt = "Golpes pesados quebram sua guarda; o brilho dourado indica Aparar.",
            weaknessEn = "Heavy strikes pressure its guard; watch the gold flash to Parry.",
            maxHp = EnemyKind.ASH_SENTINEL.maxHp,
        ),
        BestiaryEntry(
            id = EnemyKind.WISP_REAVER.name,
            isBoss = false,
            namePt = "Ceifador Espectral",
            nameEn = "Wisp Reaver",
            zonePt = "Clareira & Galeria",
            zoneEn = "Glade & Gallery",
            threatPt = "Espírito Flutuante",
            threatEn = "Floating Wraith",
            lorePt = "Fragmento de memória corrompido que carrega uma lanterna óssea e dispara orbes de eco frio.",
            loreEn = "A corrupted memory husk carrying a bone lantern that fires cold echo orbs.",
            weaknessPt = "Corte ou apare os orbes para devolvê-los ao conjurador.",
            weaknessEn = "Slash or parry its orbs to deflect them straight back.",
            maxHp = EnemyKind.WISP_REAVER.maxHp,
        ),
        BestiaryEntry(
            id = EnemyKind.BELL_ACOLYTE.name,
            isBoss = false,
            namePt = "Acólito do Sino",
            nameEn = "Bell Acolyte",
            zonePt = "Campanário Afundado",
            zoneEn = "Sunken Belfry",
            threatPt = "Coro Ressonante",
            threatEn = "Resonant Choir",
            lorePt = "Servos suspensos que entoam ecos prata-violeta através de sinos de bronze oxidados.",
            loreEn = "Levitating acolytes who ring silver-violet echoes from oxidized bronze hand-bells.",
            weaknessPt = "Desvie entre os dois orbes ou reflita-os com um ataque aéreo.",
            weaknessEn = "Weave between its dual orbs or reflect them with an aerial slash.",
            maxHp = EnemyKind.BELL_ACOLYTE.maxHp,
        ),
        BestiaryEntry(
            id = BossGuardian.BOSS_ID,
            isBoss = true,
            namePt = "O Guardião das Raízes",
            nameEn = "The Rootbound Guardian",
            zonePt = "Santuário das Raízes",
            zoneEn = "Rootbound Sanctum",
            threatPt = "Chefe · 3 Fases",
            threatEn = "Boss · 3 Phases",
            lorePt = "Colosso de raízes retorcidas, pedra musgosa e armadura rachada. Guarda o portão selado para o Campanário.",
            loreEn = "A colossus woven from gnarled roots, mossy stone, and cracked armor. Seals the east gate to the Belfry.",
            weaknessPt = "Halo dourado pode ser aparado para atordoar; círculo rubi exige esquiva.",
            weaknessEn = "Gold halo signals a parryable stagger; crimson target ring requires dodging.",
            maxHp = BossGuardian.MAX_HP,
        ),
        BestiaryEntry(
            id = BellkeeperBoss.BOSS_ID,
            isBoss = true,
            namePt = "O Sineiro Oco",
            nameEn = "The Hollow Bellkeeper",
            zonePt = "Arena do Sino",
            zoneEn = "Bell Arena",
            threatPt = "Chefe · 2 Fases",
            threatEn = "Boss · 2 Phases",
            lorePt = "Vigia flutuante da torre submersa. Seu colossal turíbulo-sino desperta ondas sonoras capazes de partir a névoa.",
            loreEn = "Floating sentinel of the sunken spire. Its colossal censer-bell summons mist-shattering sonar waves.",
            weaknessPt = "Salte sobre as ondas sonoras rasteiras e reflita os orbes prata-violeta.",
            weaknessEn = "Jump over low floor sonar waves and deflect the silver-violet orbs.",
            maxHp = BellkeeperBoss.MAX_HP,
        ),
    )
}
