package com.example.game.world

import com.example.game.model.TOTAL_WORLDS

enum class AmbientEffect {
    DUST, RAIN, SNOW, EMBERS, LEAVES, FOG, NEON_SPARKS, BUBBLES, STARFIELD, VOID_MOTES
}

enum class BackdropStyle {
    CITY_SKYLINE, FACTORY_TOWERS, DESERT_MESAS, JUNGLE_TEMPLE, ARCTIC_PEAKS,
    BUNKER_VAULT, NEON_METROPOLIS, LAB_REACTOR, VOLCANO_CALDERA, HAUNTED_MILL,
    MOUNTAIN_CITADEL, PIRATE_COVE, ANCIENT_PYRAMID, FLOATING_ISLES, CYBER_GRID,
    TOXIC_REFINERY, ABYSSAL_DOME, LUNAR_CRATER, ORBITAL_RING, DIMENSIONAL_RIFT
}

data class WorldTheme(
    val worldIndex: Int, // 1..100
    val name: String,
    val subtitle: String,
    val skyTopHex: Long,
    val skyBottomHex: Long,
    val horizonGlowHex: Long,
    val farLayerHex: Long,
    val midLayerHex: Long,
    val platformPrimaryHex: Long,
    val platformAccentHex: Long,
    val ambientEffect: AmbientEffect,
    val backdropStyle: BackdropStyle,
    val bossName: String,
    val completionCoins: Int
)

object WorldCatalog {

    private data class BaseBiome(
        val name: String,
        val skyTop: Long,
        val skyBottom: Long,
        val horizonGlow: Long,
        val farLayer: Long,
        val midLayer: Long,
        val platPrimary: Long,
        val platAccent: Long,
        val ambient: AmbientEffect,
        val style: BackdropStyle,
        val bossRoot: String
    )

    private val baseBiomes = listOf(
        BaseBiome("Urban Chaos", 0xFF0E172A, 0xFF213554, 0xFFFFB020, 0xFF17253B, 0xFF1E2F4A, 0xFF334766, 0xFFFFB020, AmbientEffect.DUST, BackdropStyle.CITY_SKYLINE, "METRO-X"),
        BaseBiome("Abandoned Factory", 0xFF1A161D, 0xFF3A2927, 0xFFFF7A33, 0xFF261D22, 0xFF33262A, 0xFF4B3D3D, 0xFFFF9248, AmbientEffect.EMBERS, BackdropStyle.FACTORY_TOWERS, "SMELTER"),
        BaseBiome("Desert Outpost", 0xFF241B2F, 0xFF6B3E2E, 0xFFFFB84D, 0xFF3F272B, 0xFF54332C, 0xFF7B563E, 0xFFFFC966, AmbientEffect.DUST, BackdropStyle.DESERT_MESAS, "SANDSTORM"),
        BaseBiome("Jungle Ruins", 0xFF0D2322, 0xFF1F4E43, 0xFF7BF1A8, 0xFF13332F, 0xFF1A423A, 0xFF3A5A4A, 0xFF36C98F, AmbientEffect.LEAVES, BackdropStyle.JUNGLE_TEMPLE, "VINE-CORE"),
        BaseBiome("Frozen Territory", 0xFF0E1F38, 0xFF28557A, 0xFF8BE9FD, 0xFF183454, 0xFF21456B, 0xFF49769C, 0xFF42D9FF, AmbientEffect.SNOW, BackdropStyle.ARCTIC_PEAKS, "FROSTBITE"),
        BaseBiome("Underground Bunker", 0xFF12161E, 0xFF27303D, 0xFF64DFDF, 0xFF1A212B, 0xFF222B38, 0xFF3D4859, 0xFF42D9FF, AmbientEffect.FOG, BackdropStyle.BUNKER_VAULT, "IRONCLAD"),
        BaseBiome("Neon City", 0xFF120D28, 0xFF2B1C54, 0xFFFF4D94, 0xFF1C133D, 0xFF291A52, 0xFF3C2A6E, 0xFF42D9FF, AmbientEffect.NEON_SPARKS, BackdropStyle.NEON_METROPOLIS, "SYNTH-LORD"),
        BaseBiome("Secret Laboratory", 0xFF0B1C26, 0xFF163D4D, 0xFF36C98F, 0xFF112936, 0xFF193847, 0xFF325464, 0xFF36C98F, AmbientEffect.NEON_SPARKS, BackdropStyle.LAB_REACTOR, "HELIX-9"),
        BaseBiome("Volcano Island", 0xFF210E12, 0xFF5A1D19, 0xFFFF5151, 0xFF331416, 0xFF471A1A, 0xFF593232, 0xFFFF6B3D, AmbientEffect.EMBERS, BackdropStyle.VOLCANO_CALDERA, "MAGMA-REX"),
        BaseBiome("Haunted Industrial", 0xFF12151C, 0xFF243038, 0xFF9B6DFF, 0xFF182029, 0xFF212C36, 0xFF36424F, 0xFF9B6DFF, AmbientEffect.FOG, BackdropStyle.HAUNTED_MILL, "PHANTOM-GEAR"),
        BaseBiome("Mountain Fortress", 0xFF141E30, 0xFF2E405E, 0xFFFFB020, 0xFF1D2B42, 0xFF283954, 0xFF475A77, 0xFFFFB020, AmbientEffect.SNOW, BackdropStyle.MOUNTAIN_CITADEL, "BASTION"),
        BaseBiome("Pirate Harbor", 0xFF0F2032, 0xFF1F4963, 0xFFFFC145, 0xFF153047, 0xFF1E3E59, 0xFF5B4333, 0xFFFFB020, AmbientEffect.RAIN, BackdropStyle.PIRATE_COVE, "KRAKEN-BOT"),
        BaseBiome("Ancient Temple", 0xFF201812, 0xFF4F3824, 0xFFFFD166, 0xFF302319, 0xFF423020, 0xFF695036, 0xFFFFB020, AmbientEffect.DUST, BackdropStyle.ANCIENT_PYRAMID, "PHARAOH-AI"),
        BaseBiome("Floating Islands", 0xFF14274E, 0xFF39699E, 0xFF9BF6FF, 0xFF1F3B6E, 0xFF2D518A, 0xFF4D7298, 0xFF42D9FF, AmbientEffect.LEAVES, BackdropStyle.FLOATING_ISLES, "SKY-TITAN"),
        BaseBiome("Cyberpunk District", 0xFF160B2B, 0xFF36145A, 0xFF42D9FF, 0xFF221040, 0xFF311657, 0xFF472770, 0xFFFF5151, AmbientEffect.RAIN, BackdropStyle.CYBER_GRID, "OVERDRIVE"),
        BaseBiome("Toxic Wasteland", 0xFF161D12, 0xFF32451F, 0xFFA7F432, 0xFF202B17, 0xFF2B3B1E, 0xFF455436, 0xFF9EF01A, AmbientEffect.FOG, BackdropStyle.TOXIC_REFINERY, "SLUDGE-MK4"),
        BaseBiome("Underwater Research", 0xFF071B2C, 0xFF0D4463, 0xFF42D9FF, 0xFF0A2940, 0xFF103854, 0xFF255978, 0xFF42D9FF, AmbientEffect.BUBBLES, BackdropStyle.ABYSSAL_DOME, "LEVIATHAN"),
        BaseBiome("Moon Base", 0xFF0B0E17, 0xFF1C2336, 0xFFC5D5EA, 0xFF131826, 0xFF1D2538, 0xFF454F66, 0xFF42D9FF, AmbientEffect.STARFIELD, BackdropStyle.LUNAR_CRATER, "APOLLO-ZERO"),
        BaseBiome("Galactic Station", 0xFF0A0C20, 0xFF1F2254, 0xFF9B6DFF, 0xFF131636, 0xFF1D224D, 0xFF3A4175, 0xFFFFB020, AmbientEffect.STARFIELD, BackdropStyle.ORBITAL_RING, "NOVA-PRIME"),
        BaseBiome("Interdimensional Realm", 0xFF150924, 0xFF3B135E, 0xFFFF5151, 0xFF220D3B, 0xFF321254, 0xFF52287A, 0xFF42D9FF, AmbientEffect.VOID_MOTES, BackdropStyle.DIMENSIONAL_RIFT, "OMEGA-CHAOS")
    )

    private val sectorSuffixes = listOf(
        "Outskirts", "Core", "Citadel", "Apex", "Omega"
    )

    private val subtitleAdjectives = listOf(
        "Sector I — First Contact",
        "Sector II — Escalation",
        "Sector III — High Security",
        "Sector IV — Tactical Surge",
        "Sector V — Final Protocol"
    )

    val allWorlds: List<WorldTheme> = (1..TOTAL_WORLDS).map { worldNum ->
        val biomeIdx = (worldNum - 1) % baseBiomes.size
        val tierIdx = ((worldNum - 1) / baseBiomes.size).coerceIn(0, sectorSuffixes.lastIndex)
        val base = baseBiomes[biomeIdx]
        val worldName = if (tierIdx == 0) base.name else "${base.name}: ${sectorSuffixes[tierIdx]}"
        val shiftAmount = tierIdx * 10
        WorldTheme(
            worldIndex = worldNum,
            name = worldName,
            subtitle = subtitleAdjectives[tierIdx],
            skyTopHex = tweakColor(base.skyTop, shiftAmount, tierIdx),
            skyBottomHex = tweakColor(base.skyBottom, shiftAmount, tierIdx),
            horizonGlowHex = base.horizonGlow,
            farLayerHex = tweakColor(base.farLayer, shiftAmount / 2, tierIdx),
            midLayerHex = tweakColor(base.midLayer, shiftAmount / 2, tierIdx),
            platformPrimaryHex = base.platPrimary,
            platformAccentHex = base.platAccent,
            ambientEffect = base.ambient,
            backdropStyle = base.style,
            bossName = "${base.bossRoot} MK-${tierIdx + 1}",
            completionCoins = 250 + worldNum * 15
        )
    }

    fun forWorld(worldIndex: Int): WorldTheme {
        val clamped = worldIndex.coerceIn(1, TOTAL_WORLDS)
        return allWorlds[clamped - 1]
    }

    fun forLevel(levelId: Int): WorldTheme {
        val worldIdx = ((levelId - 1) / 100) + 1
        return forWorld(worldIdx)
    }

    private fun tweakColor(argb: Long, delta: Int, tier: Int): Long {
        if (tier == 0) return argb
        val a = (argb ushr 24) and 0xFF
        val r = (((argb ushr 16) and 0xFF) + if (tier % 2 == 1) delta else -delta / 2).coerceIn(8, 245)
        val g = (((argb ushr 8) and 0xFF) + if (tier >= 3) -delta / 2 else delta / 3).coerceIn(8, 245)
        val b = ((argb and 0xFF) + if (tier % 2 == 0) delta else delta / 2).coerceIn(12, 250)
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }
}
