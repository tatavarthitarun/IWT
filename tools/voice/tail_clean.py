"""Find/remove tiny noise bursts after speech ends in cue clips."""
import sys, os, subprocess, array, glob
SR = 24000; F = 120  # 5 ms frames
def dec(p): return array.array("h", subprocess.run(["ffmpeg","-loglevel","error","-i",p,"-f","s16le","-ar","24000","-ac","1","-"],capture_output=True).stdout)
def runs(a):
    env = [max((abs(v) for v in a[i:i+F]), default=0) for i in range(0, len(a), F)]
    thr = max(250, max(env) * 0.04); vo = [e > thr for e in env]; out = []; i = 0
    while i < len(vo):
        j = i
        while j < len(vo) and vo[j] == vo[i]: j += 1
        out.append((vo[i], i, j)); i = j
    return out, env
def speech_end(a):
    rs, env = runs(a)
    voiced = [(s, e) for v, s, e in rs if v]
    # drop trailing voiced bursts shorter than 60 ms separated by >= 20 ms silence
    while len(voiced) > 1 and (voiced[-1][1] - voiced[-1][0]) * 5 < 60 and (voiced[-1][0] - voiced[-2][1]) * 5 >= 20:
        voiced.pop()
    return voiced[-1][1] * F if voiced else len(a), len(a)
def clean(p, write):
    a = dec(p); end, n = speech_end(a)
    tail_ms = (n - end) / 24
    # tail energy after speech end + 40 ms
    cut = min(n, end + 40 * 24)
    rest = a[cut:]; peak = max((abs(v) for v in rest), default=0)
    flagged = peak > 600
    if write and flagged:
        pcm = a[:min(n, end + 70 * 24)].tobytes()
        subprocess.run(["ffmpeg","-y","-loglevel","error","-f","s16le","-ar","24000","-ac","1","-i","-",
          "-af","areverse,afade=t=in:d=0.06,areverse","-c:a","libopus","-b:a","40k","-application","voip",p], input=pcm, check=True)
    return flagged, peak, tail_ms
if __name__ == "__main__":
    write = "--fix" in sys.argv
    for p in sorted(glob.glob(sys.argv[1] + "/*/*/*.ogg")):
        f, peak, t = clean(p, write)
        if f: print(("fixed " if write else "flag  ") + p.split("voice_clips/")[-1], "tail peak", peak, f"{t:.0f}ms after speech")
