package rtgm.y271727uy.worldgen.compat;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.resources.ResourceLocation;
import rtgm.y271727uy.worldgen.biome.Climate;
import rtgm.y271727uy.worldgen.biome.Placement;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;

/**
 * The biome pools a world was created with. Pool sizes decide which biome every coordinate receives, so an existing
 * world keeps its pools when mods come and go; the slot of a missing biome is filled without moving the others.
 *
 * @param pools   landscape ids in selection order
 * @param reliefs terrain of the automatically added biomes
 * @param caves   underground biomes of other mods
 * @param excluded biomes a data pack removed when the world was created
 */
public record SavedPalette(Map<Climate, Map<Placement, List<ResourceLocation>>> pools,
                           Map<ResourceLocation, Relief> reliefs, List<ResourceLocation> caves,
                           List<ResourceLocation> excluded) {
    private static final Codec<SavedPalette> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(LandscapeOverride.named(Climate.class), Codec.unboundedMap(LandscapeOverride.named(Placement.class),
                    ResourceLocation.CODEC.listOf())).fieldOf("pools").forGetter(SavedPalette::pools),
            Codec.unboundedMap(ResourceLocation.CODEC, LandscapeOverride.named(Relief.class)).fieldOf("automatic").forGetter(SavedPalette::reliefs),
            ResourceLocation.CODEC.listOf().fieldOf("caves").forGetter(SavedPalette::caves),
            ResourceLocation.CODEC.listOf().optionalFieldOf("excluded", List.of()).forGetter(SavedPalette::excluded)
    ).apply(instance, SavedPalette::new));

    /** Returns null for a world without a usable file. */
    static SavedPalette read(Path file) {
        if (!Files.exists(file)) return null;
        try (var reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            return CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader)).getOrThrow(false, error -> {});
        } catch (Exception broken) {
            var backup = file.resolveSibling(file.getFileName() + ".broken");
            LogUtils.getLogger().error("Cannot read {}; moving it to {} and choosing the biome pools again", file, backup, broken);
            try {
                Files.move(file, backup, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException blocked) {
                LogUtils.getLogger().error("Cannot move {}", file, blocked);
            }
            return null;
        }
    }

    void write(Path file) {
        try {
            Files.createDirectories(file.getParent());
            var json = CODEC.encodeStart(JsonOps.INSTANCE, this).getOrThrow(false, error -> {});
            var temporary = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(temporary, new GsonBuilder().setPrettyPrinting().create().toJson(json), StandardCharsets.UTF_8);
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception failed) {
            LogUtils.getLogger().error("Cannot save {}; changing mods later may move this world's biomes", file, failed);
        }
    }

    /** Looks up every slot; a slot without its biome takes a neighbour from the same pool, else the climate's default. */
    public static Map<Climate, Map<Placement, List<RealisticBiome>>> resolve(
            Map<Climate, Map<Placement, List<ResourceLocation>>> pools, Function<ResourceLocation, RealisticBiome> landscapes,
            Function<Climate, RealisticBiome> defaults) {
        var result = new EnumMap<Climate, Map<Placement, List<RealisticBiome>>>(Climate.class);
        pools.forEach((climate, placements) -> placements.forEach((placement, ids) -> {
            var present = ids.stream().map(landscapes).filter(java.util.Objects::nonNull).toList();
            // An empty sea or coast pool already falls back to the vanilla one; land needs a member per slot.
            boolean optional = placement == Placement.OCEAN || placement == Placement.DEEP_OCEAN || placement == Placement.COAST;
            var members = new ArrayList<RealisticBiome>();
            for (int slot = 0; slot < ids.size(); slot++) {
                var biome = landscapes.apply(ids.get(slot));
                if (biome == null) biome = !present.isEmpty() ? present.get(slot % present.size())
                        : optional ? null : defaults.apply(climate);
                if (biome != null) members.add(biome);
            }
            result.computeIfAbsent(climate, key -> new EnumMap<>(Placement.class)).put(placement, members);
        }));
        return result;
    }
}
