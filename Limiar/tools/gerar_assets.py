"""Gera malhas, texturas, sons e JSONs do Tormento. Rode na raiz do projeto."""
import json, os, subprocess, tempfile, wave
import numpy as np
from PIL import Image, ImageDraw

A = "src/main/resources/assets/tormento"
D = "src/main/resources/data/tormento"
rng = np.random.default_rng(7)

def salvar(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, ensure_ascii=False, separators=(",", ":"))

# ---------- MALHAS (unidades em blocos, frente = +Z) ----------
def grade(G, fechar=True):
    """Grade (aneis, lados, 3) -> quads com normais."""
    out = []
    n, s, _ = G.shape
    for i in range(n - 1):
        for j in range(s):
            q = [G[i, j], G[i, (j+1) % s], G[i+1, (j+1) % s], G[i+1, j]]
            nr = np.cross(q[2] - q[0], q[3] - q[1])
            nr = nr / (np.linalg.norm(nr) + 1e-9)
            centro = (G[i].mean(0) + G[i+1].mean(0)) / 2
            if np.dot(nr, sum(q)/4 - centro) < 0: nr = -nr
            uvs = [(j/s, i/(n-1)), ((j+1)/s, i/(n-1)), ((j+1)/s, (i+1)/(n-1)), (j/s, (i+1)/(n-1))]
            for p, uv in zip(q, uvs):
                out += [round(float(x), 3) for x in (*p, *uv, *nr)]
    return out

def tubo(pts, raios, lados=7, rugo=0.18):
    P, R = np.array(pts, float), np.array(raios, float)
    t = np.linspace(0, 1, len(P))
    f = np.linspace(0, 1, (len(P)-1)*3+1)
    P = np.stack([np.interp(f, t, P[:, k]) for k in range(3)], 1)
    R = np.interp(f, t, R)
    aneis = []
    for i, p in enumerate(P):
        d = P[min(i+1, len(P)-1)] - P[max(i-1, 0)]
        d /= np.linalg.norm(d) + 1e-9
        a = np.cross(d, [0, 0, 1] if abs(d[2]) < .9 else [1, 0, 0]); a /= np.linalg.norm(a)
        b = np.cross(d, a)
        aneis.append([p + (a*np.cos(x) + b*np.sin(x)) * R[i] * (1 + rng.uniform(-rugo, rugo))
                      for x in np.linspace(0, 2*np.pi, lados, endpoint=False)])
    return grade(np.array(aneis))

def massa(c, r, aneis=8, lados=10, rugo=0.12):
    G = []
    for th in np.linspace(0.02, np.pi-0.02, aneis):
        G.append([np.array(c) + np.array([r[0]*np.sin(th)*np.cos(ph), r[1]*np.cos(th), r[2]*np.sin(th)*np.sin(ph)])
                  * (1 + rng.uniform(-rugo, rugo)) for ph in np.linspace(0, 2*np.pi, lados, endpoint=False)])
    return grade(np.array(G))

def parte(anim, pivot, v, phase=0.0, glow=False):
    return {"anim": anim, "pivot": pivot, "phase": phase, "glow": glow, "v": v}

def visitante():
    p = []
    p.append(parte("perna", [-.14, 1.35, 0], tubo([(-.14,1.4,0),(-.2,.75,.12),(-.17,.35,-.1),(-.22,0,.08)], [.09,.06,.035,.05]), 0))
    p.append(parte("perna", [.14, 1.35, 0], tubo([(.14,1.4,0),(.17,.7,.1),(.2,.3,-.06),(.19,0,.12)], [.09,.055,.035,.05]), 1))
    torso = tubo([(0,1.3,0),(.02,1.65,-.06),(.0,2.0,.0),(-.04,2.3,.04)], [.14,.09,.22,.1], 9)
    for k in range(4):
        y = 1.83 + k*.09
        for s in (-1, 1):
            torso += tubo([(0,y,-.12),(s*.21,y+.02,.02),(s*.03,y-.05,.2)], [.022,.02,.008], 5)
    p.append(parte("respira", [0,1.8,0], torso))
    for s, fim, ph in ((-1, .38, 0), (1, .62, 1)):
        v = tubo([(s*.18,2.18,0),(s*.4,1.62,-.08),(s*.34,fim+.25,.06),(s*.36,fim,.1)], [.07,.04,.028,.04])
        for d in range(4):
            x = s*.36 + (d-1.5)*.035
            v += tubo([(s*.36,fim,.1),(x,fim-.18,.15),(x+(d-1.5)*.02,fim-.36-d%2*.06,.12)], [.02,.012,.003], 4)
        p.append(parte("braco", [s*.18,2.18,0], v, ph))
    cab = tubo([(-.04,2.3,.04),(.0,2.45,.1),(.08,2.52,.14)], [.06,.05,.07])
    cab += massa((.1,2.68,.14), (.14,.25,.14))
    p.append(parte("cabeca", [0,2.35,.06], cab))
    olhos = massa((.04,2.74,.275),(.026,.026,.015),5,6,0) + massa((.17,2.68,.265),(.018,.018,.012),5,6,0)
    for k in range(13):   # sorriso largo demais, que sobe além das bochechas
        a = (k-6)/6
        x, y = .1 + a*.13, 2.55 + a*a*.09
        z = .14 + .145*np.sqrt(max(0.05, 1-(a*.92)**2))
        olhos += tubo([(x,y+.014,z),(x,y-.022,z+.004)], [.008,.002], 4, 0)
    p.append(parte("cabeca", [0,2.35,.06], olhos, 0, True))
    return p

def vigia():
    p = []
    for i, ang in enumerate((0.3, 2.5, 4.4)):
        c, s = np.cos(ang), np.sin(ang)
        p.append(parte("parado", [0,3.6,0], tubo([(0,3.6,0),(c*.9,2.6,s*.9),(c*.6,1.2,s*.6),(c*1.1,0,s*1.1)], [.16,.09,.06,.04]), i))
    p.append(parte("respira", [0,4.6,0], tubo([(0,3.5,0),(.15,4.4,-.1),(-.1,5.3,.1),(.05,6.1,0)], [.22,.3,.1,.07], 9)))
    anel = [(.9*np.sin(a), 6.7+.65*np.cos(a), .05*np.sin(3*a)) for a in np.linspace(0, 5.6, 16)]
    p.append(parte("cabeca", [0,6.1,0], tubo(anel, [.13]*14+[.07,.01])))
    p.append(parte("cabeca", [0,6.1,0], massa((.12,6.72,0),(.16,.09,.09),7,9,0), 0, True))
    for i in range(5):
        x = rng.uniform(-.6,.6)
        p.append(parte("tentaculo", [x,6.2,0], tubo([(x,6.2,0),(x*1.3,5.2,.1),(x*1.1,4.2-rng.uniform(0,1),0)], [.04,.025,.004], 5), i*.4))
    return p

def imitador():
    p = [parte("respira", [0,.8,0], tubo([(0,.75,-.7),(0,1.05,-.35),(.08,.95,.1),(0,.8,.45)], [.1,.34,.28,.14], 10))]
    for i, (s, z) in enumerate(((-1,.3),(1,.3),(-1,-.5),(1,-.5))):
        v = tubo([(s*.2,.85,z),(s*.65,1.35,z+.1),(s*.55,.55,z+.35 if z>0 else z-.3),(s*.6,0,z+.2)], [.09,.06,.04,.035])
        for d in range(5):
            v += tubo([(s*.6,.04,z+.2),(s*.6+(d-2)*.07,.01,z+.42)], [.022,.004], 4)
        p.append(parte("perna", [s*.2,.85,z], v, (i%2) ^ (i//2)))
    cab = massa((-.1,.78,.68),(.19,.16,.22))
    cab += tubo([(-.1,.68,.75),(-.2,.45,.9),(-.18,.38,1.0)], [.09,.05,.01])
    p.append(parte("cabeca", [0,.8,.45], cab))
    olhos = []
    for x, y, r in ((-.2,.86,.03),(-.08,.9,.018),(.0,.8,.04),(-.14,.76,.012),(-.03,.72,.016)):
        olhos += massa((x,y,.89),(r,r,r*.6),5,6,0)
    p.append(parte("cabeca", [0,.8,.45], olhos, 0, True))
    for i in range(6):
        x, z = rng.uniform(-.2,.2), -.5 + i*.13
        p.append(parte("tentaculo", [x,1.15,z], tubo([(x,1.15,z),(x*2,1.6,z-.1),(x*3,1.7+rng.uniform(-.2,.4),z-.45)], [.06,.035,.005], 6), i*.35))
    return p

def andarilho():
    p = []
    bases = ((-7,5),(7,6),(-8,-6),(6,-7),(1,9))
    for i, (x, z) in enumerate(bases):
        topo = (x*.35, 19, z*.35)
        p.append(parte("perna", list(topo), tubo([topo,(x*1.1,22 if i<4 else 18,z),(x*.8,10,z*1.1),(x,0,z)], [2.0,1.3,.8,1.4], 8), i%2))
    corpo = massa((0,21,0),(5.5,4.5,7),11,16,.2) + massa((-2,25,-3),(3.5,3.5,3.5),8,12,.25) + massa((2.5,24,2),(2.5,3,3),8,10,.25)
    p.append(parte("respira", [0,21,0], corpo))
    pescoco = tubo([(0,21,5),(1,26,9),(.5,29,11),(0,27,14)], [2.2,1.1,.8,1.3], 10)
    p.append(parte("cabeca", [0,21,5], pescoco))
    olhos = massa((-.9,27.4,15.0),(.25,.25,.2),5,7,0) + massa((.5,26.6,15.2),(.12,.12,.1),5,7,0)
    p.append(parte("cabeca", [0,21,5], olhos, 0, True))
    for i in range(11):
        x, z = rng.uniform(-4,4), rng.uniform(-5,5)
        p.append(parte("tentaculo", [x,19,z], tubo([(x,19,z),(x*1.2,13,z),(x,rng.uniform(4,10),z*1.1)], [.45,.25,.04], 6), i*.27))
    return p

MODELOS = {"visitante": visitante, "vigia": vigia, "imitador": imitador, "andarilho": andarilho}
for nome, fn in MODELOS.items():
    salvar(f"{A}/meshes/{nome}.json", {"parts": fn()})

# ---------- TEXTURAS ----------
def pele(path, cor, veia, n=64, veias=14, var=14):
    baixa = np.array(Image.fromarray((rng.random((8,8))*255).astype(np.uint8)).resize((n,n), Image.BICUBIC), float)/255
    img = np.array(cor, float) + (baixa[..., None]-.5)*var*3 + rng.normal(0, var/2, (n,n,1))
    im = Image.fromarray(np.clip(img,0,255).astype(np.uint8)).convert("RGBA")
    d = ImageDraw.Draw(im)
    for _ in range(veias):
        x, y = rng.uniform(0,n), rng.uniform(0,n)
        for _ in range(10):
            nx, ny = x+rng.uniform(-3,3), y+rng.uniform(0,4)
            d.line((x,y,nx,ny), fill=(*veia,255)); x, y = nx, ny
    os.makedirs(os.path.dirname(path), exist_ok=True); im.save(path)

E = f"{A}/textures/entity"
pele(f"{E}/visitante.png", (112,104,96), (52,30,36))
pele(f"{E}/vigia.png", (18,18,22), (40,38,48), var=6)
pele(f"{E}/imitador.png", (74,48,44), (30,12,14), var=20)
pele(f"{E}/andarilho.png", (58,66,62), (28,34,32), var=24)
pele(f"{E}/olho.png", (225,220,200), (200,190,170), n=16, veias=1, var=8)
pele(f"{A}/textures/block/carne_latente.png", (84,34,38), (160,90,80), n=16, veias=4, var=22)

def icone(path, desenhar):
    im = Image.new("RGBA", (16,16), (0,0,0,0)); desenhar(ImageDraw.Draw(im))
    os.makedirs(os.path.dirname(path), exist_ok=True); im.save(path)

def mao(d):
    c = (38,8,10,210)
    d.ellipse((5,8,11,14), fill=c)
    for x, y in ((3,8),(4,3),(7,1),(10,2),(12,5),(13,9)):   # um dedo a mais
        d.line((8,11,x,y), fill=c)
def radio(d):
    d.rectangle((2,6,13,14), fill=(70,58,44,255)); d.line((11,6,14,0), fill=(170,170,170,255))
    for y in (8,10,12): d.line((4,y,8,y), fill=(20,16,12,255))
    d.ellipse((10,9,12,11), fill=(200,60,40,255))
icone(f"{A}/textures/block/marca_de_mao.png", mao)
icone(f"{A}/textures/item/radio.png", radio)

# ---------- SONS (mono, para áudio posicional) ----------
SR = 32000
def t(d): return np.linspace(0, d, int(SR*d), endpoint=False)
def ruido(d): return rng.normal(0, 1, int(SR*d))
def passa(x, lo, hi):
    X = np.fft.rfft(x); f = np.fft.rfftfreq(len(x), 1/SR)
    X *= np.exp(-((f/hi)**8)) * (1-np.exp(-((f/max(lo,1))**4)))
    return np.fft.irfft(X, len(x))
def norm(x, pico=.85): return x / (np.abs(x).max()+1e-9) * pico

def batida():
    x = np.zeros(int(SR*2.2))
    for ini in (0.05, .6, 1.45):   # a terceira demora demais
        s = t(.35); b = (np.sin(2*np.pi*95*s)+passa(ruido(.35),80,900)*.6)*np.exp(-s*22)
        i = int(ini*SR); x[i:i+len(b)] += b
    return x
def sussurro():
    s = t(2.4); env = np.abs(np.sin(2*np.pi*2.3*s)*np.sin(2*np.pi*.9*s+1))
    return passa(ruido(2.4),1200,4200)*env*np.sin(np.pi*s/2.4)
def respiracao():
    s = t(3.0); env = np.maximum(0,np.sin(2*np.pi*.6*s))**2 + .5*np.maximum(0,-np.sin(2*np.pi*.6*s))**3
    return passa(ruido(3.0),200,1400)*env
def passo():
    s = t(3.0); f = 42*np.exp(-s*.5)
    return np.sin(2*np.pi*np.cumsum(f)/SR)*np.exp(-s*2.2) + passa(ruido(3.0),20,160)*np.exp(-s*3)*1.5
def lamento():
    s = t(6.0); f = 70 + 22*np.sin(2*np.pi*.13*s) + 3*np.sin(2*np.pi*5*s)
    fase = 2*np.pi*np.cumsum(f)/SR
    return (np.sin(fase)+.5*np.sin(2.01*fase)+.25*np.sin(3.03*fase))*np.sin(np.pi*s/6)**2
def estalo():
    x = np.zeros(int(SR*.8))
    for _ in range(9):
        i = int(rng.uniform(0,.6)*SR); s = t(.03); x[i:i+len(s)] += passa(ruido(.03),700,5000)*np.exp(-s*180)
    return x
def radio_s():
    s = t(2.5); est = passa(ruido(2.5),400,5000)*(.5+.5*(rng.random(len(s)//800+1).repeat(800)[:len(s)]))
    tom = np.sin(2*np.pi*853*s)+np.sin(2*np.pi*960*s)
    return est*.5 + tom*.35*((s>.3)&(s<1.2))
def socorro():
    s = t(1.8); f = 260 - 70*s + 8*np.sin(2*np.pi*7*s); fase = 2*np.pi*np.cumsum(f)/SR
    voz = sum(np.sin(k*fase)/k for k in range(1,14))
    voz = passa(voz,500,1100) + .6*passa(voz,1500,2400)   # quase uma vogal humana
    return voz*(np.sin(np.pi*s/1.8)**.5)*((s<.6)|(s>.85))

SONS = {"batida":batida,"sussurro":sussurro,"respiracao":respiracao,"passo_colossal":passo,
        "lamento":lamento,"estalo":estalo,"radio":radio_s,"socorro":socorro}
os.makedirs(f"{A}/sounds", exist_ok=True)
for nome, fn in SONS.items():
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as tmp: pass
    with wave.open(tmp.name, "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
        w.writeframes((norm(fn())*32767).astype(np.int16).tobytes())
    subprocess.run(["ffmpeg","-y","-loglevel","error","-i",tmp.name,"-ac","1","-c:a","libvorbis",f"{A}/sounds/{nome}.ogg"], check=True)
    os.remove(tmp.name)
salvar(f"{A}/sounds.json", {n: {"sounds": [f"tormento:{n}"]} for n in SONS})

# ---------- JSONs ----------
salvar(f"{A}/blockstates/carne_latente.json", {"variants": {"": {"model": "tormento:block/carne_latente"}}})
salvar(f"{A}/blockstates/marca_de_mao.json", {"variants": {"": {"model": "tormento:block/marca_de_mao"}}})
salvar(f"{A}/models/block/carne_latente.json", {"parent":"minecraft:block/cube_all","textures":{"all":"tormento:block/carne_latente"}})
salvar(f"{A}/models/block/marca_de_mao.json", {"parent":"minecraft:block/carpet","render_type":"minecraft:cutout","textures":{"wool":"tormento:block/marca_de_mao"}})
salvar(f"{A}/models/item/carne_latente.json", {"parent":"tormento:block/carne_latente"})
salvar(f"{A}/models/item/radio.json", {"parent":"minecraft:item/generated","textures":{"layer0":"tormento:item/radio"}})
salvar(f"{D}/recipes/radio.json", {"type":"minecraft:crafting_shaped","pattern":["  I","IRI","ICI"],
    "key":{"I":{"item":"minecraft:iron_ingot"},"R":{"item":"minecraft:redstone"},"C":{"item":"minecraft:copper_ingot"}},
    "result":{"item":"tormento:radio"}})
salvar(f"{D}/loot_tables/blocks/carne_latente.json", {"type":"minecraft:block","pools":[{"rolls":1,"entries":[{"type":"minecraft:item","name":"tormento:carne_latente"}]}]})

base = {"item.tormento.radio":("Rádio de Mão","Handheld Radio"),
 "block.tormento.carne_latente":("Carne Latente","Latent Flesh"),
 "block.tormento.marca_de_mao":("Marca de Mão","Handprint"),
 "entity.tormento.visitante":("O Visitante","The Visitor"),
 "entity.tormento.vigia":("A Testemunha","The Witness"),
 "entity.tormento.imitador":("O Eco","The Echo"),
 "entity.tormento.andarilho":("O Andarilho","The Wanderer"),
 "tormento.radio.calmo.0":("...chiado... nenhuma ocorrência registrada esta noite...","...static... no incidents logged tonight..."),
 "tormento.radio.calmo.1":("...se você vir alguém da sua família do lado de fora, confira primeiro onde ele está...","...if you see family outside, first check where they are..."),
 "tormento.radio.calmo.2":("...o horizonte deve ser considerado vazio. Repetimos: vazio...","...the horizon is to be considered empty. Repeat: empty..."),
 "tormento.radio.perto.0":("...não abra. Não abra. Não...","...do not open. Do not open. Do not..."),
 "tormento.radio.perto.1":("...a presença foi confirmada a poucos metros do ouvinte...","...presence confirmed a few meters from the listener..."),
 "tormento.radio.perto.2":("...ela aprendeu o som que você faz...","...it has learned the sound you make..."),
 "tormento.radio.nome.0":("...%s, permaneça onde está...","...%s, stay where you are..."),
 "tormento.radio.nome.1":("...procura-se %s. Visto pela última vez dormindo...","...missing: %s. Last seen sleeping..."),
 "tormento.radio.nome.2":("...obrigado, %s. Já sabemos onde você mora...","...thank you, %s. We know where you live now...")}
salvar(f"{A}/lang/pt_br.json", {k:v[0] for k,v in base.items()})
salvar(f"{A}/lang/en_us.json", {k:v[1] for k,v in base.items()})

# ---------- PRÉVIA ----------
import matplotlib; matplotlib.use("Agg")
import matplotlib.pyplot as plt
from mpl_toolkits.mplot3d.art3d import Poly3DCollection
fig = plt.figure(figsize=(10,10), facecolor="#8d949c")
titulos = ["O Visitante (2,9)","A Testemunha (7)","O Eco (1,4)","O Andarilho (30)"]
for i, nome in enumerate(MODELOS):
    ax = fig.add_subplot(2,2,i+1, projection="3d", facecolor="#8d949c")
    todos = []
    faces, cores = [], []
    for part in json.load(open(f"{A}/meshes/{nome}.json"))["parts"]:
        v = np.array(part["v"]).reshape(-1,8)
        base_cor = np.array(Image.open(f"{E}/{'olho' if part['glow'] else nome}.png").convert("RGB")).mean((0,1))/255
        for q in v.reshape(-1,4,8):
            xyz = q[:, [0,2,1]]
            luz = 1 if part["glow"] else .55 + .6*max(0, float(np.dot(q[0,5:8], [.4,.6,.7])))
            faces.append(xyz); cores.append(np.clip(base_cor*luz,0,1)); todos.append(xyz)
    ax.add_collection3d(Poly3DCollection(faces, facecolors=cores, edgecolors=cores, linewidths=.3))
    a = np.concatenate(todos); c = (a.max(0)+a.min(0))/2; r = (a.max(0)-a.min(0)).max()/2
    ax.set_xlim(c[0]-r,c[0]+r); ax.set_ylim(c[1]-r,c[1]+r); ax.set_zlim(c[2]-r,c[2]+r)
    ax.set_box_aspect((1,1,1)); ax.view_init(8, 65); ax.set_axis_off(); ax.set_title(titulos[i])
plt.tight_layout(); plt.savefig("previa_criaturas.png", dpi=110)
