"""Compile unmodified crops/flowers with minimal legacy adapters."""
from pathlib import Path
import runpy, shutil, subprocess, hashlib, json
ROOT=Path(__file__).resolve().parents[1]
g=runpy.run_path(str(ROOT/'tools/generate_shrub_fixture.py'))
UP=g['UP']; SRC=ROOT/'build/rtgc-plant-oracle/src'; OUT=ROOT/'build/rtgc-plant-oracle/classes'
for old in g['SRC'].rglob('*.java'):
    p=SRC/old.relative_to(g['SRC']); p.parent.mkdir(parents=True,exist_ok=True); shutil.copyfile(old,p)
def write(name,text):
    p=SRC/name; p.parent.mkdir(parents=True,exist_ok=True); p.write_text(text,encoding='utf-8')
paths=['rtg/api/world/gen/feature/WorldGenCrops.java','rtg/api/world/gen/feature/WorldGenFlowersRTG.java']
for name in paths: write(name,(UP/name).read_text(encoding='utf-8'))
write('javax/annotation/ParametersAreNonnullByDefault.java','package javax.annotation;public @interface ParametersAreNonnullByDefault {}')
write('net/minecraft/block/state/IBlockState.java','package net.minecraft.block.state;public interface IBlockState {net.minecraft.block.Block getBlock();net.minecraft.block.material.Material getMaterial();IBlockState withProperty(String key,int value);}')
write('net/minecraft/block/Block.java','''package net.minecraft.block;import net.minecraft.block.state.IBlockState;import net.minecraft.block.material.Material;
public class Block {public final String name;public final Material material;final IBlockState state;
public Block(String n,Material m){name=n;material=m;state=new State(this,"",0);}public IBlockState getDefaultState(){return state;}
public boolean isLeaves(IBlockState s,net.minecraft.world.World w,net.minecraft.util.math.BlockPos p){return name.equals("oak_leaves");}
public record State(Block b,String key,int value) implements IBlockState {public Block getBlock(){return b;}public Material getMaterial(){return b.material;}public IBlockState withProperty(String k,int v){return new State(b,k,v);}public String toString(){return b.name+(key.isEmpty()?"":"["+key+"="+value+"]");}}}''')
write('net/minecraft/block/BlockCrops.java','package net.minecraft.block;public class BlockCrops extends Block {final int max;public BlockCrops(String n,int max){super(n,net.minecraft.block.material.Material.PLANTS);this.max=max;}public int getMaxAge(){return max;}public net.minecraft.block.state.IBlockState withAge(int age){return getDefaultState().withProperty("age",age);}}')
write('net/minecraft/block/BlockFarmland.java','package net.minecraft.block;public class BlockFarmland {public static final String MOISTURE="moisture";}')
write('net/minecraft/block/BlockFlower.java','''package net.minecraft.block;import net.minecraft.world.World;import net.minecraft.util.math.BlockPos;import net.minecraft.block.state.IBlockState;
public class BlockFlower extends Block {public enum EnumFlowerType {POPPY,BLUE_ORCHID,ALLIUM,HOUSTONIA,RED_TULIP,ORANGE_TULIP,WHITE_TULIP,PINK_TULIP,OXEYE_DAISY,DANDELION}
public BlockFlower(String n){super(n,net.minecraft.block.material.Material.PLANTS);}public boolean canPlaceBlockAt(World w,BlockPos p){return w.isAirBlock(p)&&w.canPlant(p);}public boolean canBlockStay(World w,BlockPos p,IBlockState s){return w.canPlant(p);}}''')
p=SRC/'net/minecraft/init/Blocks.java'
s=p.read_text().replace('public class Blocks {','''public class Blocks {
public static final net.minecraft.block.BlockCrops WHEAT=new net.minecraft.block.BlockCrops("wheat",7),CARROTS=new net.minecraft.block.BlockCrops("carrots",7),POTATOES=new net.minecraft.block.BlockCrops("potatoes",7),BEETROOTS=new net.minecraft.block.BlockCrops("beetroots",3);
public static final Block FARMLAND=new Block("farmland",Material.GROUND);''');p.write_text(s)
p=SRC/'net/minecraft/world/World.java';s=p.read_text().replace('public IBlockState getBlockState','''public final Provider provider=new Provider();public static class Provider {public int getDimension(){return 0;}}
public boolean canPlant(BlockPos p){IBlockState b=getBlockState(new BlockPos(p.x(),p.y()-1,p.z()));return scenario!=6&&(b.getMaterial()==net.minecraft.block.material.Material.GRASS||b.getMaterial()==net.minecraft.block.material.Material.GROUND);}
public boolean isAirBlock(BlockPos p){return getBlockState(p).getBlock()==Blocks.AIR;}
public boolean setBlockState(BlockPos p,IBlockState s){return setBlockState(p,s,2);}
public IBlockState getBlockState''');p.write_text(s)
p=SRC/'net/minecraft/world/World.java';s=p.read_text().replace('height+(scenario==6&&p.x()>0?1:0)', 'height');p.write_text(s)
p=SRC/'rtg/api/util/BlockUtil.java';s=p.read_text().replace('public class BlockUtil {','''public class BlockUtil {public static IBlockState getStateFlower(net.minecraft.block.BlockFlower.EnumFlowerType t){String n=t.name().toLowerCase(java.util.Locale.ROOT);if(n.equals("houstonia"))n="azure_bluet";return new net.minecraft.block.BlockFlower(n).getDefaultState();}''');p.write_text(s)
write('rtg/api/util/Logger.java','package rtg.api.util;public class Logger {public static void error(String s,Object... args){}}')
write('com/google/common/collect/Iterables.java','package com.google.common.collect;public class Iterables {public static <T> T get(java.lang.Iterable<T> list,int i){for(T t:list)if(i--==0)return t;throw new IllegalArgumentException();}}')
write('PlantOracle.java','''import java.util.*;import net.minecraft.world.World;import net.minecraft.util.math.BlockPos;import net.minecraft.block.BlockFlower.EnumFlowerType;import rtg.api.world.gen.feature.*;
public class PlantOracle {public static void main(String[] args)throws Exception {
for(long seed=0;seed<64;seed++)for(int type=0;type<4;type++)for(boolean water:new boolean[]{false,true})for(int scenario:new int[]{0,1,2,3,4,6})for(int y:new int[]{64,66,90}) {
World w=new World(scenario,64);Random r=new Random(seed);boolean result=new WorldGenCrops(type,4,4,2,water).generate(w,r,new BlockPos(0,y,0));
System.out.println("crop\t"+seed+"\t"+type+"\t"+water+"\t"+scenario+"\t"+y+"\t"+result+"\t"+w.changed.size()+"\t"+w.digest()+"\t"+r.nextLong());}
for(long seed=0;seed<64;seed++)for(int scenario:new int[]{0,1,2,3,4,6})for(int y:new int[]{64,65,66,255}) {
World w=new World(scenario,64);Random r=new Random(seed);boolean result=new WorldGenFlowersRTG(List.of(EnumFlowerType.values())).generate(w,r,new BlockPos(0,y,0));
System.out.println("flower\t"+seed+"\t"+scenario+"\t"+y+"\t"+result+"\t"+w.changed.size()+"\t"+w.digest()+"\t"+r.nextLong());}
}}''')
OUT.mkdir(parents=True,exist_ok=True)
subprocess.run(['javac','-encoding','UTF-8','-d',str(OUT)]+[str(p) for p in SRC.rglob('*.java')],check=True)
r=subprocess.run(['java','-cp',str(OUT),'PlantOracle'],check=True,capture_output=True,text=True)
(ROOT/'src/test/resources/rtgc-plant-golden.tsv').write_text('# Unmodified crops/flowers, explicit flower declaration order.\n'+r.stdout,encoding='utf-8')
paths+=['rtg/api/world/deco/DecoCrop.java','rtg/api/world/deco/DecoFlowersRTG.java','rtg/world/biome/realistic/vanilla/RealisticBiomeVanillaPlains.java']
(ROOT/'src/test/resources/rtgc-plant-source-sha256.json').write_text(json.dumps({p:hashlib.sha256((UP/p).read_bytes()).hexdigest() for p in paths},indent=2)+'\n')
print('Generated',len(r.stdout.splitlines()),'independent crop/flower samples.')
