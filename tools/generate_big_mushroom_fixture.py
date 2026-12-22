"""Run the official 1.12.2 giant mushroom bytecode against a sparse test world."""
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
output = ROOT / 'build/rtgc-big-mushroom-oracle'
output.mkdir(parents=True, exist_ok=True)
with ZipFile(client) as archive:
    generator = archive.read('bab.class')

source = '''
import java.util.*;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;

class azu {
    azu(boolean notify){}
    void a(amu world,et pos,awt state){world.changes.put(pos.key(),state);}
}
class et {
    int x,y,z;
    et(int x,int y,int z){this.x=x;this.y=y;this.z=z;}
    int p(){return x;}
    int q(){return y;}
    int r(){return z;}
    et b(){return b(-1);}
    et b(int dy){return new et(x,y+dy,z);}
    String key(){return x+","+y+","+z;}
    static class a extends et {
        a(){super(0,0,0);}
        a c(int x,int y,int z){this.x=x;this.y=y;this.z=z;return this;}
    }
}
enum bcz { a,j,SOLID }
class axj {}
class axh extends axj {}
class aow {
    final String name;
    final bcz material;
    aow(String name,bcz material){this.name=name;this.material=material;}
    awt t(){return new amu.State(this,null);}
}
class arb extends aow { arb(){super("grass",bcz.SOLID);} }
class asc extends aow { asc(){super("mycelium",bcz.SOLID);} }
class aox {
    static final aow bg=new aow("brown",bcz.SOLID), bh=new aow("red",bcz.SOLID), d=new aow("dirt",bcz.SOLID);
    static final arb c=new arb();
    static final asc bw=new asc();
}
class arn {
    static final axh a=new axh();
    enum a {
        a,b,c,d,e,f,g,h,i,j,k,l,m;
        static a a(int metadata){return values()[metadata-1];}
    }
}
interface awt {
    aow u();
    bcz a();
    boolean b();
    awt a(axj prop,Comparable<?> variant);
}
class amu {
    static final aow AIR=new aow("air",bcz.a), LEAVES=new aow("leaves",bcz.j), STONE=new aow("stone",bcz.SOLID);
    final int top,scenario,x,z;
    final TreeMap<String,awt> changes=new TreeMap<>();
    amu(int top,int scenario,int x,int z){this.top=top;this.scenario=scenario;this.x=x;this.z=z;}
    awt o(et p){
        var change=changes.get(p.key());
        if(change!=null)return change;
        if(p.y<=top)return (scenario==3?STONE:scenario==4?aox.bw:aox.c).t();
        int dx=Math.abs(p.x-x),dz=Math.abs(p.z-z);
        if(scenario==1 && p.y==top+5 && dx==3 && dz==0)return STONE.t();
        if(scenario==2 && p.y==top+5 && dx<=2 && dz<=2)return LEAVES.t();
        if(scenario==5 && p.y==top+3 && dx==2 && dz==0)return STONE.t();
        return AIR.t();
    }
    record State(aow block,arn.a variant) implements awt {
        public aow u(){return block;}
        public bcz a(){return block.material;}
        public boolean b(){return block.material==bcz.SOLID;}
        public awt a(axj prop,Comparable<?> variant){return new State(block,(arn.a)variant);}
    }
    String digest() throws Exception {
        StringBuilder data=new StringBuilder();
        changes.forEach((pos,value)->{
            var variant=((State)value).variant;
            data.append(pos).append('=').append(variant.name().equals("j")?"stem":value.u().name)
                .append(':').append(variant.name()).append(';');
        });
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
            .digest(data.toString().getBytes(StandardCharsets.UTF_8)));
    }
}
public class BigMushroomOracle {
    public static void main(String[] args)throws Exception {
        // Multiple low and high seeds exercise both types and doubled stems.
        for (int seed=0;seed<32;seed++) for (int top:new int[]{63,247})
        for (int scenario=0;scenario<6;scenario++) for (int x:new int[]{15,-16}) {
            var world=new amu(top,scenario,x,-1-x);
            var random=new Random(seed*1009);
            boolean placed=new bab().b(world,random,new et(x,top+1,-1-x));
            System.out.println(seed*1009+"\t"+top+"\t"+scenario+"\t"+x+"\t"+placed
                +"\t"+world.changes.size()+"\t"+world.digest()+"\t"+random.nextLong());
        }
    }
}
'''
(output / 'BigMushroomOracle.java').write_text(source, encoding='utf-8')
(output / 'bab.class').write_bytes(generator)
subprocess.run(['javac', '-encoding', 'UTF-8', '-cp', str(output), '-d', str(output),
                str(output / 'BigMushroomOracle.java')], check=True)
result = subprocess.run(['java', '-cp', str(output), 'BigMushroomOracle'],
                        text=True, capture_output=True, check=True)
resources = ROOT / 'src/test/resources'
(resources / 'rtgc-big-mushroom-golden.tsv').write_text(
    '# Official 1.12.2 WorldGenBigMushroom bytecode with explicit test worlds.\n' + result.stdout, encoding='utf-8')
provenance = {
    'minecraft': '1.12.2',
    'client_sha1': hashlib.sha1(client.read_bytes()).hexdigest(),
    'class': 'bab.class',
    'class_sha256': hashlib.sha256(generator).hexdigest(),
}
(resources / 'rtgc-big-mushroom-source.json').write_text(
    json.dumps(provenance, indent=2) + '\n', encoding='utf-8')
print('Huge mushrooms:', len(result.stdout.splitlines()), 'original bytecode samples.')
