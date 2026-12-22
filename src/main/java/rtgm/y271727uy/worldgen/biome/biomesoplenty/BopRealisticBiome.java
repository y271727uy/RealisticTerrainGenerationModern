package rtgm.y271727uy.worldgen.biome.biomesoplenty;

import net.minecraft.resources.ResourceLocation;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;

/** Landscape carried by the Biomes O' Plenty biome of the same name. */
abstract class BopRealisticBiome extends RealisticBiome {
    BopRealisticBiome(String biome, float temperature) {
        super(new ResourceLocation(RTGMod.MOD_ID, "bop/" + biome), new ResourceLocation(BopBiomes.MOD_ID, biome), temperature);
    }
}
