"""Unmodified RTGC generators for the Biomes O' Plenty tree shapes, on the conifer oracle's block adapter."""
from pathlib import Path
import hashlib, json, re, runpy, shutil, subprocess
ROOT = Path(__file__).resolve().parents[1]
g = runpy.run_path(str(ROOT / 'tools/generate_conifer_fixture.py'))
UP = g['UP']
SRC = ROOT / 'build/rtgc-bop-tree-oracle/src'
OUT = ROOT / 'build/rtgc-bop-tree-oracle/classes'
shutil.rmtree(SRC, ignore_errors=True)
for old in g['SRC'].rglob('*.java'):
    if old.name.endswith('Oracle.java'):
        continue
    target = SRC / old.relative_to(g['SRC'])
    target.parent.mkdir(parents=True, exist_ok=True)
    shutil.copyfile(old, target)


def write(name, text):
    path = SRC / name
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding='utf-8')


TREES = 'rtg/api/world/gen/feature/tree/'
paths = [TREES + 'bop/TreeBOP' + n + '.java' for n in ['BaseEucalyptus', 'MediumEucalyptus', 'MediumFir', 'Jacaranda', 'TropicalRainforest']]
paths += [TREES + 'rtg/TreeRTGBetulaUtilis.java', TREES + 'rtg/RTG3DBranch.java', TREES + 'rtg/RTGTreeBranch.java', TREES + 'rtg/RTGBranch.java', TREES + 'rtg/BranchVector.java', TREES + 'rtg/SkylightTracker.java',
          'rtg/api/util/NormalBasis.java', 'rtg/api/util/FractionalBlockPos.java']
for name in paths:
    write(name, (UP / name).read_text(encoding='utf-8'))
write(TREES + 'bop/BOPTreeMaterials.java', '''package rtg.api.world.gen.feature.tree.bop;
import net.minecraft.block.*;import net.minecraft.block.state.IBlockState;import net.minecraft.init.Blocks;
public class BOPTreeMaterials {
public final IBlockState log=Blocks.LOG.getDefaultState(),leaves=Blocks.LEAVES.getDefaultState(),branches=log.withProperty(BlockLog.LOG_AXIS,BlockLog.EnumAxis.NONE);
public static final BOPTreeMaterials eucalyptus=new BOPTreeMaterials(),jacaranda=eucalyptus,mahogany=eucalyptus,fir=eucalyptus;
}''')
write('rtg/api/util/Logger.java', 'package rtg.api.util;public class Logger {public static void info(String s,Object... a){}public static void debug(String s,Object... a){}public static void error(String s,Object... a){}}')
write('biomesoplenty/api/block/BOPBlocks.java', '''package biomesoplenty.api.block;
import net.minecraft.block.state.IBlockState;import net.minecraft.init.Blocks;
public class BOPBlocks {
public record Paged(IBlockState state) {public IBlockState getStateFromMeta(int meta) {return state;}}
public static final Paged leaves_1=new Paged(Blocks.LEAVES.getDefaultState()),log_0=new Paged(Blocks.LOG.getDefaultState());
}''')
write('net/minecraft/util/math/Vec3d.java', '''package net.minecraft.util.math;
public class Vec3d {
public final double x,y,z;
public Vec3d(double x,double y,double z) {this.x=x;this.y=y;this.z=z;}
public Vec3d normalize() {double d=(double)(float)Math.sqrt(x*x+y*y+z*z);return d<1.0E-4D?new Vec3d(0,0,0):new Vec3d(x/d,y/d,z/d);}
public double dotProduct(Vec3d o) {return x*o.x+y*o.y+z*o.z;}
public Vec3d scale(double f) {return new Vec3d(x*f,y*f,z*f);}
public Vec3d add(Vec3d o) {return new Vec3d(x+o.x,y+o.y,z+o.z);}
public Vec3d subtract(Vec3d o) {return new Vec3d(x-o.x,y-o.y,z-o.z);}
public double lengthSquared() {return x*x+y*y+z*z;}
public double lengthVector() {return Math.sqrt(lengthSquared());}
public double length() {return lengthVector();}
}''')
p = SRC / 'net/minecraft/util/math/BlockPos.java'
text = p.read_text(encoding='utf-8')
for name, call in [('north', '0,0,-1'), ('west', '-1,0,0')]:
    if f'BlockPos {name}()' not in text:
        text = text.replace('public BlockPos up(){', f'public BlockPos {name}(){{return add({call});}}public BlockPos up(){{', 1)
p.write_text(text, encoding='utf-8')
p = SRC / 'net/minecraft/init/Blocks.java'
text = p.read_text(encoding='utf-8')
if 'LOG2' not in text:
    p.write_text(text.rstrip()[:-1] + 'public static final Block LOG2=new Block("log2",net.minecraft.block.material.Material.WOOD);}', encoding='utf-8')
base = (UP / (TREES + 'rtg/TreeRTG.java')).read_text(encoding='utf-8')
p = SRC / (TREES + 'rtg/TreeRTG.java')
tree = p.read_text(encoding='utf-8')
extra = []
for signature in ['    public void leafLine(World world, Random rand, RTGBranch branch, int distanceFromLog, SkylightTracker lightTracker) {',
                  '    protected boolean placeLogBlock(World world, BlockPos pos, int generateFlag, SkylightTracker tracker) {',
                  '    protected boolean placeLogBlock(World world, BlockPos pos, SkylightTracker tracker) {',
                  '    protected boolean placeBranchBlock(World world, BlockPos pos, SkylightTracker tracker) {',
                  '    protected boolean placeTrunkBlock(World world, BlockPos pos, SkylightTracker tracker) {',
                  '    protected boolean placeLeavesBlock(World world, BlockPos pos, int generateFlag, SkylightTracker tracker) {',
                  '    protected boolean placeLeavesBlock(World world, BlockPos pos, SkylightTracker tracker) {',
                  '    protected boolean placeLeavesBlock(World world, BlockPos pos, Random rand, SkylightTracker tracker) {',
                  '    protected boolean inAir(World world, BlockPos below) {',
                  '    protected BlockPos dropToGround(World world, BlockPos pos) {']:
    if signature.strip() not in tree:
        g_method = g['method'](signature)
        extra.append(g_method)
helpers = 'public final double jigger(Random random,double range){return range-random.nextDouble()*2.0*range;}\nprotected boolean canGrowInWater=false;\n'
p.write_text(tree.rstrip()[:-1] + helpers + '\n'.join(extra) + '\n}', encoding='utf-8')
write('BopTreeOracle.java', '''import java.util.*;import net.minecraft.world.World;import net.minecraft.init.Blocks;import net.minecraft.util.math.BlockPos;
import rtg.api.world.gen.feature.tree.bop.*;import rtg.api.world.gen.feature.tree.rtg.*;
public class BopTreeOracle {public static void main(String[] args) throws Exception {
for(long seed:new long[]{0,1,-1,123456789L}) for(String kind:new String[]{"fir","redwood","jacaranda","eucalyptus","mahogany","himalayan_birch"})
for(int height:kind.equals("jacaranda")?new int[]{3,9,16,24}:new int[]{3,9,16,24,38}) for(int scenario=0;scenario<6;scenario++) for(int[] loc:new int[][]{{0,0},{-16,15}}) for(int lift:new int[]{0,5}) {
World w=new World(scenario,64,loc[0],loc[1]);Random r=new Random(seed);
TreeRTG t=switch(kind) {case "jacaranda" -> new TreeBOPJacaranda();case "eucalyptus" -> new TreeBOPMediumEucalyptus();
case "mahogany" -> new TreeBOPTropicalRainforest();case "himalayan_birch" -> new TreeRTGBetulaUtilis();
default -> {TreeBOPMediumFir fir=new TreeBOPMediumFir();if(kind.equals("redwood")) fir.setWideningRate(.2f);yield fir;}};
t.setLogBlock(Blocks.LOG.getDefaultState());t.setLeavesBlock(Blocks.LEAVES.getDefaultState());
t.setBranchBlock(Blocks.LOG.getDefaultState().withProperty(net.minecraft.block.BlockLog.LOG_AXIS,net.minecraft.block.BlockLog.EnumAxis.NONE));
t.setTreeSize(height,r);boolean result=t.generate(w,r,new BlockPos(loc[0],65+lift,loc[1]));
System.out.println(seed+"\\t"+kind+"\\t"+height+"\\t"+scenario+"\\t"+loc[0]+"\\t"+loc[1]+"\\t"+lift+"\\t"+t.getTrunkSize()+"\\t"+t.getCrownSize()+"\\t"+Integer.toHexString(Float.floatToIntBits(t.estimatedSize()))+"\\t"+t.furthestLikelyExtension()+"\\t"+result+"\\t"+w.changed.size()+"\\t"+w.digest()+"\\t"+r.nextLong());
}}}''')
shutil.rmtree(OUT, ignore_errors=True)
OUT.mkdir(parents=True)
subprocess.run(['javac', '-encoding', 'UTF-8', '-d', str(OUT)] + [str(f) for f in SRC.rglob('*.java')], check=True)
result = subprocess.run(['java', '-Xmx768m', '-cp', str(OUT), 'BopTreeOracle'], check=True, capture_output=True, text=True)
(ROOT / 'src/test/resources/rtgc-bop-tree-golden.tsv').write_text(
    '# Unmodified RTGC tree shapes: seed,kind,height,scenario,x,z,lift,trunk,crown,area,extension,result,blocks,sha256,next_random.\n'
    + result.stdout, encoding='utf-8')
paths.append(TREES + 'rtg/TreeRTG.java')
(ROOT / 'src/test/resources/rtgc-bop-tree-source-sha256.json').write_text(json.dumps(
    {name: hashlib.sha256((UP / name).read_bytes()).hexdigest() for name in paths}, indent=2) + '\n', encoding='utf-8')
print(len(result.stdout.splitlines()), 'independent tree rows')
