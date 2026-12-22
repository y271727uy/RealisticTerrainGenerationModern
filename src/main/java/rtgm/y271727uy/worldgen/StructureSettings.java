package rtgm.y271727uy.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;

/** Legacy switches for starting new vanilla structures in the RTGM overworld. */
public record StructureSettings(boolean useVillages, boolean useMineshafts, boolean useTemples,
                                boolean useMonuments, boolean useMansions, boolean useStrongholds) {
    public static final StructureSettings DEFAULT = new StructureSettings(true, true, true, true, true, true);
    public static final MapCodec<StructureSettings> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("use_villages", true).forGetter(StructureSettings::useVillages),
            Codec.BOOL.optionalFieldOf("use_mineshafts", true).forGetter(StructureSettings::useMineshafts),
            Codec.BOOL.optionalFieldOf("use_temples", true).forGetter(StructureSettings::useTemples),
            Codec.BOOL.optionalFieldOf("use_monuments", true).forGetter(StructureSettings::useMonuments),
            Codec.BOOL.optionalFieldOf("use_mansions", true).forGetter(StructureSettings::useMansions),
            Codec.BOOL.optionalFieldOf("use_strongholds", true).forGetter(StructureSettings::useStrongholds)
    ).apply(instance, StructureSettings::new));

    public boolean allows(Holder<Structure> candidate) {
        if (!useVillages && (candidate.is(BuiltinStructures.VILLAGE_PLAINS) || candidate.is(BuiltinStructures.VILLAGE_DESERT)
                || candidate.is(BuiltinStructures.VILLAGE_SAVANNA) || candidate.is(BuiltinStructures.VILLAGE_SNOWY)
                || candidate.is(BuiltinStructures.VILLAGE_TAIGA))) return false;
        if (!useMineshafts && (candidate.is(BuiltinStructures.MINESHAFT) || candidate.is(BuiltinStructures.MINESHAFT_MESA)))
            return false;
        if (!useTemples && (candidate.is(BuiltinStructures.DESERT_PYRAMID) || candidate.is(BuiltinStructures.JUNGLE_TEMPLE)
                || candidate.is(BuiltinStructures.IGLOO) || candidate.is(BuiltinStructures.SWAMP_HUT))) return false;
        return (useMonuments || !candidate.is(BuiltinStructures.OCEAN_MONUMENT))
                && (useMansions || !candidate.is(BuiltinStructures.WOODLAND_MANSION))
                && (useStrongholds || !candidate.is(BuiltinStructures.STRONGHOLD));
    }
}
