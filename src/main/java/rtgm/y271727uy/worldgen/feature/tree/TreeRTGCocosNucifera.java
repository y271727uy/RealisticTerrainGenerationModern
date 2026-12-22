package rtgm.y271727uy.worldgen.feature.tree;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

import net.minecraft.world.level.block.LeavesBlock;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;



import java.util.Random;


/**
 * Cocos Nucifera (Coconut Palm)
 */
public class TreeRTGCocosNucifera extends TreeRTG {

    private static final int leavesLength = 133;
    private static final int[] leaves = new int[]{
        1, 0, 0,
        2, 0, 0,
        3, -1, 0,
        3, -2, 0,
        -1, 0, 0,
        -2, 0, 0,
        -3, -1, 0,
        -3, -2, 0,
        0, 0, 1,
        0, 0, 2,
        0, -1, 3,
        0, -2, 3,
        0, 0, -1,
        0, 0, -2,
        0, -1, -3,
        0, -2, -3,
        0, 1, 0,
        1, 1, 1,
        -1, 1, -1,
        -1, 1, 1,
        1, 1, -1,
        1, 2, 0,
        -1, 2, 0,
        0, 2, 1,
        0, 2, -1,
        2, 3, 0,
        3, 3, 0,
        4, 2, 0,
        -2, 3, 0,
        -3, 3, 0,
        -4, 2, 0,
        0, 3, 2,
        0, 3, 3,
        0, 2, 4,
        0, 3, -2,
        0, 3, -3,
        0, 2, -4,
        2, 2, -2,
        -2, 2, 2,
        -2, 2, -2,
        2, 2, 2,
        3, 2, -3,
        -3, 2, 3,
        -3, 2, -3,
        3, 2, 3
    };
    private static final int cocoasLength = 16;
    private static final int[] cocoas = new int[]{
        2, 0, -2, 1,
        1, 1, -2, 0,
        0, 0, -2, -1,
        3, -1, -2, 0
    };

    /** decay
     * <b>Cocos Nucifera (Coconut Palm)</b><br><br>
     * <u>Relevant variables:</u><br>
     * logBlock, logMeta, leavesBlock, leavesMeta, trunkSize, crownSize, noLeaves<br><br>
     * <u>DecoTree example:</u><br>
     * DecoTree decoTree = new DecoTree(new TreeRTGCocosNucifera());<br>
     * decoTree.setTreeType(DecoTree.TreeType.RTG_TREE);<br>
     * decoTree.setTreeCondition(DecoTree.TreeCondition.NOISE_GREATER_AND_RANDOM_CHANCE);<br>
     * decoTree.setDistribution(new DecoTree.Distribution(100f, 6f, 0.8f));<br>
     * decoTree.setTreeConditionNoise(0f);<br>
     * decoTree.setTreeConditionChance(4);<br>
     * decoTree.setLogBlock(Blocks.LOG);<br>
     * decoTree.logMeta = (byte)3;<br>
     * decoTree.setLeavesBlock(Blocks.LEAVES);<br>
     * decoTree.leavesMeta = (byte)3;<br>
     * decoTree.setMinTrunkSize(7);<br>
     * decoTree.setMaxTrunkSize(8);<br>
     * decoTree.setMinCrownSize(7);<br>
     * decoTree.setMaxCrownSize(10);<br>
     * decoTree.setNoLeaves(false);<br>
     * this.addDeco(decoTree);
     */
    public TreeRTGCocosNucifera() {

        super();

        this.setLogBlock(Blocks.JUNGLE_LOG.defaultBlockState());
        this.setLeavesBlock(Blocks.JUNGLE_LEAVES.defaultBlockState());
        this.trunkSize = 8;
        this.crownSize = 7;
    }

    @Override
    public boolean generate(FeatureWorld world, Random rand, BlockPos pos) {

        if (pos.getY() < world.minY() + 1 || pos.getY() + trunkSize + crownSize + 4 >= world.maxY()) return false;
        if (!validPalmGround(world, pos)) {
            return false;
        }

        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();

        SkylightTracker lightTracker = new SkylightTracker(this.furthestLikelyExtension(),pos,world);
        
        // these leaves can't be decayable
        leavesBlock = leavesBlock.setValue(LeavesBlock.PERSISTENT, true);
        
        BlockState trunkLog = getTrunkLog(world);

        double horDir = getRandomDir(rand);
        float verDir = 0.3f + rand.nextFloat() * 0.4f;
        float length = (float) (this.trunkSize + this.crownSize);
        float posX = (float) x;
        float posY = (float) y;
        float posZ = (float) z;
        float c = 0f;
        float loss = 0f;

        if (verDir < 0f) {
            verDir = -verDir;
        }

        float velY = 1f - verDir;

        if (verDir > 1f) {
            verDir = 1f - (verDir - 1f);
        }

        float velX = (float) Math.cos(horDir * Math.PI / 180D) * verDir;
        float velZ = (float) Math.sin(horDir * Math.PI / 180D) * verDir;

        while (c < length) {

            this.placeLogBlock(world, new BlockPos((int) posX, (int) posY, (int) posZ), trunkLog, this.generateFlag, lightTracker);

            if (c < length - 3) {
                loss = Math.abs(velX) + Math.abs(velZ);
                posX += velX *= 0.9f;
                posZ += velZ *= 0.9f;
                loss = loss - (Math.abs(velX) + Math.abs(velZ));
                posY += velY += loss;
            }
            else {
                posY += velY;
            }

            c += 1f;
        }

        x = (int) posX;
        y = (int) posY - 1;
        z = (int) posZ;

        if (!this.noLeaves) {

            for (int j = 0; j < leavesLength; j += 3) {
                this.placeLeavesBlock(world, new BlockPos(x + leaves[j], y + leaves[j + 1], z + leaves[j + 2]), this.leavesBlock, this.generateFlag, lightTracker);
            }
        }

        for (int k = 0; k < cocoasLength; k += 4) {
            if (rand.nextInt(20) == 0) {
                //TODO: cocoas[k + 0] + 8 (meta)
                world.setBlockState(new BlockPos(x + cocoas[k + 1], y + cocoas[k + 2], z + cocoas[k + 3]), Blocks.COCOA.defaultBlockState(), this.generateFlag);
            }
        }

        return true;
    }

    private boolean validPalmGround(FeatureWorld world, BlockPos pos) {
        var ground = world.getBlockState(pos.below());
        return FeatureWorld.soil(ground) || ground.is(Blocks.SAND);
    }

    public double getRandomDir(Random rand) {

        switch (rand.nextInt(4)) {
            case 0:
                return -180D;
            case 1:
                return -90D;
            case 2:
                return 0D;
            case 3:
                return 90D;
        }
        return 0D;
    }
    
    public int furthestLikelyExtension() {
		return (int)((crownSize + trunkSize)*0.3);
    	
    }
}
