package rtgm.y271727uy.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;

public record LakeSettings(boolean useWaterLakes, int waterLakeChance, boolean useLavaLakes, int lavaLakeChance,
                           Map<ResourceLocation, Float> surfaceWaterByBiome, Map<ResourceLocation, Float> surfaceLavaByBiome) {
    public static final LakeSettings DEFAULT = new LakeSettings(true, 10, true, 80);
    private static final Codec<Map<ResourceLocation, Float>> MULTIPLIERS =
            Codec.unboundedMap(ResourceLocation.CODEC, Codec.floatRange(0f, 10f));
    public static final MapCodec<LakeSettings> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("use_water_lakes", DEFAULT.useWaterLakes).forGetter(LakeSettings::useWaterLakes),
            Codec.INT.optionalFieldOf("water_lake_chance", DEFAULT.waterLakeChance).forGetter(LakeSettings::waterLakeChance),
            Codec.BOOL.optionalFieldOf("use_lava_lakes", DEFAULT.useLavaLakes).forGetter(LakeSettings::useLavaLakes),
            Codec.INT.optionalFieldOf("lava_lake_chance", DEFAULT.lavaLakeChance).forGetter(LakeSettings::lavaLakeChance),
            MULTIPLIERS.optionalFieldOf("surface_water_lake_multiplier_by_biome", Map.of()).forGetter(LakeSettings::surfaceWaterByBiome),
            MULTIPLIERS.optionalFieldOf("surface_lava_lake_multiplier_by_biome", Map.of()).forGetter(LakeSettings::surfaceLavaByBiome)
    ).apply(instance, LakeSettings::new));

    public LakeSettings {
        surfaceWaterByBiome = Map.copyOf(surfaceWaterByBiome);
        surfaceLavaByBiome = Map.copyOf(surfaceLavaByBiome);
    }

    public LakeSettings(boolean useWaterLakes, int waterLakeChance, boolean useLavaLakes, int lavaLakeChance) {
        this(useWaterLakes, waterLakeChance, useLavaLakes, lavaLakeChance, Map.of(), Map.of());
    }
}
