package rtgm.y271727uy.worldgen.biome.vanilla;

import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.feature.BoulderDecoration;
import rtgm.y271727uy.worldgen.feature.FallenLogDecoration;
import rtgm.y271727uy.worldgen.feature.ShrubDecoration;
import rtgm.y271727uy.worldgen.feature.tree.TreeMaterials;
import rtgm.y271727uy.worldgen.feature.tree.WindsweptTrees;

/** Shared collection of the Extreme Hills family; each member supplies its own pine batches. */
public abstract class WindsweptBiome extends RealisticBiome {
    protected WindsweptBiome(String id, String biome, float temperature) { super(id, biome, temperature); }

    protected abstract void trees(DecorationContext context, float density);

    @Override
    public final void decorate(DecorationContext context) {
        trees(context, WindsweptTrees.density(context.noise(), context.chunk()));
        var log = context.random().nextBoolean() ? TreeMaterials.OAK : TreeMaterials.SPRUCE;
        FallenLogDecoration.windswept(context.world(), context.random(), context.chunk(), context.village(), log);
        var shrub = context.random().nextBoolean() ? TreeMaterials.OAK : TreeMaterials.SPRUCE;
        ShrubDecoration.decorate(context.world(), context.random(), context.chunk(), context.village(), 3, 110, 2, shrub.log(), shrub.leaves(), true);
        BoulderDecoration.windswept(context.world(), context.random(), context.chunk(), context.village());
    }

    @Override
    public boolean rockyCoast() { return true; }
}
