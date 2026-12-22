package rtgm.y271727uy;

import com.mojang.serialization.Codec;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.common.Mod;
import rtgm.y271727uy.worldgen.compat.WorldPalette;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import rtgm.y271727uy.worldgen.TerrainHeight;
import rtgm.y271727uy.worldgen.TerrainSolid;
import rtgm.y271727uy.worldgen.ClimateRidges;
import rtgm.y271727uy.worldgen.RtgBiomeSource;
import rtgm.y271727uy.worldgen.LayoutContinents;
import net.minecraft.world.level.biome.BiomeSource;

/** Entry point; terrain is enabled only by the RTGM world preset. */
@Mod(RTGMod.MOD_ID)
public final class RTGMod {
    public static final String MOD_ID = "rtgm";

    private static final DeferredRegister<Codec<? extends DensityFunction>> DENSITY_FUNCTIONS =
            DeferredRegister.create(Registries.DENSITY_FUNCTION_TYPE, MOD_ID);
    private static final DeferredRegister<Codec<? extends BiomeSource>> BIOME_SOURCES =
            DeferredRegister.create(Registries.BIOME_SOURCE, MOD_ID);

    static {
        DENSITY_FUNCTIONS.register("terrain_height", () -> TerrainHeight.CODEC.codec());
        DENSITY_FUNCTIONS.register("terrain_solid", () -> TerrainSolid.CODEC.codec());
        DENSITY_FUNCTIONS.register("climate_ridges", () -> ClimateRidges.CODEC.codec());
        DENSITY_FUNCTIONS.register("continents", () -> LayoutContinents.CODEC.codec());
        BIOME_SOURCES.register("realistic", () -> RtgBiomeSource.CODEC);
    }

    public RTGMod() {
        DENSITY_FUNCTIONS.register(FMLJavaModLoadingContext.get().getModEventBus());
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, WorldPalette::onServerAboutToStart);
        MinecraftForge.EVENT_BUS.addListener(WorldPalette::onServerStopped);
        BIOME_SOURCES.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
