import sys, glob, subprocess, os
sys.path.insert(0, os.path.dirname(__file__)); import tail_clean as T
fix = "--fix" in sys.argv; W = 240
for p in sorted(glob.glob(sys.argv[1] + "/*/*/*.ogg")):
    if p.endswith("sulafat/hi/stopped.ogg"): continue  # real word, not a click
    a = T.dec(p); n = len(a)
    prof = [max(abs(v) for v in a[i:i+W]) for i in range(0, n, W)]
    # last 400 ms: a loud burst (>20000) that comes after >= 50 ms of near-silence
    start = max(0, len(prof) - 40); cut = None
    for i in range(start, len(prof)):
        if prof[i] > 20000 and i >= 7 and all(x < 1500 for x in prof[i-7:i-2]):
            j = i
            while j > 0 and prof[j-1] >= 1500: j -= 1
            cut = j - 3; break   # start of the quiet gap before the burst
    if cut is None: continue
    print(("fixed " if fix else "flag  ") + p.split("voice_clips/")[-1], f"cut at {cut*10}ms of {n/24:.0f}ms")
    if fix:
        pcm = a[:cut*W + W*2].tobytes()   # keep 20 ms of the quiet gap
        subprocess.run(["ffmpeg","-y","-loglevel","error","-f","s16le","-ar","24000","-ac","1","-i","-",
            "-af","areverse,afade=t=in:d=0.04,areverse","-c:a","libopus","-b:a","32k","-application","voip",p], input=pcm, check=True)
