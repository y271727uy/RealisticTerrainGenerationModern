"""Source layout/seed oracle for legacy population dispatch."""
from pathlib import Path
import runpy,subprocess,os,hashlib,json
ROOT=Path(__file__).resolve().parents[1]
g=runpy.run_path(str(ROOT/'tools/generate_layout_fixture.py'))
SRC,OUT,UP=g['SRC'],g['OUT'],g['UP']
p=SRC/'LayoutOracle.java'
p.write_text(p.read_text(encoding='utf-8').replace('private OracleBiome computeBiomeDataAt','public OracleBiome computeBiomeDataAt'),encoding='utf-8')
(SRC/'DecorationOracle.java').write_text('''import java.util.*;
public class DecorationOracle {
public static void main(String[] args) {
for(long seed:new long[]{0,1,123456789L,-987654321L,Long.MIN_VALUE}) {
LayoutOracle layout=new LayoutOracle(seed);Random seeded=new Random(seed);
long sx=seeded.nextLong()/2L*2L+1L,sz=seeded.nextLong()/2L*2L+1L;
for(int cx:new int[]{-512,-256,-1,0,1,128,256,512}) for(int cz:new int[]{-512,-256,-1,0,1,128,256,512}) {
Map<String,Float> weights=new TreeMap<>();
for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++){
String profile=layout.computeBiomeDataAt(cx*16+24+x*16,cz*16+24+z*16).name();
weights.put(profile,weights.getOrDefault(profile,0f)+.01234569f);
}
StringJoiner summary=new StringJoiner(",");weights.forEach((k,v)->summary.add(k+":"+Integer.toHexString(Float.floatToIntBits(v))));
System.out.println(seed+"\t"+cx+"\t"+cz+"\t"+((cx*sx+cz*sz)^seed)+"\t"+summary);
}
}
}
}''',encoding='utf-8')
cp=str(OUT)+os.pathsep+str(g['fastutil'])
subprocess.run(['javac','-encoding','UTF-8','-cp',cp,'-d',str(OUT),str(SRC/'LayoutOracle.java'),str(SRC/'DecorationOracle.java')],check=True)
r=subprocess.run(['java','-cp',cp,'DecorationOracle'],check=True,capture_output=True,text=True)
(ROOT/'src/test/resources/rtgc-decoration-golden.tsv').write_text('# Source 9x9 neighborhood weights and RTGWorld population chunk seed.\n'+r.stdout,encoding='utf-8')
paths=['world/gen/ChunkGeneratorRTG.java','api/world/RTGWorld.java','world/biome/RtgBiomeLayout.java']
(ROOT/'src/test/resources/rtgc-decoration-source-sha256.json').write_text(json.dumps({p:hashlib.sha256((UP/p).read_bytes()).hexdigest() for p in paths},indent=2)+'\n',encoding='utf-8')
print('Generated',len(r.stdout.splitlines()),'independent population dispatch samples.')
