"""Record the 8 app-tour lines per voice+language, one request per line. Output: voice_clips/<voice>/<lang>/tour_N.ogg"""
import sys, os, re
sys.path.insert(0, os.path.dirname(__file__)); import cue_clips as C
voice, lang = sys.argv[1], sys.argv[2]
x = open(f"{C.RES}/{C.LANG_DIR[lang]}/strings.xml", encoding="utf-8").read()
k = C.key(); d = f"{C.OUT}/tour/{voice.lower()}/{lang}"; os.makedirs(d, exist_ok=True)
for n in range(1, 9):
    line = re.search(rf'<string name="tour_line_{n}">(.*?)</string>', x).group(1).replace("\\'", "'")
    out = f"{d}/tour_{n}.ogg"
    if os.path.exists(out): continue
    pcm = C.tts(line, voice, k)
    if not pcm: print("FAIL", voice, lang, n, flush=True); continue
    a, gaps = C.silences(pcm); total = len(a) / 24
    s = gaps[0][1] if gaps and gaps[0][0] == 0 else 0
    e = gaps[-1][0] if gaps and gaps[-1][1] >= total - 20 else total
    C.encode(a[int(max(0, s - 80) * 24):int(min(total, e + 80) * 24)].tobytes(), out)
    print("ok", voice, lang, n, f"{(e-s)/1000:.1f}s", flush=True)
