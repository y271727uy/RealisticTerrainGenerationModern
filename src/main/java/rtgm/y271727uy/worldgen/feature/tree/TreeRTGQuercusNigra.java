package rtgm.y271727uy.worldgen.feature.tree;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** Water oak from RTGC. */
public final class TreeRTGQuercusNigra extends TreeRTG {

    protected BlockState trunkLog;

    private float branchLengthening = 0.05f; // increased length of branches with each block down;
    private float shortestBranch  = 2.1f;

    private float lowestInterbranch = .2f;// 2/3s of the shortest interbranch distance (there's an additional random multiplier)
    private float interbranchLengthing = .2f; // 2/3s of the lengthening of interbranch for each additional branch;
    private float leafyLogFrequency = .2f;
    public TreeRTGQuercusNigra() {

        super();
        this.crownSize = 20;
        this.trunkSize = 5;

    }

    @Override
    public boolean generate(FeatureWorld world, Random rand, BlockPos pos) {
        if (pos.getY() < world.minY() + 1
                || pos.getY() + trunkSize + crownSize + 2 * furthestLikelyExtension() + 3 >= world.maxY()) {
            return false;
        }

        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();

        this.trunkLog = this.getTrunkLog(this.logBlock);

        if (!this.isGroundValid(world, new ArrayList<BlockPos>(Arrays.asList(
            new BlockPos(x + 1, y, z),
            new BlockPos(x - 1, y, z),
            new BlockPos(x, y, z + 1),
            new BlockPos(x, y, z - 1)
        )))) {
            return false;
        }

        SkylightTracker lightTracker = new SkylightTracker(this.furthestLikelyExtension(),pos,world);

        int i;
        for (i = 0; i < trunkSize; i++) {

            this.placeLogBlock(world, new BlockPos(x, y+i, z), this.logBlock, this.generateFlag,lightTracker);
            if (i > 5 && rand.nextInt(7) == 0) {
                int dX = -1 + rand.nextInt(3);
                int dZ = -1 + rand.nextInt(3);

                if (dX == 0 && dZ == 0) {
                    dX = -1 + rand.nextInt(3);
                    dZ = -1 + rand.nextInt(3);
                }

            }
        }

        for (int crownLocation = 0 ; crownLocation < crownSize;crownLocation++) {

            if (!this.placeLogBlock(world, pos.above(crownLocation+trunkSize), this.logBlock, this.generateFlag, lightTracker)) {

                return false;
            };
        }

        buildTrunk(world, rand, x + 1, y, z,lightTracker);
        buildTrunk(world, rand, x - 1, y, z,lightTracker);
        buildTrunk(world, rand, x, y, z + 1,lightTracker);
        buildTrunk(world, rand, x, y, z - 1,lightTracker);

        this.placeLeavesBlock(world, pos.above(crownSize+trunkSize), this.leavesBlock, this.generateFlag,lightTracker);
        this.placeLeavesBlock(world, pos.above(crownSize+trunkSize+1), this.leavesBlock, this.generateFlag,lightTracker);
        this.placeLeavesBlock(world, pos.above(crownSize+trunkSize).east(), this.leavesBlock, this.generateFlag,lightTracker);
        this.placeLeavesBlock(world, pos.above(crownSize+trunkSize).west(), this.leavesBlock, this.generateFlag,lightTracker);
        this.placeLeavesBlock(world, pos.above(crownSize+trunkSize).north(), this.leavesBlock, this.generateFlag,lightTracker);
        this.placeLeavesBlock(world, pos.above(crownSize+trunkSize).south(), this.leavesBlock, this.generateFlag,lightTracker);

        float height = (float)crownSize-1f;

        double topLeafhorizontalDirection = rand.nextFloat()*Math.PI*2.0; // horizontal direction of next branch in radians
        for (int topBranch =0; topBranch <2; topBranch++){

            float ascent = 1.0f + rand.nextFloat()*1.0f;

            float branchLength= this.shortestBranch + this.branchLengthening*((float)crownSize - height);
            BlockPos branchStart = pos.above(trunkSize + (int)height -1 );
            RTGTreeBranch  branch = new RTGTreeBranch(topLeafhorizontalDirection,ascent,branchLength,1,branchStart);

            makeLeafBranch(branch,world,rand,lightTracker);

            topLeafhorizontalDirection += 1.5f + rand.nextFloat();
        }

        double horizontalDirection = rand.nextFloat()*Math.PI*2.0; // horizontal direction of next branch in radians
        int placedBranches = 0;
        while (height >0) { // top down

            float ascent = height/(float)crownSize + rand.nextFloat()*0.3f;

            float branchLength= this.shortestBranch + this.branchLengthening*((float)crownSize - height);
            BlockPos branchStart = pos.above(trunkSize + (int)height - 1);
            RTGTreeBranch  branch = new RTGTreeBranch(horizontalDirection,ascent,branchLength,0,branchStart);

            makeLogBranch(branch,world,rand,lightTracker);

            horizontalDirection += 1.5f + rand.nextFloat();
            if (horizontalDirection > Math.PI*2.0) horizontalDirection -= Math.PI*2.0;

            float branchDrop= this.lowestInterbranch + this.interbranchLengthing*((float)placedBranches);
            height -= (branchDrop)*(1f + rand.nextFloat());
            placedBranches ++;

        }

        return true;
    }

    public float estimatedSize() {

        float branchLength= this.shortestBranch + this.branchLengthening*((float)crownSize)*1.1f; // came out a bit sparse
        branchLength *= 1.1;// leaf branches
        return branchLength*branchLength/16f;
    }

    @Override
    public int furthestLikelyExtension() {
        float branchLength= this.shortestBranch + this.branchLengthening*((float)crownSize)*1.5f;
        branchLength *= 1.5;// leaf branches
        int extension = (int)Math.ceil(branchLength);
        return extension;
    }

    @Override
    public void setCrownSize(int size) { this.crownSize = size -3; }

    private void makeLogBranch (RTGTreeBranch branch, FeatureWorld world, Random rand, SkylightTracker lightTracker) {
        RTGTreeBranch leafConnections = new RTGTreeBranch(branch);
        while (branch.notDone()) {
            BlockPos oldLocation = branch.location();
            BlockPos location = branch.moved();

            if (!this.placeLogBlock(world, location, this.branchBlock, this.generateFlag,lightTracker)) return;
            if (oldLocation.getY()!=location.getY()) {//((oldLocation.getX()!=location.getX())&&(oldLocation.getY()!=location.getY())&&(oldLocation.getZ()!=location.getZ())) {

                BlockPos bridgeLocation = new BlockPos(location.getX(),oldLocation.getY(),location.getZ());
                this.placeLeavesBlock(world, bridgeLocation, this.leavesBlock, this.generateFlag,lightTracker);
                if (oldLocation.getX()!=location.getX()) {//((oldLocation.getX()!=location.getX())&&(oldLocation.getY()!=location.getY())&&(oldLocation.getZ()!=location.getZ())) {

                    bridgeLocation = new BlockPos(oldLocation.getX(),oldLocation.getY(),location.getZ());
                    this.placeLeavesBlock(world, bridgeLocation, this.leavesBlock, this.generateFlag,lightTracker);

                }
                if (oldLocation.getZ()!=location.getZ()) {//((oldLocation.getX()!=location.getX())&&(oldLocation.getY()!=location.getY())&&(oldLocation.getZ()!=location.getZ())) {

                    bridgeLocation = new BlockPos(location.getX(),oldLocation.getY(),oldLocation.getZ());
                    this.placeLeavesBlock(world, bridgeLocation, this.leavesBlock, this.generateFlag,lightTracker);

                }

            }

            this.placeLeavesBlock(world, branch.location().above(), this.leavesBlock, this.generateFlag, lightTracker);
        }
        while (leafConnections.notDone()) {
            this.placeLeavesBlock(world, leafConnections.movedOrthogonally(), this.leavesBlock, this.generateFlag, lightTracker);
        }

        if (branch.stage == 0) {

            {
                double leftDirection = branch.initialHorizontal + 0.5f + rand.nextFloat()*0.5f;
                float leftAscent = branch.initialVertical -0.2f + rand.nextFloat()*0.4f;
                float  leftLength = branch.initialLength *(.5f + rand.nextFloat()*0.2f);
                RTGTreeBranch leftBranch = new RTGTreeBranch(leftDirection,leftAscent,leftLength,branch.stage+1,branch.location());
                makeLeafyLogBranch(leftBranch,world,rand,lightTracker);
            }
            {
                double rightDirection = branch.initialHorizontal - 1f + rand.nextFloat()*0.5f;
                float rightAscent = branch.initialVertical -0.2f + rand.nextFloat()*0.4f;
                float  rightLength = branch.initialLength *(.5f + rand.nextFloat()*0.2f);
                RTGTreeBranch rightBranch = new RTGTreeBranch(rightDirection,rightAscent,rightLength,branch.stage+1,branch.location());
                makeLeafyLogBranch(rightBranch,world,rand,lightTracker);
            }

            {
                double upDirection = branch.initialHorizontal - .25f + rand.nextFloat()*0.5f;
                float upAscent = 3.0f + rand.nextFloat()*2f;
                float  upLength = branch.initialLength *(.5f + rand.nextFloat()*0.2f);
                RTGTreeBranch upBranch = new RTGTreeBranch(upDirection,upAscent,upLength,branch.stage+1,branch.location());
                makeLeafBranch(upBranch,world,rand,lightTracker);
            }
        }

    }

    private void makeLeafyLogBranch (RTGTreeBranch branch, FeatureWorld world, Random rand, SkylightTracker lightTracker) {
        RTGTreeBranch leafConnections = new RTGTreeBranch(branch);
        while (branch.notDone()) {
            BlockPos oldLocation = branch.location();
            BlockPos location = branch.moved();

            if (!this.placeLogBlock(world, location, this.branchBlock, this.generateFlag,lightTracker)) return;
            if (oldLocation.getY()!=location.getY()) {//((oldLocation.getX()!=location.getX())&&(oldLocation.getY()!=location.getY())&&(oldLocation.getZ()!=location.getZ())) {

                BlockPos bridgeLocation = new BlockPos(location.getX(),oldLocation.getY(),location.getZ());
                this.placeLeavesBlock(world, bridgeLocation, this.leavesBlock, this.generateFlag,lightTracker);
                if (oldLocation.getX()!=location.getX()) {//((oldLocation.getX()!=location.getX())&&(oldLocation.getY()!=location.getY())&&(oldLocation.getZ()!=location.getZ())) {

                    bridgeLocation = new BlockPos(oldLocation.getX(),oldLocation.getY(),location.getZ());
                    this.placeLeavesBlock(world, bridgeLocation, this.leavesBlock, this.generateFlag,lightTracker);

                }
                if (oldLocation.getZ()!=location.getZ()) {//((oldLocation.getX()!=location.getX())&&(oldLocation.getY()!=location.getY())&&(oldLocation.getZ()!=location.getZ())) {

                    bridgeLocation = new BlockPos(location.getX(),oldLocation.getY(),oldLocation.getZ());
                    this.placeLeavesBlock(world, bridgeLocation, this.leavesBlock, this.generateFlag,lightTracker);

                }
            }

            this.placeLeavesBlock(world, branch.location().above(), this.leavesBlock, this.generateFlag, lightTracker);
            float branchLeafFrequency = this.leafyLogFrequency * (float) branch.stage;
            if (rand.nextFloat()< branchLeafFrequency) this.placeLeavesBlock(world, location.above(), this.leavesBlock, this.generateFlag,lightTracker);
            if (rand.nextFloat()< branchLeafFrequency) this.placeLeavesBlock(world, location.east(), this.leavesBlock, this.generateFlag,lightTracker);
            if (rand.nextFloat()< branchLeafFrequency) this.placeLeavesBlock(world, location.west(), this.leavesBlock, this.generateFlag,lightTracker);
            if (rand.nextFloat()< branchLeafFrequency) this.placeLeavesBlock(world, location.north(), this.leavesBlock, this.generateFlag,lightTracker);
            if (rand.nextFloat()< branchLeafFrequency) this.placeLeavesBlock(world, location.south(), this.leavesBlock, this.generateFlag,lightTracker);
        }
        while (leafConnections.notDone()) {
            this.placeLeavesBlock(world, leafConnections.movedOrthogonally(), this.leavesBlock, this.generateFlag, lightTracker);
        }

        if (branch.stage == 1) {

            {
                double leftDirection = branch.initialHorizontal + 0.5f + rand.nextFloat()*0.5f;
                float leftAscent = branch.initialVertical -0.2f + rand.nextFloat()*0.4f;
                float  leftLength = branch.initialLength *(.5f + rand.nextFloat()*0.2f);
                RTGTreeBranch leftBranch = new RTGTreeBranch(leftDirection,leftAscent,leftLength,branch.stage+1,branch.location());
                makeLeafyLogBranch(leftBranch,world,rand,lightTracker);
            }
            {
                double rightDirection = branch.initialHorizontal - 1f + rand.nextFloat()*0.5f;
                float rightAscent = branch.initialVertical -0.2f + rand.nextFloat()*0.4f;
                float  rightLength = branch.initialLength *(.5f + rand.nextFloat()*0.2f);
                RTGTreeBranch rightBranch = new RTGTreeBranch(rightDirection,rightAscent,rightLength,branch.stage+1,branch.location());
                makeLeafyLogBranch(rightBranch,world,rand,lightTracker);
            }

            {
                double upDirection = branch.initialHorizontal - .25f + rand.nextFloat()*0.5f;
                float upAscent = 3.0f + rand.nextFloat()*2f;
                float  upLength = branch.initialLength *(.5f + rand.nextFloat()*0.2f);
                RTGTreeBranch upBranch = new RTGTreeBranch(upDirection,upAscent,upLength,branch.stage+1,branch.location());
                makeLeafBranch(upBranch,world,rand,lightTracker);
            }
        }
        if (branch.stage == 2) {

            {
                double leftDirection = branch.initialHorizontal + 0.5f + rand.nextFloat()*0.5f;
                float leftAscent = branch.initialVertical -0.4f + rand.nextFloat()*0.4f;
                float  leftLength = branch.initialLength *(.5f + rand.nextFloat()*0.2f);
                RTGTreeBranch leftBranch = new RTGTreeBranch(leftDirection,leftAscent,leftLength,branch.stage+1,branch.location());
                makeLeafBranch(leftBranch,world,rand,lightTracker);
            }
            {
                double rightDirection = branch.initialHorizontal - 1f + rand.nextFloat()*0.5f;
                float rightAscent = branch.initialVertical -0.4f + rand.nextFloat()*0.4f;
                float  rightLength = branch.initialLength *(.5f + rand.nextFloat()*0.2f);
                RTGTreeBranch rightBranch = new RTGTreeBranch(rightDirection,rightAscent,rightLength,branch.stage+1,branch.location());
                makeLeafBranch(rightBranch,world,rand,lightTracker);
            }

            {
                double upDirection = branch.initialHorizontal - .25f + rand.nextFloat()*0.5f;
                float upAscent = 3.0f + rand.nextFloat()*2f;
                float  upLength = branch.initialLength *(.5f + rand.nextFloat()*0.2f);
                RTGTreeBranch upBranch = new RTGTreeBranch(upDirection,upAscent,upLength,branch.stage+1,branch.location());
                makeLeafBranch(upBranch,world,rand,lightTracker);
            }
        }
    }

    private void makeLeafBranch (RTGTreeBranch branch, FeatureWorld world, Random rand, SkylightTracker lightTracker) {
        while (branch.notDone()) {
            BlockPos place = branch.moved();

            if (!this.placeLeavesBlock(world, place, this.leavesBlock, this.generateFlag,lightTracker)) return;
            this.placeLeavesBlock(world, place.above(), this.leavesBlock, this.generateFlag,lightTracker);
            this.placeLeavesBlock(world, place.east(), this.leavesBlock, this.generateFlag,lightTracker);
            this.placeLeavesBlock(world, place.west(), this.leavesBlock, this.generateFlag,lightTracker);
            this.placeLeavesBlock(world, place.north(), this.leavesBlock, this.generateFlag,lightTracker);
            this.placeLeavesBlock(world, place.south(), this.leavesBlock, this.generateFlag,lightTracker);

        }
    }

    @Override
    public void buildBranch(FeatureWorld world, Random rand, int x, int y, int z, int dX, int dZ, int logLength, int leaveSize, SkylightTracker lightTracker) {

        if (logLength == 3 && Math.abs(dX) + Math.abs(dZ) == 2) {
            logLength--;
        }

        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                for (int k = 0; k < 2; k++) {
                    if (Math.abs(i) + Math.abs(j) + Math.abs(k) < leaveSize + 1) {
                        buildLeaves(world, x + i + (dX * logLength), y + k, z + j + (dZ * logLength), lightTracker);
                    }
                }
            }
        }

        for (int m = 1; m <= logLength; m++) {
            this.placeLogBlock(world, new BlockPos(x + (dX * m), y, z + (dZ * m)), this.logBlock, this.generateFlag, lightTracker);
        }
    }

    @Override
    public void buildLeaves(FeatureWorld world, int x, int y, int z, SkylightTracker lightTracker) {

        if (!this.noLeaves) {
            this.placeLeavesBlock(world, new BlockPos(x, y, z), this.leavesBlock, this.generateFlag, lightTracker);
        }
    }

}
