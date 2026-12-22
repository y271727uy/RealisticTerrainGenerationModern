"""Run original 1.12.2 small oak, savanna tree and sugar cane generation against fixed terrain."""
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
output = ROOT / 'build/rtgc-arid-oracle'
output.mkdir(parents=True, exist_ok=True)
names = ('bax.class', 'azg.class', 'bao.class', 'bar.class')
with ZipFile(client) as archive:
    bytecode = {name: archive.read(name) for name in names}
for name, content in bytecode.items():
    (output / name).write_bytes(content)

source = '''
import java.util.*;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;

class azu {
    azu(){}
    azu(boolean notify){}
    void a(amu world,et pos,awt state){world.a(pos,state,2);}
}
class et {
    int x,y,z;
    et(int x,int y,int z){this.x=x;this.y=y;this.z=z;}
    int p(){return x;}
    int q(){return y;}
    int r(){return z;}
    et a(int dx,int dy,int dz){return new et(x+dx,y+dy,z+dz);}
    et a(fa face){return a(face.g(),0,face.i());}
    et a(){return b(1);}
    et b(){return b(-1);}
    et b(int dy){return a(0,dy,0);}
    et c(){return a(0,0,-1);}
    et d(){return a(0,0,1);}
    et e(){return a(-1,0,0);}
    et f(){return a(1,0,0);}
    et d(int distance){return a(0,0,-distance);}
    et e(int distance){return a(0,0,distance);}
    et f(int distance){return a(-distance,0,0);}
    et g(int distance){return a(distance,0,0);}
    String key(){return x+","+y+","+z;}
    static class a extends et {
        a(){super(0,0,0);}
        a c(int x,int y,int z){this.x=x;this.y=y;this.z=z;return this;}
    }
}
enum bcz { a,h,j,l,OTHER }
class axj {}
class axh extends axj {}
class axf extends axj {}
class axi extends axj {}
class axg extends axj {}
class asr { enum a { a,e } }
class aso { static final axh b=new axh(); }
class asn { static final axh e=new axh(); }
class ash { static final axh b=new axh(); }
class asg { static final axh e=new axh(); }
record fa(int g,int i) {
    static class c {
        static final c a=new c();
        static final fa[] DIRECTIONS={new fa(0,-1),new fa(1,0),new fa(0,1),new fa(-1,0)};
        fa a(Random random){return DIRECTIONS[random.nextInt(DIRECTIONS.length)];}
    }
}
class aow {
    final String name;
    final bcz material;
    aow(String name,bcz material){this.name=name;this.material=material;}
    awt t(){return new State(this,name);}
}
class arr extends aow {
    static final axf b=new axf();
    arr(String name){super(name,bcz.j);}
}
class arb extends aow { arb(){super("grass_block",bcz.OTHER);} }
class ati extends aow {
    ati(){super("sugar_cane",bcz.OTHER);}
    // BlockReed.canBlockStay, with no frosted ice in these fixtures.
    boolean b(amu world,et pos){
        et soil=pos.b();
        aow block=world.o(soil).u();
        if(block==this)return true;
        if(block!=aox.c && block!=aox.d && block!=amu.SAND)return false;
        for(et side:new et[]{soil.c(),soil.d(),soil.e(),soil.f()})
            if(world.o(side).a()==bcz.h)return true;
        return false;
    }
}
class aox {
    static final arb c=new arb();
    static final arr t=new arr("oak_leaves"), u=new arr("acacia_leaves");
    static final ati aM=new ati();
    static final aow d=new aow("dirt",bcz.OTHER), r=new aow("oak_log",bcz.OTHER),
        s=new aow("acacia_log",bcz.OTHER), g=new aow("oak_sapling",bcz.OTHER),
        bn=new aow("vine",bcz.l), ak=new aow("farmland",bcz.OTHER);
}
interface awt {
    aow u();
    bcz a();
    awt a(axj property,Comparable<?> value);
    String key();
}
record State(aow block,String key) implements awt {
    public aow u(){return block;}
    public bcz a(){return block.material;}
    public awt a(axj property,Comparable<?> value){return this;}
}
class amu {
    static final aow AIR=new aow("air",bcz.a), WATER=new aow("water",bcz.h), GRASS=new aow("grass",bcz.l),
        STONE=new aow("stone",bcz.OTHER), SAND=new aow("sand",bcz.OTHER), CLAY=new aow("clay",bcz.OTHER);
    final boolean oak;
    final int top,scenario,x,z;
    final TreeMap<String,awt> changes=new TreeMap<>();
    amu(boolean oak,int top,int scenario,int x,int z){this.oak=oak;this.top=top;this.scenario=scenario;this.x=x;this.z=z;}
    boolean d(et p){return o(p).a()==bcz.a;}
    boolean a(et p,awt state,int flags){if(p.y<0||p.y>=256)return false;changes.put(p.key(),state);return true;}
    awt o(et p){
        awt changed=changes.get(p.key());
        if(changed!=null)return changed;
        int dx=p.x-x,dy=p.y-top,dz=p.z-z;
        if(oak){
            if(dy<0)return aox.d.t();
            if(dy==0)return switch(scenario){
                case 3->SAND.t();case 4->aox.ak.t();case 6->new State(aox.d,"coarse_dirt");default->aox.c.t();
            };
            if(scenario==1 && dx==1 && dz==0 && dy==2)return STONE.t();
            if(scenario==2 && dx==0 && dz==0 && dy==2)return aox.r.t();
            if(scenario==5 && dx==0 && dz==0 && dy==3)return aox.t.t();
            if(scenario==7 && dx==2 && dz==0 && dy==2)return GRASS.t();
            if(scenario==7 && dx==0 && dz==0 && dy==3)return aox.bn.t();
        }else{
            if(dy<0)return STONE.t();
            if(dy==0){
                if(scenario!=5 && Math.floorMod(dx,4)==0)return WATER.t();
                return switch(scenario){
                    case 1->new State(SAND,"red_sand");case 2->aox.d.t();
                    case 3->new State(aox.d,"podzol");case 4->CLAY.t();case 6->aox.c.t();default->SAND.t();
                };
            }
            if(scenario==7 && dy==2 && Math.floorMod(dx,4)==1)return STONE.t();
        }
        return AIR.t();
    }
    String digest()throws Exception{
        StringBuilder bytes=new StringBuilder();
        changes.forEach((pos,block)->bytes.append(pos).append('=').append(block.key()).append(';'));
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
            .digest(bytes.toString().getBytes(StandardCharsets.UTF_8)));
    }
}
public class AridOracle {
    public static void main(String[] args)throws Exception{
        boolean savanna=args.length>0;
        for(boolean oak:new boolean[]{true,false}) for(int seed=0;seed<8;seed++)
        for(int top:new int[]{64,249}) for(int scenario=0;scenario<8;scenario++) for(int x:new int[]{15,-16}){
            if(savanna && !oak)continue;
            int z=-1-x;
            var world=new amu(oak,top,scenario,x,z);
            var origin=new et(x,top+1,z);
            var random=new Random(seed*1009L);
            boolean placed=savanna?new bar(false).b(world,random,origin):
                oak?new bax(false).b(world,random,origin):new bao().b(world,random,origin);
            System.out.println(oak+"\t"+seed*1009L+"\t"+top+"\t"+scenario+"\t"+x+"\t"+placed
                +"\t"+world.changes.size()+"\t"+world.digest()+"\t"+random.nextLong());
        }
    }
}
'''
(output / 'AridOracle.java').write_text(source, encoding='utf-8')
subprocess.run(['javac', '-encoding', 'UTF-8', '-cp', str(output),
                '-d', str(output), str(output / 'AridOracle.java')], check=True)
result = subprocess.run(['java', '-cp', str(output), 'AridOracle'],
                        text=True, capture_output=True, check=True)
savanna = subprocess.run(['java', '-cp', str(output), 'AridOracle', 'savanna'],
                         text=True, capture_output=True, check=True)
resources = ROOT / 'src/test/resources'
(resources / 'rtgc-arid-golden.tsv').write_text(
    '# Official 1.12.2 WorldGenTrees, WorldGenAbstractTree and WorldGenReed.\n' + result.stdout, encoding='utf-8')
(resources / 'rtgc-savanna-tree-golden.tsv').write_text(
    '# Official 1.12.2 WorldGenSavannaTree and WorldGenAbstractTree.\n' + savanna.stdout, encoding='utf-8')
provenance = {
    'minecraft': '1.12.2',
    'client_sha1': hashlib.sha1(client.read_bytes()).hexdigest(),
    'class_sha256': {name: hashlib.sha256(code).hexdigest() for name, code in bytecode.items()},
}
(resources / 'rtgc-arid-source.json').write_text(
    json.dumps(provenance, indent=2) + '\n', encoding='utf-8')
print('Arid oak and sugar cane:', len(result.stdout.splitlines()), 'original bytecode samples.')
print('Savanna tree:', len(savanna.stdout.splitlines()), 'original bytecode samples.')
