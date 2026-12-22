"""Generate golden terrain samples by compiling RTGC sources, never RTGM sources.
Requires the reference archive expanded under refar and an installed JDK.
Only the old World and cache adapters are replaced; numeric kernels are unchanged.
"""
from pathlib import Path
import subprocess
import hashlib
import json

ROOT = Path(__file__).resolve().parents[1]
UPSTREAM = ROOT / "refar/Realistic-Terrain-Generation-Community-master/Realistic-Terrain-Generation-Community-master/src/main/java"
WORK = ROOT / "build/rtgc-oracle"
SRC = WORK / "src"
OUT = WORK / "classes"

def write(name, text):
    path = SRC / name
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8")

for name in ["PerlinNoise", "SimplexNoise", "ISimplexData2D", "RwgNoiseGenerator", "SpacedCellularNoise", "CellularNoise", "VoronoiResult", "RwgCellNoise"]:
    write(f"rtg/api/util/noise/{name}.java", (UPSTREAM / f"rtg/api/util/noise/{name}.java").read_text(encoding="utf-8"))
terrain = (UPSTREAM / "rtg/api/world/terrain/TerrainBase.java").read_text(encoding="utf-8")
terrain = terrain[:terrain.index("    public static float calcCliff(")] + "}\n"
terrain = "\n".join(line for line in terrain.splitlines() if not line.startswith("import net.minecraft.") and line != "import rtg.api.world.WaterLevel;")
write("rtg/api/world/terrain/TerrainBase.java", terrain)
write("rtg/api/util/LimitedArrayCacheMap.java", """package rtg.api.util;
public class LimitedArrayCacheMap<K,V> extends java.util.HashMap<K,V> {
    public LimitedArrayCacheMap(int capacity) { super(capacity); }
}""")
write("rtg/world/biome/RtgBiomeLayout.java", """package rtg.world.biome;
public class RtgBiomeLayout {
    public static float getTerrainOceanValue(float value) { return value; }
    public float getContinentValue(int x,int z) { throw new UnsupportedOperationException(); }
}""")
write("rtg/world/biome/RtgLayoutAccess.java", """package rtg.world.biome;
public class RtgLayoutAccess { public static RtgBiomeLayout current() { return null; } }""")
write("rtg/api/world/RTGWorld.java", """package rtg.api.world;
import rtg.api.util.noise.*;
public class RTGWorld {
    private final SimplexNoise[] noise = new SimplexNoise[3];
    private final CellularNoise cell;
    public RTGWorld(long seed) {
        for(int i=0;i<3;i++) noise[i]=new PerlinNoise(seed+i);
        cell=new SpacedCellularNoise(seed);
    }
    public SimplexNoise simplexInstance(int i) { return noise[i]; }
    public CellularNoise cellularInstance(int i) { return cell; }
    public double getRiverSeparation() { return 975; }
}""")
write("Oracle.java", """import rtg.api.world.RTGWorld;
import rtg.api.world.terrain.TerrainBase;
public class Oracle {
    public static void main(String[] args) {
        long[] seeds = {0, 1, 123456789L, -987654321L};
        int[][] points = {{0,0},{15,16},{-16,-17},{1000,-2048},{-4097,8193},{23571,19537}};
        String[] names = {"terrainGrasslandFlats","terrainMountain","terrainMountainRiver",
            "terrainGrasslandMountains","terrainMountainSpikes","terrainFlatLakes",
            "terrainPolar","terrainDunes","terrainSmallIsland","terrainSmallSupport","terrainSwampRiver"};
        for(long seed : seeds) {
            RTGWorld world=new RTGWorld(seed);
            for(int[] point:points) for(float river:new float[]{0f,0.5f,1f}) {
                for(String name:names) {
                    try {
                        float value=(float)TerrainBase.class.getMethod(name,int.class,int.class,RTGWorld.class,float.class)
                                .invoke(null,point[0],point[1],world,river);
                        System.out.println(seed+"\t"+point[0]+"\t"+point[1]+"\t"+river+"\t"+name+"\t"+Integer.toHexString(Float.floatToIntBits(value)));
                    } catch(ReflectiveOperationException ex) { throw new RuntimeException(ex); }
                }
                float hills=TerrainBase.terrainHilly(point[0],point[1],world,river,230f,120f,0f,260f,68f);
                System.out.println(seed+"\t"+point[0]+"\t"+point[1]+"\t"+river+"\tterrainHilly\t"+Integer.toHexString(Float.floatToIntBits(hills)));
                // Island formulas take the biome border in place of the river.
                for(String name:new String[]{"marsh","highland","highlandDetail","swampMountain","grasslandHills","duneValley","islandTundra","islandTropical","canyon"}) {
                    float value=switch(name) {
case "marsh" -> TerrainBase.terrainMarsh(point[0],point[1],world,62f,river);
case "highland" -> TerrainBase.terrainHighland(point[0],point[1],world,river,6f,120f,65f,200f);
case "highlandDetail" -> TerrainBase.terrainHighland(point[0],point[1],world,river,0f,140f,68f,200f,0.3f);
case "swampMountain" -> TerrainBase.terrainSwampMountain(point[0],point[1],world,river,135f,300f);
case "grasslandHills" -> TerrainBase.terrainGrasslandHills(point[0],point[1],world,river,50f,180f,13f,100f,28f,260f,70f);
case "duneValley" -> TerrainBase.terrainDuneValley(point[0],point[1],world,river,300f);
case "islandTundra" -> TerrainBase.terrainIslandTundra(point[0],point[1],world,river);
case "islandTropical" -> TerrainBase.terrainIslandTropical(point[0],point[1],world,river);
default -> TerrainBase.terrainCanyon(point[0],point[1],world,river,new float[]{2f,.5f,6.5f,.5f,14f,.5f,19f,.5f},1f-river/2f,35f,8,false,69f);
                    };
                    System.out.println(seed+"\t"+point[0]+"\t"+point[1]+"\t"+river+"\t"+name+"\t"+Integer.toHexString(Float.floatToIntBits(value)));
                }
                for(boolean shallow:new boolean[]{false,true}) {
                    float value=TerrainBase.terrainOcean(point[0],point[1],world,shallow);
                    System.out.println(seed+"\t"+point[0]+"\t"+point[1]+"\t"+river+"\t"+(shallow?"oceanShallow":"oceanDeep")+"\t"+Integer.toHexString(Float.floatToIntBits(value)));
                }
            }
        }
    }
}""")
# Extract the actual upstream river methods; only disabled volcano suppression is omitted.
layout = (UPSTREAM / "rtg/world/biome/RtgBiomeLayout.java").read_text(encoding="utf-8")
def method(signature):
    start=layout.index(signature)
    brace=layout.index("{",start)
    level=1
    end=brace+1
    while level:
        if layout[end]=="{": level+=1
        if layout[end]=="}": level-=1
        end+=1
    return layout[start:end]
strength=method("    public float getRiverStrength(final int x, final int y) {")
strength=strength.replace("getRiverStrength(x, y, pX, pY)","getRawRiverStrength(pX, pY)")
raw=method("    private float getRawRiverStrength(")
carve=method("    public float calculateRiver(final int x, final int y, final float st, final float biomeHeight) {")
write("RiverOracle.java", """import rtg.api.util.noise.*;
public class RiverOracle {
    static final float RIVER_WARP_DIVISOR=240f,RIVER_WARP_STRENGTH=220f,RIVER_BED=59f;
    static final double RIVER_SEPARATION=1250D;
    final PerlinNoise perlin;
    final RwgCellNoise cell;
    RiverOracle(long seed) { perlin=new PerlinNoise(seed); cell=new RwgCellNoise(seed,(short)0);cell.setUseDistance(true); }
"""+strength+raw+carve+"""
    public static void main(String[] args) {
        for(long seed:new long[]{0,1,123456789L,-987654321L}) {
            RiverOracle r=new RiverOracle(seed);
            for(int x=-2048;x<=2048;x+=256) for(int z=-2048;z<=2048;z+=256) {
                float strength=r.getRiverStrength(x,z);
                float height=r.calculateRiver(x,z,strength,120f);
                System.out.println(seed+"\\t"+x+"\\t"+z+"\\t"+Integer.toHexString(Float.floatToIntBits(strength))+"\\t"+Integer.toHexString(Float.floatToIntBits(height)));
            }
        }
    }
}""")
OUT.mkdir(parents=True, exist_ok=True)
subprocess.run(["javac", "-encoding", "UTF-8", "-d", str(OUT)] + [str(p) for p in SRC.rglob("*.java")], check=True)
result = subprocess.run(["java", "-cp", str(OUT), "Oracle"], check=True, capture_output=True, text=True)
fixture=ROOT / "src/test/resources/rtgc-terrain-golden.tsv"
fixture.write_text("# Generated from RTGC sources by tools/generate_terrain_fixture.py; float bits are exact.\n"+result.stdout, encoding="utf-8")
print(f"Generated {len(result.stdout.splitlines())} independent upstream terrain samples.")

river_result = subprocess.run(["java", "-cp", str(OUT), "RiverOracle"], check=True, capture_output=True, text=True)
(ROOT / "src/test/resources/rtgc-river-golden.tsv").write_text("# Upstream RtgBiomeLayout river methods; height input=120.\n"+river_result.stdout,encoding="utf-8")
print(f"Generated {len(river_result.stdout.splitlines())} independent upstream river samples.")

source_paths = [UPSTREAM / "rtg/api/world/terrain/TerrainBase.java", UPSTREAM / "rtg/world/biome/RtgBiomeLayout.java"]
source_paths += [UPSTREAM / f"rtg/api/util/noise/{name}.java" for name in ["PerlinNoise","SimplexNoise","ISimplexData2D","RwgNoiseGenerator","SpacedCellularNoise","CellularNoise","VoronoiResult","RwgCellNoise"]]
manifest = {str(p.relative_to(UPSTREAM)).replace("\\", "/"): hashlib.sha256(p.read_bytes()).hexdigest() for p in source_paths}
(ROOT / "src/test/resources/rtgc-terrain-source-sha256.json").write_text(json.dumps(manifest, indent=2)+"\n", encoding="utf-8")
