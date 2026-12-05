import subprocess, numpy as np, os
SRC = "ambient/v2"; OUT = "ambient/final"; SR = 48000
def dec(p, af):
    raw = subprocess.run(["ffmpeg","-loglevel","error","-i",p,"-af",af,"-f","f32le","-ar",str(SR),"-ac","2","-"],capture_output=True,check=True).stdout
    return np.frombuffer(raw, np.float32).reshape(-1, 2).copy()
def loop(a, xs):
    X = int(xs * SR); n = len(a)
    t = np.linspace(0, np.pi / 2, X)[:, None]
    out = a[:n - X].copy()
    out[:X] = a[:X] * np.sin(t) + a[n - X:] * np.cos(t)   # equal-power crossfade tail -> head
    return out
def enc(a, name, br):
    subprocess.run(["ffmpeg","-y","-loglevel","error","-f","f32le","-ar",str(SR),"-ac","2","-i","-","-c:a","libopus","-b:a",br,f"{OUT}/{name}.ogg"],
        input=np.clip(a, -1, 1).astype(np.float32).tobytes(), check=True)
# Ambient: soft and dark (no bright highs), quiet: -26 LUFS file, app plays it at 40% by default (~ -34 LUFS).
amb = "highpass=f=90,lowpass=f=4500,acompressor=threshold=-28dB:ratio=2:attack=200:release=1500,loudnorm=I=-26:TP=-8:LRA=7"
mus = "highpass=f=50,loudnorm=I=-20:TP=-3:LRA=9"
for src, name, af, br, xf in [("c1_shakuhachi","ambient_shakuhachi",amb,"48k",6),("c2_bansuri","ambient_bansuri",amb,"48k",6),
    ("w1_slow","music_bamboo_slow",mus,"64k",3),("w1_fast","music_bamboo_fast",mus,"64k",3),
    ("w2_slow","music_bansuri_slow",mus,"64k",3),("w2_fast","music_bansuri_fast",mus,"64k",3)]:
    a = dec(f"{SRC}/{src}.mp3", af)
    # trim leading/trailing silence before looping
    e = np.abs(a).max(1); idx = np.where(e > 0.003)[0]; a = a[idx[0]:idx[-1] + 1]
    enc(loop(a, xf), name, br); print(name, f"{len(a)/SR:.1f}s", os.path.getsize(f"{OUT}/{name}.ogg") // 1024, "KB")
