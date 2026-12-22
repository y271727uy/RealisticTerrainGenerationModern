"""Run the original 1.12.2 giant jungle tree and its base classes on controlled terrain."""
import argparse
import hashlib
import json
from pathlib import Path
import subprocess
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('--client', type=Path, default=ROOT / 'build/legacy-block-semantics/client-1.12.2.jar')
client = parser.parse_args().client
output = ROOT / 'build/rtgc-mega-jungle-oracle'
output.mkdir(parents=True, exist_ok=True)
names = ('bag.class', 'bai.class', 'azg.class', 'rk.class')
with ZipFile(client) as archive:
    bytecode = {name: archive.read(name) for name in names}
for name, content in bytecode.items():
    (output / name).write_bytes(content)

source = '''
import java.util.*;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;

class azu {
    azu(boolean notify){}
    void a(amu world,et pos,awt state){world.changes.put(pos.key(),state);}
}
record et(int x,int y,int z) {
    int p(){return x;}
    int q(){return y;}
    int r(){return z;}
    et a(int dx,int dy,int dz){return new et(x+dx,y+dy,z+dz);}
    et b(){return b(-1);}
    et b(int dy){return a(0,dy,0);}
    et c(){return a(0,0,-1);}
    et d(){return a(0,0,1);}
    et e(){return a(-1,0,0);}
    et f(){return a(1,0,0);}
    String key(){return x+","+y+","+z;}
}
enum bcz { a,j,OTHER }
class axj {}
class axf extends axj {
    final String face;
    axf(String face){this.face=face;}
}
class auu {
    static final axf b=new axf("north"), c=new axf("east"), d=new axf("south"), e=new axf("west");
}
class aow {
    final bcz material;
    final String name;
    aow(String name,bcz material){this.name=name;this.material=material;}
    awt t(){return new State(this,"");}
}
class arb extends aow {
    arb(){super("grass_block",bcz.OTHER);}
}
class aox {
    static final arb c=new arb();
    static final aow d=new aow("dirt",bcz.OTHER), r=new aow("jungle_log",bcz.OTHER),
        s=new aow("acacia_log",bcz.OTHER), g=new aow("oak_sapling",bcz.OTHER), bn=new aow("vine",bcz.OTHER);
}
interface awt {
    aow u();
    bcz a();
    awt a(axj property,Comparable<?> value);
    String key();
}
record State(aow block,String detail) implements awt {
    public aow u(){return block;}
    public bcz a(){return block.material;}
    public awt a(axj property,Comparable<?> value){return new State(block,((axf)property).face);}
    public String key(){return block.name+(detail.isEmpty()?"":":"+detail);}
}
class amu {
    static final aow AIR=new aow("air",bcz.a), LEAVES=new aow("jungle_leaves",bcz.j),
        STONE=new aow("stone",bcz.OTHER), SAND=new aow("sand",bcz.OTHER);
    final int height,scenario,x,z;
    final TreeMap<String,awt> changes=new TreeMap<>();
    amu(int height,int scenario,int x,int z){this.height=height;this.scenario=scenario;this.x=x;this.z=z;}
    boolean d(et p){return o(p).a()==bcz.a;}
    awt o(et p){
        awt changed=changes.get(p.key());
        if(changed!=null)return changed;
        int dx=p.x()-x,dy=p.y()-height,dz=p.z()-z;
        if(dy<=0){
            if(scenario==3)return SAND.t();
            if(scenario==4 && dx==1 && dz==0)return STONE.t();
            return (dy==0?aox.c:aox.d).t();
        }
        if(scenario==1 && dy==5 && dx==2 && dz==-2)return STONE.t();
        if(scenario==2 && dy==11 && Math.abs(dx)<=3 && Math.abs(dz)<=3)return LEAVES.t();
        if(scenario==5 && dy==3 && dx==1 && dz==1)return aox.s.t();
        if(scenario==6 && dy==2 && dx==0 && dz==0)return aox.g.t();
        if(scenario==7 && dy==6 && dx==-1 && dz==0)return aox.bn.t();
        return AIR.t();
    }
    String digest()throws Exception{
        StringBuilder data=new StringBuilder();
        changes.forEach((pos,block)->data.append(pos).append('=').append(block.key()).append(';'));
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
            .digest(data.toString().getBytes(StandardCharsets.UTF_8)));
    }
}
public class MegaJungleOracle {
    public static void main(String[] args)throws Exception{
        for(int seed=0;seed<12;seed++) for(int top:new int[]{64,225})
        for(int scenario=0;scenario<8;scenario++) for(int x:new int[]{15,-16}){
            int z=-1-x;
            var world=new amu(top,scenario,x,z);
            var random=new Random(seed*1009L);
            var tree=new bag(false,10,27,aox.r.t(),amu.LEAVES.t());
            boolean result=tree.b(world,random,new et(x,top+1,z));
            System.out.println(seed*1009L+"\t"+top+"\t"+scenario+"\t"+x+"\t"+result
                +"\t"+world.changes.size()+"\t"+world.digest()+"\t"+random.nextLong());
        }
    }
}
'''
(output / 'MegaJungleOracle.java').write_text(source, encoding='utf-8')
subprocess.run(['javac', '-encoding', 'UTF-8', '-cp', str(output),
                '-d', str(output), str(output / 'MegaJungleOracle.java')], check=True)
result = subprocess.run(['java', '-cp', str(output), 'MegaJungleOracle'],
                        text=True, capture_output=True, check=True)
resources = ROOT / 'src/test/resources'
(resources / 'rtgc-mega-jungle-golden.tsv').write_text(
    '# Official 1.12.2 WorldGenMegaJungle and its tree and math base classes.\n' + result.stdout, encoding='utf-8')
provenance = {
    'minecraft': '1.12.2',
    'client_sha1': hashlib.sha1(client.read_bytes()).hexdigest(),
    'class_sha256': {name: hashlib.sha256(code).hexdigest() for name, code in bytecode.items()},
}
(resources / 'rtgc-mega-jungle-source.json').write_text(
    json.dumps(provenance, indent=2) + '\n', encoding='utf-8')
print('Mega jungle trees:', len(result.stdout.splitlines()), 'original bytecode samples.')
