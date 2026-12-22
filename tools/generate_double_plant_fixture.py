"""Run the official 1.12.2 WorldGenDoublePlant against small world and block adapters."""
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
output = ROOT / 'build/rtgc-double-plant-oracle'
output.mkdir(parents=True, exist_ok=True)
with ZipFile(client) as archive:
    generator = archive.read('azq.class')

# The adapter exposes the symbols referenced by azq and models only the blocks used in the test.
# WorldGenDoublePlant itself runs directly from the 1.12.2 class file.
source = '''
import java.util.*;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;

class azu {}
class aym { boolean n(){return false;} }
record et(int x,int y,int z) {
    et a(int dx,int dy,int dz){return new et(x+dx,y+dy,z+dz);}
    int q(){return y;}
    String key(){return x+","+y+","+z;}
}
class aox { static final aqb cF=new aqb(); }
class aqb {
    enum b { SUNFLOWER, LILAC, ROSE_BUSH, PEONY }
    boolean a(amu w,et p) {return w.d(p.a(0,1,0)) && w.state(p.a(0,-1,0)).equals("soil");}
    void a(amu w,et p,b type,int flags){
        w.put(p,type.name().toLowerCase(Locale.ROOT)+":lower");
        w.put(p.a(0,1,0),type.name().toLowerCase(Locale.ROOT)+":upper");
    }
}
class amu {
    final aym s=new aym();
    final int top,scenario,x,z;
    final TreeMap<String,String> changes=new TreeMap<>();
    amu(int top,int scenario,int x,int z){this.top=top;this.scenario=scenario;this.x=x;this.z=z;}
    boolean d(et p){return state(p).equals("air");}
    String state(et p){
        if(p.y()<0 || p.y()>255)return "outside";
        String changed=changes.get(p.key());
        if(changed!=null)return changed;
        int height=top + (scenario==1 && p.x()>x ? 1 : 0);
        if(p.y()<=height)return scenario==3?"stone":"soil";
        if(scenario==2 && p.y()==height+2 && ((p.x()+p.z()-x-z)&1)==0)return "stone";
        return "air";
    }
    void put(et p,String state){if(p.y()>=0 && p.y()<=255)changes.put(p.key(),state);}
    String digest()throws Exception{
        StringBuilder b=new StringBuilder();
        changes.forEach((pos,block)->b.append(pos).append('=').append(block).append(';'));
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
            .digest(b.toString().getBytes(StandardCharsets.UTF_8)));
    }
}
public class DoublePlantOracle {
    public static void main(String[] args)throws Exception{
        for(int seed=0;seed<8;seed++) for(var plant:aqb.b.values()) for(int top:new int[]{63,253})
        for(int scenario=0;scenario<4;scenario++) for(int corner:new int[]{15,-16}) for(int dy=-1;dy<=1;dy++){
            var world=new amu(top,scenario,corner,corner);
            var random=new Random(seed);
            var scatter=new azq();scatter.a(plant);
            boolean placed=scatter.b(world,random,new et(corner,top+1+dy,corner));
            System.out.println(seed+"\t"+plant+"\t"+top+"\t"+scenario+"\t"+corner+"\t"+dy+"\t"+placed
                +"\t"+world.changes.size()+"\t"+world.digest()+"\t"+random.nextLong());
        }
    }
}
'''
(output / 'DoublePlantOracle.java').write_text(source, encoding='utf-8')
(output / 'azq.class').write_bytes(generator)
subprocess.run(['javac', '-encoding', 'UTF-8', '-cp', str(output),
                '-d', str(output), str(output / 'DoublePlantOracle.java')], check=True)
result = subprocess.run(['java', '-cp', str(output), 'DoublePlantOracle'], text=True, capture_output=True, check=True)
resources = ROOT / 'src/test/resources'
(resources / 'rtgc-double-plant-golden.tsv').write_text(
    '# Official 1.12.2 WorldGenDoublePlant bytecode with explicit test worlds.\n' + result.stdout, encoding='utf-8')
provenance = {
    'minecraft': '1.12.2',
    'client_sha1': hashlib.sha1(client.read_bytes()).hexdigest(),
    'class': 'azq.class',
    'class_sha256': hashlib.sha256(generator).hexdigest(),
    'adapter': 'Flat/stepped soil, upper obstructions and invalid ground with fixed vertical limits.',
}
(resources / 'rtgc-double-plant-source.json').write_text(json.dumps(provenance, indent=2) + '\n', encoding='utf-8')
print('Double plants:', len(result.stdout.splitlines()), 'original bytecode samples.')
