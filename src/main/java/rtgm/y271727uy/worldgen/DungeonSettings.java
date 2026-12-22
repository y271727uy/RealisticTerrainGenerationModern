package rtgm.y271727uy.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record DungeonSettings(boolean useDungeons, int dungeonChance) {
    public static final DungeonSettings DEFAULT = new DungeonSettings(true, 8);
    public static final MapCodec<DungeonSettings> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("use_dungeons", DEFAULT.useDungeons).forGetter(DungeonSettings::useDungeons),
            Codec.intRange(0, 256).optionalFieldOf("dungeon_chance", DEFAULT.dungeonChance)
                    .forGetter(DungeonSettings::dungeonChance)
    ).apply(instance, DungeonSettings::new));

    public int attempts(boolean deep) {
        if (!useDungeons) return 0;
        // Retain the modern upper-to-deep placement ratio (10:4), rounded once.
        int upper = (dungeonChance * 5 + 3) / 7;
        return deep ? dungeonChance - upper : upper;
    }
}
