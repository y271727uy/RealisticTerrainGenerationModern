package rtgm.y271727uy.worldgen.compat;

import com.mojang.logging.LogUtils;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.FeatureSorter;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import org.slf4j.Logger;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.RtgBiomeSource;
import rtgm.y271727uy.worldgen.biome.Climate;
import rtgm.y271727uy.worldgen.biome.Placement;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.RealisticBiomes;

/**
 * Fits the biome pools to the biomes that really exist. Biomes come from data packs, so they are only known once a
 * server has loaded its registries; this runs right after that and before the first level is created.
 */
public final class WorldPalette {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String FILE = "rtgm_biomes.json";
    private static final Set<ResourceKey<Biome>> VANILLA_CAVES = Set.of(Biomes.DEEP_DARK, Biomes.DRIPSTONE_CAVES, Biomes.LUSH_CAVES);

    private WorldPalette() {}

    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        var server = event.getServer();
        var stems = server.registryAccess().registryOrThrow(Registries.LEVEL_STEM);
        if (!RealisticBiomes.MODERN_PALETTE
                || stems.stream().noneMatch(stem -> stem.generator().getBiomeSource() instanceof RtgBiomeSource)) return;
        var biomes = server.registryAccess().registryOrThrow(Registries.BIOME);
        RealisticBiomes.restoreBuiltIn(biomes::containsKey);
        Path file = server.getWorldPath(LevelResource.ROOT).resolve("data").resolve(FILE);
        var fixed = stems.stream().map(stem -> stem.generator().getBiomeSource()).filter(RtgBiomeSource.class::isInstance)
                .flatMap(source -> ((RtgBiomeSource) source).fixedBiomes().stream()).distinct().toList();
        var written = new ArrayList<RealisticBiome>();
        for (var climate : Climate.values()) for (var placement : Placement.values()) written.addAll(RealisticBiomes.pool(climate, placement));
        var saved = SavedPalette.read(file);
        boolean created = saved == null;
        if (created) {
            if (server.getWorldData().overworldData().isInitialized()) {
                LOGGER.warn("This existing world has no {}; its biome pools are chosen again, which can leave seams at the edge of explored land", FILE);
            }
            saved = discover(server, biomes, fixed, true);
            saved.write(file);
        }
        install(biomes, saved, fixed);
        ModSurfaceRules.prepare(server.registryAccess());
        if (created) {
            LOGGER.info("RTGM added {} biomes and {} cave biomes from other mods and data packs", saved.reliefs().size(), saved.caves().size());
        } else {
            reportChanges(server, biomes, saved, fixed, written);
        }
    }

    public static void onServerStopped(ServerStoppedEvent event) { ModSurfaceRules.clear(); }

    private static SavedPalette discover(MinecraftServer server, Registry<Biome> biomes, List<Holder<Biome>> fixed, boolean report) {
        var overrides = LandscapeOverride.load(server.getResourceManager());
        overrides.keySet().stream().filter(id -> !biomes.containsKey(id))
                .forEach(id -> LOGGER.debug("Landscape for the absent biome {} is unused", id));
        var excluded = new TreeSet<ResourceLocation>();
        for (var holder : (Iterable<Holder.Reference<Biome>>) biomes.holders()::iterator) {
            var override = overrides.get(holder.key().location());
            if (holder.is(BiomeClassifier.EXCLUDE) || override != null && !override.enabled()) excluded.add(holder.key().location());
        }
        var listed = TerraBlenderBridge.overworldBiomes(biomes);
        var pools = new EnumMap<Climate, Map<Placement, List<ResourceLocation>>>(Climate.class);
        var carried = new HashSet<ResourceLocation>();
        for (var biome : RealisticBiomes.all()) carried.add(biome.biome());
        for (var climate : Climate.values()) for (var placement : Placement.values()) {
            // An override replaces the built-in landscapes of its biome.
            var ids = new ArrayList<>(RealisticBiomes.pool(climate, placement).stream()
                    .filter(biome -> !overrides.containsKey(biome.biome()) && !excluded.contains(biome.biome())).map(RealisticBiome::id).toList());
            pools.computeIfAbsent(climate, key -> new EnumMap<>(Placement.class)).put(placement, ids);
        }
        var candidates = new ArrayList<Holder<Biome>>();
        var caves = new ArrayList<ResourceLocation>();
        for (var holder : (Iterable<Holder.Reference<Biome>>) biomes.holders()
                .sorted(Comparator.comparing(biome -> biome.key().location()))::iterator) {
            var id = holder.key().location();
            var override = overrides.get(id);
            if (excluded.contains(id)) continue;
            if (override == null && (carried.contains(id) || !BiomeClassifier.belongsToOverworld(holder, listed.contains(holder.key())))) continue;
            if (id.getNamespace().equals(RTGMod.MOD_ID) || VANILLA_CAVES.contains(holder.key())) continue;
            candidates.add(holder);
        }
        var reliefs = new TreeMap<ResourceLocation, Relief>();
        for (var holder : withoutFeatureCycles(biomes, candidates, fixed, excluded, report)) {
            var id = holder.unwrapKey().orElseThrow().location();
            var override = overrides.get(id);
            if (BiomeClassifier.cave(holder) && (override == null || override.relief().isEmpty())) {
                caves.add(id);
                continue;
            }
            var guess = BiomeClassifier.classify(holder);
            var climate = override == null ? guess.climate() : override.climate().orElse(guess.climate());
            var placement = override == null ? guess.placement() : override.placement().orElse(guess.placement());
            var relief = override == null ? guess.relief() : override.relief().orElse(guess.relief());
            pools.get(climate).get(placement).add(AutoLandscape.id(id));
            reliefs.put(id, relief);
            LOGGER.debug("Landscape of {}: climate {}, placement {}, terrain {}", id, climate, placement, relief);
        }
        pools.values().forEach(placements -> placements.values().removeIf(List::isEmpty));
        pools.forEach((climate, placements) -> placements.computeIfAbsent(Placement.CORE,
                key -> List.of(RealisticBiomes.fallback(climate).id())));
        return new SavedPalette(pools, reliefs, caves, List.copyOf(excluded));
    }

    private static void install(Registry<Biome> biomes, SavedPalette saved, List<Holder<Biome>> fixed) {
        var excluded = new HashSet<>(saved.excluded());
        var landscapes = new LinkedHashMap<ResourceLocation, RealisticBiome>();
        for (var biome : RealisticBiomes.all()) if (!excluded.contains(biome.biome())) landscapes.put(biome.id(), biome);
        var present = new ArrayList<Holder<Biome>>();
        for (var id : new TreeSet<>(saved.reliefs().keySet())) {
            biomes.getHolder(ResourceKey.create(Registries.BIOME, id)).ifPresent(present::add);
        }
        for (var id : saved.caves()) biomes.getHolder(ResourceKey.create(Registries.BIOME, id)).ifPresent(present::add);
        var usable = new HashSet<ResourceLocation>();
        // A mod update can introduce a conflict into an existing world, so this is checked again.
        for (var holder : withoutFeatureCycles(biomes, present, fixed, excluded, true)) {
            var id = holder.unwrapKey().orElseThrow().location();
            usable.add(id);
            var relief = saved.reliefs().get(id);
            if (relief == null) continue;
            var landscape = new AutoLandscape(id, holder.value().getBaseTemperature(), holder.value().hasPrecipitation(), relief);
            // An override also replaces the default seas and beaches, which are in no pool.
            landscapes.values().removeIf(biome -> biome.biome().equals(id));
            landscapes.put(landscape.id(), landscape);
        }
        var pools = SavedPalette.resolve(saved.pools(), landscapes::get, climate -> spareLand(climate, saved, landscapes, excluded));
        // The layout uses COLD_OCEAN only for kelp patches, so it cannot stand in for the open sea.
        boolean sea = landscapes.values().stream().anyMatch(biome -> biome.ocean() && biome != RealisticBiomes.COLD_OCEAN && !(biome instanceof AutoLandscape))
                || pools.values().stream().anyMatch(placements -> !placements.getOrDefault(Placement.OCEAN, List.of()).isEmpty()
                        || !placements.getOrDefault(Placement.DEEP_OCEAN, List.of()).isEmpty());
        if (!sea) restore(RealisticBiomes.temperateOcean(), landscapes, excluded);
        RealisticBiomes.install(List.copyOf(landscapes.values()), pools, saved.caves().stream().filter(usable::contains).toList(), excluded);
    }

    /** Land for a pool that has none of its own left: the climate's default, else core land of the nearest climate. */
    static RealisticBiome spareLand(Climate climate, SavedPalette saved, Map<ResourceLocation, RealisticBiome> landscapes, Set<ResourceLocation> excluded) {
        var own = RealisticBiomes.fallback(climate);
        if (landscapes.containsKey(own.id())) return own;
        var nearest = java.util.Arrays.stream(Climate.values())
                .sorted(Comparator.comparingInt(other -> Math.abs(other.ordinal() - climate.ordinal()))).toList();
        for (var other : nearest) {
            for (var id : saved.pools().getOrDefault(other, Map.of()).getOrDefault(Placement.CORE, List.of())) {
                if (landscapes.containsKey(id)) return landscapes.get(id);
            }
        }
        restore(own, landscapes, excluded);
        return own;
    }

    private static void restore(RealisticBiome biome, Map<ResourceLocation, RealisticBiome> landscapes, Set<ResourceLocation> excluded) {
        LOGGER.warn("Keeping {} although it is excluded: nothing else can take its place", biome.biome());
        landscapes.put(biome.id(), biome);
        excluded.remove(biome.biome());
    }

    /** Vanilla refuses to generate when two biomes list the same features in opposite order; leave such biomes out. */
    static List<Holder<Biome>> withoutFeatureCycles(Registry<Biome> biomes, Collection<Holder<Biome>> candidates,
                                                            List<Holder<Biome>> fixed, Set<ResourceLocation> excluded, boolean report) {
        var accepted = new ArrayList<Holder<Biome>>();
        for (var biome : RealisticBiomes.all()) {
            if (!excluded.contains(biome.biome())) biomes.getHolder(ResourceKey.create(Registries.BIOME, biome.biome())).ifPresent(accepted::add);
        }
        for (var key : VANILLA_CAVES) if (!excluded.contains(key.location())) biomes.getHolder(key).ifPresent(accepted::add);
        accepted.addAll(fixed);
        int builtIn = accepted.size();
        accepted.addAll(candidates);
        if (!hasFeatureCycle(accepted)) return List.copyOf(candidates);
        accepted.subList(builtIn, accepted.size()).clear();
        if (hasFeatureCycle(accepted)) {
            if (report) LOGGER.error("The built-in biomes already have conflicting feature orders, probably from a mod that edits them");
            return List.copyOf(candidates);
        }
        for (var candidate : candidates) {
            accepted.add(candidate);
            if (!hasFeatureCycle(accepted)) continue;
            accepted.remove(accepted.size() - 1);
            if (report) LOGGER.warn("Leaving out {}: its feature order conflicts with other biomes and would stop world generation",
                    candidate.unwrapKey().orElseThrow().location());
        }
        return List.copyOf(accepted.subList(builtIn, accepted.size()));
    }

    private static boolean hasFeatureCycle(List<Holder<Biome>> biomes) {
        try {
            FeatureSorter.buildFeaturesPerStep(biomes.stream().distinct().toList(), biome -> biome.value().getGenerationSettings().features(), false);
            return false;
        } catch (IllegalStateException cycle) {
            return true;
        }
    }

    private static void reportChanges(MinecraftServer server, Registry<Biome> biomes, SavedPalette saved,
                                      List<Holder<Biome>> fixed, List<RealisticBiome> written) {
        var known = new HashSet<ResourceLocation>();
        saved.pools().values().forEach(placements -> placements.values().forEach(known::addAll));
        var current = new HashSet<ResourceLocation>();
        for (var biome : RealisticBiomes.all()) current.add(biome.id());
        var gone = known.stream().filter(id -> !current.contains(id)).sorted().toList();
        if (!gone.isEmpty()) LOGGER.warn("Biomes of this world are missing and were filled with others: {}", gone);
        var found = discover(server, biomes, fixed, false);
        var fresh = new TreeSet<ResourceLocation>(found.reliefs().keySet());
        for (var biome : written) if (!known.contains(biome.id()) && !found.excluded().contains(biome.biome())) fresh.add(biome.biome());
        fresh.removeIf(id -> saved.reliefs().containsKey(id) || saved.excluded().contains(id));
        if (!fresh.isEmpty()) LOGGER.info("New biomes stay out of this existing world to keep its terrain: {}. "
                + "Deleting data/{} adds them, but leaves seams at the edge of explored land.", fresh, FILE);
    }
}
