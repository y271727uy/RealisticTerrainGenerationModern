package rtgm.y271727uy.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.levelgen.carver.WorldCarver;

public record CarverSettings(boolean useCaves, boolean useRavines) {
    public static final CarverSettings DEFAULT = new CarverSettings(true, true);
    public static final MapCodec<CarverSettings> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("use_caves", true).forGetter(CarverSettings::useCaves),
            Codec.BOOL.optionalFieldOf("use_ravines", true).forGetter(CarverSettings::useRavines)
    ).apply(instance, CarverSettings::new));

    public boolean allows(WorldCarver<?> carver) {
        return (carver != WorldCarver.CAVE || useCaves) && (carver != WorldCarver.CANYON || useRavines);
    }
}
