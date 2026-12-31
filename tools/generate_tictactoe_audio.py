import numpy as np, subprocess, os, math
from pathlib import Path
SR=44100
ROOT=Path(__file__).resolve().parents[1]
OUT=ROOT/'src/main/resources/assets/butchermod/sounds/tictactoe'
OUT.mkdir(parents=True, exist_ok=True)
rng=np.random.default_rng(37)

def env(n, a=0.005, d=0.08, s=0.0, r=0.12):
    t=np.arange(n)/SR
    total=n/SR
    aN=max(1,int(a*SR)); dN=max(1,int(d*SR)); rN=max(1,int(r*SR))
    out=np.ones(n,dtype=np.float64)
    out[:aN]=np.linspace(0,1,aN,endpoint=False)
    end=min(n,aN+dN)
    if end>aN: out[aN:end]=np.linspace(1,s,end-aN,endpoint=False)
    if rN<n: out[-rN:]*=np.linspace(1,0,rN)
    return out

def tone(freq,dur,amp=0.2,kind='sine',decay=3.0,phase=0):
    n=max(1,int(dur*SR)); t=np.arange(n)/SR
    if kind=='triangle': wave=2*np.abs(2*((freq*t+phase)%1)-1)-1
    elif kind=='square': wave=np.sign(np.sin(2*np.pi*freq*t+phase))
    else: wave=np.sin(2*np.pi*freq*t+phase)
    e=np.exp(-decay*t)
    return amp*wave*e

def add(buf, sig, at):
    i=int(at*SR)
    if i>=len(buf): return
    j=min(len(buf),i+len(sig))
    if j>i: buf[i:j]+=sig[:j-i]

def bell(freq,dur,amp=0.18):
    n=int(dur*SR); t=np.arange(n)/SR
    # soft, slightly inharmonic pencil-glass bell
    w=(np.sin(2*np.pi*freq*t)+0.38*np.sin(2*np.pi*freq*2.71*t+0.3)+0.12*np.sin(2*np.pi*freq*4.08*t+1.1))
    return amp*w*np.exp(-t*3.7)*np.minimum(1,t*80)

def noise_hit(dur,amp=0.1,decay=45,low=0):
    n=int(dur*SR); t=np.arange(n)/SR
    x=rng.normal(0,1,n)
    if low:
        # one-pole lowpass
        y=np.empty_like(x); y[0]=x[0]
        alpha=low
        for i in range(1,n): y[i]=(1-alpha)*y[i-1]+alpha*x[i]
        x=y
    return amp*x*np.exp(-decay*t)

def save(name, arr, normalize=True):
    arr=np.asarray(arr,dtype=np.float64)
    peak=np.max(np.abs(arr)) if len(arr) else 1
    if normalize and peak>0: arr=arr*(0.83/peak)
    # fade minuscule edges to avoid clicks
    fade=min(int(.008*SR),len(arr)//4)
    if fade:
        arr[:fade]*=np.linspace(0,1,fade)
        arr[-fade:]*=np.linspace(1,0,fade)
    wav=OUT/(name+'.wav'); ogg=OUT/(name+'.ogg')
    pcm=np.clip(arr,-1,1).astype('<f4')
    with open(wav,'wb') as f:
        # write via ffmpeg raw f32 input
        pass
    subprocess.run(['ffmpeg','-y','-hide_banner','-loglevel','error','-f','f32le','-ar',str(SR),'-ac','1','-i','pipe:0','-c:a','libvorbis','-q:a','4',str(ogg)],input=pcm.tobytes(),check=True)
    try: wav.unlink()
    except: pass
    print(name, round(len(arr)/SR,2),'s',ogg.stat().st_size)

# Start: rising wood tap + bright two-note chime
b=np.zeros(int(2.1*SR))
add(b,noise_hit(.17,.18,35,0.4),.02)
add(b,tone(185,.45,.16,'triangle',7),.04)
add(b,bell(587.33,.8,.16),.20)
add(b,bell(783.99,1.1,.13),.68)
add(b,tone(1174.66,.45,.045,'sine',9),1.12)
save('start',b)

# Player X: crisp chalk/wood cross stroke
b=np.zeros(int(.42*SR))
add(b,noise_hit(.16,.28,32,0.55),0)
add(b,tone(520,.23,.2,'triangle',16),.015)
add(b,tone(780,.18,.12,'sine',19),.035)
save('player_move',b)

# Penang O: round low wooden tap with small resonant ring
b=np.zeros(int(.58*SR))
add(b,noise_hit(.12,.13,34,.28),0)
add(b,tone(220,.48,.21,'sine',7),.01)
add(b,bell(440,.32,.06),.05)
save('penang_move',b)

# Timer: short, clear, soft double-pip
b=np.zeros(int(.30*SR))
add(b,bell(988,.12,.18),0)
add(b,bell(1318.5,.12,.12),.12)
save('tick',b)

# Win: ascending major-ish pencil chime
b=np.zeros(int(2.7*SR))
for at,f,d in [(0,523.25,.65),(.22,659.25,.7),(.46,783.99,.9),(.82,1046.5,1.35)]:
    add(b,bell(f,d,.14 if at<.8 else .2),at)
add(b,tone(261.63,1.8,.08,'sine',1.3),.75)
save('win',b)

# Draw: warm suspended chord
b=np.zeros(int(2.25*SR))
for f in [293.66,349.23,440.0,587.33]: add(b,tone(f,1.7,.10,'sine',1.8),.08)
add(b,bell(587.33,.8,.08),.22)
save('draw',b)

# Loss: descending dissonant but gentle pencil creak
b=np.zeros(int(2.6*SR))
for at,f in [(0,659.25),(.32,587.33),(.72,493.88),(1.16,392.0)]:
    add(b,tone(f,.95,.16,'triangle',3.4),at)
add(b,noise_hit(.35,.045,12,.3),1.45)
save('loss',b)

# Timeout: three urgent but not harsh short chimes
b=np.zeros(int(1.55*SR))
for at in [0,.36,.72]:
    add(b,bell(880,.32,.15),at)
add(b,tone(440,.5,.07,'sine',4),1.0)
save('timeout',b)

# 8-bar looping 80-BPM instrumental. D-minor / Bb / F / A7, playful but suspenseful.
bpm=80; beat=60/bpm; bar=4*beat; total=8*bar
n=int(total*SR); music=np.zeros(n)
progression=[(146.83,174.61,220.00),(116.54,146.83,174.61),(130.81,164.81,196.00),(110.00,138.59,164.81),
             (146.83,174.61,220.00),(116.54,146.83,174.61),(110.00,138.59,164.81),(146.83,174.61,220.00)]
melody=[(587.33,659.25,783.99,659.25),(523.25,587.33,698.46,587.33),(523.25,659.25,783.99,880.00),(493.88,587.33,659.25,587.33),
        (587.33,783.99,880.00,783.99),(523.25,587.33,698.46,783.99),(493.88,587.33,659.25,783.99),(587.33,659.25,783.99,587.33)]
for bi,chord in enumerate(progression):
    st=bi*bar
    # low round bass on beat 1 and 3
    root=chord[0]/2
    for k in [0,2]:
        add(music,tone(root,1.18,.09,'sine',1.7),st+k*beat)
    # soft sustained triad bed; use low amp and slight tremolo amplitude
    for f in chord:
        sig=tone(f,bar-.08,.026,'sine',.28)
        # add a quiet harmonic to give it a warm felt/piano-like character
        add(music,sig,st+.03)
        add(music,tone(f*2,.95,.012,'sine',1.2),st+.12)
    # arpeggiated notes, four eighths across bar
    arp=[chord[0]*2, chord[1]*2, chord[2]*2, chord[1]*2]
    for si,f in enumerate(arp):
        add(music,bell(f,.42,.036),st+si*(beat*.75)+.03)
    # one gentle lead motif, not too busy
    for si,f in enumerate(melody[bi]):
        add(music,bell(f,.53,.050),st+si*beat+.10)
    # muted pencil taps on beats 2 and 4
    for k in [1,3]:
        add(music,noise_hit(.055,.012,70,.65),st+k*beat)
# Seamless circular crossfade: blend the end into the beginning and
# splice that transition after the middle section.  The first and last
# samples of the resulting loop are adjacent in the original signal.
fade=int(.12*SR)
head=music[:fade].copy(); tail=music[-fade:].copy()
blend=np.linspace(0,1,fade)
crossfade=tail*(1-blend)+head*blend
loop=np.concatenate([music[fade:-fade], crossfade])
save('music_loop',loop)
