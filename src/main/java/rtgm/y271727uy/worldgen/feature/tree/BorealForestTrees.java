package rtgm.y271727uy.worldgen.feature.tree;

import java.util.Random;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** The weighted, shared-budget tree set of the RTGC boreal forest. */
public final class BorealForestTrees {
    private static final VariableTree SPRUCE = VariableTree.boreal(TreeMaterials.SPRUCE, TreeMaterials.SPRUCE.leaves());
    private static final VariableTree AUTUMN_BIRCH = VariableTree.boreal(TreeMaterials.BIRCH,
            BuiltInRegistries.BLOCK.getOptional(new ResourceLocation("biomesoplenty", "yellow_autumn_leaves"))
                    .orElse(Blocks.BIRCH_LEAVES).defaultBlockState());
    private static final VariableTree OAK = VariableTree.boreal(TreeMaterials.OAK, TreeMaterials.OAK.leaves());

    private BorealForestTrees() {}

    public static void decorate(FeatureWorld world, TerrainNoise noise, Random random, ChunkPos chunk, boolean village) {
        int originX = chunk.getMinBlockX() + 8;
        int originZ = chunk.getMinBlockZ() + 8;
        float heightNoise = noise.simplexInstance(8).noise2f(originX / 1237f, originZ / 1237f);
        TreeSet.decorate(world, noise, random, chunk, village, 5.5f, (pos, budget) -> {
            double choice = random.nextDouble() * 20;
            VariableTree tree = choice <= 9 ? SPRUCE : choice <= 18 ? AUTUMN_BIRCH : OAK;
            tree.generate(world, random, heightNoise, pos, budget);
        });
    }
}
