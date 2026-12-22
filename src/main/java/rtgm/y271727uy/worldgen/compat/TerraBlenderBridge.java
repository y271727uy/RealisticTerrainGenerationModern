package rtgm.y271727uy.worldgen.compat;

import com.mojang.datafixers.util.Pair;
import com.mojang.logging.LogUtils;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.SurfaceRules;
import net.minecraftforge.fml.ModList;

/** What TerraBlender mods register in code. Reflection keeps TerraBlender optional at compile time as well. */
@SuppressWarnings({"unchecked", "rawtypes"})
final class TerraBlenderBridge {
    private TerraBlenderBridge() {}

    /** TerraBlender itself applies these only to multi-noise worlds, which RTGM's are not. */
    static SurfaceRules.RuleSource surfaceRules(SurfaceRules.RuleSource fallback) {
        if (!ModList.get().isLoaded("terrablender")) return fallback;
        try {
            var category = (Class<? extends Enum>) Class.forName("terrablender.api.SurfaceRuleManager$RuleCategory");
            return (SurfaceRules.RuleSource) Class.forName("terrablender.api.SurfaceRuleManager")
                    .getMethod("getNamespacedRules", category, SurfaceRules.RuleSource.class)
                    .invoke(null, Enum.valueOf(category, "OVERWORLD"), fallback);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException changed) {
            LogUtils.getLogger().warn("Cannot read TerraBlender's surface rules; its biomes get the default surface", changed);
            return fallback;
        }
    }

    /** Overworld biomes, including those whose mod forgot the is_overworld tag. */
    static Set<ResourceKey<Biome>> overworldBiomes(Registry<Biome> biomes) {
        var result = new HashSet<ResourceKey<Biome>>();
        if (!ModList.get().isLoaded("terrablender")) return result;
        try {
            var type = (Class<? extends Enum>) Class.forName("terrablender.api.RegionType");
            var regions = (List<?>) Class.forName("terrablender.api.Regions").getMethod("get", type).invoke(null, Enum.valueOf(type, "OVERWORLD"));
            var addBiomes = Class.forName("terrablender.api.Region").getMethod("addBiomes", Registry.class, Consumer.class);
            Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> collect = entry -> result.add(entry.getSecond());
            for (var region : regions) addBiomes.invoke(region, biomes, collect);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException changed) {
            LogUtils.getLogger().warn("Cannot read TerraBlender's regions; only tagged biomes are added", changed);
        }
        return result;
    }
}
