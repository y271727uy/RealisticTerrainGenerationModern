package rtgm.y271727uy.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.resources.ResourceLocation;

public record DecorationSettings(boolean disableRtgDecorations, List<ResourceLocation> disabledDecorationBiomes,
                                 LakeSettings lakes, TreeDensitySettings treeDensity, DungeonSettings dungeons,
                                 boolean treesCanGenerateOnSand, boolean shrubsBelowSurface, boolean barkCoveredLogs) {
    public static final DecorationSettings DEFAULT = new DecorationSettings(false, List.of());
    public static final MapCodec<DecorationSettings> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("disable_rtg_decorations", false).forGetter(DecorationSettings::disableRtgDecorations),
            ResourceLocation.CODEC.listOf().optionalFieldOf("disabled_rtg_decoration_biomes", List.of())
                    .forGetter(DecorationSettings::disabledDecorationBiomes),
            LakeSettings.CODEC.forGetter(DecorationSettings::lakes),
            TreeDensitySettings.CODEC.forGetter(DecorationSettings::treeDensity),
            DungeonSettings.CODEC.forGetter(DecorationSettings::dungeons),
            Codec.BOOL.optionalFieldOf("trees_can_generate_on_sand", true).forGetter(DecorationSettings::treesCanGenerateOnSand),
            Codec.BOOL.optionalFieldOf("shrubs_below_surface", true).forGetter(DecorationSettings::shrubsBelowSurface),
            Codec.BOOL.optionalFieldOf("bark_covered_logs", true).forGetter(DecorationSettings::barkCoveredLogs)
    ).apply(instance, DecorationSettings::new));

    public DecorationSettings {
        disabledDecorationBiomes = List.copyOf(disabledDecorationBiomes);
    }

    public DecorationSettings(boolean disableRtgDecorations, List<ResourceLocation> disabledDecorationBiomes) {
        this(disableRtgDecorations, disabledDecorationBiomes, LakeSettings.DEFAULT, TreeDensitySettings.DEFAULT,
                DungeonSettings.DEFAULT, true, true, true);
    }
}
