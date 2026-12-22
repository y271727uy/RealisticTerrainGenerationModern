package rtgm.y271727uy.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Mth;

public record SnowSettings(boolean useSnowLayers, float snowLayerTemp) {
    public static final SnowSettings DEFAULT = new SnowSettings(true, 0.08f);
    public static final MapCodec<SnowSettings> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("use_snow_layers", DEFAULT.useSnowLayers).forGetter(SnowSettings::useSnowLayers),
            Codec.FLOAT.optionalFieldOf("snow_layer_temp", DEFAULT.snowLayerTemp).forGetter(SnowSettings::snowLayerTemp)
    ).apply(instance, SnowSettings::new));

    public SnowSettings {
        snowLayerTemp = Mth.clamp(Float.isNaN(snowLayerTemp) ? 0.08f : snowLayerTemp, 0.05f, 0.15f);
    }
}
