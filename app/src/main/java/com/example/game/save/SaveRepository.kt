package com.example.game.save

import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Serializable snapshot of player progress, equipment, memories, chests, and world flags.
 * Prepared for Etapa E boss flags as well.
 */
data class SaveData(
    val version: Int = 1,
    val checkpointId: String = "shrine_crypt",
    val checkpointX: Float = 340f,
    val checkpointY: Float = 754f,
    val equippedWeaponId: String = "blade_ancestral",
    val unlockedWeaponIds: Set<String> = setOf("blade_ancestral"),
    val equippedRelicIds: List<String> = emptyList(),
    val unlockedRelicIds: Set<String> = setOf("relic_echo_heart"),
    val activatedShrineIds: Set<String> = setOf("shrine_crypt"),
    val collectedMemoryIds: Set<String> = emptySet(),
    val openedChestIds: Set<String> = emptySet(),
    val defeatedBossIds: Set<String> = emptySet(),
    val inventoryCounts: Map<String, Int> = mapOf("item_echo_vial" to 2, "item_ancient_ember" to 1),
    val totalEnemiesDefeated: Int = 0,
    val unlockedSkillIds: Set<String> = emptySet(),
    val discoveredZoneIds: Set<String> = setOf("CRYPT"),
    val enemyKillCounts: Map<String, Int> = emptyMap(),
    val unlockedAbilities: Set<String> = emptySet(),
    val openedRuneDoors: Set<String> = emptySet(),
) {
    fun toJson(): String {
        val root = JSONObject()
        root.put("version", version)
        root.put("checkpointId", checkpointId)
        root.put("checkpointX", checkpointX.toDouble())
        root.put("checkpointY", checkpointY.toDouble())
        root.put("equippedWeaponId", equippedWeaponId)
        root.put("unlockedWeaponIds", JSONArray(unlockedWeaponIds.toList()))
        root.put("equippedRelicIds", JSONArray(equippedRelicIds))
        root.put("unlockedRelicIds", JSONArray(unlockedRelicIds.toList()))
        root.put("activatedShrineIds", JSONArray(activatedShrineIds.toList()))
        root.put("collectedMemoryIds", JSONArray(collectedMemoryIds.toList()))
        root.put("openedChestIds", JSONArray(openedChestIds.toList()))
        root.put("defeatedBossIds", JSONArray(defeatedBossIds.toList()))
        val inv = JSONObject()
        inventoryCounts.forEach { (k, v) -> inv.put(k, v) }
        root.put("inventoryCounts", inv)
        root.put("totalEnemiesDefeated", totalEnemiesDefeated)
        root.put("unlockedSkillIds", JSONArray(unlockedSkillIds.toList()))
        root.put("discoveredZoneIds", JSONArray(discoveredZoneIds.toList()))
        val kills = JSONObject()
        enemyKillCounts.forEach { (k, v) -> kills.put(k, v) }
        root.put("enemyKillCounts", kills)
        root.put("unlockedAbilities", JSONArray(unlockedAbilities.toList()))
        root.put("openedRuneDoors", JSONArray(openedRuneDoors.toList()))
        return root.toString(2)
    }

    companion object {
        fun fromJsonOrNull(raw: String): SaveData? = runCatching {
            val obj = JSONObject(raw)
            if (!obj.has("checkpointId") || !obj.has("equippedWeaponId")) return null

            fun readStringSet(key: String, default: Set<String>): Set<String> {
                val arr = obj.optJSONArray(key) ?: return default
                val out = mutableSetOf<String>()
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i)
                    if (v.isNotBlank()) out.add(v)
                }
                return out
            }

            fun readStringList(key: String): List<String> {
                val arr = obj.optJSONArray(key) ?: return emptyList()
                val out = mutableListOf<String>()
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i)
                    if (v.isNotBlank()) out.add(v)
                }
                return out
            }

            val inv = mutableMapOf<String, Int>()
            obj.optJSONObject("inventoryCounts")?.let { invObj ->
                val keys = invObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    inv[k] = invObj.optInt(k, 0).coerceAtLeast(0)
                }
            }

            val kills = mutableMapOf<String, Int>()
            obj.optJSONObject("enemyKillCounts")?.let { killsObj ->
                val keys = killsObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    kills[k] = killsObj.optInt(k, 0).coerceAtLeast(0)
                }
            }

            val weaponId = obj.optString("equippedWeaponId", "blade_ancestral")
            val unlockedWeapons = readStringSet("unlockedWeaponIds", setOf("blade_ancestral")).toMutableSet()
            unlockedWeapons.add("blade_ancestral")

            val unlockedRelics = readStringSet("unlockedRelicIds", setOf("relic_echo_heart")).toMutableSet()
            val equippedRelics = readStringList("equippedRelicIds").filter { it in unlockedRelics }.distinct().take(2)
            val discoveredZones = readStringSet("discoveredZoneIds", setOf("CRYPT")).ifEmpty { setOf("CRYPT") }

            SaveData(
                version = obj.optInt("version", 1),
                checkpointId = obj.optString("checkpointId", "shrine_crypt"),
                checkpointX = obj.optDouble("checkpointX", 340.0).toFloat().coerceIn(80f, 6950f),
                checkpointY = obj.optDouble("checkpointY", 754.0).toFloat().coerceIn(120f, 1180f),
                equippedWeaponId = if (weaponId in unlockedWeapons) weaponId else "blade_ancestral",
                unlockedWeaponIds = unlockedWeapons,
                equippedRelicIds = equippedRelics,
                unlockedRelicIds = unlockedRelics,
                activatedShrineIds = readStringSet("activatedShrineIds", setOf("shrine_crypt")),
                collectedMemoryIds = readStringSet("collectedMemoryIds", emptySet()),
                openedChestIds = readStringSet("openedChestIds", emptySet()),
                defeatedBossIds = readStringSet("defeatedBossIds", emptySet()),
                inventoryCounts = if (inv.isEmpty()) mapOf("item_echo_vial" to 2) else inv,
                totalEnemiesDefeated = obj.optInt("totalEnemiesDefeated", 0).coerceAtLeast(0),
                unlockedSkillIds = readStringSet("unlockedSkillIds", emptySet()),
                discoveredZoneIds = discoveredZones,
                enemyKillCounts = kills,
                unlockedAbilities = readStringSet("unlockedAbilities", emptySet()),
                openedRuneDoors = readStringSet("openedRuneDoors", emptySet()),
            )
        }.getOrNull()
    }
}

/**
 * Resilient local JSON save repository with atomic write (tmp -> rename) and
 * safe corruption fallback so invalid files never crash startup.
 */
class SaveRepository(private val saveFile: File) {

    var lastLoadRecoveredFromCorruption: Boolean = false
        private set

    fun hasSaveFile(): Boolean = saveFile.exists() && saveFile.length() > 0L

    fun load(): SaveData {
        lastLoadRecoveredFromCorruption = false
        if (!saveFile.exists()) return SaveData()
        return runCatching {
            val raw = saveFile.readText()
            val parsed = SaveData.fromJsonOrNull(raw)
            if (parsed == null) {
                lastLoadRecoveredFromCorruption = true
                SaveData()
            } else {
                parsed
            }
        }.getOrElse {
            lastLoadRecoveredFromCorruption = true
            SaveData()
        }
    }

    fun save(data: SaveData): Boolean = runCatching {
        saveFile.parentFile?.mkdirs()
        val tmp = File(saveFile.parentFile, "${saveFile.name}.tmp")
        tmp.writeText(data.toJson())
        if (saveFile.exists()) saveFile.delete()
        if (!tmp.renameTo(saveFile)) {
            saveFile.writeText(data.toJson())
            tmp.delete()
        }
        true
    }.getOrDefault(false)

    fun clear() {
        runCatching { saveFile.delete() }
    }
}
