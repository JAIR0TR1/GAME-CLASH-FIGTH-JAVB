import com.sun.net.httpserver.*;
import javax.net.ssl.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;

// Decorator Pattern Workshop — RPG Combat System
// Course: Software Patterns — Fourth Semester
// Teacher: Jhonatan Andres Mideros Narvaez — March 20, 2026
// Run: javac Main.java && java Main  →  open http://localhost:8080

class ServerConfig {
    static final int     HTTP_PORT     = 8080;
    static final int     HTTPS_PORT    = 8443;
    static final boolean USE_HTTPS     = false;
    static final String  KEYSTORE_PATH = "keystore.jks";
    static final String  KEYSTORE_PASS = "changeit";
    static final String  KEY_PASS      = "changeit";
    static int    activePort() { return USE_HTTPS ? HTTPS_PORT : HTTP_PORT; }
    static String protocol()   { return USE_HTTPS ? "https" : "http"; }
}

interface Hero {
    int getHP(); int getAttack(); int getDefense(); int getSpeed();
    String getName(); List<String> getDecoratorStack();
}

class BaseHero implements Hero {
    public int getHP(){return 100;} public int getAttack(){return 15;}
    public int getDefense(){return 5;} public int getSpeed(){return 10;}
    public String getName(){return "Base Warrior";}
    public List<String> getDecoratorStack(){List<String> s=new ArrayList<>();s.add("BaseHero");return s;}
}

abstract class HeroDecorator implements Hero {
    protected final Hero hero;
    public HeroDecorator(Hero h){this.hero=h;}
    public int getHP(){return hero.getHP();}
    public int getAttack(){return hero.getAttack();}
    public int getDefense(){return hero.getDefense();}
    public int getSpeed(){return hero.getSpeed();}
    public String getName(){return hero.getName();}
    public List<String> getDecoratorStack(){return hero.getDecoratorStack();}
}

class ArmorDecorator extends HeroDecorator {
    public ArmorDecorator(Hero h){super(h);}
    public int getHP(){return hero.getHP()+30;}
    public int getDefense(){return hero.getDefense()+15;}
    public String getName(){return hero.getName()+" + Steel Armor";}
    public List<String> getDecoratorStack(){List<String> s=new ArrayList<>(hero.getDecoratorStack());s.add("ArmorDecorator (+30 HP, +15 DEF)");return s;}
}

class WeaponDecorator extends HeroDecorator {
    public WeaponDecorator(Hero h){super(h);}
    public int getAttack(){return hero.getAttack()+20;}
    public int getSpeed(){return hero.getSpeed()-2;}
    public String getName(){return hero.getName()+" + Flaming Sword";}
    public List<String> getDecoratorStack(){List<String> s=new ArrayList<>(hero.getDecoratorStack());s.add("WeaponDecorator (+20 ATK, -2 SPD)");return s;}
}

class PowerDecorator extends HeroDecorator {
    public PowerDecorator(Hero h){super(h);}
    public int getAttack(){return hero.getAttack()+10;}
    public int getHP(){return hero.getHP()+20;}
    public int getSpeed(){return hero.getSpeed()+5;}
    public String getName(){return hero.getName()+" + Arcane Power";}
    public List<String> getDecoratorStack(){List<String> s=new ArrayList<>(hero.getDecoratorStack());s.add("PowerDecorator (+10 ATK, +20 HP, +5 SPD)");return s;}
}

class BuffDecorator extends HeroDecorator {
    public BuffDecorator(Hero h){super(h);}
    public int getAttack(){return hero.getAttack()+15;}
    public int getSpeed(){return hero.getSpeed()+20;}
    public int getDefense(){return Math.max(0,hero.getDefense()-5);}
    public String getName(){return hero.getName()+" + Berserker Buff";}
    public List<String> getDecoratorStack(){List<String> s=new ArrayList<>(hero.getDecoratorStack());s.add("BuffDecorator (+15 ATK, +20 SPD, -5 DEF)");return s;}
}

class Enemy {
    final String name; final int hp,attack,defense;
    Enemy(String n,int h,int a,int d){name=n;hp=h;attack=a;defense=d;}
}

class CombatSimulator {
    static String simulate(Hero hero,Enemy enemy){
        StringBuilder log=new StringBuilder();
        int hHP=hero.getHP(),eHP=enemy.hp,round=0;
        log.append("=== COMBAT: ").append(hero.getName()).append(" vs ").append(enemy.name).append(" ===\n");
        log.append(String.format("Hero — HP:%d ATK:%d DEF:%d SPD:%d%n",hHP,hero.getAttack(),hero.getDefense(),hero.getSpeed()));
        log.append(String.format("Enemy — HP:%d ATK:%d DEF:%d%n%n",enemy.hp,enemy.attack,enemy.defense));
        while(hHP>0&&eHP>0&&round<20){
            round++;
            int hDmg=Math.max(1,hero.getAttack()-enemy.defense+hero.getSpeed()/5);
            int eDmg=Math.max(1,enemy.attack-hero.getDefense());
            eHP-=hDmg; if(eHP>0)hHP-=eDmg;
            log.append(String.format("Round %2d | Hero deals %2d -> Enemy HP:%3d | Enemy deals %2d -> Hero HP:%3d%n",round,hDmg,Math.max(0,eHP),eHP>0?eDmg:0,Math.max(0,hHP)));
        }
        log.append("\n");
        if(eHP<=0)log.append("VICTORY — ").append(enemy.name).append(" defeated in ").append(round).append(" rounds!\n");
        else if(hHP<=0)log.append("DEFEAT — Hero fell against ").append(enemy.name).append("\n");
        else log.append("DRAW — stopped at round ").append(round).append("\n");
        return log.toString();
    }
}

class HeroBuilder {
    static Hero build(List<String> d){
        Hero h=new BaseHero();
        for(String x:d){switch(x.trim().toLowerCase()){case"armor":h=new ArmorDecorator(h);break;case"weapon":h=new WeaponDecorator(h);break;case"power":h=new PowerDecorator(h);break;case"buff":h=new BuffDecorator(h);break;}}
        return h;
    }
    static List<String> parseDecos(String q){
        List<String> l=new ArrayList<>();if(q==null||q.isEmpty())return l;
        for(String p:q.split("&"))if(p.startsWith("d=")){String v=p.substring(2).trim();if(!v.isEmpty())Collections.addAll(l,v.split(","));}
        return l;
    }
    static int parseEnemy(String q){
        if(q==null)return 0;
        for(String p:q.split("&"))if(p.startsWith("enemy="))try{return Integer.parseInt(p.substring(6));}catch(Exception e){}
        return 0;
    }
}

class HttpUtil {
    static void respond(HttpExchange ex,int code,String ct,String body)throws IOException{
        byte[]b=body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type",ct+"; charset=UTF-8");
        ex.getResponseHeaders().set("Access-Control-Allow-Origin","*");
        ex.sendResponseHeaders(code,b.length);
        try(OutputStream os=ex.getResponseBody()){os.write(b);}
    }
    static String jsonArr(List<String> items){
        StringBuilder sb=new StringBuilder("[");
        for(int i=0;i<items.size();i++){if(i>0)sb.append(",");sb.append("\"").append(esc(items.get(i))).append("\"");}
        return sb.append("]").toString();
    }
    static String esc(String s){return s.replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n").replace("\r","");}
}

class StatsHandler implements HttpHandler {
    public void handle(HttpExchange ex)throws IOException{
        Hero h=HeroBuilder.build(HeroBuilder.parseDecos(ex.getRequestURI().getQuery()));
        String json=String.format("{\"hp\":%d,\"attack\":%d,\"defense\":%d,\"speed\":%d,\"name\":\"%s\",\"stack\":%s}",
                h.getHP(),h.getAttack(),h.getDefense(),h.getSpeed(),HttpUtil.esc(h.getName()),HttpUtil.jsonArr(h.getDecoratorStack()));
        HttpUtil.respond(ex,200,"application/json",json);
    }
}

class CombatHandler implements HttpHandler {
    static final Enemy[]ENEMIES={new Enemy("Goblin",80,8,2),new Enemy("Orc Warrior",140,18,8),new Enemy("Ancient Dragon",300,35,20)};
    public void handle(HttpExchange ex)throws IOException{
        String q=ex.getRequestURI().getQuery();
        Hero h=HeroBuilder.build(HeroBuilder.parseDecos(q));
        Enemy e=ENEMIES[Math.min(Math.max(HeroBuilder.parseEnemy(q),0),2)];
        HttpUtil.respond(ex,200,"application/json","{\"log\":\""+HttpUtil.esc(CombatSimulator.simulate(h,e))+"\"}");
    }
}

class FrontendHandler implements HttpHandler {
    private static final String HTML="<!DOCTYPE html><html lang='en'><head><meta charset='UTF-8'><meta name='viewport' content='width=device-width,initial-scale=1'><title>Decorator Wars</title><style>*{box-sizing:border-box;margin:0;padding:0}body{background:#0a0a0f;font-family:'Courier New',monospace;color:#fff;padding:8px;overflow-x:hidden}.wrap{max-width:700px;margin:0 auto}.title-bar{text-align:center;padding:8px 0 4px}.title-bar h1{font-size:16px;color:#f0c040;letter-spacing:3px;text-shadow:0 0 10px #f0c040}.title-bar .sub{font-size:10px;color:#8060a0;letter-spacing:2px}canvas{width:100%;height:220px;border:2px solid #2a1a4a;border-radius:4px;background:#000}.hud{display:grid;grid-template-columns:1fr auto 1fr;gap:8px;align-items:center;margin:6px 0;padding:6px 8px;background:#0d0d1a;border:1px solid #1a1a3a;border-radius:4px}.hs{display:flex;flex-direction:column;gap:3px}.hn{font-size:11px;font-weight:bold;letter-spacing:1px}.hn.h{color:#60d0ff}.hn.e{color:#ff6040;text-align:right}.hw{position:relative;height:14px;background:#1a0a0a;border:1px solid #3a1a1a;border-radius:2px;overflow:hidden}.hf{height:100%;border-radius:2px;transition:width .4s ease}.hf.hh{background:linear-gradient(90deg,#00aa44,#00ff66)}.hf.eh{background:linear-gradient(90deg,#aa2200,#ff4400)}.ht{position:absolute;inset:0;display:flex;align-items:center;justify-content:center;font-size:9px;font-weight:bold;color:#fff;text-shadow:1px 1px 0 #000}.vb{text-align:center;font-size:18px;font-weight:bold;color:#f0c040;text-shadow:0 0 8px #f0c040}.rl{font-size:9px;color:#606080;text-align:center;margin-top:2px}.panels{display:grid;grid-template-columns:1fr 1fr;gap:6px;margin:6px 0}.panel{background:#0d0d1a;border:1px solid #1a1a3a;border-radius:6px;padding:8px}.pt{font-size:10px;color:#f0c040;letter-spacing:2px;margin-bottom:6px;border-bottom:1px solid #1a1a3a;padding-bottom:4px}.eg{display:grid;grid-template-columns:1fr 1fr;gap:4px}.eb{background:#0a0a1a;border:1px solid #2a2a4a;border-radius:4px;padding:5px 4px;cursor:pointer;text-align:left;transition:all .15s;color:#ccc;width:100%}.eb:hover{border-color:#5a4a8a;background:#12122a}.eb.on{border-color:#f0c040;background:#1a1a00}.ei{font-size:14px;display:inline-block;width:18px}.en2{font-size:9px;font-weight:bold;color:#e0c080;display:block;margin-top:2px}.es{font-size:8px;color:#80a060}.enm{display:grid;grid-template-columns:repeat(3,1fr);gap:4px}.ebb{background:#0a0a1a;border:1px solid #2a2a4a;border-radius:4px;padding:5px;cursor:pointer;text-align:center;transition:all .15s;color:#ccc}.ebb:hover{border-color:#5a4a8a}.ebb.on{border-color:#ff4020;background:#1a0a00}.enn{font-size:9px;font-weight:bold;display:block;color:#ff8060;margin-top:3px}.edf{font-size:8px;padding:1px 4px;border-radius:2px;margin-top:2px;display:inline-block}.ed{background:#0a2a0a;color:#40d060}.em{background:#2a2a0a;color:#d0c040}.eh2{background:#2a0a0a;color:#d04020}.sr{display:flex;gap:4px;margin:4px 0}.sp{flex:1;background:#0a0a1a;border:1px solid #1a2a3a;border-radius:3px;padding:3px;text-align:center}.sl{font-size:8px;color:#606080;display:block}.sv{font-size:13px;font-weight:bold}.sh{color:#00ff66}.sa{color:#ff8020}.sd{color:#4080ff}.ss{color:#d060ff}.ar{display:flex;gap:6px;margin:6px 0}.fb{flex:2;padding:10px;background:#1a0a00;border:2px solid #f0c040;border-radius:4px;font-size:13px;font-weight:bold;color:#f0c040;cursor:pointer;font-family:inherit;letter-spacing:2px;transition:all .15s}.fb:hover{background:#2a1a00;box-shadow:0 0 12px #f0c04060}.fb:disabled{background:#0a0a0a;border-color:#3a3a3a;color:#3a3a3a;cursor:not-allowed;box-shadow:none}.rb{flex:1;padding:10px;background:#0a0a1a;border:1px solid #3a3a5a;border-radius:4px;font-size:11px;color:#808090;cursor:pointer;font-family:inherit}.rb:hover{border-color:#6060a0;color:#a0a0c0}.lb{background:#05050f;border:1px solid #1a1a2a;border-radius:4px;padding:6px;font-size:9px;max-height:70px;overflow-y:auto;line-height:1.8;margin:4px 0}.lb div{color:#606080}.lw{color:#00ff66!important;font-weight:bold}.ll{color:#ff4020!important;font-weight:bold}.lh{color:#f39c12!important}.lhi{color:#c0c0a0!important}.cb{background:#05050f;border:1px solid #1a1a2a;border-radius:4px;padding:6px;font-size:9px;overflow-x:auto;white-space:pre;margin:4px 0;line-height:1.7}.ck{color:#c080ff}.cc{color:#60c0ff}.cm{color:#3a5a3a}.sk{animation:sk .3s ease}@keyframes sk{0%,100%{transform:translateX(0)}20%{transform:translateX(-6px)}60%{transform:translateX(6px)}}@media(max-width:500px){.panels{grid-template-columns:1fr}.eg{grid-template-columns:1fr 1fr}}</style></head><body><div class='wrap'><div class='title-bar'><h1>DECORATOR WARS</h1><div class='sub'>SOFTWARE PATTERNS — FOURTH SEMESTER — JHONATAN MIDEROS</div></div><canvas id='C'></canvas><div class='hud'><div class='hs'><span class='hn h' id='hN'>WARRIOR</span><div class='hw' style='width:100%'><div class='hf hh' id='hFill' style='width:100%'></div><span class='ht' id='hTxt'>100/100</span></div></div><div><div class='vb'>VS</div><div class='rl' id='rLbl'>READY</div></div><div class='hs' style='align-items:flex-end'><span class='hn e' id='eN'>GOBLIN</span><div class='hw' style='width:100%'><div class='hf eh' id='eFill' style='width:100%'></div><span class='ht' id='eTxt'>80/80</span></div></div></div><div class='sr'><div class='sp'><span class='sl'>HP</span><span class='sv sh' id='sHP'>100</span></div><div class='sp'><span class='sl'>ATK</span><span class='sv sa' id='sATK'>15</span></div><div class='sp'><span class='sl'>DEF</span><span class='sv sd' id='sDEF'>5</span></div><div class='sp'><span class='sl'>SPD</span><span class='sv ss' id='sSPD'>10</span></div></div><div class='panels'><div class='panel'><div class='pt'>EQUIP DECORATORS</div><div class='eg' id='eqGrid'></div></div><div class='panel'><div class='pt'>SELECT ENEMY</div><div class='enm' id='enGrid'></div></div></div><div class='ar'><button class='rb' onclick='resetGame()'>RESET</button><button class='fb' id='fBtn' onclick='startFight()'>FIGHT!</button></div><div class='lb' id='logBox'><div>Choose equipment, pick an enemy, press FIGHT!</div></div><div class='cb' id='codeBox'><span class='cm'>// Decorator stack:</span>\n<span class='cc'>Hero</span> hero = <span class='ck'>new</span> <span class='cc'>BaseHero</span>();</div></div><script>const CV=document.getElementById('C'),ctx=CV.getContext('2d');const W=680,H=220;CV.width=W;CV.height=H;const BASE={hp:100,atk:15,def:5,spd:10};const EQS=[{id:'armor',icon:'🛡',name:'ARMOR',stat:'+30HP +15DEF',bHP:30,bATK:0,bDEF:15,bSPD:0},{id:'weapon',icon:'🔥',name:'SWORD',stat:'+20ATK -2SPD',bHP:0,bATK:20,bDEF:0,bSPD:-2},{id:'power',icon:'✨',name:'MAGIC',stat:'+10ATK +20HP',bHP:20,bATK:10,bDEF:0,bSPD:5},{id:'buff',icon:'⚡',name:'BERSERK',stat:'+15ATK +20SPD',bHP:0,bATK:15,bDEF:-5,bSPD:20}];const ENS=[{id:'goblin',name:'GOBLIN',dc:'ed',diff:'EASY',hp:80,atk:8,def:2},{id:'orc',name:'ORC',dc:'em',diff:'MED',hp:140,atk:18,def:8},{id:'dragon',name:'DRAGON',dc:'eh2',diff:'HARD',hp:300,atk:35,def:20}];let applied=[],selE=0,fighting=false,tick=0,particles=[],gameOver=false,winner='',combatQ=[],combatI=0;let HS={x:140,y:105,hp:100,maxHp:100,state:'idle'},ES={x:540,y:105,hp:80,maxHp:80,state:'idle',id:'goblin'};function getStats(){let s={...BASE};applied.forEach(id=>{const e=EQS.find(x=>x.id===id);if(e){s.hp+=e.bHP;s.atk+=e.bATK;s.def=Math.max(0,s.def+e.bDEF);s.spd=Math.max(1,s.spd+e.bSPD);}});return s;}function renderEQ(){const g=document.getElementById('eqGrid');g.innerHTML='';EQS.forEach(e=>{const on=applied.includes(e.id);const b=document.createElement('button');b.className='eb'+(on?' on':'');b.innerHTML=`<span class='ei'>${e.icon}</span><span class='en2'>${e.name}</span><span class='es'>${e.stat}</span>`;b.onclick=()=>{if(fighting)return;applied=on?applied.filter(x=>x!==e.id):[...applied,e.id];renderEQ();updateUI();updateCode();resetPos();};g.appendChild(b);});}function renderEN(){const g=document.getElementById('enGrid');g.innerHTML='';const icons=['👺','👹','🐉'];ENS.forEach((e,i)=>{const b=document.createElement('button');b.className='ebb'+(selE===i?' on':'');b.innerHTML=`<span style='font-size:20px'>${icons[i]}</span><span class='enn'>${e.name}</span><span class='edf ${e.dc}'>${e.diff}</span>`;b.onclick=()=>{if(fighting)return;selE=i;renderEN();resetPos();};g.appendChild(b);});}function updateUI(){const s=getStats();document.getElementById('sHP').textContent=s.hp;document.getElementById('sATK').textContent=s.atk;document.getElementById('sDEF').textContent=s.def;document.getElementById('sSPD').textContent=s.spd;}function updateCode(){const CM={armor:'ArmorDecorator',weapon:'WeaponDecorator',power:'PowerDecorator',buff:'BuffDecorator'};let chain=`<span class='ck'>new</span> <span class='cc'>BaseHero</span>()`;applied.forEach(id=>{chain=`<span class='ck'>new</span> <span class='cc'>${CM[id]}</span>(${chain})`;});const cm=applied.length===0?`<span class='cm'>// No decorators yet</span>\n\n`:applied.map(id=>`<span class='cm'>// -> ${CM[id]}</span>`).join('\n')+'\n\n';document.getElementById('codeBox').innerHTML=cm+`<span class='cc'>Hero</span> hero = ${chain};`;}function resetPos(){const s=getStats();const en=ENS[selE];HS={x:140,y:105,hp:s.hp,maxHp:s.hp,state:'idle'};ES={x:540,y:105,hp:en.hp,maxHp:en.hp,state:'idle',id:en.id};document.getElementById('hFill').style.width='100%';document.getElementById('hTxt').textContent=s.hp+'/'+s.hp;document.getElementById('eFill').style.width='100%';document.getElementById('eTxt').textContent=en.hp+'/'+en.hp;document.getElementById('eN').textContent=en.name;document.getElementById('rLbl').textContent='READY';document.getElementById('fBtn').disabled=false;document.getElementById('fBtn').textContent='FIGHT!';document.getElementById('logBox').innerHTML='<div>Choose equipment, pick an enemy, press FIGHT!</div>';particles=[];gameOver=false;winner='';}function addLog(msg,cls=''){const l=document.getElementById('logBox');l.innerHTML+=`<div class='${cls}'>${msg}</div>`;l.scrollTop=l.scrollHeight;}function spawnPart(x,y,color,n){for(let i=0;i<n;i++){const a=Math.random()*Math.PI*2,sp=1+Math.random()*4;particles.push({x,y,vx:Math.cos(a)*sp,vy:Math.sin(a)*sp-2,life:1,color,size:2+Math.random()*4});}}function spawnDmg(x,y,val,color){particles.push({x,y,vx:(Math.random()-.5),vy:-2.5,life:1,color,size:0,text:'-'+val,isText:true});}function spawnStars(x,y){const cols=['#ffff00','#ff8800','#ff44ff','#44ffff','#ffffff'];for(let i=0;i<25;i++){const a=Math.random()*Math.PI*2,sp=2+Math.random()*6;particles.push({x,y,vx:Math.cos(a)*sp,vy:Math.sin(a)*sp-4,life:1,color:cols[i%5],size:3+Math.random()*5});}}function buildQ(){const s=getStats();const en=ENS[selE];let hHP=s.hp,eHP=en.hp,round=0;const q=[];q.push({type:'log',msg:`=== COMBAT: WARRIOR vs ${en.name} ===`,cls:'lh'});q.push({type:'log',msg:`Hero HP:${hHP} ATK:${s.atk} DEF:${s.def} | Enemy HP:${eHP} ATK:${en.atk} DEF:${en.def}`,cls:'lh'});while(hHP>0&&eHP>0&&round<20){round++;const hDmg=Math.max(1,s.atk-en.def+Math.floor(s.spd/5));const eDmg=Math.max(1,en.atk-s.def);eHP=Math.max(0,eHP-hDmg);const nHHP=eHP>0?Math.max(0,hHP-eDmg):hHP;q.push({type:'round',round,hDmg,eDmg:eHP>0?eDmg:0,hHP:nHHP,eHP,hMax:s.hp,eMax:en.hp});q.push({type:'log',msg:`Round ${round} — You hit ${hDmg} | Enemy hits ${eHP>0?eDmg:0} → Hero HP:${nHHP}`,cls:'lhi'});if(eHP>0)hHP=nHHP;else{hHP=nHHP;break;}}if(eHP<=0){q.push({type:'victory',winner:'hero'});q.push({type:'log',msg:`✅ VICTORY in ${round} rounds!`,cls:'lw'});}else{q.push({type:'victory',winner:'enemy'});q.push({type:'log',msg:`❌ DEFEAT at round ${round}`,cls:'ll'});}return q;}function startFight(){if(fighting)return;fighting=true;gameOver=false;winner='';document.getElementById('fBtn').disabled=true;document.getElementById('fBtn').textContent='FIGHTING...';document.getElementById('logBox').innerHTML='';combatQ=buildQ();combatI=0;nextEvent();}function nextEvent(){if(combatI>=combatQ.length){fighting=false;return;}const ev=combatQ[combatI++];if(ev.type==='log'){addLog(ev.msg,ev.cls);setTimeout(nextEvent,80);return;}if(ev.type==='round'){document.getElementById('rLbl').textContent='ROUND '+ev.round;heroAtk(ev.hDmg,ev.eHP,ev.eMax,()=>{if(ev.eDmg>0)setTimeout(()=>enemyAtk(ev.eDmg,ev.hHP,ev.hMax,()=>setTimeout(nextEvent,300)),200);else setTimeout(nextEvent,200);});return;}if(ev.type==='victory'){gameOver=true;winner=ev.winner;if(ev.winner==='hero'){HS.state='dance';spawnStars(HS.x,HS.y-60);document.getElementById('fBtn').textContent='YOU WIN!';}else{ES.state='dance';HS.state='dead';spawnStars(ES.x,ES.y-60);document.getElementById('fBtn').textContent='YOU LOST!';}document.getElementById('fBtn').disabled=false;fighting=false;return;}}function heroAtk(dmg,neHP,eMax,cb){HS.state='attack';setTimeout(()=>{spawnPart(ES.x,ES.y-30,'#ff8020',12);spawnDmg(ES.x,ES.y-60,dmg,'#ff8020');ES.state='hit';ES.hp=neHP;const p=Math.max(0,neHP/eMax*100);document.getElementById('eFill').style.width=p+'%';document.getElementById('eTxt').textContent=neHP+'/'+eMax;if(neHP<=0)ES.state='dead';shake();setTimeout(()=>{if(HS.state==='attack')HS.state='idle';if(ES.state==='hit')ES.state='idle';cb();},500);},300);}function enemyAtk(dmg,nhHP,hMax,cb){ES.state='attack';setTimeout(()=>{spawnPart(HS.x,HS.y-30,'#4080ff',12);spawnDmg(HS.x,HS.y-60,dmg,'#ff4060');HS.state='hit';HS.hp=nhHP;const p=Math.max(0,nhHP/hMax*100);document.getElementById('hFill').style.width=p+'%';document.getElementById('hTxt').textContent=nhHP+'/'+hMax;if(nhHP<=0)HS.state='dead';shake();setTimeout(()=>{if(ES.state==='attack')ES.state='idle';if(HS.state==='hit')HS.state='idle';cb();},500);},300);}function shake(){CV.classList.remove('sk');void CV.offsetWidth;CV.classList.add('sk');}function resetGame(){if(fighting)return;applied=[];selE=0;renderEQ();renderEN();updateUI();updateCode();resetPos();}function drawBG(){const sky=ctx.createLinearGradient(0,0,0,H);sky.addColorStop(0,'#050510');sky.addColorStop(1,'#100820');ctx.fillStyle=sky;ctx.fillRect(0,0,W,H);ctx.fillStyle='#ffffff';for(let i=0;i<50;i++){ctx.globalAlpha=.2+Math.sin(tick*.02+i)*.2;ctx.fillRect(10+i*14,3+((i*29)%45),1,1);}ctx.globalAlpha=1;const g=ctx.createLinearGradient(0,H-50,0,H);g.addColorStop(0,'#1a0d2e');g.addColorStop(1,'#0d0820');ctx.fillStyle=g;ctx.fillRect(0,H-50,W,50);ctx.strokeStyle='#3a1a5a';ctx.lineWidth=1;ctx.beginPath();ctx.moveTo(0,H-50);ctx.lineTo(W,H-50);ctx.stroke();drawTorch(80,H-70);drawTorch(W-80,H-70);}function drawTorch(x,y){ctx.fillStyle='#6a4020';ctx.fillRect(x-3,y,6,30);const f=Math.sin(tick*.3)*3;ctx.fillStyle='#ff8020';ctx.beginPath();ctx.moveTo(x,y-10+f);ctx.lineTo(x-8,y+5);ctx.lineTo(x+8,y+5);ctx.closePath();ctx.fill();ctx.fillStyle='#ffff60';ctx.beginPath();ctx.moveTo(x,y-5+f);ctx.lineTo(x-4,y+4);ctx.lineTo(x+4,y+4);ctx.closePath();ctx.fill();ctx.globalAlpha=.15+Math.sin(tick*.3)*.05;ctx.fillStyle='#ff8020';ctx.beginPath();ctx.arc(x,y,25,0,Math.PI*2);ctx.fill();ctx.globalAlpha=1;}function drawHero(s){ctx.save();const bob=Math.sin(tick*.08)*2;ctx.translate(s.x,s.y+bob);if(s.state==='dead'){ctx.rotate(Math.PI/2);ctx.globalAlpha=.5;}if(s.state==='hit')ctx.globalAlpha=.5+Math.sin(tick*.5)*.5;if(s.state==='dance'){ctx.translate(0,Math.sin(tick*.3)*8);}ctx.scale(.9,.9);ctx.globalAlpha*=.4;ctx.fillStyle='#000';ctx.beginPath();ctx.ellipse(0,40,20,6,0,0,Math.PI*2);ctx.fill();ctx.globalAlpha=s.state==='hit'?.5+Math.sin(tick*.5)*.5:1;ctx.fillStyle='#3a0a6a';ctx.beginPath();ctx.moveTo(-5,-30);ctx.lineTo(-15,10);ctx.lineTo(5,10);ctx.lineTo(5,-30);ctx.closePath();ctx.fill();ctx.fillStyle='#4060c0';ctx.fillRect(-12,-30,24,40);ctx.fillStyle='#8090d0';ctx.fillRect(-9,-26,18,18);ctx.fillStyle='#806020';ctx.fillRect(-12,8,24,6);ctx.fillStyle='#d0c040';ctx.fillRect(-4,10,8,4);ctx.fillStyle='#f0c898';ctx.beginPath();ctx.arc(0,-40,12,0,Math.PI*2);ctx.fill();ctx.fillStyle='#6070b0';ctx.beginPath();ctx.arc(0,-40,13,Math.PI,0);ctx.fill();ctx.fillRect(-13,-42,26,6);ctx.fillStyle='#d0c040';ctx.fillRect(-8,-44,16,3);ctx.fillStyle='#ff8020';ctx.fillRect(-5,-38,4,3);ctx.fillRect(2,-38,4,3);ctx.fillStyle='#304080';ctx.fillRect(-11,10,10,30);ctx.fillRect(2,10,10,30);ctx.fillStyle='#302010';ctx.fillRect(-12,35,11,8);ctx.fillRect(2,35,11,8);if(s.state==='attack'){ctx.save();ctx.rotate(-.8);ctx.fillStyle='#c0c0c0';ctx.fillRect(10,-20,4,50);ctx.fillStyle='#d0c040';ctx.fillRect(6,-20,12,6);ctx.restore();}else{ctx.fillStyle='#c0c0c0';ctx.fillRect(14,-30,4,45);ctx.fillStyle='#d0c040';ctx.fillRect(10,-30,12,5);}ctx.fillStyle='#3a0050';ctx.fillRect(-22,-10,10,28);ctx.fillStyle='#d0c040';ctx.fillRect(-22,-10,10,3);ctx.fillRect(-22,15,10,3);if(s.state==='dance'&&Math.sin(tick*.5)>0){ctx.fillStyle='#ffff00';const st=Math.sin(tick*.3)*5;ctx.beginPath();ctx.arc(-25,-50+st,4,0,Math.PI*2);ctx.fill();ctx.beginPath();ctx.arc(25,-50-st,4,0,Math.PI*2);ctx.fill();}ctx.restore();}function drawEnemy(s){ctx.save();const bob=Math.sin(tick*.1+1)*2;ctx.translate(s.x,s.y+bob);if(s.state==='dead'){ctx.rotate(-Math.PI/2);ctx.globalAlpha=.5;}if(s.state==='hit')ctx.globalAlpha=.5+Math.sin(tick*.5)*.5;if(s.state==='dance')ctx.translate(0,Math.sin(tick*.3)*8);ctx.scale(-1,1);const en=ENS.find(e=>e.id===s.id)||ENS[0];const sz=en.id==='goblin'?.7:en.id==='orc'?1:1.4;ctx.scale(sz,sz);ctx.globalAlpha*=.4;ctx.fillStyle='#000';ctx.beginPath();ctx.ellipse(0,55,18,5,0,0,Math.PI*2);ctx.fill();ctx.globalAlpha=s.state==='hit'?.5+Math.sin(tick*.5)*.5:1;if(s.id==='goblin')drawGoblin(s);else if(s.id==='orc')drawOrc(s);else drawDragon(s);if(s.state==='dance'&&Math.sin(tick*.5)>0){ctx.fillStyle='#ff0000';const st=Math.sin(tick*.3)*5;ctx.beginPath();ctx.arc(-25,-80+st,4,0,Math.PI*2);ctx.fill();ctx.beginPath();ctx.arc(25,-80-st,4,0,Math.PI*2);ctx.fill();}ctx.restore();}function drawGoblin(s){ctx.fillStyle='#40a040';ctx.fillRect(-10,-20,20,30);ctx.fillStyle='#604020';ctx.fillRect(-11,-18,22,12);ctx.fillStyle='#50c050';ctx.beginPath();ctx.arc(0,-32,14,0,Math.PI*2);ctx.fill();ctx.fillStyle='#40a040';ctx.beginPath();ctx.moveTo(-14,-28);ctx.lineTo(-22,-20);ctx.lineTo(-14,-20);ctx.closePath();ctx.fill();ctx.beginPath();ctx.moveTo(14,-28);ctx.lineTo(22,-20);ctx.lineTo(14,-20);ctx.closePath();ctx.fill();ctx.fillStyle='#ff2020';ctx.beginPath();ctx.arc(-4,-34,4,0,Math.PI*2);ctx.fill();ctx.beginPath();ctx.arc(5,-34,4,0,Math.PI*2);ctx.fill();ctx.fillStyle='#000';ctx.beginPath();ctx.arc(-4,-34,2,0,Math.PI*2);ctx.fill();ctx.beginPath();ctx.arc(5,-34,2,0,Math.PI*2);ctx.fill();ctx.fillStyle='#30b030';ctx.fillRect(-3,-30,6,5);ctx.strokeStyle='#204020';ctx.lineWidth=2;ctx.beginPath();ctx.moveTo(-5,-22);ctx.lineTo(6,-22);ctx.stroke();ctx.fillStyle='#40a040';ctx.fillRect(-9,10,8,20);ctx.fillRect(2,10,8,20);ctx.fillStyle='#206020';ctx.fillRect(-10,28,10,8);ctx.fillRect(2,28,10,8);if(s.state==='attack'){ctx.save();ctx.rotate(-.6);ctx.fillStyle='#d0c0a0';ctx.fillRect(10,-40,6,40);ctx.beginPath();ctx.arc(13,-40,9,0,Math.PI*2);ctx.fill();ctx.restore();}else{ctx.fillStyle='#d0c0a0';ctx.fillRect(14,-20,6,35);ctx.beginPath();ctx.arc(17,-20,8,0,Math.PI*2);ctx.fill();}}function drawOrc(s){ctx.fillStyle='#806030';ctx.fillRect(-16,-30,32,45);ctx.fillStyle='#604010';ctx.fillRect(-16,-30,32,10);ctx.fillRect(-16,5,32,8);ctx.fillStyle='#a08040';ctx.fillRect(-4,-28,8,8);ctx.fillStyle='#90703a';ctx.beginPath();ctx.arc(0,-45,18,0,Math.PI*2);ctx.fill();ctx.fillStyle='#604820';ctx.beginPath();ctx.moveTo(-14,-55);ctx.lineTo(-20,-80);ctx.lineTo(-8,-55);ctx.closePath();ctx.fill();ctx.beginPath();ctx.moveTo(14,-55);ctx.lineTo(20,-80);ctx.lineTo(8,-55);ctx.closePath();ctx.fill();ctx.fillStyle='#ff6000';ctx.beginPath();ctx.arc(-6,-47,5,0,Math.PI*2);ctx.fill();ctx.beginPath();ctx.arc(6,-47,5,0,Math.PI*2);ctx.fill();ctx.fillStyle='#000';ctx.beginPath();ctx.arc(-6,-47,2.5,0,Math.PI*2);ctx.fill();ctx.beginPath();ctx.arc(6,-47,2.5,0,Math.PI*2);ctx.fill();ctx.fillStyle='#f0e0c0';ctx.fillRect(-8,-38,4,10);ctx.fillRect(5,-38,4,10);ctx.strokeStyle='#604020';ctx.lineWidth=2;ctx.beginPath();ctx.moveTo(-2,-52);ctx.lineTo(3,-40);ctx.stroke();ctx.fillStyle='#705028';ctx.fillRect(-15,15,13,35);ctx.fillRect(3,15,13,35);ctx.fillStyle='#302010';ctx.fillRect(-16,44,14,10);ctx.fillRect(3,44,14,10);const ar=s.state==='attack'?-.9:-.2;ctx.save();ctx.rotate(ar);ctx.fillStyle='#808080';ctx.fillRect(14,-50,5,55);ctx.beginPath();ctx.moveTo(19,-50);ctx.lineTo(38,-40);ctx.lineTo(32,-10);ctx.lineTo(19,-10);ctx.closePath();ctx.fill();ctx.restore();}function drawDragon(s){ctx.fillStyle='#902020';ctx.beginPath();ctx.moveTo(40,20);ctx.quadraticCurveTo(70,40,50,60);ctx.quadraticCurveTo(30,70,20,55);ctx.quadraticCurveTo(35,50,40,40);ctx.quadraticCurveTo(45,30,40,20);ctx.closePath();ctx.fill();ctx.fillStyle='#b02828';ctx.beginPath();ctx.ellipse(0,10,30,35,0,0,Math.PI*2);ctx.fill();ctx.fillStyle='#d06030';ctx.beginPath();ctx.ellipse(0,15,18,24,0,0,Math.PI*2);ctx.fill();ctx.fillStyle='#7a1818';ctx.globalAlpha*=.8;ctx.beginPath();ctx.moveTo(-20,-20);ctx.quadraticCurveTo(-60,-60,-45,-80);ctx.quadraticCurveTo(-30,-40,-15,-10);ctx.closePath();ctx.fill();ctx.beginPath();ctx.moveTo(20,-20);ctx.quadraticCurveTo(60,-60,45,-80);ctx.quadraticCurveTo(30,-40,15,-10);ctx.closePath();ctx.fill();ctx.globalAlpha=s.state==='hit'?.5+Math.sin(tick*.5)*.5:1;ctx.fillStyle='#b02828';ctx.beginPath();ctx.moveTo(-12,-20);ctx.lineTo(12,-20);ctx.lineTo(8,-55);ctx.lineTo(-8,-55);ctx.closePath();ctx.fill();ctx.fillStyle='#c02020';ctx.beginPath();ctx.ellipse(0,-65,20,16,0,0,Math.PI*2);ctx.fill();ctx.fillStyle='#a01818';ctx.beginPath();ctx.moveTo(-10,-58);ctx.lineTo(10,-58);ctx.lineTo(18,-52);ctx.lineTo(-18,-52);ctx.closePath();ctx.fill();ctx.fillStyle='#ffff00';ctx.beginPath();ctx.ellipse(-8,-65,5,4,-.3,0,Math.PI*2);ctx.fill();ctx.beginPath();ctx.ellipse(8,-65,5,4,.3,0,Math.PI*2);ctx.fill();ctx.fillStyle='#000';ctx.beginPath();ctx.arc(-8,-65,2,0,Math.PI*2);ctx.fill();ctx.beginPath();ctx.arc(8,-65,2,0,Math.PI*2);ctx.fill();ctx.fillStyle='#601010';ctx.beginPath();ctx.moveTo(-10,-76);ctx.lineTo(-16,-95);ctx.lineTo(-4,-76);ctx.closePath();ctx.fill();ctx.beginPath();ctx.moveTo(10,-76);ctx.lineTo(16,-95);ctx.lineTo(4,-76);ctx.closePath();ctx.fill();ctx.fillStyle='#f0f0d0';[-14,-8,-2,4,10].forEach(tx=>{ctx.beginPath();ctx.moveTo(tx,-54);ctx.lineTo(tx+3,-46);ctx.lineTo(tx+6,-54);ctx.closePath();ctx.fill();});ctx.fillStyle='#a02020';ctx.fillRect(-36,0,16,30);ctx.fillRect(22,0,16,30);ctx.fillStyle='#801818';[-38,-30,-22].forEach(cx=>{ctx.beginPath();ctx.moveTo(cx,30);ctx.lineTo(cx-3,42);ctx.lineTo(cx+4,42);ctx.closePath();ctx.fill();});[22,30,38].forEach(cx=>{ctx.beginPath();ctx.moveTo(cx,30);ctx.lineTo(cx-3,42);ctx.lineTo(cx+4,42);ctx.closePath();ctx.fill();});if(s.state==='attack'){const t=tick*.2;for(let i=0;i<8;i++){const fx=-20-i*18,fy=-55+Math.sin(t+i)*10,fs=20-i*2;ctx.globalAlpha=.8-i*.08;ctx.fillStyle=i<3?'#ffff00':i<6?'#ff8000':'#ff3000';ctx.beginPath();ctx.arc(fx,fy,fs,0,Math.PI*2);ctx.fill();}ctx.globalAlpha=1;}}function drawParts(){particles.forEach(p=>{if(p.isText){ctx.save();ctx.globalAlpha=p.life;ctx.fillStyle=p.color;ctx.font=`bold 14px 'Courier New'`;ctx.textAlign='center';ctx.fillText(p.text,p.x,p.y);ctx.restore();}else{ctx.save();ctx.globalAlpha=p.life*.8;ctx.fillStyle=p.color;ctx.beginPath();ctx.arc(p.x,p.y,p.size,0,Math.PI*2);ctx.fill();ctx.restore();}p.x+=p.vx;p.y+=p.vy;p.vy+=.15;p.life-=.025;});particles=particles.filter(p=>p.life>0);}function drawBanner(){if(!gameOver)return;const t=Math.sin(tick*.1)*5;ctx.save();if(winner==='hero'){ctx.globalAlpha=.92;ctx.fillStyle='#0a0a00';ctx.fillRect(W/2-160,H/2-40,320,80);ctx.strokeStyle='#f0c040';ctx.lineWidth=3;ctx.strokeRect(W/2-160,H/2-40,320,80);ctx.fillStyle='#f0c040';ctx.font=`bold ${28+t}px 'Courier New'`;ctx.textAlign='center';ctx.fillText('VICTORY!',W/2,H/2);ctx.font=`14px 'Courier New'`;ctx.fillStyle='#80ff80';ctx.fillText('Hero wins! The Decorator pattern works!',W/2,H/2+25);}else{ctx.globalAlpha=.92;ctx.fillStyle='#0a0000';ctx.fillRect(W/2-160,H/2-40,320,80);ctx.strokeStyle='#ff4020';ctx.lineWidth=3;ctx.strokeRect(W/2-160,H/2-40,320,80);ctx.fillStyle='#ff4020';ctx.font=`bold ${28+t}px 'Courier New'`;ctx.textAlign='center';ctx.fillText('DEFEAT...',W/2,H/2);ctx.font=`14px 'Courier New'`;ctx.fillStyle='#ff8060';ctx.fillText('Add more Decorators and try again!',W/2,H/2+25);}ctx.restore();}function loop(){tick++;ctx.clearRect(0,0,W,H);drawBG();drawHero(HS);drawEnemy(ES);drawParts();drawBanner();requestAnimationFrame(loop);}renderEQ();renderEN();updateUI();updateCode();resetPos();loop();</script></body></html>";
    public void handle(HttpExchange ex)throws IOException{HttpUtil.respond(ex,200,"text/html",HTML);}
}

class ServerFactory {
    static HttpServer create()throws Exception{
        if(!ServerConfig.USE_HTTPS)return HttpServer.create(new InetSocketAddress(ServerConfig.HTTP_PORT),0);
        KeyStore ks=KeyStore.getInstance("JKS");
        try(FileInputStream f=new FileInputStream(ServerConfig.KEYSTORE_PATH)){ks.load(f,ServerConfig.KEYSTORE_PASS.toCharArray());}
        KeyManagerFactory kmf=KeyManagerFactory.getInstance("SunX509");kmf.init(ks,ServerConfig.KEY_PASS.toCharArray());
        TrustManagerFactory tmf=TrustManagerFactory.getInstance("SunX509");tmf.init(ks);
        SSLContext ssl=SSLContext.getInstance("TLS");ssl.init(kmf.getKeyManagers(),tmf.getTrustManagers(),null);
        HttpsServer s=HttpsServer.create(new InetSocketAddress(ServerConfig.HTTPS_PORT),0);
        s.setHttpsConfigurator(new HttpsConfigurator(ssl){public void configure(HttpsParameters p){p.setSSLParameters(getSSLContext().getDefaultSSLParameters());}});
        return s;
    }
}

public class Main {
    static final Enemy[]DEMO={new Enemy("Goblin",80,8,2),new Enemy("Orc Warrior",140,18,8),new Enemy("Ancient Dragon",300,35,20)};
    static void ph(Hero h){System.out.printf("  %-55s | HP:%3d ATK:%2d DEF:%2d SPD:%2d%n",h.getName(),h.getHP(),h.getAttack(),h.getDefense(),h.getSpeed());}
    public static void main(String[]args){
        System.out.println("=== Decorator Pattern Workshop — RPG Combat System ===");
        System.out.println("    Software Patterns | Fourth Semester | Jhonatan Mideros\n");
        System.out.println("[1] BaseHero:"); Hero h=new BaseHero();ph(h);
        System.out.println("[2] +ArmorDecorator:"); h=new ArmorDecorator(h);ph(h);
        System.out.println("[3] +WeaponDecorator:"); h=new WeaponDecorator(h);ph(h);
        System.out.println("[4] +PowerDecorator:"); h=new PowerDecorator(h);ph(h);
        System.out.println("[5] +BuffDecorator:"); h=new BuffDecorator(h);ph(h);
        System.out.println("\n[6] Full chain:"); Hero elite=new BuffDecorator(new PowerDecorator(new WeaponDecorator(new ArmorDecorator(new BaseHero()))));ph(elite);
        System.out.println("\n[7] Decorator stack (PILAS):"); elite.getDecoratorStack().forEach(l->System.out.println("    -> "+l));
        System.out.println("\n=== COMBAT SIMULATION ===");
        System.out.println("\nBase hero:"); for(Enemy e:DEMO)System.out.println(CombatSimulator.simulate(new BaseHero(),e));
        System.out.println("Elite hero:"); for(Enemy e:DEMO)System.out.println(CombatSimulator.simulate(elite,e));
        System.out.println("=== WEB SERVER ===");
        try{
            HttpServer srv=ServerFactory.create();
            srv.createContext("/",new FrontendHandler());
            srv.createContext("/stats",new StatsHandler());
            srv.createContext("/combat",new CombatHandler());
            srv.setExecutor(null);srv.start();
            System.out.printf("  Open: %s://localhost:%d%n",ServerConfig.protocol(),ServerConfig.activePort());
            System.out.println("  Server running. Press Ctrl+C to stop.");
        }catch(Exception ex){System.out.println("  Run locally for the web UI. Console output shown above.");}
    }
}
http://localhost:8080