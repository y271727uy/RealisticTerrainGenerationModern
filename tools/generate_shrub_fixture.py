"""Compile unmodified RTGC shrub generator and DecoShrub against minimal legacy adapters."""
from pathlib import Path
import subprocess, hashlib, json
ROOT=Path(__file__).resolve().parents[1]
UP=ROOT/'refar/Realistic-Terrain-Generation-Community-master/Realistic-Terrain-Generation-Community-master/src/main/java'
SRC=ROOT/'build/rtgc-shrub-oracle/src'
OUT=ROOT/'build/rtgc-shrub-oracle/classes'
def write(name,text):
 p=SRC/name;p.parent.mkdir(parents=True,exist_ok=True);p.write_text(text,encoding='utf-8')
paths=['rtg/api/world/gen/feature/WorldGenShrubRTG.java','rtg/api/world/deco/DecoShrub.java']
for name in paths:write(name,(UP/name).read_text(encoding='utf-8'))
write('net/minecraft/block/material/Material.java','package net.minecraft.block.material;public enum Material {AIR,GRASS,GROUND,SAND,WATER,VINE,PLANTS,OTHER}')
write('net/minecraft/block/state/IBlockState.java','''package net.minecraft.block.state;
import net.minecraft.block.*;import net.minecraft.block.material.Material;
public interface IBlockState {Block getBlock();Material getMaterial();}''')
write('net/minecraft/block/Block.java','''package net.minecraft.block;
import net.minecraft.block.material.Material;import net.minecraft.block.state.IBlockState;
public class Block {public final String name;public final Material material;final IBlockState state;
public Block(String n,Material m){name=n;material=m;state=new State(this);}public IBlockState getDefaultState(){return state;}
public record State(Block b) implements IBlockState {public Block getBlock(){return b;}public Material getMaterial(){return b.material;}public String toString(){return b.name;}}
}''')
write('net/minecraft/init/Blocks.java','''package net.minecraft.init;
import net.minecraft.block.Block;import net.minecraft.block.material.Material;
public class Blocks {
public static final Block AIR=new Block("air",Material.AIR),GRASS=new Block("grass_block",Material.GRASS),DIRT=new Block("dirt",Material.GROUND),
SAND=new Block("sand",Material.SAND),STONE=new Block("stone",Material.OTHER),WATER=new Block("water",Material.WATER),
LOG=new Block("oak_log",Material.OTHER),LEAVES=new Block("oak_leaves",Material.OTHER),REEDS=new Block("sugar_cane",Material.PLANTS),
SNOW_LAYER=new Block("snow",Material.OTHER),VINE=new Block("vine",Material.VINE),FLOWER=new Block("dandelion",Material.PLANTS);
}''')
write('net/minecraft/util/math/BlockPos.java','''package net.minecraft.util.math;
public record BlockPos(int x,int y,int z){public int getX(){return x;}public int getY(){return y;}public int getZ(){return z;}
public String key(){return x+","+y+","+z;}}''')
write('net/minecraft/util/math/ChunkPos.java','package net.minecraft.util.math;public record ChunkPos(int x,int z) {}')
write('net/minecraft/world/World.java','''package net.minecraft.world;
import java.util.*;import net.minecraft.init.Blocks;import net.minecraft.block.state.IBlockState;import net.minecraft.util.math.BlockPos;
public class World {
public final TreeMap<String,IBlockState> changed=new TreeMap<>();public final int scenario,height;
public World(int s,int h){scenario=s;height=h;}
public IBlockState getBlockState(BlockPos p){if(p.y()<0||p.y()>=256)return Blocks.AIR.getDefaultState();return changed.getOrDefault(p.key(),base(p));}
IBlockState base(BlockPos p){int top=height+(scenario==6&&p.x()>0?1:0);
if(scenario==7)return Blocks.AIR.getDefaultState();
if(p.y()>top){if(scenario==4&&p.y()==top+1&&Math.abs(p.x())<=8&&Math.abs(p.z())<=8)return (switch(Math.floorMod(p.x()+p.z(),5)){case 0->Blocks.REEDS;case 1->Blocks.STONE;case 2->Blocks.SNOW_LAYER;case 3->Blocks.VINE;default->Blocks.FLOWER;}).getDefaultState();return Blocks.AIR.getDefaultState();}
if(scenario==1)return Blocks.SAND.getDefaultState();if(scenario==2)return Blocks.STONE.getDefaultState();
if(scenario==3&&p.y()==top)return Blocks.WATER.getDefaultState();if(scenario==5&&p.y()==top)return Blocks.SNOW_LAYER.getDefaultState();
return (p.y()==top?Blocks.GRASS:Blocks.DIRT).getDefaultState();}
public boolean setBlockState(BlockPos p,IBlockState s,int flags){if(p.y()<0||p.y()>=256)return false;changed.put(p.key(),s);return true;}
public String digest() throws Exception{StringBuilder all=new StringBuilder();changed.forEach((k,v)->all.append(k).append('=').append(v).append(';'));
return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(all.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)));}
}''')
write('net/minecraft/world/gen/feature/WorldGenerator.java','package net.minecraft.world.gen.feature;public abstract class WorldGenerator {public abstract boolean generate(net.minecraft.world.World w,java.util.Random r,net.minecraft.util.math.BlockPos p);}')
write('rtg/RTGConfig.java','package rtg;public class RTGConfig {public static boolean sand,below;public static boolean treesCanGenerateOnSand(){return sand;}public static boolean shrubsBelowSurface(){return below;}}')
write('net/minecraft/block/BlockPlanks.java','package net.minecraft.block;public class BlockPlanks {public enum EnumType {SPRUCE}}')
write('rtg/api/util/BlockUtil.java','package rtg.api.util;import net.minecraft.block.state.IBlockState;import net.minecraft.block.BlockPlanks.EnumType;import net.minecraft.init.Blocks;public class BlockUtil {public static IBlockState getStateLog(EnumType t){return Blocks.LOG.getDefaultState();}public static IBlockState getStateLeaf(EnumType t){return Blocks.LEAVES.getDefaultState();}}')
write('rtg/api/world/RTGWorld.java','package rtg.api.world;public record RTGWorld(net.minecraft.world.World world) {}')
write('rtg/api/world/biome/IRealisticBiome.java','package rtg.api.world.biome;public interface IRealisticBiome {}')
write('rtg/api/util/ChunkInfo.java','package rtg.api.util;public record ChunkInfo(int height) {public int getHeight(int x,int z){return height;}}')
write('net/minecraftforge/event/terraingen/DecorateBiomeEvent.java','package net.minecraftforge.event.terraingen;public class DecorateBiomeEvent {public static class Decorate {public enum EventType {TREE}}}')
write('net/minecraftforge/event/terraingen/TerrainGen.java','package net.minecraftforge.event.terraingen;public class TerrainGen {public static boolean decorate(net.minecraft.world.World w,java.util.Random r,net.minecraft.util.math.ChunkPos p,DecorateBiomeEvent.Decorate.EventType t){return true;}}')
write('rtg/api/world/deco/DecoBase.java','''package rtg.api.world.deco;
import net.minecraft.util.math.*;public abstract class DecoBase {
public abstract void generate(rtg.api.world.biome.IRealisticBiome b,rtg.api.world.RTGWorld w,java.util.Random r,ChunkPos p,float river,boolean village,rtg.api.util.ChunkInfo info);
public static BlockPos getOffsetPos(ChunkPos p){return new BlockPos(p.x()*16+8,0,p.z()*16+8);}
public static void tweakShrubLeaves(DecoShrub d,boolean c,boolean e){} }''')
write('ShrubOracle.java','''import java.util.*;import net.minecraft.world.World;import net.minecraft.util.math.*;import net.minecraft.init.Blocks;
import rtg.api.world.gen.feature.WorldGenShrubRTG;import rtg.api.world.deco.DecoShrub;
public class ShrubOracle {
public static void main(String[] args) throws Exception {
for(long seed:new long[]{0,1,-1,123456789L,Long.MIN_VALUE})for(int size:new int[]{1,2,3,4,5,7,9})
for(boolean onSand:new boolean[]{false,true})for(boolean below:new boolean[]{false,true})for(boolean sand:new boolean[]{false,true})
for(int[] loc:new int[][]{{0,0},{-16,15}})for(int y:new int[]{64,66})for(int scenario=0;scenario<8;scenario++){
rtg.RTGConfig.sand=onSand;rtg.RTGConfig.below=below;World w=new World(scenario,64);Random r=new Random(seed);
boolean result=new WorldGenShrubRTG(size,Blocks.LOG.getDefaultState(),Blocks.LEAVES.getDefaultState(),sand).generate(w,r,new BlockPos(loc[0],y,loc[1]));
System.out.println("geometry\t"+seed+"\t"+size+"\t"+onSand+"\t"+below+"\t"+sand+"\t"+loc[0]+"\t"+y+"\t"+loc[1]+"\t"+scenario+"\t"+w.changed.size()+"\t"+w.digest()+"\t"+r.nextLong()+"\t"+result);
}
for(long seed=0;seed<256;seed++)for(int[] chunk:new int[][]{{0,0},{-2,-3},{3,2}})for(int y:new int[]{0,1,64,110,111})for(int scenario=0;scenario<5;scenario++)for(boolean village:new boolean[]{false,true}){
rtg.RTGConfig.sand=true;rtg.RTGConfig.below=true;World w=new World(scenario,y);Random r=new Random(seed);
DecoShrub deco=new DecoShrub().setMaxY(110).setLoops(1).setChance(36);
deco.generate(null,new rtg.api.world.RTGWorld(w),r,new ChunkPos(chunk[0],chunk[1]),0,village,new rtg.api.util.ChunkInfo(y));
System.out.println("deco\t"+seed+"\t"+chunk[0]+"\t"+chunk[1]+"\t"+y+"\t"+scenario+"\t"+village+"\t"+w.changed.size()+"\t"+w.digest()+"\t"+r.nextLong());
}
}
}''')
OUT.mkdir(parents=True,exist_ok=True)
subprocess.run(['javac','-encoding','UTF-8','-d',str(OUT)]+[str(p) for p in SRC.rglob('*.java')],check=True)
r=subprocess.run(['java','-cp',str(OUT),'ShrubOracle'],check=True,capture_output=True,text=True)
(ROOT/'src/test/resources/rtgc-shrub-golden.tsv').write_text('# Unmodified WorldGenShrubRTG and DecoShrub, fresh per case. Geometry and decoration traces.\n'+r.stdout,encoding='utf-8')
paths+=['rtg/RTGConfig.java','rtg/api/world/deco/DecoBase.java','rtg/world/biome/realistic/vanilla/RealisticBiomeVanillaPlains.java','rtg/api/util/ChunkInfo.java']
(ROOT/'src/test/resources/rtgc-shrub-source-sha256.json').write_text(json.dumps({p:hashlib.sha256((UP/p).read_bytes()).hexdigest() for p in paths},indent=2)+'\n',encoding='utf-8')
print('Generated',len(r.stdout.splitlines()),'independent shrub geometry/decoration traces.')
