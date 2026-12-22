"""Compile unmodified WorldGenLog with explicit legacy material scenarios."""
from pathlib import Path
import runpy,shutil,subprocess,json,hashlib
ROOT=Path(__file__).resolve().parents[1];g=runpy.run_path(str(ROOT/'tools/generate_tree_fixture.py'))
UP=g['UP'];SRC=ROOT/'build/rtgc-log-oracle/src';OUT=ROOT/'build/rtgc-log-oracle/classes'
for old in g['SRC'].rglob('*.java'):
    p=SRC/old.relative_to(g['SRC']);p.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(old,p)
def write(name,text):
    p=SRC/name;p.parent.mkdir(parents=True,exist_ok=True);p.write_text(text,encoding='utf-8')
name='rtg/api/world/gen/feature/WorldGenLog.java';write(name,(UP/name).read_text(encoding='utf-8'))
write('javax/annotation/Nonnull.java','package javax.annotation;public @interface Nonnull {}')
write('rtg/api/util/Logger.java','package rtg.api.util;public class Logger {}')
p=SRC/'net/minecraft/block/material/Material.java';s=p.read_text().replace('OTHER}', 'ROCK,OTHER}');p.write_text(s)
p=SRC/'net/minecraft/init/Blocks.java';s=p.read_text().replace('STONE=new Block("stone",Material.OTHER)','STONE=new Block("stone",Material.ROCK)');p.write_text(s)
p=SRC/'net/minecraft/util/math/BlockPos.java';s=p.read_text();s=s[:-2]+'''
public static class MutableBlockPos extends BlockPos {
int a,b,c;public MutableBlockPos(BlockPos p){super(0,0,0);setPos(p.getX(),p.getY(),p.getZ());}
public MutableBlockPos setPos(int x,int y,int z){a=x;b=y;c=z;return this;}
public int getX(){return a;}public int getY(){return b;}public int getZ(){return c;}
public int x(){return a;}public int y(){return b;}public int z(){return c;}
public String key(){return a+","+b+","+c;}}
}
''';p.write_text(s)
p=SRC/'rtg/api/util/BlockUtil.java';s=p.read_text().replace('public class BlockUtil {','''public class BlockUtil {
public enum MatchType {ALL}
public static boolean checkVerticalBlocks(MatchType m,net.minecraft.world.World w,net.minecraft.util.math.BlockPos p,int d,net.minecraft.block.Block b){return w.getBlockState(p.up(d)).getBlock()==b;}
''');p.write_text(s)
write('net/minecraft/world/World.java','''package net.minecraft.world;
import java.util.*;import net.minecraft.init.Blocks;import net.minecraft.block.state.IBlockState;import net.minecraft.util.math.BlockPos;
public class World {
public final TreeMap<String,IBlockState> changed=new TreeMap<>();public final int scenario,height,x,z;
public World(int s,int h){this(s,h,0,0);}public World(int s,int h,int x,int z){scenario=s;height=h;this.x=x;this.z=z;}
public IBlockState getBlockState(BlockPos p){if(p.getY()<0||p.getY()>=256)return Blocks.AIR.getDefaultState();return changed.getOrDefault(p.key(),base(p));}
IBlockState base(BlockPos p){int dx=p.getX()-x,dz=p.getZ()-z;
if(scenario==1&&p.getY()==height+2&&dx==0&&dz==0)return Blocks.STONE.getDefaultState();
if(scenario==2&&p.getY()>=height-1&&(Math.abs(dx)>1||Math.abs(dz)>1))return Blocks.AIR.getDefaultState();
if(scenario==3&&p.getY()==height&&(dx==2||dz==2))return Blocks.WATER.getDefaultState();
if(scenario==6&&p.getY()==height+2&&dx==0&&dz==0)return Blocks.FLOWER.getDefaultState();
if(scenario==7&&dx==0&&dz==0&&p.getY()>=height-1)return Blocks.AIR.getDefaultState();
if(scenario==8&&p.getY()==height&&(dx==2||dz==2))return Blocks.AIR.getDefaultState();
if(scenario==9&&p.getY()==height+1&&(dx==3||dz==3))return Blocks.LOG.getDefaultState();
if(p.getY()>height)return Blocks.AIR.getDefaultState();return(scenario==4?Blocks.SAND:scenario==5?Blocks.STONE:p.getY()==height?Blocks.GRASS:Blocks.DIRT).getDefaultState();}
public boolean setBlockState(BlockPos p,IBlockState s,int flags){if(p.getY()<0||p.getY()>=256)return false;changed.put(p.key(),s);return true;}
public boolean isBlockLoaded(BlockPos p){return true;}public boolean isAirBlock(BlockPos p){return getBlockState(p).getBlock()==Blocks.AIR;}public void checkLight(BlockPos p){}
public String digest()throws Exception{StringBuilder s=new StringBuilder();changed.forEach((k,v)->s.append(k).append('=').append(v).append(';'));return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(s.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)));}
}''')
write('LogOracle.java','''import java.util.*;import net.minecraft.world.World;import net.minecraft.init.Blocks;import net.minecraft.util.math.BlockPos;import rtg.api.world.gen.feature.WorldGenLog;
public class LogOracle {public static void main(String[] args)throws Exception{
for(long seed:new Random(123456789L).longs(32).toArray())for(int length:new int[]{1,3,4,6,9})for(int scenario=0;scenario<10;scenario++)for(int[] loc:new int[][]{{0,0},{-16,15},{15,-16}})for(int offset:new int[]{0,1,2}){
World w=new World(scenario,64,loc[0],loc[1]);Random r=new Random(seed);
boolean result=new WorldGenLog(Blocks.LOG.getDefaultState(),Blocks.LEAVES.getDefaultState(),length).generate(w,r,new BlockPos(loc[0],64+offset,loc[1]));
System.out.println(seed+"\t"+length+"\t"+scenario+"\t"+loc[0]+"\t"+(64+offset)+"\t"+loc[1]+"\t"+result+"\t"+w.changed.size()+"\t"+w.digest()+"\t"+r.nextLong());
}}}''')
OUT.mkdir(parents=True,exist_ok=True)
subprocess.run(['javac','-encoding','UTF-8','-d',str(OUT)]+[str(p) for p in SRC.rglob('*.java')],check=True)
r=subprocess.run(['java','-cp',str(OUT),'LogOracle'],check=True,capture_output=True,text=True)
(ROOT/'src/test/resources/rtgc-log-golden.tsv').write_text('# Unmodified WorldGenLog, explicit material/vertical-check adapters.\n'+r.stdout,encoding='utf-8')
paths=[name,'rtg/api/world/deco/DecoFallenTree.java','rtg/api/util/BlockUtil.java','rtg/api/world/deco/collection/DecoCollectionTaiga.java']
(ROOT/'src/test/resources/rtgc-log-source-sha256.json').write_text(json.dumps({p:hashlib.sha256((UP/p).read_bytes()).hexdigest() for p in paths},indent=2)+'\n',encoding='utf-8')
print('Generated',len(r.stdout.splitlines()),'independent fallen-log samples.')
