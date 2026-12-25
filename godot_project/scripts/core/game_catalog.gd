class_name GameCatalog
extends RefCounted
## Data-driven catalog unified from the original repository:
## weapons, relics, memories, consumables, traversal abilities,
## skill tree nodes, bestiary entries, and modifier calculators.

const MAX_EQUIPPED_RELICS: int = 2
const BASE_MEMORY_SHIFT_DURATION: float = 12.0
const KILLS_PER_SKILL_POINT: int = 4
const POINTS_PER_MEMORY: int = 1
const POINTS_PER_BOSS: int = 2
const STARTER_SKILL_POINTS: int = 1

const ZONE_NAMES: Dictionary = {
	"crypt": {"pt": "Cripta dos Esquecidos", "en": "Crypt of the Forgotten", "color": Color(0.32, 0.72, 0.92)},
	"crypt_underground": {"pt": "Catacumbas Inferiores", "en": "Lower Catacombs", "color": Color(0.36, 0.62, 0.85)},
	"glade": {"pt": "Clareira Nebulosa", "en": "Misty Glade", "color": Color(0.32, 0.90, 0.82)},
	"high_canopy": {"pt": "Copa Esquecida", "en": "Forgotten Canopy", "color": Color(0.55, 0.95, 0.75)},
	"undercrypt": {"pt": "Galeria Subterrânea", "en": "Subterranean Gallery", "color": Color(0.45, 0.68, 0.92)},
	"ruins": {"pt": "Ruínas Ancestrais", "en": "Ancient Ruins", "color": Color(0.86, 0.74, 0.45)},
	"boss_sanctum": {"pt": "Santuário das Raízes", "en": "Rootbound Sanctum", "color": Color(0.95, 0.48, 0.38)},
	"sunken_belfry": {"pt": "Campanário Afundado", "en": "Sunken Belfry", "color": Color(0.76, 0.68, 0.98)},
	"belfry_arena": {"pt": "Arena do Sino", "en": "Bell Arena", "color": Color(0.92, 0.76, 1.0)},
}

const ABILITIES: Dictionary = {
	"double_jump": {
		"order": 1,
		"icon": "res://assets/ui/abilities/double_jump.png",
		"name_pt": "ASAS DO ECO", "name_en": "ECHO WINGS",
		"sub_pt": "Pulo Duplo", "sub_en": "Double Jump",
		"lore_pt": "Ecos alados se manifestam sob seus pés, concedendo um segundo impulso no ar.",
		"lore_en": "Winged echoes bloom beneath your boots, granting a second mid-air leap.",
		"how_pt": "No ar, pressione Espaço / W ou toque em Pulo novamente.",
		"how_en": "In mid-air, press Space / W or tap Jump again.",
		"hint_pt": "Altar na Clareira Nebulosa", "hint_en": "Altar in the Misty Glade",
	},
	"spectral_dash": {
		"order": 2,
		"icon": "res://assets/ui/abilities/spectral_dash.png",
		"name_pt": "PASSO ESPECTRAL", "name_en": "SPECTRAL DASH",
		"sub_pt": "Dash Espectral", "sub_en": "Spectral Dash",
		"lore_pt": "Seu corpo se dissolve em névoa ciano, cruzando fendas e atravessando golpes com invulnerabilidade.",
		"lore_en": "Dissolve into cyan mist, crossing chasms and phasing through strikes with invulnerability.",
		"how_pt": "Pressione Shift / K ou toque em Esquiva.",
		"how_en": "Press Shift / K or tap Dash.",
		"hint_pt": "Santuário nas Ruínas Ancestrais", "hint_en": "Shrine in the Ancient Ruins",
	},
	"wall_climb": {
		"order": 3,
		"icon": "res://assets/ui/abilities/wall_climb.png",
		"name_pt": "GARRAS DE RAIZ", "name_en": "ROOTBOUND CLAWS",
		"sub_pt": "Escalada de Parede", "sub_en": "Wall Slide & Jump",
		"lore_pt": "Garras espectrais agarram pedra e raízes antigas, permitindo deslizar e saltar entre paredes.",
		"lore_en": "Spectral claws grip stone and ancient roots, letting you slide down walls and vault between them.",
		"how_pt": "Segure contra a parede + pressione Pulo.",
		"how_en": "Push against a wall and press Jump.",
		"hint_pt": "Derrote O Guardião das Raízes", "hint_en": "Defeat The Rootbound Guardian",
	},
	"down_strike": {
		"order": 4,
		"icon": "res://assets/ui/abilities/down_strike.png",
		"name_pt": "GOLPE DESCENDENTE", "name_en": "DOWNWARD RECKONING",
		"sub_pt": "Pogo Descendente", "sub_en": "Down Strike (Pogo)",
		"lore_pt": "Estocada glacial para baixo que ricocheteia em inimigos e estilhaça pisos rachados.",
		"lore_en": "A glacial downward thrust that pogo-bounces off foes and shatters cracked stone floors.",
		"how_pt": "No ar, segure S / ↓ + ataque (J / X).",
		"how_en": "In mid-air, hold S / Down + Attack (J / X).",
		"hint_pt": "Altar na Copa Esquecida", "hint_en": "Altar in the Forgotten Canopy",
	},
}

const WEAPONS: Array[Dictionary] = [
	{
		"id": "blade_ancestral",
		"icon": "res://assets/ui/inventory/slot_00.png",
		"name_pt": "Lâmina Ancestral", "name_en": "Ancestral Blade",
		"desc_pt": "Espada cerimonial equilibrada forjada nos salões da Cripta.",
		"desc_en": "Balanced ceremonial blade forged in the halls of the Crypt.",
		"damage_mult": 1.0,
		"slash_color": Color(0.35, 0.92, 1.0, 0.95),
	},
	{
		"id": "blade_mossbound",
		"icon": "res://assets/ui/inventory/slot_01.png",
		"name_pt": "Lâmina do Musgo", "name_en": "Mossbound Blade",
		"desc_pt": "Forjada com raízes vivas. Causa +30% de dano corpo a corpo.",
		"desc_en": "Forged from living roots. Deals +30% melee damage.",
		"damage_mult": 1.30,
		"slash_color": Color(0.42, 1.0, 0.65, 0.95),
	},
	{
		"id": "blade_lunar",
		"icon": "res://assets/ui/inventory/slot_02.png",
		"name_pt": "Lâmina Lunar", "name_en": "Lunar Blade",
		"desc_pt": "Forjada no bronze do campanário. +45% de dano com corte prata-violeta.",
		"desc_en": "Tempered in belfry bronze. +45% damage with a silver-violet arc.",
		"damage_mult": 1.45,
		"slash_color": Color(0.84, 0.68, 1.0, 0.95),
	},
]

const RELICS: Array[Dictionary] = [
	{
		"id": "relic_echo_heart", "icon": "res://assets/ui/inventory/slot_03.png",
		"name_pt": "Coração de Eco", "name_en": "Echo Heart",
		"desc_pt": "Acelera a regeneração de Eco em +45%.",
		"desc_en": "Accelerates Echo regeneration by +45%.",
		"echo_regen_mult": 1.45,
	},
	{
		"id": "relic_iron_ward", "icon": "res://assets/ui/inventory/slot_04.png",
		"name_pt": "Selo do Guardião", "name_en": "Guardian Seal",
		"desc_pt": "+25 Vida Máxima e reduz dano recebido em 15%.",
		"desc_en": "+25 Max HP and reduces incoming damage by 15%.",
		"max_hp_bonus": 25, "damage_reduction": 0.15,
	},
	{
		"id": "relic_wind_cloak", "icon": "res://assets/ui/inventory/slot_05.png",
		"name_pt": "Manto do Vento", "name_en": "Wind Cloak",
		"desc_pt": "Recarga da Esquiva −25% e +12% velocidade.",
		"desc_en": "Dash cooldown −25% and +12% movement speed.",
		"dash_cd_mult": 0.75, "move_speed_mult": 1.12,
	},
	{
		"id": "relic_memory_lens", "icon": "res://assets/ui/inventory/slot_06.png",
		"name_pt": "Lente da Memória", "name_en": "Memory Lens",
		"desc_pt": "Estende a Alteração de Realidade das Memórias em +50%.",
		"desc_en": "Extends Memory Reality Shift duration by +50%.",
		"memory_duration_mult": 1.50,
	},
	{
		"id": "relic_guardian_crown", "icon": "res://assets/ui/inventory/slot_07.png",
		"name_pt": "Coroa das Raízes", "name_en": "Rootbound Crown",
		"desc_pt": "Troféu do Guardião. +40 HP, −15% dano e +30% regen. Eco.",
		"desc_en": "Guardian trophy. +40 HP, −15% damage taken, +30% Echo regen.",
		"max_hp_bonus": 40, "damage_reduction": 0.15, "echo_regen_mult": 1.30,
	},
	{
		"id": "relic_warden_bell", "icon": "res://assets/ui/inventory/slot_08.png",
		"name_pt": "Sino do Vigia", "name_en": "Warden's Bell",
		"desc_pt": "Recarga de Aparar −30% e +15 Eco extra ao aparar.",
		"desc_en": "Parry cooldown −30% and +15 bonus Echo on Parry.",
		"parry_cd_mult": 0.70, "parry_echo_bonus": 15.0,
	},
	{
		"id": "relic_belfry_heart", "icon": "res://assets/ui/inventory/slot_09.png",
		"name_pt": "Coração do Campanário", "name_en": "Belfry Heart",
		"desc_pt": "Troféu do Sineiro Oco. +60% regen. Eco e −15% recarga Esquiva.",
		"desc_en": "Bellkeeper trophy. +60% Echo regen and −15% Dash cooldown.",
		"echo_regen_mult": 1.60, "dash_cd_mult": 0.85,
	},
	{
		"id": "relic_depths_prism", "icon": "res://assets/ui/inventory/slot_10.png",
		"name_pt": "Prisma das Catacumbas", "name_en": "Catacomb Prism",
		"desc_pt": "Encontrado sob a Cripta. +30 Vida Máxima e +20% velocidade.",
		"desc_en": "Found beneath the Crypt. +30 Max HP and +20% speed.",
		"max_hp_bonus": 30, "move_speed_mult": 1.20,
	},
	{
		"id": "relic_canopy_feather", "icon": "res://assets/ui/inventory/slot_11.png",
		"name_pt": "Pluma da Copa", "name_en": "Canopy Feather",
		"desc_pt": "Encontrada na Copa Esquecida. −20% recarga Esquiva e +25% regen. Eco.",
		"desc_en": "Found in the Forgotten Canopy. −20% Dash cd and +25% Echo regen.",
		"dash_cd_mult": 0.80, "echo_regen_mult": 1.25,
	},
]

const MEMORIES: Array[Dictionary] = [
	{
		"id": "memory_balcony",
		"title_pt": "Eco da Lua Partida", "title_en": "Echo of the Shattered Moon",
		"zone_pt": "Clareira Nebulosa", "zone_en": "Misty Glade",
		"quote_pt": "“Quando a lua partiu, as pontes de luz se desfizeram em silêncio — apenas os ecos ainda recordam o caminho.”",
		"quote_en": "“When the moon fractured, the bridges of light dissolved into silence — only echoes still remember the path.”",
	},
	{
		"id": "memory_undercrypt",
		"title_pt": "Eco do Guardião", "title_en": "Echo of the Guardian",
		"zone_pt": "Galeria Subterrânea", "zone_en": "Subterranean Gallery",
		"quote_pt": "“O Guardião entre as raízes não protege um tesouro. Ele vigia uma lembrança antiga demais para despertar.”",
		"quote_en": "“The Guardian among the roots protects no treasure. It watches over a memory too ancient to wake.”",
	},
	{
		"id": "memory_belfry_bell",
		"title_pt": "Eco do Sino Partido", "title_en": "Echo of the Broken Bell",
		"zone_pt": "Campanário Afundado", "zone_en": "Sunken Belfry",
		"quote_pt": "“Os sinos dobraram uma última vez antes que a torre afundasse. Quem escuta seu som lembra quem foi esquecido.”",
		"quote_en": "“The bells tolled one final time before the tower sank. Whoever hears their ring remembers the forgotten.”",
	},
	{
		"id": "memory_rootbound_guardian",
		"title_pt": "Eco das Raízes Ancestrais", "title_en": "Echo of the Ancient Roots",
		"zone_pt": "Santuário das Raízes", "zone_en": "Rootbound Sanctum",
		"quote_pt": "“Sob a lua pálida da Floresta Esquecida, o guardião descansou — confiando suas runas ao próximo vigia.”",
		"quote_en": "“Beneath the pale moon, the guardian rested — entrusting its runes to the next watcher.”",
	},
	{
		"id": "memory_crypt_depths",
		"title_pt": "Eco das Catacumbas", "title_en": "Echo of the Catacombs",
		"zone_pt": "Catacumbas Inferiores", "zone_en": "Lower Catacombs",
		"quote_pt": "“Abaixo da pedra rachada repousam os primeiros vigias que mantiveram os atalhos vivos.”",
		"quote_en": "“Beneath the cracked stone rest the first wardens who kept the shortcuts open.”",
	},
	{
		"id": "memory_canopy",
		"title_pt": "Eco da Copa Alta", "title_en": "Echo of the High Canopy",
		"zone_pt": "Copa Esquecida", "zone_en": "Forgotten Canopy",
		"quote_pt": "“Acima das nuvens da floresta, o vento sussurra como cravar a lâmina para baixo e quebrar a rocha.”",
		"quote_en": "“Above the forest clouds, the wind whispers how to drive a blade downward and shatter stone.”",
	},
]

const SKILL_NODES: Array[Dictionary] = [
	# WARRIOR
	{
		"id": "war_edge", "branch": "warrior", "tier": 1, "cost": 1, "requires": "",
		"name_pt": "Gume Ancestral", "name_en": "Ancestral Edge",
		"desc_pt": "+15% dano corpo a corpo em todos os ataques.",
		"desc_en": "+15% melee damage on all strikes.",
		"melee_mult": 1.15,
	},
	{
		"id": "war_stance", "branch": "warrior", "tier": 2, "cost": 1, "requires": "war_edge",
		"name_pt": "Postura Inabalável", "name_en": "Unyielding Stance",
		"desc_pt": "Janela de Aparar +0.08s e +10 Eco ao aparar.",
		"desc_en": "+0.08s Parry window and +10 Echo on parry.",
		"parry_window_bonus": 0.08, "parry_echo_bonus": 10.0,
	},
	{
		"id": "war_cleave", "branch": "warrior", "tier": 3, "cost": 2, "requires": "war_stance",
		"name_pt": "Impacto Brutal", "name_en": "Brutal Cleave",
		"desc_pt": "+30% dano em Golpes Pesados e +20 HP Máx.",
		"desc_en": "+30% Heavy damage and +20 Max HP.",
		"heavy_mult": 1.30, "max_hp_bonus": 20,
	},
	# WRAITH
	{
		"id": "wraith_step", "branch": "wraith", "tier": 1, "cost": 1, "requires": "",
		"name_pt": "Passo Etéreo", "name_en": "Ethereal Step",
		"desc_pt": "Recarga da Esquiva −18%.",
		"desc_en": "Dash cooldown reduced by 18%.",
		"dash_cd_mult": 0.82,
	},
	{
		"id": "wraith_veil", "branch": "wraith", "tier": 2, "cost": 1, "requires": "wraith_step",
		"name_pt": "Véu da Sombra", "name_en": "Shadow Veil",
		"desc_pt": "+8% velocidade e +0.06s i-frames na Esquiva.",
		"desc_en": "+8% move speed and +0.06s Dash i-frames.",
		"move_speed_mult": 1.08, "dash_invuln_bonus": 0.06,
	},
	{
		"id": "wraith_dance", "branch": "wraith", "tier": 3, "cost": 2, "requires": "wraith_veil",
		"name_pt": "Dança Espectral", "name_en": "Spectral Dance",
		"desc_pt": "Recarga adicional −15% na Esquiva e +10% velocidade.",
		"desc_en": "Additional −15% Dash cooldown and +10% speed.",
		"dash_cd_mult": 0.85, "move_speed_mult": 1.10,
	},
	# MEMORY KEEPER
	{
		"id": "mem_flow", "branch": "memory", "tier": 1, "cost": 1, "requires": "",
		"name_pt": "Fluxo de Eco", "name_en": "Echo Flow",
		"desc_pt": "Regeneração de Eco +30%.",
		"desc_en": "Echo regeneration increased by +30%.",
		"echo_regen_mult": 1.30,
	},
	{
		"id": "mem_resonance", "branch": "memory", "tier": 2, "cost": 1, "requires": "mem_flow",
		"name_pt": "Ressonância Longa", "name_en": "Lingering Resonance",
		"desc_pt": "Estende a Alteração de Realidade em +40%.",
		"desc_en": "Extends Memory Reality Shift by +40%.",
		"memory_duration_mult": 1.40,
	},
	{
		"id": "mem_bells", "branch": "memory", "tier": 3, "cost": 2, "requires": "mem_resonance",
		"name_pt": "Voz dos Sinos", "name_en": "Voice of the Bells",
		"desc_pt": "Cura +18 HP extra e +25% regen. Eco.",
		"desc_en": "Heal restores +18 bonus HP and +25% Echo regen.",
		"heal_bonus_hp": 18, "echo_regen_mult": 1.25,
	},
]

const BESTIARY: Array[Dictionary] = [
	{
		"id": "hollow_crawler", "is_boss": false, "max_hp": 44,
		"name_pt": "Rastejante Oco", "name_en": "Hollow Crawler",
		"zone_pt": "Cripta & Clareira", "zone_en": "Crypt & Glade",
		"threat_pt": "Besta Quitina", "threat_en": "Chitin Beast",
		"lore_pt": "Criatura encouraçada tomada por musgo e fungos pálidos. Investe ao detectar movimento.",
		"lore_en": "Armored husk overgrown with moss. Lunges headlong once disturbed.",
		"weak_pt": "Aparar sua investida abre espaço para um combo completo.",
		"weak_en": "Parry its lunge to open it to a counter-combo.",
	},
	{
		"id": "ash_sentinel", "is_boss": false, "max_hp": 88,
		"name_pt": "Sentinela de Cinzas", "name_en": "Ash Sentinel",
		"zone_pt": "Ruínas & Campanário", "zone_en": "Ruins & Belfry",
		"threat_pt": "Guarda Blindado", "threat_en": "Armored Guard",
		"lore_pt": "Antigos defensores da ordem esquecida. Suas alabardas ecoam pelos salões.",
		"lore_en": "Ancient defenders of a forgotten order wielding heavy halberds.",
		"weak_pt": "Golpes pesados quebram sua guarda; brilho dourado indica Aparar.",
		"weak_en": "Heavy strikes break its guard; watch the gold flash to Parry.",
	},
	{
		"id": "wisp_reaver", "is_boss": false, "max_hp": 52,
		"name_pt": "Ceifador Espectral", "name_en": "Wisp Reaver",
		"zone_pt": "Clareira & Galeria", "zone_en": "Glade & Gallery",
		"threat_pt": "Espírito Flutuante", "threat_en": "Floating Wraith",
		"lore_pt": "Fragmento corrompido que carrega uma lanterna óssea e dispara orbes de eco frio.",
		"lore_en": "Corrupted memory husk firing cold echo orbs.",
		"weak_pt": "Corte ou apare os orbes para devolvê-los ao conjurador.",
		"weak_en": "Slash or parry its orbs to deflect them back.",
	},
	{
		"id": "bell_acolyte", "is_boss": false, "max_hp": 68,
		"name_pt": "Acólito do Sino", "name_en": "Bell Acolyte",
		"zone_pt": "Campanário Afundado", "zone_en": "Sunken Belfry",
		"threat_pt": "Coro Ressonante", "threat_en": "Resonant Choir",
		"lore_pt": "Servos suspensos que entoam ecos prata-violeta através de sinos oxidados.",
		"lore_en": "Levitating acolytes who ring silver-violet echoes from bronze bells.",
		"weak_pt": "Desvie entre os dois orbes ou reflita-os com um ataque aéreo.",
		"weak_en": "Weave between dual orbs or reflect them with an aerial slash.",
	},
	{
		"id": "rootbound_guardian", "is_boss": true, "max_hp": 420,
		"name_pt": "O Guardião das Raízes", "name_en": "The Rootbound Guardian",
		"zone_pt": "Santuário das Raízes", "zone_en": "Rootbound Sanctum",
		"threat_pt": "Chefe · 3 Fases", "threat_en": "Boss · 3 Phases",
		"lore_pt": "Colosso de raízes retorcidas e pedra musgosa que guarda o portão para o Campanário.",
		"lore_en": "Colossus woven from gnarled roots and mossy stone sealing the Belfry gate.",
		"weak_pt": "Halo dourado pode ser aparado para atordoar; desvie das estacas de raiz.",
		"weak_en": "Gold halo is parryable to stagger; dodge the rising root spikes.",
	},
	{
		"id": "hollow_bellkeeper", "is_boss": true, "max_hp": 380,
		"name_pt": "O Sineiro Oco", "name_en": "The Hollow Bellkeeper",
		"zone_pt": "Arena do Sino", "zone_en": "Bell Arena",
		"threat_pt": "Chefe · 2 Fases", "threat_en": "Boss · 2 Phases",
		"lore_pt": "Vigia flutuante da torre submersa. Seu sino desperta ondas sonoras cortantes.",
		"lore_en": "Floating sentinel of the sunken spire wielding a colossal censer-bell.",
		"weak_pt": "Salte sobre as ondas sonoras rasteiras e reflita os orbes prata-violeta.",
		"weak_en": "Jump over low floor sonar waves and deflect the silver-violet orbs.",
	},
]

static func weapon_by_id(id: String) -> Dictionary:
	for w: Dictionary in WEAPONS:
		if str(w["id"]) == id:
			return w
	return WEAPONS[0]

static func relic_by_id(id: String) -> Dictionary:
	for r: Dictionary in RELICS:
		if str(r["id"]) == id:
			return r
	return {}

static func memory_by_id(id: String) -> Dictionary:
	for m: Dictionary in MEMORIES:
		if str(m["id"]) == id:
			return m
	return {}

static func skill_by_id(id: String) -> Dictionary:
	for s: Dictionary in SKILL_NODES:
		if str(s["id"]) == id:
			return s
	return {}

static func localized(dict: Dictionary, key: String, lang: String) -> String:
	var suffix: String = "_en" if lang == "en" else "_pt"
	return str(dict.get(key + suffix, dict.get(key + "_pt", "")))

static func zone_name(zone_id: String, lang: String) -> String:
	var info: Dictionary = ZONE_NAMES.get(zone_id, ZONE_NAMES["crypt"])
	return str(info["en" if lang == "en" else "pt"])

static func zone_color(zone_id: String) -> Color:
	var info: Dictionary = ZONE_NAMES.get(zone_id, ZONE_NAMES["crypt"])
	return info.get("color", Color(0.35, 0.85, 1.0))

static func compute_modifiers(equipped_weapon_id: String, equipped_relics: Array, unlocked_skills: Array) -> Dictionary:
	var weapon: Dictionary = weapon_by_id(equipped_weapon_id)
	var dmg_mult: float = float(weapon.get("damage_mult", 1.0))
	var heavy_mult: float = 1.0
	var max_hp_bonus: int = 0
	var dmg_red: float = 0.0
	var echo_regen_mult: float = 1.0
	var dash_cd_mult: float = 1.0
	var dash_invuln_bonus: float = 0.0
	var move_speed_mult: float = 1.0
	var memory_dur_mult: float = 1.0
	var parry_cd_mult: float = 1.0
	var parry_window_bonus: float = 0.0
	var parry_echo_bonus: float = 0.0
	var heal_bonus_hp: int = 0

	var relic_count: int = mini(equipped_relics.size(), MAX_EQUIPPED_RELICS)
	for i: int in range(relic_count):
		var r: Dictionary = relic_by_id(str(equipped_relics[i]))
		if r.is_empty():
			continue
		max_hp_bonus += int(r.get("max_hp_bonus", 0))
		dmg_red += float(r.get("damage_reduction", 0.0))
		echo_regen_mult *= float(r.get("echo_regen_mult", 1.0))
		dash_cd_mult *= float(r.get("dash_cd_mult", 1.0))
		move_speed_mult *= float(r.get("move_speed_mult", 1.0))
		memory_dur_mult *= float(r.get("memory_duration_mult", 1.0))
		parry_cd_mult *= float(r.get("parry_cd_mult", 1.0))
		parry_echo_bonus += float(r.get("parry_echo_bonus", 0.0))

	for sid: Variant in unlocked_skills:
		var s: Dictionary = skill_by_id(str(sid))
		if s.is_empty():
			continue
		dmg_mult *= float(s.get("melee_mult", 1.0))
		heavy_mult *= float(s.get("heavy_mult", 1.0))
		max_hp_bonus += int(s.get("max_hp_bonus", 0))
		echo_regen_mult *= float(s.get("echo_regen_mult", 1.0))
		dash_cd_mult *= float(s.get("dash_cd_mult", 1.0))
		dash_invuln_bonus += float(s.get("dash_invuln_bonus", 0.0))
		move_speed_mult *= float(s.get("move_speed_mult", 1.0))
		memory_dur_mult *= float(s.get("memory_duration_mult", 1.0))
		parry_window_bonus += float(s.get("parry_window_bonus", 0.0))
		parry_echo_bonus += float(s.get("parry_echo_bonus", 0.0))
		heal_bonus_hp += int(s.get("heal_bonus_hp", 0))

	return {
		"damage_mult": dmg_mult,
		"heavy_mult": heavy_mult,
		"max_hp_bonus": max_hp_bonus,
		"damage_reduction": clampf(dmg_red, 0.0, 0.55),
		"echo_regen_mult": echo_regen_mult,
		"dash_cd_mult": clampf(dash_cd_mult, 0.45, 1.0),
		"dash_invuln_bonus": minf(dash_invuln_bonus, 0.18),
		"move_speed_mult": clampf(move_speed_mult, 1.0, 1.4),
		"memory_duration_mult": memory_dur_mult,
		"parry_cd_mult": clampf(parry_cd_mult, 0.45, 1.0),
		"parry_window_bonus": minf(parry_window_bonus, 0.20),
		"parry_echo_bonus": parry_echo_bonus,
		"heal_bonus_hp": heal_bonus_hp,
		"slash_color": weapon.get("slash_color", Color(0.35, 0.92, 1.0, 0.95)),
	}

static func can_unlock_skill(node_id: String, unlocked: Array, available_points: int) -> bool:
	if node_id in unlocked:
		return false
	var node: Dictionary = skill_by_id(node_id)
	if node.is_empty():
		return false
	var req: String = str(node.get("requires", ""))
	if req != "" and not (req in unlocked):
		return false
	return available_points >= int(node.get("cost", 1))
