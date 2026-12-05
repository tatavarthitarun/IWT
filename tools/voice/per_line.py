import sys, os, array, time
sys.path.insert(0, os.path.dirname(__file__)); import cue_clips as C
voice, lang = sys.argv[1], sys.argv[2]
k = C.key(); lines = C.strings(lang)
d = f"{C.OUT}/{voice.lower()}/{lang}"; os.makedirs(d, exist_ok=True)
for key, line in zip(C.KEYS, lines):
    out = f"{d}/{key}.ogg"
    if os.path.exists(out): continue
    pcm = C.tts(line, voice, k)
    if not pcm: print("FAIL", key, flush=True); continue
    a, gaps = C.silences(pcm); total = len(a) / 24
    s = gaps[0][1] if gaps and gaps[0][0] == 0 else 0
    e = gaps[-1][0] if gaps and gaps[-1][1] >= total - 20 else total
    C.encode(a[int(max(0, s - 80) * 24):int(min(total, e + 80) * 24)].tobytes(), out)
    print("ok", key, f"{(e-s)/1000:.1f}s", flush=True)
