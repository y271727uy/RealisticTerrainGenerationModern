package rtgm.y271727uy.worldgen;

import java.util.LinkedHashMap;
import net.minecraft.core.HolderGetter;
import com.mojang.datafixers.util.Pair;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.DensityFunction;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.RealisticBiomes;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;

/** RTGC surface biome layout; the vanilla delegate only supplies modern underground cave biomes. */
public final class RtgBiomeSource extends BiomeSource {
    public static final ResourceKey<Biome> VOLCANIC_ISLAND = ResourceKey.create(Registries.BIOME,
            new ResourceLocation(RTGMod.MOD_ID, "volcanic_island"));
    public static final Codec<RtgBiomeSource> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            RegistryOps.retrieveGetter(Registries.BIOME),
            BiomeSource.CODEC.fieldOf("delegate").forGetter(source -> source.delegate),
            Biome.CODEC.fieldOf("river").forGetter(source -> source.river),
            Biome.CODEC.fieldOf("frozen_river").forGetter(source -> source.frozenRiver),
            RegistryOps.retrieveElement(VOLCANIC_ISLAND),
            SnowSettings.CODEC.forGetter(RtgBiomeSource::snowSettings),
            DecorationSettings.CODEC.forGetter(RtgBiomeSource::decorationSettings),
            CarverSettings.CODEC.forGetter(RtgBiomeSource::carverSettings),
            StructureSettings.CODEC.forGetter(RtgBiomeSource::structureSettings)
    ).apply(instance, RtgBiomeSource::new));
    private final BiomeSource delegate;
    private final Holder<Biome> river;
    private final Holder<Biome> frozenRiver;
    private final Holder<Biome> volcano;
    private final SnowSettings snowSettings;
    private final DecorationSettings decorationSettings;
    private final CarverSettings carverSettings;
    private final StructureSettings structureSettings;
    private final HolderGetter<Biome> biomes;
    private volatile Palette palette;
    private volatile TerrainNoise boundTerrain;

    private record Palette(java.util.List<RealisticBiome> landscapes, Map<ResourceLocation, Holder<Biome>> surface,
                           java.util.List<Holder<Biome>> caves) {}

    private RtgBiomeSource(HolderGetter<Biome> biomes, BiomeSource delegate, Holder<Biome> river, Holder<Biome> frozenRiver, Holder<Biome> volcano,
                           SnowSettings snowSettings, DecorationSettings decorationSettings, CarverSettings carverSettings,
                           StructureSettings structureSettings) {
        this.delegate = delegate;
        this.river = river;
        this.frozenRiver = frozenRiver;
        this.volcano = volcano;
        this.snowSettings = snowSettings;
        this.decorationSettings = decorationSettings;
        this.carverSettings = carverSettings;
        this.structureSettings = structureSettings;
        this.biomes = biomes;
    }

    /** Resolved on use: references may be unbound while the preset is decoded, and each server sets its own pools. */
    private Palette palette() {
        var landscapes = RealisticBiomes.all();
        Palette current = palette;
        if (current != null && current.landscapes == landscapes) return current;
        Map<ResourceLocation, Holder<Biome>> surface = new LinkedHashMap<>();
        for (RealisticBiome landscape : landscapes) {
            surface.computeIfAbsent(landscape.biome(), id -> holder(id)
                    .orElseThrow(() -> new IllegalStateException(landscape + " needs the missing biome " + id)));
        }
        return palette = new Palette(landscapes, surface,
                RealisticBiomes.caves().stream().map(this::holder).flatMap(java.util.Optional::stream).toList());
    }

    private java.util.Optional<Holder<Biome>> holder(ResourceLocation id) {
        return biomes.get(ResourceKey.create(Registries.BIOME, id)).map(Function.identity());
    }

    public SnowSettings snowSettings() { return snowSettings; }
    public DecorationSettings decorationSettings() { return decorationSettings; }
    public CarverSettings carverSettings() { return carverSettings; }
    public StructureSettings structureSettings() { return structureSettings; }

    @Override
    protected Codec<? extends BiomeSource> codec() { return CODEC; }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        var carriers = palette().surface;
        // Vanilla order first: it decides the feature order, and with it every feature seed.
        var available = delegate.possibleBiomes().stream().filter(holder -> isCaveBiome(holder)
                || holder.unwrapKey().map(key -> carriers.containsKey(key.location())).orElse(false));
        return Stream.of(available, carriers.values().stream(), palette().caves.stream(), fixedBiomes().stream())
                .flatMap(Function.identity()).distinct();
    }

    /** Biomes of the preset itself, which generate whatever the pools hold. */
    public java.util.List<Holder<Biome>> fixedBiomes() { return java.util.List.of(river, frozenRiver, volcano); }

    /** Lets cave biomes of other mods share the lush and dripstone regions; the deep dark stays whole. */
    private Holder<Biome> modCave(TerrainNoise world, Holder<Biome> base, int x, int z) {
        var caves = palette().caves;
        if (caves.isEmpty() || base.is(Biomes.DEEP_DARK)) return base;
        float value = world.simplexInstance(2).noise2f(x / 350f + 733f, z / 350f - 419f) * 0.7f + 0.5f;
        int index = (int) (Math.max(0f, Math.min(0.9999f, value)) * (caves.size() + 1));
        return index == caves.size() ? base : caves.get(index);
    }

    private static boolean isCaveBiome(Holder<Biome> biome) {
        return (biome.is(Biomes.DEEP_DARK) || biome.is(Biomes.LUSH_CAVES) || biome.is(Biomes.DRIPSTONE_CAVES))
                && RealisticBiomes.excluded().stream().noneMatch(biome::is);
    }

    /**
     * Two-dimensional layout view used to place structures. RTGC picks stronghold sites from its layout alone;
     * building blended terrain for the 400,000 lookups of a new world would stall its creation.
     */
    private final BiomeSource layoutView = new BiomeSource() {
        @Override
        protected Codec<? extends BiomeSource> codec() { return CODEC; }
        @Override
        protected Stream<Holder<Biome>> collectPossibleBiomes() { return RtgBiomeSource.this.possibleBiomes().stream(); }
        @Override
        public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
            return palette().surface.get(terrain(sampler).layout().profileAt(QuartPos.toBlock(x), QuartPos.toBlock(z)).biome());
        }
    };

    @Override
    public Pair<BlockPos, Holder<Biome>> findBiomeHorizontal(int x, int y, int z, int radius, int increment,
                                                          Predicate<Holder<Biome>> predicate, RandomSource random,
                                                          boolean findClosest, Climate.Sampler sampler) {
        return layoutView.findBiomeHorizontal(x, y, z, radius, increment, predicate, random, findClosest, sampler);
    }

    /** Called before a chunk's biomes are filled; null outside RTGM's noise settings. */
    public void bindTerrain(TerrainNoise terrain) { boundTerrain = terrain; }

    private TerrainNoise terrain(Climate.Sampler sampler) {
        // The sampler comes first: only it is certain to belong to the queried world.
        TerrainNoise terrain = TerrainAccess.of(sampler);
        if (terrain == null) terrain = boundTerrain;
        if (terrain != null) return terrain;
        throw new IllegalStateException("RTGM biome source requires seeded RTGM climate ridges");
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        TerrainNoise world = terrain(sampler);
        int blockX = QuartPos.toBlock(x);
        int blockY = QuartPos.toBlock(y);
        int blockZ = QuartPos.toBlock(z);
        var point = new DensityFunction.SinglePointContext(blockX, blockY, blockZ);
        double depth = sampler.depth().compute(point);
        // Modern cave biomes remain three-dimensional below the RTGC terrain.
        if (depth > 0.15) {
            Holder<Biome> base = delegate.getNoiseBiome(x, y, z, sampler);
            if (isCaveBiome(base)) return modCave(world, base, blockX, blockZ);
        }
        var columns = world.columns(blockX, blockZ);
        var volcanoColumn = columns.volcano(blockX, blockZ);
        if (volcanoColumn != null && volcanoColumn.ashDepth() > 0) return volcano;
        RealisticBiome profile = columns.quartBiome(blockX, blockZ);
        if (columns.riverBed(blockX, blockZ)) {
            return profile.temperature() < 0.15f ? frozenRiver : river;
        }
        return palette().surface.get(profile.biome());
    }
}
