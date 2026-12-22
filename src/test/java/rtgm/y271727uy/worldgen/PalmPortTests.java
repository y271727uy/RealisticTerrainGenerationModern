package rtgm.y271727uy.worldgen;

import java.util.*;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.*;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.feature.*;
import rtgm.y271727uy.worldgen.feature.tree.*;

@GameTestHolder(RTGMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PalmPortTests {
    @GameTest(template="empty",timeoutTicks=600)
    public static void upstreamPalmParity(GameTestHelper helper)throws Exception {
        int count=0,generated=0,cocoa=0;
        try(var reader=ShrubPortTests.fixture("/rtgc-palm-golden.tsv")) {
            for(String line;(line=reader.readLine())!=null;) {
                if(line.startsWith("#"))continue;
                String[] row=line.split("\t");int x=Integer.parseInt(row[5]),y=Integer.parseInt(row[6]),z=Integer.parseInt(row[7]);
                var world=new PalmWorld(Integer.parseInt(row[4]),y,x,z,256);Random random=new Random(Long.parseLong(row[0]));
                var palm=new TreeRTGCocosNucifera();palm.setTrunkSize(Integer.parseInt(row[1]));palm.setCrownSize(Integer.parseInt(row[2]));palm.setNoLeaves(Boolean.parseBoolean(row[3]));
                boolean result=palm.generate(world,random,new BlockPos(x,y,z));
                helper.assertTrue(result==Boolean.parseBoolean(row[8]),"Palm return mismatch: "+line);
                helper.assertTrue(world.base.changed.size()==Integer.parseInt(row[9])&&world.digest().equals(row[10]),"Palm geometry mismatch: "+line);
                helper.assertTrue(random.nextLong()==Long.parseLong(row[11]),"Palm random stream mismatch: "+line);
                for(var state:world.base.changed.values()) {
                    if(state.is(Blocks.JUNGLE_LEAVES))helper.assertTrue(state.getValue(LeavesBlock.PERSISTENT),"Palm fronds must remain persistent");
                    if(state.is(Blocks.COCOA))cocoa++;
                }
                if(result)generated++;count++;
            }
        }
        helper.assertTrue(count==3888&&generated>100&&cocoa>0,"Incomplete palm coverage count="+count+" generated="+generated+" cocoa="+cocoa);helper.succeed();
    }

    @GameTest(template="empty",timeoutTicks=600)
    public static void modernPalmRegion(GameTestHelper helper) {
        var region=TreePortTests.flatRegion(helper,new ChunkPos(-1,-1),280);
        for(int x=-32;x<16;x++)for(int z=-32;z<16;z++)region.setBlock(new BlockPos(x,280,z),Blocks.SAND.defaultBlockState(),2);
        var world=new GenerationFeatureWorld(region);var palm=new TreeRTGCocosNucifera();palm.setTrunkSize(9);palm.setCrownSize(8);
        helper.assertTrue(palm.generate(world,new Random(1),new BlockPos(-1,281,-1)),"Palm rejected sand in modern region");world.finishLeaves();
        int logs=0,leaves=0;boolean crossed=false;
        for(int x=-12;x<12;x++)for(int z=-12;z<12;z++)for(int y=281;y<308;y++){
            var state=region.getBlockState(new BlockPos(x,y,z));boolean tree=state.is(Blocks.JUNGLE_WOOD)||state.is(Blocks.JUNGLE_LEAVES);
            if(state.is(Blocks.JUNGLE_WOOD))logs++;
            if(state.is(Blocks.JUNGLE_LEAVES)){leaves++;helper.assertTrue(state.getValue(LeavesBlock.PERSISTENT),"Modern palm frond lost persistence");}
            if(tree&&(x>=0||z>=0))crossed=true;
        }
        helper.assertTrue(logs>5&&leaves>10&&crossed,"Palm failed to span the chunk boundary");
        var ceiling=new PalmWorld(4,315,0,0,320);
        helper.assertTrue(!palm.generate(ceiling,new Random(0),new BlockPos(0,316,0))&&ceiling.base.changed.isEmpty(),"Palm crossed build ceiling");
        var bank=new TerrainNoise(0);ChunkPos selected=null;
        for(int x=-32;x<32&&selected==null;x++)for(int z=-32;z<32;z++){
            if(bank.simplexInstance(9).noise2f((x*16+8)/100f,(z*16+8)/100f)*5f+.8f>-.2f){selected=new ChunkPos(x,z);break;}
        }
        boolean batch=false;
        for(int seed=0;seed<1000&&!batch;seed++){
            var sparse=new PalmWorld(4,64,0,0,256);
            BeachPalms.decorate(sparse,bank,new Random(seed*0x9E3779B97F4A7C15L),selected,false);
            batch=sparse.base.changed.values().stream().anyMatch(s->s.is(Blocks.JUNGLE_WOOD));
        }
        helper.assertTrue(batch,"Beach palm batch never generated");
        for(int y:new int[]{62,69}){
            var sparse=new PalmWorld(4,y,0,0,256);
            for(int seed=0;seed<100;seed++)BeachPalms.decorate(sparse,bank,new Random(seed*0x9E3779B97F4A7C15L),selected,false);
            helper.assertTrue(sparse.base.changed.isEmpty(),"Palm batch ignored source height bounds");
        }
        var village=new PalmWorld(4,64,0,0,256);
        for(int seed=0;seed<100;seed++)BeachPalms.decorate(village,bank,new Random(seed),selected,true);
        helper.assertTrue(village.base.changed.isEmpty(),"Palms entered a village");helper.succeed();
    }

    @GameTest(template="empty",timeoutTicks=600)
    public static void beachPalmDispatch(GameTestHelper helper)throws Exception {
        var level=helper.getLevel();var random=level.getChunkSource().randomState();
        var bank=((ClimateRidges)random.sampler().weirdness()).noise();ChunkPos selected=null;
        try(var reader=ShrubPortTests.fixture("/rtgc-layout-golden.tsv")) {
            for(String line;selected==null&&(line=reader.readLine())!=null;){
                if(line.startsWith("#"))continue;String[] row=line.split("\t");
                if(Long.parseLong(row[0])!=bank.seed()||!row[6].equals("BEACH"))continue;
                int cx=Math.floorDiv(Integer.parseInt(row[1]),16),cz=Math.floorDiv(Integer.parseInt(row[2]),16);
                for(int x=cx-12;x<=cx+12&&selected==null;x++)for(int z=cz-12;z<=cz+12;z++){
                    var sparse=new PalmWorld(6,64,0,0,320);var chunk=new ChunkPos(x,z);
                    RtgDecorationPipeline.decorate(sparse,bank,chunk,false);
                    if(sparse.base.changed.values().stream().anyMatch(v->v.is(Blocks.JUNGLE_WOOD))){selected=chunk;break;}
                }
            }
        }
        helper.assertTrue(selected!=null,"Expected a real weighted beach dispatch containing a palm");
        var region=TreePortTests.flatRegion(helper,selected,64);
        for(int x=selected.getMinBlockX()-16;x<selected.getMinBlockX()+32;x++)for(int z=selected.getMinBlockZ()-16;z<selected.getMinBlockZ()+32;z++) {
            region.setBlock(new BlockPos(x,64,z),Blocks.SAND.defaultBlockState(),2);
        }
        RtgDecorationPipeline.decorate(region,region.getChunk(selected.x,selected.z),level.structureManager().forWorldGenRegion(region),random);
        var expected=new PalmWorld(6,64,0,0,320);RtgDecorationPipeline.decorate(expected,bank,selected,false);
        int logs=0,leaves=0;
        for(var entry:expected.base.changed.entrySet()){
            var xyz=entry.getKey().split(",");var pos=new BlockPos(Integer.parseInt(xyz[0]),Integer.parseInt(xyz[1]),Integer.parseInt(xyz[2]));
            var actual=region.getBlockState(pos);helper.assertTrue(actual.getBlock()==entry.getValue().getBlock(),
                    "Beach pipeline placement mismatch at "+pos+" expected "+entry.getValue()+" found "+actual);
            if(actual.is(Blocks.JUNGLE_WOOD))logs++;if(actual.is(Blocks.JUNGLE_LEAVES))leaves++;
        }
        helper.assertTrue(logs>5&&leaves>10,"Weighted beach decoration did not reach both palm materials");helper.succeed();
    }

    static final class PalmWorld implements FeatureWorld {
        final TreePortTests.TreeWorld base;
        PalmWorld(int s,int h,int x,int z,int max){base=new TreePortTests.TreeWorld(s,h,x,z,max);}
        public int minY(){return base.minY();}public int maxY(){return base.maxY();}
        public int surfaceY(int x,int z){return base.surfaceY(x,z);}
        public BlockState getBlockState(BlockPos pos){return base.getBlockState(pos);}
        public boolean setBlockState(BlockPos pos,BlockState state,int flags){return base.setBlockState(pos,state,flags);}
        String digest()throws Exception {
            StringBuilder all=new StringBuilder();base.changed.forEach((k,v)->{
                all.append(k).append('=');
                if(v.is(Blocks.JUNGLE_WOOD))all.append("jungle_log:none");
                else {all.append(BuiltInRegistries.BLOCK.getKey(v.getBlock()).getPath());
                    if(v.hasProperty(RotatedPillarBlock.AXIS))all.append(':').append(v.getValue(RotatedPillarBlock.AXIS).name().toLowerCase(Locale.ROOT));}
                all.append(';');
            });
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(all.toString().getBytes(StandardCharsets.UTF_8)));
        }
    }
}
