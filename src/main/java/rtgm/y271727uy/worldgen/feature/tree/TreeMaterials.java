package rtgm.y271727uy.worldgen.feature.tree;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public enum TreeMaterials {
    OAK(Blocks.OAK_LOG, Blocks.OAK_LEAVES, Blocks.OAK_WOOD),
    BIRCH(Blocks.BIRCH_LOG, Blocks.BIRCH_LEAVES, Blocks.BIRCH_WOOD),
    SPRUCE(Blocks.SPRUCE_LOG, Blocks.SPRUCE_LEAVES, Blocks.SPRUCE_WOOD),
    ACACIA(Blocks.ACACIA_LOG, Blocks.ACACIA_LEAVES, Blocks.ACACIA_WOOD);

    private final BlockState log, leaves, branches;

    TreeMaterials(Block log, Block leaves, Block branches) {
        this.log = log.defaultBlockState();
        this.leaves = leaves.defaultBlockState();
        this.branches = branches.defaultBlockState();
    }

    public BlockState log() { return log; }
    public BlockState leaves() { return leaves; }
    public TreeWood wood() { return new TreeWood(log, leaves, branches); }

    void applyTo(TreeRTG tree) {
        applyTo(tree, leaves);
    }

    void applyTo(TreeRTG tree, BlockState foliage) {
        tree.setLogBlock(log);
        tree.setLeavesBlock(foliage);
        tree.setBranchBlock(branches);
    }

    public static TreeMaterials forNoise(float noise) {
        if (noise <= -1f) return SPRUCE;
        if (noise < 1f) return OAK;
        return BIRCH;
    }
}
