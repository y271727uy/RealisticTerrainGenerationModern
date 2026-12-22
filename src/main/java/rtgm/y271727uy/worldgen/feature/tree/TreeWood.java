package rtgm.y271727uy.worldgen.feature.tree;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Log, foliage and bark of one tree. Biomes O' Plenty blocks are looked up by name; types that the modern mod
 * no longer has, and worlds without it, use the vanilla block given beside the name.
 */
public record TreeWood(BlockState log, BlockState leaves, BlockState branches) {
    public static final TreeWood OAK = vanilla(Blocks.OAK_LOG, Blocks.OAK_LEAVES, Blocks.OAK_WOOD);
    public static final TreeWood BIRCH = vanilla(Blocks.BIRCH_LOG, Blocks.BIRCH_LEAVES, Blocks.BIRCH_WOOD);
    public static final TreeWood SPRUCE = vanilla(Blocks.SPRUCE_LOG, Blocks.SPRUCE_LEAVES, Blocks.SPRUCE_WOOD);
    public static final TreeWood JUNGLE = vanilla(Blocks.JUNGLE_LOG, Blocks.JUNGLE_LEAVES, Blocks.JUNGLE_WOOD);
    public static final TreeWood DARK_OAK = vanilla(Blocks.DARK_OAK_LOG, Blocks.DARK_OAK_LEAVES, Blocks.DARK_OAK_WOOD);
    public static final TreeWood CHERRY = vanilla(Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES, Blocks.CHERRY_WOOD);
    public static final TreeWood MANGROVE = vanilla(Blocks.MANGROVE_LOG, Blocks.MANGROVE_LEAVES, Blocks.MANGROVE_WOOD);
    public static final TreeWood FIR = optional("fir", SPRUCE);
    public static final TreeWood REDWOOD = optional("redwood", SPRUCE);
    public static final TreeWood WILLOW = optional("willow", OAK);
    public static final TreeWood PALM = optional("palm", JUNGLE);
    public static final TreeWood MAGIC = optional("magic", BIRCH);
    public static final TreeWood JACARANDA = optional("jacaranda", CHERRY);
    public static final TreeWood UMBRAN = optional("umbran", DARK_OAK);
    public static final TreeWood DEAD = optional("dead", OAK);
    public static final TreeWood YELLOW_AUTUMN = BIRCH.withLeaves(block("yellow_autumn_leaves", Blocks.BIRCH_LEAVES));
    public static final TreeWood ORANGE_AUTUMN = DARK_OAK.withLeaves(block("orange_autumn_leaves", Blocks.DARK_OAK_LEAVES));
    public static final TreeWood MAPLE = OAK.withLeaves(block("maple_leaves", Blocks.OAK_LEAVES));

    public TreeWood withLeaves(BlockState foliage) { return new TreeWood(log, foliage, branches); }

    void applyTo(TreeRTG tree) {
        tree.setLogBlock(log);
        tree.setLeavesBlock(leaves);
        tree.setBranchBlock(branches);
    }

    public static BlockState block(String path, Block fallback) {
        return BuiltInRegistries.BLOCK.getOptional(new ResourceLocation("biomesoplenty", path))
                .orElse(fallback).defaultBlockState();
    }

    private static TreeWood vanilla(Block log, Block leaves, Block branches) {
        return new TreeWood(log.defaultBlockState(), leaves.defaultBlockState(), branches.defaultBlockState());
    }

    private static TreeWood optional(String name, TreeWood fallback) {
        return new TreeWood(block(name + "_log", fallback.log.getBlock()), block(name + "_leaves", fallback.leaves.getBlock()),
                block(name + "_wood", fallback.branches.getBlock()));
    }
}
