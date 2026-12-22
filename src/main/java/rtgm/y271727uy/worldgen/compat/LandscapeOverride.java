package rtgm.y271727uy.worldgen.compat;

import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import rtgm.y271727uy.worldgen.biome.Climate;
import rtgm.y271727uy.worldgen.biome.Placement;

/** Data pack answer to a wrong guess: {@code data/<namespace>/rtgm_landscapes/<biome path>.json}. Every field is optional. */
public record LandscapeOverride(boolean enabled, Optional<Climate> climate, Optional<Placement> placement, Optional<Relief> relief) {
    private static final String FOLDER = "rtgm_landscapes";
    public static final Codec<LandscapeOverride> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("enabled", true).forGetter(LandscapeOverride::enabled),
            named(Climate.class).optionalFieldOf("climate").forGetter(LandscapeOverride::climate),
            named(Placement.class).optionalFieldOf("placement").forGetter(LandscapeOverride::placement),
            named(Relief.class).optionalFieldOf("terrain").forGetter(LandscapeOverride::relief)
    ).apply(instance, LandscapeOverride::new));

    static <E extends Enum<E>> Codec<E> named(Class<E> type) {
        return Codec.STRING.comapFlatMap(name -> {
            try {
                return DataResult.success(Enum.valueOf(type, name.toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException unknown) {
                return DataResult.error(() -> "Unknown " + type.getSimpleName().toLowerCase(Locale.ROOT) + " '" + name + "'");
            }
        }, value -> value.name().toLowerCase(Locale.ROOT));
    }

    static Map<ResourceLocation, LandscapeOverride> load(ResourceManager resources) {
        var result = new HashMap<ResourceLocation, LandscapeOverride>();
        resources.listResources(FOLDER, file -> file.getPath().endsWith(".json")).forEach((file, resource) -> {
            var biome = new ResourceLocation(file.getNamespace(),
                    file.getPath().substring(FOLDER.length() + 1, file.getPath().length() - ".json".length()));
            try (var reader = resource.openAsReader()) {
                CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader))
                        .resultOrPartial(error -> LogUtils.getLogger().error("Ignoring landscape {}: {}", file, error))
                        .ifPresent(value -> result.put(biome, value));
            } catch (Exception broken) {
                LogUtils.getLogger().error("Ignoring unreadable landscape {}", file, broken);
            }
        });
        return result;
    }
}
