"""Compile unchanged RTGC blobs and taiga shrub/boulder entries against explicit legacy scenarios."""
from pathlib import Path
import hashlib
import json
import subprocess

ROOT = Path(__file__).resolve().parents[1]
UP = ROOT / 'refar/Realistic-Terrain-Generation-Community-master/Realistic-Terrain-Generation-Community-master/src/main/java'
SRC = ROOT / 'build/rtgc-boulder-oracle/src'
OUT = ROOT / 'build/rtgc-boulder-oracle/classes'


def write(name, text):
    path = SRC / name
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding='utf-8')


paths = ['rtg/api/world/gen/feature/WorldGenBlob.java',
         'rtg/api/world/gen/feature/WorldGenShrubRTG.java',
         'rtg/api/world/deco/DecoBoulder.java', 'rtg/api/world/deco/DecoShrub.java']
for name in paths:
    write(name, (UP / name).read_text(encoding='utf-8'))

write('net/minecraft/block/material/Material.java', '''package net.minecraft.block.material;
public enum Material {AIR(false),GRASS(false),GROUND(false),SAND(false),WATER(false),VINE(true),PLANTS(false),SNOW(true),OTHER(false);
final boolean replaceable;Material(boolean r){replaceable=r;}public boolean isReplaceable(){return replaceable;}}''')
write('net/minecraft/block/state/IBlockState.java', '''package net.minecraft.block.state;
public interface IBlockState {net.minecraft.block.Block getBlock();net.minecraft.block.material.Material getMaterial();}''')
write('net/minecraft/block/Block.java', '''package net.minecraft.block;
import net.minecraft.block.material.Material;import net.minecraft.block.state.IBlockState;
public class Block {public final String name;public final Material material;private final IBlockState state;
public Block(String n,Material m){name=n;material=m;state=new State(this);}public IBlockState getDefaultState(){return state;}
// Audited 1.12.2 block overrides; DOUBLE_PLANT here represents the grass variant.
public boolean isReplaceable(net.minecraft.world.World w,net.minecraft.util.math.BlockPos p){return name.equals("air")||name.equals("tall_grass")||material.isReplaceable();}
public record State(Block b) implements IBlockState {public Block getBlock(){return b;}public Material getMaterial(){return b.material;}public String toString(){return b.name;}}}''')
write('net/minecraft/block/BlockPlanks.java', 'package net.minecraft.block;public class BlockPlanks {public enum EnumType {SPRUCE}}')
write('net/minecraft/init/Blocks.java', '''package net.minecraft.init;
import net.minecraft.block.Block;import net.minecraft.block.material.Material;
public class Blocks {
public static final Block AIR=new Block("air",Material.AIR),GRASS=new Block("grass_block",Material.GRASS),DIRT=new Block("dirt",Material.GROUND),
SAND=new Block("sand",Material.SAND),STONE=new Block("stone",Material.OTHER),GRAVEL=new Block("gravel",Material.SAND),CLAY=new Block("clay",Material.GROUND),
WATER=new Block("water",Material.WATER),LOG=new Block("oak_log",Material.OTHER),LEAVES=new Block("oak_leaves",Material.OTHER),
SPRUCE_LOG=new Block("spruce_log",Material.OTHER),SPRUCE_LEAVES=new Block("spruce_leaves",Material.OTHER),REEDS=new Block("sugar_cane",Material.PLANTS),
SNOW_LAYER=new Block("snow",Material.SNOW),VINE=new Block("vine",Material.VINE),FLOWER=new Block("dandelion",Material.PLANTS),DOUBLE_PLANT=new Block("tall_grass",Material.PLANTS),
COBBLESTONE=new Block("cobblestone",Material.OTHER),MOSSY_COBBLESTONE=new Block("mossy_cobblestone",Material.OTHER);
}''')
write('net/minecraft/util/EnumFacing.java', 'package net.minecraft.util;public enum EnumFacing {UP,DOWN}')
write('net/minecraft/util/math/BlockPos.java', '''package net.minecraft.util.math;
public class BlockPos {private final int x,y,z;public BlockPos(int x,int y,int z){this.x=x;this.y=y;this.z=z;}
public int getX(){return x;}public int getY(){return y;}public int getZ(){return z;}public String key(){return getX()+","+getY()+","+getZ();}
public BlockPos add(int x,int y,int z){return new BlockPos(getX()+x,getY()+y,getZ()+z);}public BlockPos up(int y){return add(0,y,0);}
public static class MutableBlockPos extends BlockPos {private int a,b,c;public MutableBlockPos(){super(0,0,0);}public MutableBlockPos(BlockPos p){this();setPos(p.getX(),p.getY(),p.getZ());}
public int getX(){return a;}public int getY(){return b;}public int getZ(){return c;}
public MutableBlockPos setPos(int x,int y,int z){a=x;b=y;c=z;return this;}
public MutableBlockPos move(net.minecraft.util.EnumFacing f){b+=f==net.minecraft.util.EnumFacing.UP?1:-1;return this;}}}''')
write('net/minecraft/util/math/ChunkPos.java', 'package net.minecraft.util.math;public record ChunkPos(int x,int z) {}')
write('net/minecraft/world/gen/feature/WorldGenerator.java', '''package net.minecraft.world.gen.feature;
public abstract class WorldGenerator {public WorldGenerator(){}public WorldGenerator(boolean n){}public abstract boolean generate(net.minecraft.world.World w,java.util.Random r,net.minecraft.util.math.BlockPos p);}''')
write('net/minecraft/world/World.java', '''package net.minecraft.world;
import java.util.*;import net.minecraft.init.Blocks;import net.minecraft.block.Block;import net.minecraft.block.state.IBlockState;import net.minecraft.util.math.BlockPos;
public class World {
public final TreeMap<String,IBlockState> changed=new TreeMap<>();public final int scenario,height,x,z;
public World(int s,int h,int x,int z){scenario=s;height=h;this.x=x;this.z=z;}
public IBlockState getBlockState(BlockPos p){if(p.getY()<0||p.getY()>=256)return Blocks.AIR.getDefaultState();return changed.getOrDefault(p.key(),base(p));}
private IBlockState base(BlockPos p){int dx=p.getX()-x,dz=p.getZ()-z,y=p.getY();int top=height+(scenario==10&&dx>0?1:0);
if(scenario==9)return Blocks.AIR.getDefaultState();
if(scenario==6&&y==height-1&&dx==1&&dz==0)return Blocks.WATER.getDefaultState();
if(scenario==11&&y>=height&&(dx!=0||dz!=0))return Blocks.AIR.getDefaultState();
if(y>top){
 if(scenario==7&&(y==top+1||y==top+2)){int type=Math.floorMod(dx+dz,4);if(type==3)return Blocks.DOUBLE_PLANT.getDefaultState();if(y==top+1)return(switch(type){case 0->Blocks.FLOWER;case 1->Blocks.VINE;default->Blocks.SNOW_LAYER;}).getDefaultState();}
 if(scenario==8&&Math.abs(dx)<=1&&Math.abs(dz)<=1&&(y==top+1||y==top+2))return(y==top+1?Blocks.LOG:Blocks.LEAVES).getDefaultState();
 return Blocks.AIR.getDefaultState();}
return (switch(scenario){case 1->Blocks.STONE;case 2->Blocks.SAND;case 3->Blocks.CLAY;case 4->Blocks.LOG;case 5->y==top?Blocks.WATER:Blocks.DIRT;default->y==top?Blocks.GRASS:Blocks.DIRT;}).getDefaultState();}
public boolean isAirBlock(BlockPos p){return getBlockState(p).getBlock()==Blocks.AIR;}
public boolean setBlockState(BlockPos p,IBlockState s,int f){if(p.getY()<0||p.getY()>=256)return false;changed.put(p.key(),s);return true;}
public String digest()throws Exception{StringBuilder s=new StringBuilder();changed.forEach((k,v)->s.append(k).append('=').append(v).append(';'));return HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(s.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)));}
}''')
write('rtg/RTGConfig.java', 'package rtg;public class RTGConfig {public static boolean treesCanGenerateOnSand(){return true;}public static boolean shrubsBelowSurface(){return true;}}')
write('rtg/api/world/RTGWorld.java', '''package rtg.api.world;public record RTGWorld(net.minecraft.world.World world){
public Settings getGeneratorSettings(){return new Settings();}public static class Settings {public boolean useBoulders=true;}}''')
write('rtg/api/world/biome/IRealisticBiome.java', 'package rtg.api.world.biome;public interface IRealisticBiome {}')
write('rtg/api/util/ChunkInfo.java', 'package rtg.api.util;public record ChunkInfo(int height){public int getHeight(int x,int z){return height;}}')
write('net/minecraftforge/event/terraingen/DecorateBiomeEvent.java', 'package net.minecraftforge.event.terraingen;public class DecorateBiomeEvent {public static class Decorate {public enum EventType {TREE,ROCK}}}')
write('net/minecraftforge/event/terraingen/TerrainGen.java', '''package net.minecraftforge.event.terraingen;
public class TerrainGen {public static boolean decorate(net.minecraft.world.World w,java.util.Random r,net.minecraft.util.math.ChunkPos p,DecorateBiomeEvent.Decorate.EventType t){return true;}}''')
write('rtg/api/world/deco/DecoBase.java', '''package rtg.api.world.deco;import net.minecraft.util.math.*;
public abstract class DecoBase {public abstract void generate(rtg.api.world.biome.IRealisticBiome b,rtg.api.world.RTGWorld w,java.util.Random r,ChunkPos p,float river,boolean village,rtg.api.util.ChunkInfo info);
public static BlockPos getOffsetPos(ChunkPos p){return new BlockPos(p.x()*16+8,0,p.z()*16+8);}
public static int getRangedRandom(java.util.Random r,int min,int max){return min+r.nextInt(max-min+1);}
public static void tweakShrubLeaves(DecoShrub d,boolean c,boolean e){} }''')

# Extract the actual ring walk, retaining its conditional precedence for village checks.
source = (UP / 'rtg/api/util/BlockUtil.java').read_text(encoding='utf-8')
start = source.index('    public static boolean checkAreaMaterials(final MatchType matchType, final World world, final BlockPos origin, final int checkRadius, final Collection<Material> validMaterials)')
end = source.index('{', start) + 1
depth = 1
while depth:
    if source[end] == '{':
        depth += 1
    if source[end] == '}':
        depth -= 1
    end += 1
write('rtg/api/util/BlockUtil.java', '''package rtg.api.util;import java.util.*;import net.minecraft.world.World;import net.minecraft.util.math.BlockPos;import net.minecraft.util.math.BlockPos.MutableBlockPos;
import net.minecraft.block.material.Material;import net.minecraft.block.state.IBlockState;import net.minecraft.block.BlockPlanks.EnumType;import net.minecraft.init.Blocks;
public class BlockUtil {public enum MatchType {ANY,ALL,ALL_IGNORE_REPLACEABLE,NONE}
public static boolean isMaterialAir(Material m){return m==Material.AIR;}
public static IBlockState getStateLog(EnumType t){return Blocks.SPRUCE_LOG.getDefaultState();}public static IBlockState getStateLeaf(EnumType t){return Blocks.SPRUCE_LEAVES.getDefaultState();}
public static boolean checkAreaMaterials(MatchType t,World w,BlockPos p,int r,Material... m){return checkAreaMaterials(t,w,p,r,Arrays.asList(m));}
''' + source[start:end] + '\n}')
write('BoulderOracle.java', '''import java.util.*;import net.minecraft.world.World;import net.minecraft.init.Blocks;import net.minecraft.util.math.*;
import rtg.api.world.gen.feature.WorldGenBlob;import rtg.api.world.deco.*;
public class BoulderOracle {public static void main(String[] args)throws Exception {
for(long seed:new long[]{0,1,2,-1,123456789L,Long.MIN_VALUE})for(int size:new int[]{-1,0,2})for(boolean water:new boolean[]{false,true})for(int scenario=0;scenario<12;scenario++)
for(int height:new int[]{3,4,64,253})for(int[] loc:new int[][]{{0,0},{-16,15}})for(int offset:new int[]{0,2}){
World w=new World(scenario,height,loc[0],loc[1]);Random r=new Random(seed);
boolean result=new WorldGenBlob(Blocks.MOSSY_COBBLESTONE.getDefaultState(),size,List.of(Blocks.GRASS,Blocks.DIRT,Blocks.STONE,Blocks.GRAVEL,Blocks.CLAY,Blocks.SAND),water).generate(w,r,new BlockPos(loc[0],height+offset,loc[1]));
System.out.println("blob\t"+seed+"\t"+size+"\t"+water+"\t"+scenario+"\t"+height+"\t"+loc[0]+"\t"+loc[1]+"\t"+offset+"\t"+result+"\t"+w.changed.size()+"\t"+w.digest()+"\t"+r.nextLong());}
for(int seed=0;seed<64;seed++)for(int[] chunk:new int[][]{{0,0},{-2,-3}})for(int height:new int[]{0,1,59,60,64,95,96,100,101})for(int scenario:new int[]{0,5,7,9,11})for(boolean village:new boolean[]{false,true})for(boolean shrub:new boolean[]{false,true}){
World w=new World(scenario,height,chunk[0]*16+8,chunk[1]*16+8);Random r=new Random(seed);DecoBase deco=shrub?
new DecoShrub().setLogBlock(Blocks.SPRUCE_LOG.getDefaultState()).setLeavesBlock(Blocks.SPRUCE_LEAVES.getDefaultState()).setMaxY(100).setLoopMultiplier(3f).setChance(6):
new DecoBoulder().setBoulderBlock(Blocks.MOSSY_COBBLESTONE.getDefaultState()).setChance(20).setMaxY(95).setStrengthFactor(2f);
deco.generate(null,new rtg.api.world.RTGWorld(w),r,new ChunkPos(chunk[0],chunk[1]),0,village,new rtg.api.util.ChunkInfo(height));
System.out.println((shrub?"shrub":"boulder")+"\t"+seed+"\t"+chunk[0]+"\t"+chunk[1]+"\t"+height+"\t"+scenario+"\t"+village+"\t"+w.changed.size()+"\t"+w.digest()+"\t"+r.nextLong());}
}}''')
OUT.mkdir(parents=True, exist_ok=True)
subprocess.run(['javac', '-encoding', 'UTF-8', '-d', str(OUT)] + [str(p) for p in SRC.rglob('*.java')], check=True)
result = subprocess.run(['java', '-Xmx512m', '-cp', str(OUT), 'BoulderOracle'], check=True, capture_output=True, text=True)
(ROOT / 'src/test/resources/rtgc-boulder-golden.tsv').write_text('# Unmodified blob and taiga shrub/boulder entries; explicit replaceable/material scenarios.\n' + result.stdout, encoding='utf-8')
paths += ['rtg/api/util/BlockUtil.java', 'rtg/api/world/deco/collection/DecoCollectionTaiga.java']
(ROOT / 'src/test/resources/rtgc-boulder-source-sha256.json').write_text(json.dumps({p: hashlib.sha256((UP / p).read_bytes()).hexdigest() for p in paths}, indent=2) + '\n', encoding='utf-8')
print('Generated', len(result.stdout.splitlines()), 'blob/taiga decoration samples.')
