"""Compile unmodified RTGC surface painters against a minimal old block/column adapter."""
from pathlib import Path
import subprocess
import hashlib
import json

ROOT = Path(__file__).resolve().parents[1]
UP = ROOT / 'refar/Realistic-Terrain-Generation-Community-master/Realistic-Terrain-Generation-Community-master/src/main/java/rtg'
SRC = ROOT / 'build/rtgc-surface-oracle/src'
OUT = ROOT / 'build/rtgc-surface-oracle/classes'


def write(name, text):
    path = SRC / name
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding='utf-8')


for name in ['PerlinNoise', 'SimplexNoise', 'ISimplexData2D', 'RwgNoiseGenerator']:
    write(f'rtg/api/util/noise/{name}.java', (UP / f'api/util/noise/{name}.java').read_text(encoding='utf-8'))
surface_names = ['SurfaceGrassland', 'SurfaceMountainStone', 'SurfaceMountainStoneMix1', 'SurfaceDesertMountain', 'SurfaceCoastDunes', 'SurfaceRiverOasis', 'SurfaceOcean', 'SurfaceCoastIce', 'SurfaceTundra', 'SurfaceMountainSnow', 'SurfaceMesa', 'SurfaceGrasslandMix1', 'SurfaceCanyon', 'SurfaceDuneValley', 'SurfaceIslandMountainStone']
for name in surface_names:
    write(f'rtg/api/world/surface/{name}.java', (UP / f'api/world/surface/{name}.java').read_text(encoding='utf-8'))
write('net/minecraft/block/Block.java', '''package net.minecraft.block;
import net.minecraft.block.state.IBlockState;
public class Block {
public final String name;public Block(String name) {this.name=name;}
public IBlockState getDefaultState() {return new IBlockState(this);}
}''')
write('net/minecraft/block/state/IBlockState.java', '''package net.minecraft.block.state;
import net.minecraft.block.Block;
public class IBlockState {
final Block block;final int layers;
public IBlockState(Block block) {this(block,1);}
public IBlockState(Block block,int layers) {this.block=block;this.layers=layers;}
public IBlockState withProperty(String key,int value) {return new IBlockState(block,value);}
public Block getBlock() {return block;}
public net.minecraft.block.material.Material getMaterial() {return block==net.minecraft.init.Blocks.WATER?net.minecraft.block.material.Material.WATER:net.minecraft.block.material.Material.SOLID;}
public String toString() {return block.name.equals("snow")?"snow:"+layers:block.name;}
}''')
write('net/minecraft/init/Blocks.java', '''package net.minecraft.init;
import net.minecraft.block.Block;
public class Blocks {
public static final Block AIR=new Block("air"),STONE=new Block("stone"),COBBLESTONE=new Block("cobblestone"),
GRASS=new Block("grass_block"),DIRT=new Block("dirt"),WATER=new Block("water"),SAND=new Block("sand"),RED_SAND=new Block("red_sand"),SANDSTONE=new Block("sandstone"),CYAN=new Block("cyan_terracotta"),ORANGE=new Block("orange_terracotta"),LIGHT_GRAY=new Block("light_gray_terracotta"),WHITE=new Block("white_terracotta"),MYCELIUM=new Block("mycelium"),GRAVEL=new Block("gravel"),SNOW=new Block("snow_block"),SNOW_LAYER=new Block("snow"),PACKED_ICE=new Block("packed_ice"),ICE=new Block("ice");
}''')
write('net/minecraft/block/BlockSnow.java', 'package net.minecraft.block;public class BlockSnow {public static final String LAYERS="layers";}')
write('net/minecraft/block/material/Material.java', 'package net.minecraft.block.material;public enum Material {WATER,SOLID}')
write('rtg/api/world/gen/RTGChunkGenSettings.java', 'package rtg.api.world.gen;public class RTGChunkGenSettings {public float riverCutOffScale=350f,riverCutOffAmpl=.5f;}')
write('net/minecraft/world/biome/Biome.java', 'package net.minecraft.world.biome;public class Biome {}')
write('net/minecraft/init/Biomes.java', 'package net.minecraft.init;public class Biomes {public static final net.minecraft.world.biome.Biome DESERT=new net.minecraft.world.biome.Biome();}')
write('net/minecraft/item/EnumDyeColor.java', 'package net.minecraft.item;public enum EnumDyeColor {CYAN,ORANGE,LIGHT_GRAY,WHITE;public static EnumDyeColor byMetadata(int i) {return switch(i) {case 0 -> WHITE;case 1 -> ORANGE;case 8 -> LIGHT_GRAY;default -> CYAN;};}}')
write('rtg/api/config/BiomeConfig.java', 'package rtg.api.config;public class BiomeConfig {}')
write('rtg/api/util/BlockUtil.java', '''package rtg.api.util;
import net.minecraft.block.state.IBlockState;import net.minecraft.init.Blocks;import net.minecraft.item.EnumDyeColor;
public class BlockUtil {public static IBlockState getStateClay(EnumDyeColor color) {return switch(color) {case ORANGE -> Blocks.ORANGE.getDefaultState();case LIGHT_GRAY -> Blocks.LIGHT_GRAY.getDefaultState();case WHITE -> Blocks.WHITE.getDefaultState();default -> Blocks.CYAN.getDefaultState();};}}
''')
write('net/minecraft/world/chunk/ChunkPrimer.java', '''package net.minecraft.world.chunk;
import net.minecraft.block.state.IBlockState;import net.minecraft.init.Blocks;
public class ChunkPrimer {
final IBlockState[] states=new IBlockState[256];
public ChunkPrimer(int top) {for(int y=0;y<256;y++) states[y]=(y<=top?Blocks.STONE:y<=62?Blocks.WATER:Blocks.AIR).getDefaultState();}
public IBlockState getBlockState(int x,int y,int z) {return states[y];}
public void setBlockState(int x,int y,int z,IBlockState state) {states[y]=state;}
}''')
write('rtg/api/world/surface/SurfaceBase.java', '''package rtg.api.world.surface;
import net.minecraft.block.state.IBlockState;import net.minecraft.init.Blocks;import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.ChunkPrimer;import rtg.api.config.BiomeConfig;import rtg.api.world.RTGWorld;
public abstract class SurfaceBase {
protected final IBlockState topBlock,fillerBlock;
public SurfaceBase(BiomeConfig config,IBlockState top,IBlockState fill) {topBlock=top;fillerBlock=fill;}
protected IBlockState hcStone() {return Blocks.STONE.getDefaultState();}
protected IBlockState hcCobble() {return Blocks.COBBLESTONE.getDefaultState();}
public abstract void paintTerrain(ChunkPrimer p,int i,int j,int x,int z,int depth,RTGWorld w,float[] noise,float river,Biome[] base);
}''')
write('rtg/api/world/RTGWorld.java', '''package rtg.api.world;
import java.util.Random;import rtg.api.util.noise.*;
public class RTGWorld {
static final java.util.Map<Long,SimplexNoise> banks=new java.util.HashMap<>();
final long seed;final Random rand;
public RTGWorld(long seed) {this.seed=seed;rand=new Random(seed^921L);}
public SimplexNoise simplexInstance(int i) {return banks.computeIfAbsent(seed+i,PerlinNoise::new);}
public rtg.api.world.gen.RTGChunkGenSettings getGeneratorSettings() {return new rtg.api.world.gen.RTGChunkGenSettings();}
public Random rand() {return rand;}
}''')
source = (UP / 'api/world/terrain/TerrainBase.java').read_text(encoding='utf-8')
def method(name):
    start = source.index('    public static ' + ('float' if name == 'calcCliff' else 'void') + ' ' + name + '(')
    brace = source.index('{', start)
    depth, end = 1, brace + 1
    while depth:
        if source[end] == '{': depth += 1
        if source[end] == '}': depth -= 1
        end += 1
    return source[start:end]
write('rtg/api/world/terrain/TerrainBase.java', 'package rtg.api.world.terrain;import rtg.api.world.WaterLevel;import net.minecraft.init.Blocks;import net.minecraft.block.BlockSnow;import net.minecraft.world.chunk.ChunkPrimer;public class TerrainBase {\n' + method('calcCliff') + '\n' + method('calcSnowHeight') + '\n}')
write('rtg/api/world/WaterLevel.java', '''package rtg.api.world;
public class WaterLevel {
public static WaterLevel current() {return new WaterLevel();}
public int waterSurfaceTop() {return 62;}public int surfaceTopMin() {return 61;}
public float cliffBandHigh() {return 64.5f;}public float cliffBandLow() {return 61.5f;}
}''')
write('SurfaceOracle.java', '''import rtg.api.world.RTGWorld;import rtg.api.world.surface.*;import rtg.api.config.BiomeConfig;
import net.minecraft.init.Blocks;import net.minecraft.world.chunk.ChunkPrimer;
public class SurfaceOracle {
public static void main(String[] args) throws Exception {
java.util.Map<String,SurfaceBase> painters=new java.util.HashMap<>();
for(long seed:new long[]{0,123456789L}) for(String kind:new String[]{"grass","mountain","chain","desert","coast","desert_river","ocean_shallow","ocean_deep","coast_ice","tundra","mountain_snow","mountain_snow_beach","mesa","mesa_river","savanna","chaparral","mushroom","boreal","meadow","rainforest","canyon","dune_valley","island"})
for(int top:kind.startsWith("mesa")||kind.equals("canyon")?new int[]{40,61,62,63,64,68,69,70,71,72,77,78,90,110,111,150,159,160,230}:new int[]{40,61,62,63,64,68,69,90,110,111,150,230}) for(float slope:new float[]{0,1,1.5f,2,4})
for(float river:new float[]{0,.69f,.71f,.85f,1}) for(int[] local:new int[][]{{0,0},{8,8},{15,15}}) {
for(float fraction:kind.equals("coast_ice")?new float[]{0,.125f,.875f}:new float[]{0}) {
for(int[] origin:kind.equals("chaparral")?new int[][]{{1000,-2000},{-4096,-3904}}:new int[][]{{1000,-2000}}) {
RTGWorld world=new RTGWorld(seed);BiomeConfig config=new BiomeConfig();
SurfaceBase painter=painters.computeIfAbsent(kind,ignored -> switch(kind) {
case "grass" -> new SurfaceGrassland(config,Blocks.GRASS.getDefaultState(),Blocks.DIRT.getDefaultState(),Blocks.STONE.getDefaultState(),Blocks.COBBLESTONE.getDefaultState());
case "mountain" -> new SurfaceMountainStone(config,Blocks.GRASS.getDefaultState(),Blocks.DIRT.getDefaultState(),false,null,0f);
case "ocean_shallow", "ocean_deep" -> new SurfaceOcean(config,kind.equals("ocean_shallow"));
case "coast_ice" -> new SurfaceCoastIce(config);
case "tundra" -> new SurfaceTundra(config,Blocks.GRASS.getDefaultState(),Blocks.DIRT.getDefaultState());
case "mountain_snow", "mountain_snow_beach" -> new SurfaceMountainSnow(config,Blocks.GRASS.getDefaultState(),Blocks.DIRT.getDefaultState(),kind.equals("mountain_snow_beach"),Blocks.SAND.getDefaultState(),.2f);
case "mesa", "mesa_river" -> new SurfaceMesa(config,Blocks.SAND.getDefaultState(),Blocks.SAND.getDefaultState(),(byte)1);
case "savanna", "chaparral" -> new SurfaceGrasslandMix1(config,Blocks.GRASS.getDefaultState(),Blocks.DIRT.getDefaultState(),Blocks.SAND.getDefaultState(),Blocks.STONE.getDefaultState(),Blocks.COBBLESTONE.getDefaultState(),kind.equals("savanna")?13f:26f,kind.equals("savanna")?.27f:.35f);
case "mushroom" -> new SurfaceGrassland(config,Blocks.MYCELIUM.getDefaultState(),Blocks.DIRT.getDefaultState(),Blocks.STONE.getDefaultState(),Blocks.COBBLESTONE.getDefaultState());
case "boreal" -> new SurfaceMountainSnow(config,Blocks.GRASS.getDefaultState(),Blocks.DIRT.getDefaultState(),true,Blocks.SAND.getDefaultState(),.45f,1.5f,60f,65f,.4f,130f,50f,1.5f);
case "meadow", "rainforest" -> new SurfaceMountainStone(config,Blocks.GRASS.getDefaultState(),Blocks.DIRT.getDefaultState(),false,null,kind.equals("meadow")?1.2f:1.3f);
case "coast" -> new SurfaceCoastDunes(config);
case "canyon" -> new SurfaceCanyon(config,Blocks.SAND.getDefaultState(),Blocks.SAND.getDefaultState(),(byte)1,0);
case "dune_valley" -> new SurfaceDuneValley(config,Blocks.RED_SAND.getDefaultState(),Blocks.RED_SAND.getDefaultState(),300f,false,false);
case "island" -> new SurfaceIslandMountainStone(config,Blocks.GRASS.getDefaultState(),Blocks.DIRT.getDefaultState(),67,Blocks.SAND.getDefaultState(),0f);
case "desert", "desert_river" -> new SurfaceDesertMountain(config,Blocks.SAND.getDefaultState(),Blocks.SANDSTONE.getDefaultState(),false,null,0f);
default -> new SurfaceMountainStoneMix1(config,Blocks.GRASS.getDefaultState(),Blocks.DIRT.getDefaultState(),false,null,0f,1.5f,60f,65f,1.5f,Blocks.CYAN.getDefaultState(),.2f);
});
float[] heights=new float[256];int x=local[0],z=local[1],worldX=origin[0]+x,worldZ=origin[1]+z;
for(int i=0;i<16;i++) for(int j=0;j<16;j++) heights[i*16+j]=top+fraction+(i-x)*slope;
ChunkPrimer column=new ChunkPrimer(top);
painter.paintTerrain(column,worldX,worldZ,x,z,-1,world,heights,river,new net.minecraft.world.biome.Biome[256]);
if(kind.equals("desert_river") || kind.equals("mesa_river")) new SurfaceRiverOasis(config).paintTerrain(column,worldX,worldZ,x,z,-1,world,heights,river,null);
StringBuilder all=new StringBuilder();
for(int y=0;y<256;y++) all.append(column.getBlockState(x,y,z)).append(';');
String digest=java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(all.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)));
StringBuilder blocks=new StringBuilder();
for(int d=0;d<12;d++) {if(d>0) blocks.append(',');blocks.append(column.getBlockState(x,top-d,z));}
System.out.println(seed+"\\t"+kind+"\\t"+top+"\\t"+slope+"\\t"+river+"\\t"+x+"\\t"+z+"\\t"+blocks+"\\t"+fraction+"\\t"+column.getBlockState(x,top+1,z)+","+column.getBlockState(x,top+2,z)+"\\t"+digest+"\\t"+worldX+"\\t"+worldZ);
}
}
}
}
}''')
OUT.mkdir(parents=True, exist_ok=True)
subprocess.run(['javac', '-encoding', 'UTF-8', '-d', str(OUT)] + [str(path) for path in SRC.rglob('*.java')], check=True)
result = subprocess.run(['java', '-cp', str(OUT), 'SurfaceOracle'], check=True, capture_output=True, text=True)
(ROOT / 'src/test/resources/rtgc-surface-golden.tsv').write_text('# Unmodified RTGC surface painters. Columns: seed,kind,top,slope,river,x,z,skin,fraction,cap,column_sha256,world_x,world_z.\n' + result.stdout, encoding='utf-8')
paths = [UP / path for path in ['api/world/terrain/TerrainBase.java', 'api/world/WaterLevel.java',
         'api/world/gen/RTGChunkGenSettings.java', 'api/world/biome/RealisticBiomeBase.java',
         'world/biome/realistic/vanilla/RealisticBiomeVanillaDesert.java',
         'world/biome/realistic/vanilla/RealisticBiomeVanillaBeach.java',
         'world/biome/realistic/vanilla/RealisticBiomeVanillaColdBeach.java',
         'world/biome/realistic/vanilla/RealisticBiomeVanillaIcePlains.java',
         'world/biome/realistic/vanilla/RealisticBiomeVanillaColdTaiga.java',
         'world/biome/realistic/vanilla/RealisticBiomeVanillaIceMountains.java',
         'world/biome/realistic/vanilla/RealisticBiomeVanillaIcePlainsSpikes.java',
         'world/biome/realistic/vanilla/RealisticBiomeVanillaExtremeHills.java',
         'world/biome/realistic/vanilla/RealisticBiomeVanillaExtremeHillsM.java',
         'world/biome/realistic/vanilla/RealisticBiomeVanillaOcean.java',
         'world/biome/realistic/vanilla/RealisticBiomeVanillaDeepOcean.java',
         'world/biome/realistic/rtg/RealisticBiomeRtgOcean.java', 'RTGConfig.java']]
paths += [UP / f'world/biome/realistic/vanilla/RealisticBiomeVanilla{name}.java' for name in
          ['Mesa', 'MesaPlateau', 'MesaBryce', 'Savanna', 'SavannaM', 'SavannaPlateau', 'Taiga',
           'MegaTaiga', 'MegaSpruceTaiga', 'Swampland', 'Jungle', 'SunflowerPlains', 'MushroomIsland']]
paths += [UP / f'world/biome/realistic/biomesoplenty/RealisticBiomeBOP{name}.java' for name in
          ['BorealForest', 'Chaparral', 'Meadow', 'Rainforest', 'TropicalRainforest', 'Crag', 'Outback', 'TropicalIsland']]
paths += [UP / f'api/util/noise/{name}.java' for name in
          ['PerlinNoise', 'SimplexNoise', 'ISimplexData2D', 'RwgNoiseGenerator']]
paths += [UP / f'api/world/surface/{name}.java' for name in surface_names]
(ROOT / 'src/test/resources/rtgc-surface-source-sha256.json').write_text(json.dumps({
    str(path.relative_to(UP)).replace('\\', '/'): hashlib.sha256(path.read_bytes()).hexdigest() for path in paths
}, indent=2) + '\n', encoding='utf-8')
print('Generated', len(result.stdout.splitlines()), 'independent old-surface columns.')
