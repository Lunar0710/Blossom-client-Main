# Draws Blossom's own skins (animal cap, long hair, hoodie with the flower): python scripts/media-skins.py
import os,random
from PIL import Image
OUT=os.path.join(os.path.dirname(os.path.abspath(__file__)),'../src/renderer/assets/skins')
def rgb(h):return tuple(int(h[i:i+2],16) for i in(0,2,4))
class Box:
    def __init__(s,im,u,v,w,h,d,rnd):
        s.im,s.r,s.h,s.w,s.d=im,rnd,h,w,d
        s.f={'R':(u,v+d,d,h),'F':(u+d,v+d,w,h),'L':(u+d+w,v+d,d,h),'B':(u+2*d+w,v+d,w,h),'T':(u+d,v,w,d),'D':(u+d+w,v,w,d)}
    def p(s,f,x,y,c,j=0):
        X,Y,W,H=s.f[f]
        if 0<=x<W and 0<=y<H:
            k=s.r.randint(-j,j);s.im.putpixel((X+x,Y+y),tuple(max(0,min(255,a+k)) for a in rgb(c))+(255,))
    def fill(s,c,faces='RFLBTD',y0=0,y1=99,j=3,c2=None):
        for f in faces:
            _,_,W,H=s.f[f]
            for y in range(y0,min(y1,H)):
                for x in range(W):s.p(f,x,y,c2 if c2 and (x*3+y//3+x//2)%4==0 else c,j)
    def art(s,f,x,y,rows,pal):
        for j,r in enumerate(rows):
            for i,ch in enumerate(r):
                if ch in pal:s.p(f,x+i,y+j,pal[ch])
FLOWER=['.a.a.','aabaa','.bcb.','aabaa','.a.a.']
def make(name,c,cap,slim=True,longhair=True,headset=False):
    im=Image.new('RGBA',(64,64));r=random.Random(name);aw=3 if slim else 4
    B=lambda u,v,w,h,d:Box(im,u,v,w,h,d,r)
    head,hat=B(0,0,8,8,8),B(32,0,8,8,8)
    body,coat=B(16,16,8,12,4),B(16,32,8,12,4)
    arms=[(B(40,16,aw,12,4),B(40,32,aw,12,4)),(B(32,48,aw,12,4),B(48,48,aw,12,4))]
    legs=[(B(0,16,4,12,4),B(0,32,4,12,4)),(B(16,48,4,12,4),B(0,48,4,12,4))]
    H,h,K,k=c['hair'],c['hair2'],c['skin'],c['skin2']
    head.fill(H,c2=h);head.fill(k,'D')
    pal={'h':H,'d':h,'s':K,'t':k,'w':c['white'],'e':c['eye'],'E':c['eye2'],'b':c['blush'],'m':c['blush']}
    head.art('F',0,0,['hhhhhhhh','hhhhhhhh','hdhhhdhh','hhhdhhhd','hdshhsdh','hEessEeh'if 0 else 'heEsseEh','dbwssswbd'[:4]+'swbd','hsssssth'],pal)
    if not longhair:
        for f in'RL':
            for x in range(8):
                for y in(6,7):head.p(f,x,y,K if (x>4)==(f=='R') else h,2)
        head.fill(k,'B',7,8)
    # cap: rows 0-2 all round, a lighter brim in row 3
    hat.fill(c['cap'],'T');hat.fill(c['cap'],'RFLB',0,3);hat.fill(c['brim'],'RFLB',3,4)
    P={'c':c['cap2'],'i':c['inner'],'x':c['dark'],'n':c['nose'],'w':c['white'],'g':c['white']}
    hat.art('F',0,0,cap['front'],P);hat.art('T',0,0,cap['top'],P)
    hat.art('R',0,0,cap['side'],P);hat.art('L',0,0,[q[::-1] for q in cap['side']],P)
    # strands standing off the head
    if longhair:
        hat.fill(H,'B',4,8,c2=h)
        for f in'RL':
            for x in range(8):
                e=x if f=='R' else 7-x
                for y in range(4,8 if e<7 else 7):hat.p(f,x,y,h if (e+y//2)%3==0 else H,3)
        for y in range(4,8):
            hat.p('F',0,y,H if y%2 else h);hat.p('F',7,y,h if y%2 else H)
        hat.p('F',1,4,h);hat.p('F',6,4,H)
    if headset:
        D,N=c['dark'],c['nose']
        for f in'RL':
            for x in range(2,6):
                for y in range(3,7):hat.p(f,x,y,N if x in(3,4)and y in(4,5) else D)
        for x in range(8):
            for z in(3,4):hat.p('T',x,z,D)
        for y in range(3):
            for f in'RL':
                for z in(3,4):hat.p(f,z,y,D)
        for x,y in((0,6),(0,7),(1,7)):hat.p('F',x,y,D)
        hat.p('F',2,7,N)
    M,m=c['coat'],c['coat2']
    body.fill(M);body.fill(c['trim'],'RFLB',11,12)
    for x in(3,4):body.p('F',x,0,K)
    for x in range(1,7):body.p('F',x,8,m)
    for y in(9,10):body.p('F',1,y,m);body.p('F',6,y,m)
    fp={'a':c['petal'],'b':c['petal2'],'c':c['core']}
    coat.art('F',2 if longhair else 1,3,[q[(0 if not longhair else 0):] for q in FLOWER],fp) if not longhair else coat.art('F',2,4,['a..a','abba','.cc.','abba','a..a'],fp)
    for x in(2,5):
        body.p('F',x,1,c['white']);body.p('F',x,2,c['white'])
    if longhair:
        ends=[9,10,8,10,9,10,8,9]
        for x in range(8):
            for y in range(ends[x]):coat.p('B',x,y,h if (x*3+y//3)%4==0 else H,3)
        for x,n in((0,10),(1,7),(6,8),(7,9)):
            for y in range(n):coat.p('F',x,y,h if (x+y//3)%2 else H,3)
        for f in'RL':
            for x in range(4):
                for y in range([8,6,7,9][x]):coat.p(f,x,y,h if (x+y//2)%3==0 else H,3)
        for x,y in((3,9),(4,9)):pass
        body.fill(m,'B',9,11)
    else:
        coat.fill(m,'B',0,3);coat.art('B',1,4,FLOWER,fp)
        for f in'RL':coat.fill(m,f,0,1)
    for base,over in arms:
        base.fill(M);base.fill(K,'RFLB',11,12);base.fill(k,'D')
        for y in(3,):base.fill(m,'RFLB',y,y+1)
        over.fill(c['trim'],'RFLB',9,11);over.fill(m,'RFLB',8,9)
    for n,(base,over) in enumerate(legs):
        base.fill(c['legs']);base.fill(c['shoe'],'RFLB',10,12);base.fill(c['dark'],'D')
        over.fill(M,'RFLB',0,2);over.fill(m,'RFLB',2,3)
        over.fill(c['shoe'],'RFLB',9,11);over.fill(c['trim'],'RFLB',8,9)
        for x in(1,2):base.p('F',x,10,c['petal'])
    im.save(os.path.join(OUT,name+'.png'))
base=dict(skin='ffe3dc',skin2='f6cbc6',white='ffffff',blush='ff9dbb',dark='2b1522')
pink=dict(base,hair='ef6fa6',hair2='d9508c',eye='8c1f56',eye2='d23f86',cap='ffc3dc',cap2='ff9cc4',inner='ff6fa9',brim='ffe1ee',nose='ff5c9c',coat='ff9fc8',coat2='f37fb2',trim='ffe6f1',petal='ffffff',petal2='ffd0e4',core='ffcf5c',legs='fff4f9',shoe='ff8dbc')
night=dict(base,hair='3a2233',hair2='271522',eye='ff4f9b',eye2='ffa3cc',cap='2f1c2a',cap2='4b2b41',inner='ff6fae',brim='ff7db5',nose='ff5ea2',coat='34202f',coat2='21131e',trim='ff7db5',petal='ff8cc0',petal2='ff5b9f',core='ffe08a',legs='241620',shoe='ff6aa9')
snow=dict(base,hair='ffd3e3',hair2='f7b4cf',eye='b03a72',eye2='f078ad',cap='ffffff',cap2='ffe9f1',inner='ffa3c6',brim='ffd6e6',nose='ff83b1',coat='fff6fa',coat2='ffd9e7',trim='ff9fc3',petal='ff8fbd',petal2='ffb9d5',core='ffd76b',legs='ffc4db',shoe='ffffff')
boy=dict(night,hair='ff86b8',hair2='e4629b',coat='2c1c29',coat2='ff6fab',legs='3b2836',trim='ff9cc6',cap='ff86b8',cap2='f573a9',inner='ffb0d0',brim='f06ea5',shoe='ffffff')
E8='........'
cat=dict(front=['icccccci'.replace('c','.'),'.x.nn.x.',E8],top=['cc....cc','ii....ii',E8,'..c..c..',E8,'..c..c..',E8,E8],side=['......ci','......cc',E8])
fox=dict(front=['ci....ic','.n....n.','ww.nn.ww'],top=['ic....ci','cc....cc',E8,'...cc...','...cc...',E8,E8,E8],side=['......ci','........','.....www'])
bun=dict(front=['.ii..ii.','.x....x.','.i.nn.i.'],top=['.ii..ii.']*5+['.cc..cc.',E8,E8],side=[E8,E8,E8])
hair=dict(front=['..c...c.','c...c...','.c.c..c.'],top=['.c..c..c','..c..c..']*4,side=['.c..c..c','c..c..c.','..c..c..'])
make('cat.slim',pink,cat);make('fox.slim',night,fox);make('bunny.slim',snow,bun);make('creator',boy,hair,False,False,True)
