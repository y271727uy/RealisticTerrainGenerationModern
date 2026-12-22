package rtgm.y271727uy.worldgen;
import java.util.*;import java.security.MessageDigest;import java.nio.charset.StandardCharsets;
import net.minecraft.core.BlockPos;import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.*;import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.*;import rtgm.y271727uy.RTGMod;import rtgm.y271727uy.worldgen.feature.*;
@GameTestHolder(RTGMod.MOD_ID) @PrefixGameTestTemplate(false)
public final class PlantPortTests {
 @GameTest(template="empty",timeoutTicks=600)
 public static void upstreamPlantParity(GameTestHelper helper)throws Exception {
  int count=0,crops=0,flowers=0;
  try(var reader=ShrubPortTests.fixture("/rtgc-plant-golden.tsv")){
   for(String line;(line=reader.readLine())!=null;){if(line.startsWith("#"))continue;String[] r=line.split("\t");Random random=new Random(Long.parseLong(r[1]));
    boolean crop=r[0].equals("crop");int scenario=Integer.parseInt(r[crop?4:2]),y=Integer.parseInt(r[crop?5:3]);PlantWorld world=new PlantWorld(scenario);
    boolean result=crop?new WorldGenCrops(Integer.parseInt(r[2]),4,4,2,Boolean.parseBoolean(r[3])).generate(world,random,new BlockPos(0,y,0))
      :new WorldGenFlowersRTG(PlainsPlants.FLOWERS).generate(world,random,new BlockPos(0,y,0));
    int i=crop?6:4;
    helper.assertTrue(result==Boolean.parseBoolean(r[i])&&world.base.changed.size()==Integer.parseInt(r[i+1])&&world.digest().equals(r[i+2]),"Plant placement/state mismatch: "+line);
    helper.assertTrue(random.nextLong()==Long.parseLong(r[i+3]),"Plant random stream mismatch: "+line);
    if(!world.base.changed.isEmpty()){if(crop)crops++;else flowers++;}count++;
   }
  }
  helper.assertTrue(count==10752&&crops>100&&flowers>10,"Incomplete plant coverage");helper.succeed();
 }
 @GameTest(template="empty",timeoutTicks=400)
 public static void modernPlantRegion(GameTestHelper helper) {
  var region=TreePortTests.flatRegion(helper,new ChunkPos(0,0),64);var world=new GenerationFeatureWorld(region);
  var flower=new WorldGenFlowersRTG(PlainsPlants.FLOWERS);var pos=new BlockPos(8,65,8);
  helper.assertTrue(flower.generate(world,new Random(0),pos),"Open-sky flowers were rejected before light initialization");
  var dark=TreePortTests.flatRegion(helper,new ChunkPos(0,0),64);
  for(int x=-16;x<32;x++)for(int z=-16;z<32;z++)dark.setBlock(new BlockPos(x,70,z),Blocks.STONE.defaultBlockState(),2);
  helper.assertTrue(!flower.generate(new GenerationFeatureWorld(dark),new Random(0),pos),"Flower ignored opaque sky obstruction");
  WorldGenCrops crop=new WorldGenCrops(3,4,4,2,false);
  boolean planted=false;
  for(int seed=0;seed<32;seed++)crop.generate(world,new Random(seed),new BlockPos(15,64,15));
  for(int x=13;x<=16;x++)for(int z=13;z<=16;z++){
   var state=region.getBlockState(new BlockPos(x,65,z));if(state.is(Blocks.WHEAT)){planted=true;helper.assertTrue(region.getBlockState(new BlockPos(x,64,z)).is(Blocks.FARMLAND),"Crop lacks farmland");}
   helper.assertTrue(!region.getBlockState(new BlockPos(x,64,z)).is(Blocks.WATER),"Dry field created water");
  }
  helper.assertTrue(planted,"Crop did not cross into the modern region");
  var batchWorld=new PlantWorld(0);boolean wheat=false,flowerPlaced=false;
  for(int seed=0;seed<1000&&!(wheat&&flowerPlaced);seed++){
   PlainsPlants.crops(batchWorld,new Random(seed*0x9E3779B97F4A7C15L),new ChunkPos(0,0));
   PlainsPlants.flowers(batchWorld,new Random(seed*0x9E3779B97F4A7C15L),new ChunkPos(0,0));
   wheat|=batchWorld.base.changed.values().stream().anyMatch(s->s.is(Blocks.WHEAT));
   flowerPlaced|=batchWorld.base.changed.values().stream().anyMatch(s->PlainsPlants.FLOWERS.contains(s));
  }
  helper.assertTrue(wheat&&flowerPlaced,"Default plains plant batches did not reach both generators");
  helper.succeed();
 }
 static final class PlantWorld implements FeatureWorld {
  final ShrubPortTests.SparseWorld base;final boolean dark;
  PlantWorld(int scenario){base=new ShrubPortTests.SparseWorld(scenario==6?0:scenario,64,true,true);dark=scenario==6;}
  public int minY(){return 0;}public int maxY(){return 256;}public int surfaceY(int x,int z){return 64;}
  public BlockState getBlockState(BlockPos p){return base.getBlockState(p);}public boolean setBlockState(BlockPos p,BlockState s,int f){return base.setBlockState(p,s,f);}
  public boolean flowerCanStay(BlockState s,BlockPos p){return !dark&&FeatureWorld.super.flowerCanStay(s,p);}
  String digest()throws Exception {
   StringBuilder b=new StringBuilder();base.changed.forEach((k,s)->{b.append(k).append('=').append(BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath());
    s.getValues().forEach((property,value)->{if(property.getName().equals("age")||property.getName().equals("moisture"))b.append('[').append(property.getName()).append('=').append(value).append(']');});b.append(';');});
   return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b.toString().getBytes(StandardCharsets.UTF_8)));
  }
 }
}
