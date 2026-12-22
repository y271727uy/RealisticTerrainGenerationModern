package rtgm.y271727uy.worldgen.compat;

import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.SurfaceRuleData;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.SurfaceRules;

/** Surface rules of the installed mods and data packs, which target the normal overworld rather than RTGM's settings. */
public final class ModSurfaceRules {
    private static final SurfaceRules.RuleSource VANILLA = SurfaceRuleData.overworld();
    private static volatile Rules active;

    /** {@code shared} serves unchanged settings; {@code result} belongs to {@code own}. */
    private record Rules(SurfaceRules.RuleSource shared, SurfaceRules.RuleSource own, SurfaceRules.RuleSource result) {}

    private ModSurfaceRules() {}

    static void prepare(RegistryAccess registries) {
        active = null;
        var normal = registries.registryOrThrow(Registries.NOISE_SETTINGS).getOrThrow(NoiseGeneratorSettings.OVERWORLD);
        active = new Rules(TerraBlenderBridge.surfaceRules(normal.surfaceRule()), null, null);
    }

    static void clear() { active = null; }

    /** The rules to run in an RTGM world with these settings; a pack that changed RTGM's own rules keeps them. */
    public static SurfaceRules.RuleSource orElse(SurfaceRules.RuleSource own) {
        Rules rules = active;
        if (rules == null) return own;
        if (rules.own != own) {
            rules = new Rules(rules.shared, own, own.equals(VANILLA) ? rules.shared : TerraBlenderBridge.surfaceRules(own));
            active = rules;
        }
        return rules.result;
    }
}
