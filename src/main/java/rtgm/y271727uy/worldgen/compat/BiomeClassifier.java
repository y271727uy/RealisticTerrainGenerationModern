package rtgm.y271727uy.worldgen.compat;

import java.util.Locale;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraftforge.common.Tags;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.biome.Climate;
import rtgm.y271727uy.worldgen.biome.Placement;

/** Guesses where an unknown biome belongs from its tags, then its climate values, then its name. */
public final class BiomeClassifier {
    public static final TagKey<Biome> INCLUDE = TagKey.create(Registries.BIOME, new ResourceLocation(RTGMod.MOD_ID, "include"));
    public static final TagKey<Biome> EXCLUDE = TagKey.create(Registries.BIOME, new ResourceLocation(RTGMod.MOD_ID, "exclude"));

    public record Guess(Climate climate, Placement placement, Relief relief) {}

    private BiomeClassifier() {}

    static boolean belongsToOverworld(Holder<Biome> biome, boolean listedByMod) {
        if (biome.is(EXCLUDE)) return false;
        if (biome.is(INCLUDE)) return true;
        return (listedByMod || biome.is(BiomeTags.IS_OVERWORLD)) && !biome.is(BiomeTags.IS_NETHER) && !biome.is(BiomeTags.IS_END)
                && !biome.is(BiomeTags.IS_RIVER) && !biome.is(Tags.Biomes.IS_VOID);
    }

    static boolean cave(Holder<Biome> biome) {
        return biome.is(Tags.Biomes.IS_CAVE) || biome.is(Tags.Biomes.IS_UNDERGROUND) || named(biome, "cave", "cavern", "grotto");
    }

    static Guess classify(Holder<Biome> biome) {
        Relief relief = relief(biome);
        Placement placement = switch (relief) {
            case OCEAN -> Placement.OCEAN;
            case DEEP_OCEAN -> Placement.DEEP_OCEAN;
            case BEACH -> Placement.COAST;
            case ISLAND -> Placement.ISLAND;
            default -> biome.is(Tags.Biomes.IS_RARE) ? Placement.SMALL : Placement.CORE;
        };
        return new Guess(climate(biome), placement, relief);
    }

    @SuppressWarnings("deprecation") // getDownfall has no replacement that works without a level
    private static Climate climate(Holder<Biome> biome) {
        float temperature = biome.value().getBaseTemperature();
        float downfall = biome.value().getModifiedClimateSettings().downfall();
        if (temperature < 0.15f || biome.is(Tags.Biomes.IS_SNOWY)) return Climate.SNOW;
        if (biome.is(BiomeTags.IS_JUNGLE)) return Climate.WET;
        if (biome.is(BiomeTags.IS_SAVANNA) || biome.is(BiomeTags.IS_BADLANDS) || biome.is(Tags.Biomes.IS_DESERT)
                || biome.is(Tags.Biomes.IS_DRY_OVERWORLD) && temperature >= 0.8f) return Climate.HOT;
        if (temperature >= 0.6f && (downfall >= 0.85f || biome.is(Tags.Biomes.IS_SWAMP))) return Climate.WET;
        return temperature >= 0.95f ? Climate.HOT : Climate.COLD;
    }

    private static Relief relief(Holder<Biome> biome) {
        if (biome.is(BiomeTags.IS_DEEP_OCEAN)) return Relief.DEEP_OCEAN;
        if (biome.is(BiomeTags.IS_OCEAN)) return Relief.OCEAN;
        if (biome.is(BiomeTags.IS_BEACH)) return Relief.BEACH;
        if (biome.is(Tags.Biomes.IS_PEAK)) return Relief.PEAKS;
        if (biome.is(BiomeTags.IS_MOUNTAIN) || biome.is(Tags.Biomes.IS_MOUNTAIN) || biome.is(Tags.Biomes.IS_SLOPE)) return Relief.MOUNTAINS;
        if (biome.is(Tags.Biomes.IS_SWAMP)) return Relief.SWAMP;
        if (biome.is(BiomeTags.IS_BADLANDS)) return Relief.BADLANDS;
        if (biome.is(Tags.Biomes.IS_PLATEAU)) return Relief.PLATEAU;
        if (biome.is(BiomeTags.IS_HILL)) return Relief.HILLS;
        if (biome.is(BiomeTags.IS_JUNGLE)) return Relief.JUNGLE;
        // Tags are often incomplete; names catch the obvious rest.
        if (named(biome, "ocean", "sea", "reef")) return named(biome, "deep") ? Relief.DEEP_OCEAN : Relief.OCEAN;
        if (named(biome, "beach", "shore", "coast")) return Relief.BEACH;
        if (named(biome, "peak", "peaks", "summit", "volcano")) return Relief.PEAKS;
        if (named(biome, "mountain", "mountains", "cliff", "cliffs", "alps", "crag", "slopes")) return Relief.MOUNTAINS;
        if (named(biome, "swamp", "marsh", "bog", "fen", "bayou", "wetland", "wetlands", "mire")) return Relief.SWAMP;
        if (named(biome, "island", "islands", "isle", "isles")) return Relief.ISLAND;
        if (named(biome, "canyon", "mesa", "badlands")) return Relief.BADLANDS;
        if (named(biome, "plateau")) return Relief.PLATEAU;
        if (named(biome, "hill", "hills", "highland", "highlands", "foothills")) return Relief.HILLS;
        if (named(biome, "dunes")) return Relief.DUNES;
        if (biome.is(BiomeTags.IS_FOREST) || biome.is(BiomeTags.IS_TAIGA)) return Relief.FOREST;
        if (biome.is(Tags.Biomes.IS_DESERT)) return Relief.DUNES;
        return Relief.PLAINS;
    }

    /** Whole words only: "season" is no sea. */
    private static boolean named(Holder<Biome> biome, String... words) {
        String path = biome.unwrapKey().orElseThrow().location().getPath().toLowerCase(Locale.ROOT);
        for (String part : path.split("[_/.\\-]")) for (String word : words) if (part.equals(word)) return true;
        return false;
    }
}
