package rtgm.y271727uy.worldgen.biome;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.ModList;
import rtgm.y271727uy.worldgen.biome.biomesoplenty.BopBiomes;
import rtgm.y271727uy.worldgen.biome.vanilla.*;

/**
 * Registry of realistic biomes, replacing RTGC's BiomeInit and the numeric 1.12 biome ids.
 *
 * <p>Other mods add landscapes from {@code FMLCommonSetupEvent.enqueueWork}. The registry freezes when the first
 * layout is built. Biomes without a landscape are added per server by {@code WorldPalette}.
 */
public final class RealisticBiomes {
    private static final List<RealisticBiome> BIOMES = new ArrayList<>();
    private static final Map<Climate, Map<Placement, List<RealisticBiome>>> POOLS = new EnumMap<>(Climate.class);
    private static volatile Active frozen;

    // Declaration order fixes both the indexes and the order inside every pool.
    public static final RealisticBiome SNOWY_PLAINS = register(new SnowyPlainsBiome(), Climate.SNOW, Placement.CORE);
    public static final RealisticBiome ICE_SPIKES = register(new IceSpikesBiome(), Climate.SNOW, Placement.SMALL);
    public static final RealisticBiome SNOWY_TAIGA = register(new SnowyTaigaBiome(), Climate.SNOW, Placement.CORE);
    public static final RealisticBiome PLAINS = register(new PlainsBiome(), Climate.COLD, Placement.CORE);
    public static final RealisticBiome SUNFLOWER_PLAINS = register(new SunflowerPlainsBiome(), Climate.COLD, Placement.SMALL);
    public static final RealisticBiome FOREST = register(new ForestBiome(), Climate.COLD, Placement.CORE);
    public static final RealisticBiome BIRCH_FOREST = register(new BirchForestBiome(), Climate.COLD, Placement.CORE);
    public static final RealisticBiome DARK_FOREST = register(new DarkForestBiome(), Climate.COLD, Placement.CORE);
    public static final RealisticBiome TAIGA = register(new TaigaBiome(), Climate.COLD, Placement.CORE);
    public static final RealisticBiome WINDSWEPT_HILLS = register(new WindsweptHillsBiome(), Climate.COLD, Placement.CORE);
    public static final RealisticBiome DESERT = register(new DesertBiome(), Climate.HOT, Placement.CORE);
    public static final RealisticBiome SAVANNA = register(new SavannaBiome(), Climate.HOT, Placement.CORE);
    public static final RealisticBiome BADLANDS = register(new BadlandsBiome(), Climate.HOT, Placement.CORE);
    public static final RealisticBiome JUNGLE = register(new JungleBiome(), Climate.WET, Placement.CORE);
    public static final RealisticBiome SWAMP = register(new SwampBiome(), Climate.WET, Placement.CORE);
    public static final RealisticBiome MANGROVE_SWAMP = register(new MangroveSwampBiome());
    public static final RealisticBiome MUSHROOM_FIELDS = register(new MushroomFieldsBiome(), Climate.WET, Placement.SMALL_ISLAND);
    public static final RealisticBiome FROZEN_OCEAN = register(new OceanBiome("frozen_ocean", 0.0f, true));
    public static final RealisticBiome COLD_OCEAN = register(new OceanBiome("cold_ocean", 0.5f, true));
    public static final RealisticBiome LUKEWARM_OCEAN = register(new OceanBiome("lukewarm_ocean", 0.8f, true));
    public static final RealisticBiome WARM_OCEAN = register(new OceanBiome("warm_ocean", 0.9f, true));
    public static final RealisticBiome DEEP_FROZEN_OCEAN = register(new OceanBiome("deep_frozen_ocean", 0.0f, false));
    public static final RealisticBiome DEEP_COLD_OCEAN = register(new OceanBiome("deep_cold_ocean", 0.5f, false));
    public static final RealisticBiome DEEP_OCEAN = register(new OceanBiome("deep_ocean", 0.8f, false));
    public static final RealisticBiome DEEP_LUKEWARM_OCEAN = register(new OceanBiome("deep_lukewarm_ocean", 0.9f, false));
    public static final RealisticBiome BEACH = register(new BeachBiome());
    public static final RealisticBiome SNOWY_BEACH = register(new SnowyBeachBiome());
    public static final RealisticBiome FLOWER_FOREST = register(new FlowerForestBiome(), Climate.COLD, Placement.CORE);
    public static final RealisticBiome OLD_GROWTH_BIRCH_FOREST = register(new OldGrowthBirchForestBiome(), Climate.COLD, Placement.CORE);
    public static final RealisticBiome OLD_GROWTH_PINE_TAIGA = register(new OldGrowthPineTaigaBiome(), Climate.COLD, Placement.CORE);
    public static final RealisticBiome OLD_GROWTH_SPRUCE_TAIGA = register(new OldGrowthSpruceTaigaBiome(), Climate.COLD, Placement.CORE);
    public static final RealisticBiome WINDSWEPT_FOREST = register(new WindsweptForestBiome(), Climate.COLD, Placement.CORE);
    public static final RealisticBiome WINDSWEPT_GRAVELLY_HILLS = register(new WindsweptGravellyHillsBiome(), Climate.COLD, Placement.CORE);
    public static final RealisticBiome SPARSE_JUNGLE = register(new SparseJungleBiome(), Climate.WET, Placement.CORE);
    public static final RealisticBiome WINDSWEPT_SAVANNA = register(new WindsweptSavannaBiome(), Climate.HOT, Placement.CORE);
    public static final RealisticBiome SAVANNA_PLATEAU = register(new SavannaPlateauBiome(), Climate.HOT, Placement.CORE);
    public static final RealisticBiome WOODED_BADLANDS = register(new WoodedBadlandsBiome(), Climate.HOT, Placement.CORE);
    public static final RealisticBiome ERODED_BADLANDS = register(new ErodedBadlandsBiome(), Climate.HOT, Placement.CORE);
    public static final RealisticBiome SNOWY_SLOPES = register(new SnowySlopesBiome(), Climate.SNOW, Placement.CORE);
    public static final RealisticBiome TAIGA_MOUNTAINS = register(new TaigaMountainsBiome(), Climate.COLD, Placement.CORE);
    public static final RealisticBiome JUNGLE_MOUNTAINS = register(new JungleMountainsBiome(), Climate.WET, Placement.CORE);
    public static final RealisticBiome DARK_FOREST_MOUNTAINS = register(new DarkForestMountainsBiome(), Climate.COLD, Placement.CORE);
    public static final RealisticBiome BOREAL_BORDER = register(new BorealBorderBiome(), Climate.SNOW, Placement.HOT_BORDER);
    public static final RealisticBiome CHAPARRAL_BORDER = register(new ChaparralBorderBiome(), Climate.HOT, Placement.COLD_BORDER);
    public static final RealisticBiome MEADOW_BORDER = register(new MeadowBorderBiome(), Climate.COLD, Placement.COLD_BORDER);
    public static final RealisticBiome RAINFOREST_BORDER = register(new RainforestBorderBiome(), Climate.WET, Placement.COLD_BORDER);
    public static final RealisticBiome TROPICAL_RAINFOREST_BORDER = register(new TropicalRainforestBorderBiome(), Climate.WET, Placement.COLD_BORDER);
    public static final RealisticBiome BOREAL_CHAIN = register(new MountainChainBiome("boreal_chain", "old_growth_spruce_taiga", 0.25f), Climate.SNOW, Placement.VERY_HOT_BORDER);
    public static final RealisticBiome CHAPARRAL_CHAIN = register(new MountainChainBiome("chaparral_chain", "savanna", 1.2f), Climate.HOT, Placement.VERY_COLD_BORDER);
    public static final RealisticBiome RAINFOREST_CHAIN = register(new MountainChainBiome("rainforest_chain", "sparse_jungle", 0.95f), Climate.WET, Placement.VERY_COLD_BORDER);
    public static final RealisticBiome TROPICAL_RAINFOREST_CHAIN = register(new MountainChainBiome("tropical_rainforest_chain", "jungle", 0.95f), Climate.WET, Placement.VERY_COLD_BORDER);

    // Biomes added after 1.12. Enlarging a pool moves every biome, so the upstream comparison tests switch them off.
    /** False only with -Drtgm.rtgcPalette=true, which restores RTGC's own pools for tests against its source. */
    public static final boolean MODERN_PALETTE = !Boolean.getBoolean("rtgm.rtgcPalette");
    private static RealisticBiome stonyShore;
    private static RealisticBiome temperateOcean = COLD_OCEAN;

    static {
        if (MODERN_PALETTE) {
            register(new JaggedPeaksBiome(), Climate.SNOW, Placement.CORE);
            register(new FrozenPeaksBiome(), Climate.SNOW, Placement.CORE);
            register(new GroveBiome(), Climate.SNOW, Placement.CORE);
            register(new CherryGroveBiome(), Climate.COLD, Placement.CORE);
            register(new StonyPeaksBiome(), Climate.HOT, Placement.CORE);
            register(new BambooJungleBiome(), Climate.WET, Placement.CORE);
            stonyShore = register(new StonyShoreBiome());
            temperateOcean = register(new OceanBiome("ocean", 0.5f, true));
            if (ModList.get().isLoaded(BopBiomes.MOD_ID) && !Boolean.getBoolean("rtgm.genericBop")) BopBiomes.register();
        }
        place(MANGROVE_SWAMP, Climate.WET, Placement.LITTORAL);
    }

    /** Shore in front of steep land, or null for a beach. */
    public static RealisticBiome stonyShore() { return stonyShore != null && available(stonyShore) ? stonyShore : null; }

    /** Shallow sea of the cold band, which also holds the temperate land biomes. */
    public static RealisticBiome temperateOcean() { return temperateOcean; }

    private RealisticBiomes() {}

    /** Registers a biome that the layout does not pick by itself, such as an ocean or a coast. */
    public static synchronized <T extends RealisticBiome> T register(T biome) {
        if (frozen != null) throw new IllegalStateException("Realistic biomes are frozen; register " + biome.id() + " during common setup");
        if (biome.index >= 0) throw new IllegalArgumentException(biome.id() + " is already registered");
        for (RealisticBiome other : BIOMES) {
            if (other.id().equals(biome.id())) throw new IllegalArgumentException("Duplicate realistic biome " + biome.id());
        }
        biome.index = BIOMES.size();
        BIOMES.add(biome);
        return biome;
    }

    /** Registers a biome and appends it to one selection pool. */
    public static synchronized <T extends RealisticBiome> T register(T biome, Climate climate, Placement placement) {
        register(biome);
        place(biome, climate, placement);
        return biome;
    }

    /** Adds an already registered biome to a further pool. */
    public static synchronized void place(RealisticBiome biome, Climate climate, Placement placement) {
        if (frozen != null) throw new IllegalStateException("Realistic biomes are frozen; place " + biome.id() + " during common setup");
        biome.index();
        POOLS.computeIfAbsent(climate, key -> new EnumMap<>(Placement.class))
                .computeIfAbsent(placement, key -> new ArrayList<>()).add(biome);
    }

    /** Every biome in index order. Freezes the registry. */
    public static List<RealisticBiome> all() { return active().biomes; }

    /** Members of one pool in selection order. Freezes the registry. */
    public static List<RealisticBiome> pool(Climate climate, Placement placement) {
        return active().pools.getOrDefault(climate, Map.of()).getOrDefault(placement, List.of());
    }

    /** Cave biomes of other mods, sharing the space of the vanilla ones. */
    public static List<ResourceLocation> caves() { return active().caves; }

    /** Biomes the user removed from this world, including vanilla caves. */
    public static Set<ResourceLocation> excluded() { return active().excluded; }

    /** Whether this server still has the landscape; its biome may be missing or excluded. */
    public static boolean available(RealisticBiome biome) {
        var biomes = active().biomes;
        return biome.index >= 0 && biome.index < biomes.size() && biomes.get(biome.index) == biome;
    }

    /** Default land of a climate. */
    public static RealisticBiome fallback(Climate climate) {
        return switch (climate) {
            case SNOW -> SNOWY_PLAINS;
            case COLD -> PLAINS;
            case HOT -> DESERT;
            case WET -> JUNGLE;
        };
    }

    /** Starts a server with the registered landscapes whose carrier biome exists there. */
    public static synchronized void restoreBuiltIn(Predicate<ResourceLocation> exists) {
        var present = BIOMES.stream().filter(biome -> exists.test(biome.biome())).toList();
        var pools = copy(POOLS);
        pools.values().forEach(placements -> placements.replaceAll((placement, members) -> members.stream().filter(present::contains).toList()));
        activate(new Active(present, pools, List.of(), Set.of()));
    }

    /** Sets this server's landscapes and pools. Runs before any level is created. */
    public static synchronized void install(List<RealisticBiome> biomes, Map<Climate, Map<Placement, List<RealisticBiome>>> pools,
                                            List<ResourceLocation> caves, Set<ResourceLocation> excluded) {
        activate(new Active(List.copyOf(biomes), copy(pools), List.copyOf(caves), Set.copyOf(excluded)));
    }

    private static void activate(Active next) {
        for (var biome : BIOMES) biome.index = -1;
        for (int i = 0; i < next.biomes.size(); i++) next.biomes.get(i).index = i;
        frozen = next;
    }

    private static Active active() {
        Active result = frozen;
        if (result != null) return result;
        synchronized (RealisticBiomes.class) {
            if (frozen == null) frozen = new Active(List.copyOf(BIOMES), copy(POOLS), List.of(), Set.of());
            return frozen;
        }
    }

    private static Map<Climate, Map<Placement, List<RealisticBiome>>> copy(Map<Climate, Map<Placement, List<RealisticBiome>>> pools) {
        var result = new EnumMap<Climate, Map<Placement, List<RealisticBiome>>>(Climate.class);
        pools.forEach((climate, placements) -> placements.forEach((placement, members) ->
                result.computeIfAbsent(climate, key -> new EnumMap<>(Placement.class)).put(placement, List.copyOf(members))));
        return result;
    }

    private record Active(List<RealisticBiome> biomes, Map<Climate, Map<Placement, List<RealisticBiome>>> pools,
                          List<ResourceLocation> caves, Set<ResourceLocation> excluded) {}
}
