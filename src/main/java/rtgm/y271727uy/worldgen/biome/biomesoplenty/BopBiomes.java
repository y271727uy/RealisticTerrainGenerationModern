package rtgm.y271727uy.worldgen.biome.biomesoplenty;

import java.util.List;
import rtgm.y271727uy.worldgen.biome.Climate;
import rtgm.y271727uy.worldgen.biome.Placement;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.RealisticBiomes;

/**
 * Every surface biome of the modern Biomes O' Plenty, one landscape each. Nether and cave biomes stay with their own
 * generators. Climates follow the modern mod; list order is pool order, so append rather than insert.
 */
public final class BopBiomes {
    public static final String MOD_ID = "biomesoplenty";

    public record Entry(RealisticBiome biome, Climate climate, Placement placement) {}

    private BopBiomes() {}

    /** Fresh, unregistered instances; they can be inspected without the mod. */
    public static List<Entry> create() {
        return List.of(
            new Entry(new ColdDesertBiome(), Climate.SNOW, Placement.CORE),
            new Entry(new MuskegBiome(), Climate.SNOW, Placement.CORE),
            new Entry(new SnowblossomGroveBiome(), Climate.SNOW, Placement.CORE),
            new Entry(new SnowyConiferousForestBiome(), Climate.SNOW, Placement.CORE),
            new Entry(new SnowyFirClearingBiome(), Climate.SNOW, Placement.CORE),
            new Entry(new SnowyMapleWoodsBiome(), Climate.SNOW, Placement.CORE),
            new Entry(new TundraBiome(), Climate.SNOW, Placement.CORE),
            new Entry(new AuroralGardenBiome(), Climate.SNOW, Placement.SMALL),
            new Entry(new BogBiome(), Climate.COLD, Placement.CORE),
            new Entry(new CloverPatchBiome(), Climate.COLD, Placement.CORE),
            new Entry(new ConiferousForestBiome(), Climate.COLD, Placement.CORE),
            new Entry(new CragBiome(), Climate.COLD, Placement.CORE),
            new Entry(new DeadForestBiome(), Climate.COLD, Placement.CORE),
            new Entry(new FieldBiome(), Climate.COLD, Placement.CORE),
            new Entry(new FirClearingBiome(), Climate.COLD, Placement.CORE),
            new Entry(new ForestedFieldBiome(), Climate.COLD, Placement.CORE),
            new Entry(new GrasslandBiome(), Climate.COLD, Placement.CORE),
            new Entry(new HighlandBiome(), Climate.COLD, Placement.CORE),
            new Entry(new JadeCliffsBiome(), Climate.COLD, Placement.CORE),
            new Entry(new LavenderFieldBiome(), Climate.COLD, Placement.CORE),
            new Entry(new LavenderForestBiome(), Climate.COLD, Placement.CORE),
            new Entry(new MapleWoodsBiome(), Climate.COLD, Placement.CORE),
            new Entry(new MoorBiome(), Climate.COLD, Placement.CORE),
            new Entry(new OldGrowthDeadForestBiome(), Climate.COLD, Placement.CORE),
            new Entry(new OldGrowthWoodlandBiome(), Climate.COLD, Placement.CORE),
            new Entry(new OrchardBiome(), Climate.COLD, Placement.CORE),
            new Entry(new PumpkinPatchBiome(), Climate.COLD, Placement.CORE),
            new Entry(new RedwoodForestBiome(), Climate.COLD, Placement.CORE),
            new Entry(new RockyShrublandBiome(), Climate.COLD, Placement.CORE),
            new Entry(new SeasonalForestBiome(), Climate.COLD, Placement.CORE),
            new Entry(new SeasonalOrchardBiome(), Climate.COLD, Placement.CORE),
            new Entry(new ShrublandBiome(), Climate.COLD, Placement.CORE),
            new Entry(new WoodlandBiome(), Climate.COLD, Placement.CORE),
            new Entry(new MysticGroveBiome(), Climate.COLD, Placement.SMALL),
            new Entry(new OminousWoodsBiome(), Climate.COLD, Placement.SMALL),
            new Entry(new OriginValleyBiome(), Climate.COLD, Placement.ISLAND),
            new Entry(new DrylandBiome(), Climate.HOT, Placement.CORE),
            new Entry(new LushDesertBiome(), Climate.HOT, Placement.CORE),
            new Entry(new LushSavannaBiome(), Climate.HOT, Placement.CORE),
            new Entry(new MediterraneanForestBiome(), Climate.HOT, Placement.CORE),
            new Entry(new PastureBiome(), Climate.HOT, Placement.CORE),
            new Entry(new PrairieBiome(), Climate.HOT, Placement.CORE),
            new Entry(new ScrublandBiome(), Climate.HOT, Placement.CORE),
            new Entry(new VolcanicPlainsBiome(), Climate.HOT, Placement.CORE),
            new Entry(new WastelandBiome(), Climate.HOT, Placement.CORE),
            new Entry(new WastelandSteppeBiome(), Climate.HOT, Placement.CORE),
            new Entry(new VolcanoBiome(), Climate.HOT, Placement.SMALL),
            new Entry(new MarshBiome(), Climate.WET, Placement.CORE),
            new Entry(new RainforestBiome(), Climate.WET, Placement.CORE),
            new Entry(new RockyRainforestBiome(), Climate.WET, Placement.CORE),
            new Entry(new WetlandBiome(), Climate.WET, Placement.CORE),
            new Entry(new FungalJungleBiome(), Climate.WET, Placement.SMALL),
            new Entry(new BayouBiome(), Climate.WET, Placement.LITTORAL),
            new Entry(new FloodplainBiome(), Climate.WET, Placement.LITTORAL),
            new Entry(new TropicsBiome(), Climate.WET, Placement.ISLAND),
            new Entry(new DuneBeachBiome(), Climate.HOT, Placement.COAST));
    }

    public static void register() {
        for (Entry entry : create()) RealisticBiomes.register(entry.biome(), entry.climate(), entry.placement());
    }
}
