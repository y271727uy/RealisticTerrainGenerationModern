package rtgm.y271727uy.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;

public record TreeDensitySettings(double multiplier, Map<ResourceLocation, Double> byBiome) {
    public static final TreeDensitySettings DEFAULT = new TreeDensitySettings(1.0, Map.of());
    public static final MapCodec<TreeDensitySettings> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.doubleRange(0, 5).optionalFieldOf("tree_density_multiplier", 1.0)
                    .forGetter(TreeDensitySettings::multiplier),
            Codec.unboundedMap(ResourceLocation.CODEC, Codec.doubleRange(0, 5))
                    .optionalFieldOf("tree_density_by_biome", Map.of()).forGetter(TreeDensitySettings::byBiome)
    ).apply(instance, TreeDensitySettings::new));

    public TreeDensitySettings {
        byBiome = Map.copyOf(byBiome);
    }

    public double forBiome(ResourceLocation biome) {
        return Math.min(multiplier * byBiome.getOrDefault(biome, 1.0), 5);
    }
}
