package rtgm.y271727uy.worldgen;
import java.util.*;import java.security.MessageDigest;import java.nio.charset.StandardCharsets;
import net.minecraft.core.BlockPos;import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;import net.minecraft.world.level.ChunkPos;import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;import net.minecraftforge.gametest.*;
import rtgm.y271727uy.RTGMod;import rtgm.y271727uy.worldgen.feature.*;import rtgm.y271727uy.worldgen.feature.tree.*;
@GameTestHolder(RTGMod.MOD_ID + "_b") @PrefixGameTestTemplate(false)
public final class ConiferPortTests {
 static TreeRTG tree(String kind){return switch(kind){case "small"->new TreeRTGCupressusSempervirens();case "medium"->new TreeRTGPiceaSitchensis();case "colorado"->new TreeRTGPiceaPungens();default->new TreeRTGPinusPonderosa();};}
 @GameTest(template="empty",timeoutTicks=600)
 public static void upstreamConiferParity(GameTestHelper helper)throws Exception{
  int count=0,placed=0;
  try(var reader=ShrubPortTests.fixture("/rtgc-conifer-golden.tsv")){
   for(String line;(line=reader.readLine())!=null;){if(line.startsWith("#"))continue;String[] r=line.split("\t");
    Random random=new Random(Long.parseLong(r[0]));int x=Integer.parseInt(r[5]),z=Integer.parseInt(r[6]);var world=new TreePortTests.TreeWorld(Integer.parseInt(r[4]),64,x,z,256);
    var tree=tree(r[1]);tree.setLogBlock(Blocks.OAK_LOG.defaultBlockState());tree.setLeavesBlock(Blocks.OAK_LEAVES.defaultBlockState());tree.setBranchBlock(Blocks.OAK_WOOD.defaultBlockState());tree.setTreeSize(Integer.parseInt(r[2]),random);tree.setNoLeaves(Boolean.parseBoolean(r[3]));
    helper.assertTrue(tree.getTrunkSize()==Integer.parseInt(r[7])&&tree.getCrownSize()==Integer.parseInt(r[8]),"Conifer size mismatch: "+line);
    helper.assertTrue(Float.floatToIntBits(tree.estimatedSize())==Integer.parseUnsignedInt(r[9],16),"Tree density cost mismatch");
    boolean result=tree.generate(world,random,new BlockPos(x,64,z));
    helper.assertTrue(result==Boolean.parseBoolean(r[10])&&world.changed.size()==Integer.parseInt(r[11])&&digest(world.changed).equals(r[12]),"Conifer geometry mismatch: "+line);
    helper.assertTrue(random.nextLong()==Long.parseLong(r[13]),"Conifer random stream mismatch: "+line);
    if(!world.changed.isEmpty())placed++;count++;
   }
  }
  helper.assertTrue(count==2880&&placed>100,"Incomplete conifer coverage");helper.succeed();
 }
 @GameTest(template="empty",timeoutTicks=400)
 public static void upstreamTreeBudget(GameTestHelper helper)throws Exception{
  int count=0;TreeDensityLimiter limiter=null;Random random=null;
  try(var reader=ShrubPortTests.fixture("/rtgc-tree-budget-golden.tsv")){
   for(String line;(line=reader.readLine())!=null;){if(line.startsWith("#"))continue;String[] r=line.split("\t");
    if(Integer.parseInt(r[2])==0){limiter=new TreeDensityLimiter(Float.parseFloat(r[1]));random=new Random(Long.parseLong(r[0]));}
    float cost=Float.parseFloat(r[4]);boolean ok=true;
    switch(r[3]){case "test"->ok=limiter.test(cost,random);case "allowed"->ok=limiter.allowed(cost,random);default->limiter.occupy(cost);}
    helper.assertTrue(ok==Boolean.parseBoolean(r[5])&&Float.floatToIntBits(limiter.remaining())==Integer.parseUnsignedInt(r[6],16)&&limiter.treesSoFar==Integer.parseInt(r[7])&&limiter.notDone()==Boolean.parseBoolean(r[8]),"Budget state mismatch: "+line);
    helper.assertTrue(random.nextLong()==Long.parseLong(r[9]),"Budget random stream mismatch");count++;
   }
  }
  helper.assertTrue(count==336,"Incomplete budget trace");helper.succeed();
 }
 @GameTest(template="empty",timeoutTicks=600)
 public static void modernConiferRegion(GameTestHelper helper){
  for(String kind:new String[]{"small","medium","tall","colorado"}){
   var region=TreePortTests.flatRegion(helper,new ChunkPos(-1,-1),280);var world=new GenerationFeatureWorld(region);
   var tree=tree(kind);tree.setLogBlock(Blocks.SPRUCE_LOG.defaultBlockState());tree.setLeavesBlock(Blocks.SPRUCE_LEAVES.defaultBlockState());tree.setBranchBlock(Blocks.SPRUCE_WOOD.defaultBlockState());tree.setTreeSize(20,new Random(123));
   helper.assertTrue(tree.generate(world,new Random(1),new BlockPos(-1,281,-1)),"Conifer rejected modern region: "+kind);world.finishLeaves();
   int logs=0,leaves=0;boolean crossed=false;
   for(int x=-12;x<12;x++)for(int z=-12;z<12;z++)for(int y=280;y<315;y++){
    var state=region.getBlockState(new BlockPos(x,y,z));boolean log=state.is(Blocks.SPRUCE_LOG)||state.is(Blocks.SPRUCE_WOOD),leaf=state.is(Blocks.SPRUCE_LEAVES);
    if(log)logs++;if(leaf){leaves++;helper.assertTrue(state.getValue(LeavesBlock.DISTANCE)<7&&!state.getValue(LeavesBlock.PERSISTENT),"Conifer foliage decay initialization mismatch");}
    if((log||leaf)&&(x>=0||z>=0))crossed=true;
   }
   helper.assertTrue(logs>3&&leaves>10&&crossed,"Conifer did not span modern chunk edge: "+kind);
   var ceiling=new TreePortTests.TreeWorld(0,315,0,0,320);
   helper.assertTrue(!tree.generate(ceiling,new Random(1),new BlockPos(0,316,0))&&ceiling.changed.isEmpty(),"Conifer crossed build ceiling");
  }
  helper.succeed();
 }
 static String digest(Map<String,BlockState> states)throws Exception{
  StringBuilder b=new StringBuilder();states.forEach((k,v)->{b.append(k).append('=');if(v.is(Blocks.OAK_WOOD))b.append("oak_log:none");else{b.append(BuiltInRegistries.BLOCK.getKey(v.getBlock()).getPath());if(v.hasProperty(RotatedPillarBlock.AXIS))b.append(':').append(v.getValue(RotatedPillarBlock.AXIS).name().toLowerCase(Locale.ROOT));}b.append(';');});
  return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b.toString().getBytes(StandardCharsets.UTF_8)));
 }
}
