package rtgm.y271727uy.worldgen;

import java.util.*;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraftforge.gametest.*;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.feature.*;
import rtgm.y271727uy.worldgen.feature.tree.*;
import rtgm.y271727uy.worldgen.biome.RealisticBiomes;

@GameTestHolder(RTGMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TreePortTests {
    @GameTest(template="empty", timeoutTicks=600)
    public static void upstreamRoburParity(GameTestHelper helper) throws Exception {
        int count=0, successful=0, branches=0;
        try(var reader=ShrubPortTests.fixture("/rtgc-tree-golden.tsv")) {
            for(String line;(line=reader.readLine())!=null;) {
                if(line.startsWith("#")||line.isBlank())continue;
                String[] row=line.split("\t");
                int x=Integer.parseInt(row[5]),y=Integer.parseInt(row[6]),z=Integer.parseInt(row[7]);
                var world=new TreeWorld(Integer.parseInt(row[4]),y,x,z,256);
                Random random=new Random(Long.parseLong(row[0]));
                TreeRTGQuercusRobur tree=tree(Boolean.parseBoolean(row[3]),Integer.parseInt(row[1]),Integer.parseInt(row[2]));
                boolean result=tree.generate(world,random,new BlockPos(x,y,z));
                helper.assertTrue(result==Boolean.parseBoolean(row[8]),"Tree result mismatch: "+line);
                helper.assertTrue(world.changed.size()==Integer.parseInt(row[9])&&world.digest().equals(row[10]),"Tree geometry/axis mismatch: "+line);
                helper.assertTrue(random.nextLong()==Long.parseLong(row[11]),"Tree random stream mismatch: "+line);
                if(result)successful++;
                for(var state:world.changed.values()) if(state.hasProperty(RotatedPillarBlock.AXIS)&&state.getValue(RotatedPillarBlock.AXIS)!=Direction.Axis.Y)branches++;
                count++;
            }
        }
        helper.assertTrue(count==3240&&successful>100&&branches>100,"Incomplete Robur branch coverage");
        helper.succeed();
    }

    @GameTest(template="empty", timeoutTicks=400)
    public static void fractionalTreeDensity(GameTestHelper helper) {
        Random random=new Random(123456789L);long sum=0;
        for(int i=0;i<100000;i++) {
            int attempts=TreeDensity.attempts(1,1,1,random);
            helper.assertTrue(attempts==0||attempts==1,"Fractional tree batch escaped its bounds");sum+=attempts;
        }
        helper.assertTrue(sum>39000&&sum<41000,"Expected 0.4 attempts per batch; actual="+(sum/100000.0));
        for(int seed=0;seed<100;seed++) {
            Random first=new Random(seed),control=new Random(seed);
            helper.assertTrue(TreeDensity.attempts(5,1,1,first)==2&&first.nextLong()==control.nextLong(),"Integer batch must retain its exact random stream");
            helper.assertTrue(TreeDensity.attempts(1,0,1,first)==0,"Disabled trees must not generate");
            helper.assertTrue(TreeDensity.attempts(10,100,1,first)==20,"Source density cap must remain five");
        }
        var bank=new TerrainNoise(0);
        ChunkPos selected=null;
        for(int x=-64;x<=64&&selected==null;x++)for(int z=-64;z<=64;z++) {
            if(bank.simplexInstance(9).noise2f((x*16+8)/100f,(z*16+8)/100f)*6f+.8f>.4f) {selected=new ChunkPos(x,z);break;}
        }
        boolean oak=false,birch=false;
        for(int seed=0;seed<2000&&!(oak&&birch);seed++) {
            var world=new TreeWorld(0,64,0,0,256);
            PlainsTrees.decorate(world,bank,new Random(seed * 0x9E3779B97F4A7C15L),selected,false);
            for(BlockState state:world.changed.values()) {oak|=state.is(Blocks.OAK_LOG);birch|=state.is(Blocks.BIRCH_LOG);}
        }
        helper.assertTrue(oak&&birch,"Plains batch must reach both configured tree species");
        var village=new TreeWorld(0,64,0,0,256);
        for(int seed=0;seed<100;seed++)PlainsTrees.decorate(village,bank,new Random(seed),selected,true);
        helper.assertTrue(village.changed.isEmpty(),"Trees entered a village");
        var ceiling=new TreeWorld(0,315,0,0,320);
        helper.assertTrue(!tree(false,5,9).generate(ceiling,new Random(0),new BlockPos(0,315,0))&&ceiling.changed.isEmpty(),"Tree crossed the modern ceiling");
        helper.succeed();
    }

    @GameTest(template="empty", timeoutTicks=600)
    public static void modernRoburRegion(GameTestHelper helper) throws Exception {
        var level=helper.getLevel();var generator=level.getChunkSource().getGenerator();
        var bank=((ClimateRidges)level.getChunkSource().randomState().sampler().weirdness()).noise();
        ChunkPos selected=null;
        try(var reader=ShrubPortTests.fixture("/rtgc-layout-golden.tsv")) {
            for(String line;selected==null&&(line=reader.readLine())!=null;) {
                if(line.startsWith("#"))continue;String[] row=line.split("\t");
                if(Long.parseLong(row[0])!=bank.seed()||!row[6].equals("PLAINS"))continue;
                int cx=Math.floorDiv(Integer.parseInt(row[1]),16),cz=Math.floorDiv(Integer.parseInt(row[2]),16);
                for(int x=cx-4;x<=cx+4&&selected==null;x++)for(int z=cz-4;z<=cz+4;z++) {
                    int px=x*16+15,pz=z*16+15;
                    if(bank.columns(px,pz).surface(px,pz)==RealisticBiomes.PLAINS&&bank.rivers().carving(px,pz)>=-.8f){selected=new ChunkPos(x,z);break;}
                }
            }
        }
        helper.assertTrue(selected!=null,"Expected a weighted plains surface anchor");
        TreeConfiguration config=(TreeConfiguration)level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).getOrThrow(TreeFeatures.OAK).config();
        for(boolean birch:new boolean[]{false,true}) {
            WorldGenRegion region=flatRegion(helper,selected,300);
            BlockPos base=new BlockPos(selected.getMinBlockX()+15,300,selected.getMinBlockZ()+15);
            helper.assertTrue(TreeReplacement.replaces(region,generator,base, rtgm.y271727uy.worldgen.biome.VanillaVegetation.TREES),"Migrated world-generation trees must be taken over");
            boolean nativeResult=Feature.TREE.place(new FeaturePlaceContext<>(Optional.empty(),region,generator,RandomSource.create(0),base.above(),config));
            helper.assertTrue(!nativeResult&&region.getBlockState(base).is(Blocks.GRASS_BLOCK),"Native tree feature takeover did not run");
            var flowerConfig=(net.minecraft.world.level.levelgen.feature.configurations.RandomPatchConfiguration)level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
                    .getOrThrow(net.minecraft.data.worldgen.features.VegetationFeatures.FLOWER_PLAIN).config();
            helper.assertTrue(!Feature.FLOWER.place(new FeaturePlaceContext<>(Optional.empty(),region,generator,RandomSource.create(0),base.above(),flowerConfig)),
                    "Migrated plains retained a second native flower pass");
            GenerationFeatureWorld world=new GenerationFeatureWorld(region);
            helper.assertTrue(tree(birch,4,8).generate(world,new Random(1),base),"Robur generator did not reach the region");world.finishLeaves();
            int logs=0,leaves=0,horizontal=0;boolean crossed=false;
            for(int x=base.getX()-8;x<=base.getX()+8;x++)for(int z=base.getZ()-8;z<=base.getZ()+8;z++)for(int y=300;y<320;y++) {
                var pos=new BlockPos(x,y,z);var state=region.getBlockState(pos);
                boolean log=state.is(birch?Blocks.BIRCH_LOG:Blocks.OAK_LOG),leaf=state.is(birch?Blocks.BIRCH_LEAVES:Blocks.OAK_LEAVES);
                if(log){logs++;if(state.getValue(RotatedPillarBlock.AXIS)!=Direction.Axis.Y)horizontal++;}
                if(leaf){leaves++;helper.assertTrue(state.getValue(LeavesBlock.DISTANCE)<7,"Tree leaves start decaying");}
                if((log||leaf)&&(Math.floorDiv(x,16)!=selected.x||Math.floorDiv(z,16)!=selected.z))crossed=true;
            }
            helper.assertTrue(logs>5&&leaves>20&&horizontal>0&&crossed,"Incomplete branched tree across the modern chunk boundary");
            helper.assertTrue(!TreeReplacement.replaces(level,generator,base, rtgm.y271727uy.worldgen.biome.VanillaVegetation.TREES),"Player saplings must remain outside worldgen takeover");
        }
        var normal=level.registryAccess().registryOrThrow(Registries.WORLD_PRESET).getOrThrow(net.minecraft.resources.ResourceKey.create(Registries.WORLD_PRESET,new net.minecraft.resources.ResourceLocation("minecraft","normal"))).overworld().orElseThrow().generator();
        var nativeRegion=flatRegion(helper,selected,64);var nativePos=new BlockPos(selected.getMinBlockX()+8,65,selected.getMinBlockZ()+8);
        helper.assertTrue(!TreeReplacement.replaces(nativeRegion,normal,nativePos, rtgm.y271727uy.worldgen.biome.VanillaVegetation.TREES),"Normal generator was taken over");
        helper.assertTrue(Feature.TREE.place(new FeaturePlaceContext<>(Optional.empty(),nativeRegion,normal,RandomSource.create(0),nativePos,config)),"Normal generator lost native trees");
        var flowerRegion=flatRegion(helper,selected,64);
        var nativeFlowers=(net.minecraft.world.level.levelgen.feature.configurations.RandomPatchConfiguration)level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
                .getOrThrow(net.minecraft.data.worldgen.features.VegetationFeatures.FLOWER_PLAIN).config();
        helper.assertTrue(Feature.FLOWER.place(new FeaturePlaceContext<>(Optional.empty(),flowerRegion,normal,RandomSource.create(0),nativePos,nativeFlowers)),
                "Normal generator lost native flower patches");
        helper.succeed();
    }

    @GameTest(template="empty", timeoutTicks=600)
    public static void decorationStageOrder(GameTestHelper helper) {
        var level=helper.getLevel();var center=new ChunkPos(0,0);
        var region=flatRegion(helper,center,64);var chunk=region.getChunk(0,0);
        var state=(DecorationPassState)chunk;state.rtgm$decorationPlaced(false);
        var structures=level.structureManager().forWorldGenRegion(region);
        var wrapped=new RtgDecorationRandom(RandomSource.create(123),region,chunk,structures,DecorationSettings.DEFAULT);
        var control=new WorldgenRandom(RandomSource.create(123));
        wrapped.setFeatureSeed(7654321L,0,GenerationStep.Decoration.RAW_GENERATION.ordinal());
        helper.assertTrue(!state.rtgm$pondsPlaced(),"RTGM ponds ran during raw generation");
        wrapped.setFeatureSeed(7654321L,0,GenerationStep.Decoration.LAKES.ordinal());
        control.setFeatureSeed(7654321L,0,GenerationStep.Decoration.LAKES.ordinal());
        helper.assertTrue(state.rtgm$pondsPlaced() && !state.rtgm$decorationPlaced(),"Ponds and vegetation must run at separate steps");
        helper.assertTrue(wrapped.nextLong()==control.nextLong(),"RTGM ponds changed the native feature random stream");
        wrapped.setFeatureSeed(7654321L,0,GenerationStep.Decoration.UNDERGROUND_ORES.ordinal());
        helper.assertTrue(!state.rtgm$decorationPlaced(),"Custom vegetation ran before the ore step");
        wrapped.setFeatureSeed(7654321L,2,GenerationStep.Decoration.VEGETAL_DECORATION.ordinal());
        control.setFeatureSeed(7654321L,2,GenerationStep.Decoration.VEGETAL_DECORATION.ordinal());
        helper.assertTrue(state.rtgm$decorationPlaced(),"Custom vegetation did not run at the vegetation boundary");
        helper.assertTrue(wrapped.nextLong()==control.nextLong(),"Custom decoration polluted the native feature random stream");
        wrapped.setFeatureSeed(7654321L,3,GenerationStep.Decoration.VEGETAL_DECORATION.ordinal());
        helper.assertTrue(state.rtgm$decorationPlaced(),"Per-chunk pass state was lost");
        state.rtgm$pondsPlaced(false);state.rtgm$decorationPlaced(false);
        RtgDecorationRandom.place(region,chunk,structures,DecorationSettings.DEFAULT);
        helper.assertTrue(state.rtgm$pondsPlaced() && state.rtgm$decorationPlaced(),"Empty decoration fallback did not run");
        var normal=level.registryAccess().registryOrThrow(Registries.WORLD_PRESET).getOrThrow(net.minecraft.resources.ResourceKey.create(Registries.WORLD_PRESET,new net.minecraft.resources.ResourceLocation("minecraft","normal"))).overworld().orElseThrow().generator();
        var normalRegion=flatRegion(helper,center,64);var normalChunk=normalRegion.getChunk(0,0);
        normal.applyBiomeDecoration(normalRegion,normalChunk,level.structureManager().forWorldGenRegion(normalRegion));
        var normalState = (DecorationPassState) normalChunk;
        helper.assertTrue(!normalState.rtgm$pondsPlaced() && !normalState.rtgm$decorationPlaced(),"Normal world's decoration pipeline entered RTGM");
        helper.succeed();
    }

    static TreeRTGQuercusRobur tree(boolean birch,int trunk,int crown) {
        var tree=new TreeRTGQuercusRobur();tree.setLogBlock((birch?Blocks.BIRCH_LOG:Blocks.OAK_LOG).defaultBlockState());
        tree.setLeavesBlock((birch?Blocks.BIRCH_LEAVES:Blocks.OAK_LEAVES).defaultBlockState());tree.setTrunkSize(trunk);tree.setCrownSize(crown);return tree;
    }
    public static WorldGenRegion flatRegion(GameTestHelper helper,ChunkPos center,int height) {
        var level=helper.getLevel();List<ChunkAccess> chunks=new ArrayList<>();BlockPos.MutableBlockPos cursor=new BlockPos.MutableBlockPos();
        for(int z=center.z-1;z<=center.z+1;z++)for(int x=center.x-1;x<=center.x+1;x++) {
            var p=new ChunkPos(x,z);var chunk=new ProtoChunk(p,UpgradeData.EMPTY,level,level.registryAccess().registryOrThrow(Registries.BIOME),null);
            for(int dx=0;dx<16;dx++)for(int dz=0;dz<16;dz++)for(int y=height-4;y<=height;y++)chunk.setBlockState(cursor.set(x*16+dx,y,z*16+dz),(y==height?Blocks.GRASS_BLOCK:Blocks.DIRT).defaultBlockState(),false);
            chunk.setStatus(ChunkStatus.FEATURES);Heightmap.primeHeightmaps(chunk,EnumSet.of(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES));chunks.add(chunk);
        }
        return new WorldGenRegion(level,chunks,ChunkStatus.FEATURES,1);
    }
    public static final class TreeWorld implements FeatureWorld {
        final TreeMap<String,BlockState> changed=new TreeMap<>();final int scenario,height,x,z,maximum;
        public TreeWorld(int s,int h,int x,int z,int max){scenario=s;height=h;this.x=x;this.z=z;maximum=max;}
        @Override public int minY(){return 0;}@Override public int maxY(){return maximum;}@Override public int surfaceY(int x,int z){return height;}
        @Override public BlockState getBlockState(BlockPos p) {
            if(p.getY()<0||p.getY()>=maximum)return Blocks.AIR.defaultBlockState();
            String key=ShrubPortTests.SparseWorld.key(p);if(changed.containsKey(key))return changed.get(key);
            int dx=Math.abs(p.getX()-x),dz=Math.abs(p.getZ()-z);
            if(scenario==1&&p.getY()==height+4&&dx<=2&&dz<=2)return Blocks.STONE.defaultBlockState();
            if(scenario==2&&p.getY()==height+8&&dx<=2&&dz<=2)return Blocks.STONE.defaultBlockState();
            if(scenario==3){if(dx==0&&dz==0&&p.getY()>height&&p.getY()<=height+8)return Blocks.OAK_LOG.defaultBlockState();if(p.getY()==height+8&&dx<=4&&dz<=4)return Blocks.OAK_LEAVES.defaultBlockState();}
            // Match the flat region with a sand cap used by the mixed beach decoration test.
            if(scenario==6&&p.getY()<=height)return (p.getY()==height?Blocks.SAND:p.getY()>=height-4?Blocks.DIRT:Blocks.AIR).defaultBlockState();
            if(scenario==7&&p.getY()==height)return Blocks.SNOW_BLOCK.defaultBlockState();
            if(scenario==8&&p.getY()==height+4&&dx<=2&&dz<=2)return Blocks.PACKED_ICE.defaultBlockState();
            if(p.getY()>height)return Blocks.AIR.defaultBlockState();return(scenario==4?Blocks.SAND:scenario==5?Blocks.STONE:p.getY()==height?Blocks.GRASS_BLOCK:Blocks.DIRT).defaultBlockState();
        }
        @Override public boolean setBlockState(BlockPos p,BlockState s,int flags){if(p.getY()<0||p.getY()>=maximum)return false;changed.put(ShrubPortTests.SparseWorld.key(p),s);return true;}
        public String digest()throws Exception{
            StringBuilder text=new StringBuilder();changed.forEach((k,v)->{text.append(k).append('=').append(BuiltInRegistries.BLOCK.getKey(v.getBlock()).getPath());if(v.hasProperty(RotatedPillarBlock.AXIS))text.append(':').append(v.getValue(RotatedPillarBlock.AXIS).name().toLowerCase(Locale.ROOT));text.append(';');});
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(text.toString().getBytes(StandardCharsets.UTF_8)));
        }
    }
}
