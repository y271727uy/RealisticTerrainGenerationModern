package rtgm.y271727uy.worldgen;
import java.util.*;import java.nio.charset.StandardCharsets;import java.security.MessageDigest;
import net.minecraft.core.BlockPos;import net.minecraft.core.registries.BuiltInRegistries;import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.ChunkPos;import net.minecraft.world.level.block.*;import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.*;import rtgm.y271727uy.RTGMod;import rtgm.y271727uy.worldgen.feature.*;
@GameTestHolder(RTGMod.MOD_ID + "_b") @PrefixGameTestTemplate(false)
public final class LogPortTests {
 @GameTest(template="empty",timeoutTicks=600)
 public static void upstreamLogParity(GameTestHelper helper)throws Exception{
  int count=0,placed=0,rejected=0;Set<String> axes=new HashSet<>();
  try(var reader=ShrubPortTests.fixture("/rtgc-log-golden.tsv")){
   for(String line;(line=reader.readLine())!=null;){if(line.startsWith("#"))continue;String[] r=line.split("\t");
    int x=Integer.parseInt(r[3]),y=Integer.parseInt(r[4]),z=Integer.parseInt(r[5]);var world=new LogWorld(Integer.parseInt(r[2]),x,z);
    Random random=new Random(Long.parseLong(r[0]));boolean result=new WorldGenLog(Blocks.OAK_LOG.defaultBlockState(),Blocks.OAK_LEAVES.defaultBlockState(),Integer.parseInt(r[1])).generate(world,random,new BlockPos(x,y,z));
    helper.assertTrue(result==Boolean.parseBoolean(r[6])&&world.changed.size()==Integer.parseInt(r[7])&&world.digest().equals(r[8]),"Fallen log mismatch: "+line);
    helper.assertTrue(random.nextLong()==Long.parseLong(r[9]),"Log random mismatch: "+line);
    if(!world.changed.isEmpty())placed++;if(!result){rejected++;helper.assertTrue(world.changed.isEmpty(),"Rejected log left partial blocks");}
    world.changed.values().forEach(s->axes.add(s.getValue(RotatedPillarBlock.AXIS).toString()));count++;
   }
  }
  helper.assertTrue(count==14400&&placed>100&&rejected>100&&axes.size()==2,"Incomplete log branch coverage count="+count+" placed="+placed+" rejected="+rejected+" axes="+axes);helper.succeed();
 }
 @GameTest(template="empty",timeoutTicks=600)
 public static void modernTaigaLogs(GameTestHelper helper)throws Exception{
  var level=helper.getLevel();var state=level.getChunkSource().randomState();var bank=((ClimateRidges)state.sampler().weirdness()).noise();ChunkPos selected=null;
  try(var reader=ShrubPortTests.fixture("/rtgc-layout-golden.tsv")){
   for(String line;selected==null&&(line=reader.readLine())!=null;){if(line.startsWith("#"))continue;String[] r=line.split("\t");if(Long.parseLong(r[0])!=bank.seed()||!r[6].equals("TAIGA"))continue;
    int cx=Integer.parseInt(r[1])/16,cz=Integer.parseInt(r[2])/16;
    for(int x=cx-12;x<=cx+12&&selected==null;x++)for(int z=cz-12;z<=cz+12;z++){
     var world=new LogWorld(0,0,0);var pos=new ChunkPos(x,z);FallenLogDecoration.taiga(world,new Random(DecorationLayout.chunkSeed(bank.seed(),pos.x,pos.z)),pos,false);
     if(world.changed.values().stream().anyMatch(s->s.is(Blocks.SPRUCE_LOG))&&world.changed.keySet().stream().anyMatch(k->{String[] c=k.split(",");return Math.floorDiv(Integer.parseInt(c[0]),16)!=pos.x||Math.floorDiv(Integer.parseInt(c[2]),16)!=pos.z;})){selected=pos;break;}
    }
   }
  }
  helper.assertTrue(selected!=null,"No actual taiga log dispatch found");
  var region=TreePortTests.flatRegion(helper,selected,64);FallenLogDecoration.taiga(new GenerationFeatureWorld(region),new Random(DecorationLayout.chunkSeed(bank.seed(),selected.x,selected.z)),selected,false);
  var expected=new LogWorld(0,0,0);FallenLogDecoration.taiga(expected,new Random(DecorationLayout.chunkSeed(bank.seed(),selected.x,selected.z)),selected,false);int logs=0;
  for(var e:expected.changed.entrySet()){String[] xyz=e.getKey().split(",");var actual=region.getBlockState(new BlockPos(Integer.parseInt(xyz[0]),Integer.parseInt(xyz[1]),Integer.parseInt(xyz[2])));
   helper.assertTrue(actual.equals(e.getValue()),"Taiga log region/axis mismatch");logs++;}
  helper.assertTrue(logs>0,"No logs reached modern region");
  int selectedSeed=-1,originX=0,originZ=0;
  for(int seed=0;seed<1000;seed++) {Random r=new Random(seed);r.nextInt(4);if(r.nextInt(32)==0){selectedSeed=seed;originX=r.nextInt(16);originZ=r.nextInt(16);break;}}
  helper.assertTrue(selectedSeed>=0,"Missing log batch trigger seed");
  var flat=new LogWorld(0,originX,originZ);FallenLogDecoration.taiga(flat,new Random(selectedSeed),new ChunkPos(0,0),false);
  helper.assertTrue(!flat.changed.isEmpty(),"Default log batch did not generate");
  var ring=new LogWorld(10,originX,originZ);FallenLogDecoration.taiga(ring,new Random(selectedSeed),new ChunkPos(0,0),false);
  helper.assertTrue(!ring.changed.isEmpty(),"Non-village diagonal obstacle should not block the log path");
  var villageRing=new LogWorld(10,originX,originZ);FallenLogDecoration.taiga(villageRing,new Random(selectedSeed),new ChunkPos(0,0),true);
  helper.assertTrue(villageRing.changed.isEmpty(),"Village clearance did not reject a diagonal obstacle");
  var blocked=new LogWorld(1,originX,originZ);FallenLogDecoration.taiga(blocked,new Random(selectedSeed),new ChunkPos(0,0),true);
  helper.assertTrue(blocked.changed.isEmpty(),"Obstructed village log left partial writes");
  helper.succeed();
 }
 static final class LogWorld implements FeatureWorld{
  final TreeMap<String,BlockState> changed=new TreeMap<>();final int scenario,x,z;LogWorld(int s,int x,int z){scenario=s;this.x=x;this.z=z;}
  public int surfaceY(int x,int z){return 64;}public BlockState getBlockState(BlockPos p){String key=ShrubPortTests.SparseWorld.key(p);if(changed.containsKey(key))return changed.get(key);int dx=p.getX()-x,dz=p.getZ()-z,y=p.getY();
   if(scenario==10&&y==65&&dx==1&&dz==1)return Blocks.STONE.defaultBlockState();
   if(scenario==1&&y==66&&dx==0&&dz==0)return Blocks.STONE.defaultBlockState();
   if(scenario==2&&y>=63&&(Math.abs(dx)>1||Math.abs(dz)>1))return Blocks.AIR.defaultBlockState();
   if(scenario==3&&y==64&&(dx==2||dz==2))return Blocks.WATER.defaultBlockState();
   if(scenario==6&&y==66&&dx==0&&dz==0)return Blocks.DANDELION.defaultBlockState();
   if(scenario==7&&dx==0&&dz==0&&y>=63)return Blocks.AIR.defaultBlockState();
   if(scenario==8&&y==64&&(dx==2||dz==2))return Blocks.AIR.defaultBlockState();
   if(scenario==9&&y==65&&(dx==3||dz==3))return Blocks.OAK_LOG.defaultBlockState();
   if(y>64)return Blocks.AIR.defaultBlockState();return(scenario==4?Blocks.SAND:scenario==5?Blocks.STONE:y==64?Blocks.GRASS_BLOCK:Blocks.DIRT).defaultBlockState();
  }
  public boolean setBlockState(BlockPos p,BlockState s,int flags){changed.put(ShrubPortTests.SparseWorld.key(p),s);return true;}
  String digest()throws Exception{StringBuilder b=new StringBuilder();changed.forEach((k,v)->b.append(k).append('=').append(BuiltInRegistries.BLOCK.getKey(v.getBlock()).getPath()).append(':').append(v.getValue(RotatedPillarBlock.AXIS).name().toLowerCase(Locale.ROOT)).append(';'));return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b.toString().getBytes(StandardCharsets.UTF_8)));}
 }
}
