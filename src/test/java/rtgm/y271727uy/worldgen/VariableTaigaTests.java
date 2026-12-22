package rtgm.y271727uy.worldgen;
import java.util.*;import java.nio.charset.StandardCharsets;import java.security.MessageDigest;
import net.minecraft.core.BlockPos;import net.minecraft.core.registries.*;import net.minecraft.gametest.framework.*;import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.*;import net.minecraft.world.level.block.state.BlockState;import net.minecraftforge.gametest.*;
import rtgm.y271727uy.RTGMod;import rtgm.y271727uy.worldgen.feature.*;import rtgm.y271727uy.worldgen.feature.tree.*;import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.RealisticBiomes;
@GameTestHolder(RTGMod.MOD_ID) @PrefixGameTestTemplate(false)
public final class VariableTaigaTests {
 @GameTest(template="empty",timeoutTicks=600)
 public static void upstreamVariableConifer(GameTestHelper helper)throws Exception{
  int count=0,nativeCalls=0,placed=0;
  try(var reader=ShrubPortTests.fixture("/rtgc-variable-conifer-golden.tsv")){
   for(String line;(line=reader.readLine())!=null;){if(line.startsWith("#"))continue;String[] r=line.split("\t");int y=Integer.parseInt(r[2]);boolean spruce=Boolean.parseBoolean(r[4]);
    var world=new RecordedWorld(y);var random=new Random(Long.parseLong(r[0]));var budget=new TreeDensityLimiter(Float.parseFloat(r[3]));
    var material = spruce ? TreeMaterials.SPRUCE : TreeMaterials.OAK;
    VariableTree.taiga(material, Boolean.parseBoolean(r[11])).generate(world, random, Float.parseFloat(r[1]),
            new BlockPos(-16, y, 15), budget);
    helper.assertTrue(Float.floatToIntBits(budget.remaining())==Integer.parseUnsignedInt(r[5],16)&&budget.treesSoFar==Integer.parseInt(r[6]),"Variable budget mismatch: "+line);
    helper.assertTrue(world.nativeCall.equals(r[7]),"Native delegate selection mismatch: "+line);
    helper.assertTrue(world.base.changed.size()==Integer.parseInt(r[8])&&world.digest().equals(r[9]),"Variable tree geometry mismatch: "+line);
    helper.assertTrue(random.nextLong()==Long.parseLong(r[10]),"Variable tree RNG mismatch: "+line);
    if(!world.nativeCall.equals("none"))nativeCalls++;if(!world.base.changed.isEmpty())placed++;count++;
   }
  }
  helper.assertTrue(count==1296&&nativeCalls>0&&placed>100,"Incomplete variable branch coverage count="+count+" native="+nativeCalls+" placed="+placed);helper.succeed();
 }
 @GameTest(template="empty",timeoutTicks=400)
 public static void legacyNativeRandom(GameTestHelper helper){
  Random control=new Random(123456789),backing=new Random(123456789);var bridge=new LegacyFeatureRandom(backing);
  for(int i=0;i<1000;i++){
   helper.assertTrue(control.nextInt()==bridge.nextInt()&&control.nextInt(73)==bridge.nextInt(73)&&control.nextInt(16)==bridge.nextInt(16),"Integer stream changed in native delegate");
   helper.assertTrue(control.nextFloat()==bridge.nextFloat()&&control.nextDouble()==bridge.nextDouble()&&control.nextLong()==bridge.nextLong(),"Floating/long stream changed in native delegate");
  }
  helper.assertTrue(control.nextGaussian()==bridge.nextGaussian(),"Gaussian stream changed");
  var region=TreePortTests.flatRegion(helper,new ChunkPos(0,0),64);var world=new GenerationFeatureWorld(region);var captured=new DecorationSurface(world,new ChunkPos(0,0));
  region.setBlock(new BlockPos(8,80,8),Blocks.OAK_LOG.defaultBlockState(),2);
  helper.assertTrue(captured.surfaceY(8,8)==64,"Own vegetation changed captured placement height");helper.succeed();
 }
 @GameTest(template="empty",timeoutTicks=600)
 public static void modernTaigaTakeover(GameTestHelper helper)throws Exception{
        if (VanillaPools.changed(helper)) return;
  var level=helper.getLevel();var state=level.getChunkSource().randomState();var bank=((ClimateRidges)state.sampler().weirdness()).noise();var generator=level.getChunkSource().getGenerator();ChunkPos selected=null;BlockPos anchor=null;
  try(var reader=ShrubPortTests.fixture("/rtgc-layout-golden.tsv")){
   for(String line;selected==null&&(line=reader.readLine())!=null;){if(line.startsWith("#"))continue;String[] r=line.split("\t");if(Long.parseLong(r[0])!=bank.seed()||!r[6].equals("TAIGA"))continue;
    int ox=Integer.parseInt(r[1]),oz=Integer.parseInt(r[2]);
    for(int x=ox;x<ox+32&&selected==null;x+=4)for(int z=oz;z<oz+32;z+=4)if(bank.columns(x,z).surface(x,z)==RealisticBiomes.TAIGA&&bank.rivers().carving(x,z)>=-.8f){selected=new ChunkPos(Math.floorDiv(x,16),Math.floorDiv(z,16));anchor=new BlockPos(x,65,z);break;}
   }
  }
  helper.assertTrue(selected!=null,"No actual taiga surface anchor");
  var first=TreePortTests.flatRegion(helper,selected,64);var second=TreePortTests.flatRegion(helper,selected,64);
  helper.assertTrue(TreeReplacement.replaces(first,generator,anchor, rtgm.y271727uy.worldgen.biome.VanillaVegetation.TREES),"Taiga native tree takeover not active");
  helper.assertTrue(!TreeReplacement.replaces(first,generator,anchor,rtgm.y271727uy.worldgen.biome.VanillaVegetation.FLOWERS),"Taiga flowers must retain their own pipeline");
  var config=(net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration)level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).getOrThrow(net.minecraft.data.worldgen.features.TreeFeatures.OAK).config();
  helper.assertTrue(!net.minecraft.world.level.levelgen.feature.Feature.TREE.place(new net.minecraft.world.level.levelgen.feature.FeaturePlaceContext<>(Optional.empty(),first,generator,net.minecraft.util.RandomSource.create(1),anchor,config)),"Native trees still stack on migrated taiga");
  RtgDecorationPipeline.decorate(first,first.getChunk(selected.x,selected.z),level.structureManager().forWorldGenRegion(first),state);RtgDecorationPipeline.decorate(second,second.getChunk(selected.x,selected.z),level.structureManager().forWorldGenRegion(second),state);
  int logs=0,leaves=0,spruceLeaves=0;
  for(int x=selected.getMinBlockX()-16;x<selected.getMinBlockX()+32;x++)for(int z=selected.getMinBlockZ()-16;z<selected.getMinBlockZ()+32;z++)for(int y=64;y<140;y++){
   var p=new BlockPos(x,y,z);var a=first.getBlockState(p);var b=second.getBlockState(p);helper.assertTrue(a.equals(b),"Taiga seed reproduction mismatch");
   if(a.is(net.minecraft.tags.BlockTags.LOGS))logs++;if(a.is(net.minecraft.tags.BlockTags.LEAVES))leaves++;if(a.is(Blocks.SPRUCE_LEAVES))spruceLeaves++;
  }
  helper.assertTrue(logs>0&&leaves>0&&spruceLeaves>0,"Variable taiga produced no spruce canopy");
  var fallback=TreePortTests.flatRegion(helper,selected,64);var fallbackWorld=new GenerationFeatureWorld(fallback);
  helper.assertTrue(fallbackWorld.smallTree(new Random(2),anchor.below(),Blocks.SPRUCE_LOG.defaultBlockState(),Blocks.SPRUCE_LEAVES.defaultBlockState()),"Modern native fallback was suppressed");
  helper.assertTrue(!TreeReplacement.replaces(level,generator,anchor, rtgm.y271727uy.worldgen.biome.VanillaVegetation.TREES),"Player saplings were taken over");helper.succeed();
 }
 static final class RecordedWorld implements FeatureWorld{
  final TreePortTests.TreeWorld base;String nativeCall="none";
  RecordedWorld(int y){base=new TreePortTests.TreeWorld(0,y,-16,15,256);}
  public int minY(){return 0;}public int maxY(){return 256;}public int surfaceY(int x,int z){return base.surfaceY(x,z);}
  public BlockState getBlockState(BlockPos p){return base.getBlockState(p);}public boolean setBlockState(BlockPos p,BlockState s,int f){return base.setBlockState(p,s,f);}
  public boolean smallTree(Random r,BlockPos p,BlockState log,BlockState leaves){nativeCall=ShrubPortTests.SparseWorld.key(p)+":"+BuiltInRegistries.BLOCK.getKey(log.getBlock()).getPath();return true;}
  String digest()throws Exception{StringBuilder b=new StringBuilder();base.changed.forEach((k,v)->{b.append(k).append('=');if(v.is(Blocks.OAK_WOOD))b.append("oak_log:none");else if(v.is(Blocks.SPRUCE_WOOD))b.append("spruce_log:none");else if(v.is(Blocks.BIRCH_WOOD))b.append("birch_log:none");else{b.append(BuiltInRegistries.BLOCK.getKey(v.getBlock()).getPath());if(v.hasProperty(RotatedPillarBlock.AXIS))b.append(':').append(v.getValue(RotatedPillarBlock.AXIS).name().toLowerCase(Locale.ROOT));}b.append(';');});return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b.toString().getBytes(StandardCharsets.UTF_8)));}
 }
}
