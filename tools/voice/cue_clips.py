"""Record IWT walk cues with Gemini TTS: one long take per voice+language, split on the 21 longest silences."""
import json, subprocess, sys, base64, time, urllib.request, urllib.error, os, array, re
OUT = os.environ.get("VOICE_OUT", os.path.expanduser("~/iwt-voice-work/voice_clips"))
RES = os.path.expanduser("~/AndroidStudioProjects/IWT/IWT-Android/app/src/main/res")
KEYS = ["started_warm_up","started_slow","phase_warm_up","phase_slow","phase_fast","phase_cool_down",
        "paused","resumed","finished","stopped","halfway","ten_seconds_left",
        "countdown_3","countdown_2","countdown_1","encourage_1","encourage_2","encourage_3","encourage_4","encourage_5"]
STR = ["cue_started:phase_warm_up","cue_started:phase_slow","cue_warm_up","cue_slow","cue_fast","cue_cool_down",
       "cue_paused","cue_resumed","cue_finished","cue_stopped","cue_halfway","cue_ten_seconds",
       "cue_count_3","cue_count_2","cue_count_1","cue_encourage_1","cue_encourage_2","cue_encourage_3","cue_encourage_4","cue_encourage_5"]
LANG_DIR = {"en":"values","hi":"values-hi","te":"values-te","ja":"values-ja"}
STYLE_OLD = {
 "en":"Read each line below in a warm, calm, kind voice, like a gentle walking coach beside a friend. Pause for two full seconds after every line. Do not read anything else.",
 "hi":"नीचे की हर पंक्ति को गर्मजोशी भरी, शांत और प्यारी आवाज़ में पढ़िए, जैसे कोई दोस्ताना वॉकिंग कोच। हर पंक्ति के बाद दो सेकंड रुकिए। और कुछ मत पढ़िए।",
 "te":"కింది ప్రతి వాక్యాన్ని ఆప్యాయంగా, ప్రశాంతంగా, స్నేహపూర్వక కోచ్ లాగా చదవండి. ప్రతి వాక్యం తర్వాత రెండు సెకన్లు ఆగండి. ఇంకేమీ చదవవద్దు.",
 "ja":"次の各行を、やさしく穏やかで温かい声で、そばにいる親切なウォーキングコーチのように読んでください。各行のあとに二秒間の間を空けてください。それ以外は読まないでください。",
}
STYLE = {
 "en":"Say warmly and calmly, like a kind walking coach, with a long pause between lines:",
 "hi":"गर्मजोशी और शांति से, एक दयालु वॉकिंग कोच की तरह, हर पंक्ति के बीच लंबा विराम देकर कहिए:",
 "te":"ఆప్యాయంగా, ప్రశాంతంగా, దయగల నడక కోచ్ లాగా, ప్రతి వాక్యం మధ్య పొడవైన విరామంతో చెప్పండి:",
 "ja":"やさしく穏やかに、親切なウォーキングコーチのように、各行の間を長めに空けて言ってください：",
}
def strings(lang):
    x = open(f"{RES}/{LANG_DIR[lang]}/strings.xml", encoding="utf-8").read()
    def g(n):
        m = re.search(rf'<string name="{n}">(.*?)</string>', x); return m.group(1).replace("\\'", "'")
    out = []
    for s in STR:
        if ":" in s:
            a, b = s.split(":"); out.append(g(a).replace("%1$s", g(b)))
        else: out.append(g(s))
    return out

def key():
    k = subprocess.run(["security","find-generic-password","-s","com.tatavarthitarun.KehDo","-a","gemini-api-key","-w"],capture_output=True,text=True).stdout.strip()
    if not k: sys.exit("no key")
    return k

def tts(text, voice, k, model="gemini-3.8-flash-tts"):
    body = json.dumps({"contents":[{"parts":[{"text":text}]}],"generationConfig":{"responseModalities":["AUDIO"],
        "speechConfig":{"voiceConfig":{"prebuiltVoiceConfig":{"voiceName":voice}}}}}).encode()
    for attempt in range(6):
        req = urllib.request.Request(f"https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent",
            data=body, headers={"Content-Type":"application/json","x-goog-api-key":k})
        try:
            r = json.load(urllib.request.urlopen(req, timeout=240))
            return base64.b64decode(r["candidates"][0]["content"]["parts"][0]["inlineData"]["data"])
        except urllib.error.HTTPError as e:
            msg = e.read().decode(errors="ignore")[:200]
            print("http", e.code, voice, msg.replace(k, "***"), flush=True)
            if e.code in (429, 500, 503): time.sleep(70); continue
            return None
        except Exception as e:
            print("err", type(e).__name__, flush=True); time.sleep(10)
    return None

SR = 24000; FRAME = 240  # 10 ms
def split(pcm, n):
    a = array.array("h", pcm)
    env = [max(abs(v) for v in a[i:i+FRAME]) if a[i:i+FRAME] else 0 for i in range(0, len(a), FRAME)]
    loud = max(env); thr = max(300, loud * 0.03)
    voiced = [e > thr for e in env]
    first = voiced.index(True); last = len(voiced) - 1 - voiced[::-1].index(True)
    gaps = []; i = first
    while i <= last:
        if not voiced[i]:
            j = i
            while j <= last and not voiced[j]: j += 1
            gaps.append((j - i, i, j)); i = j
        else: i += 1
    gaps.sort(reverse=True)
    if len(gaps) < n - 1: return None, f"only {len(gaps)+1} segments"
    cut = gaps[:n-1]; nxt = gaps[n-1][0] if len(gaps) >= n else 0
    margin = f"smallest boundary gap {cut[-1][0]*10} ms vs next {nxt*10} ms"
    if cut[-1][0] < 35 or (nxt and cut[-1][0] < nxt * 1.4): return None, "ambiguous: " + margin
    bounds = sorted((s, e) for _, s, e in cut)
    segs = []; start = first
    for s, e in bounds: segs.append((start, s)); start = e
    segs.append((start, last + 1))
    pad = 8  # 80 ms
    clips = [a[max(0,(s-pad))*FRAME:min(len(env),(e+pad))*FRAME].tobytes() for s, e in segs]
    return clips, margin

NUM = {
 "en":{"10":"ten","3":"three","2":"two","1":"one"},
 "hi":{"10":"दस","3":"तीन","2":"दो","1":"एक","१०":"दस","३":"तीन","२":"दो","१":"एक"},
 "te":{"10":"పది","3":"మూడు","2":"రెండు","1":"ఒకటి"},
 "ja":{"10":"じゅう","3":"さん","2":"に","1":"いち","三":"さん","二":"に","一":"いち","十":"じゅう"},
}
def norm(t, lang):
    import unicodedata
    for d, w in sorted(NUM[lang].items(), key=lambda x: -len(x[0])):
        t = t.replace(d, " " + w + " ")
    return "".join(ch for ch in t.lower() if unicodedata.category(ch)[0] in "LM" or ch.isdigit())

def silences(pcm):
    a = array.array("h", pcm)
    env = [max(abs(v) for v in a[i:i+FRAME]) if a[i:i+FRAME] else 0 for i in range(0, len(a), FRAME)]
    thr = max(300, max(env) * 0.03); vo = [e > thr for e in env]
    gaps = []; i = 0
    while i < len(vo):
        j = i
        while j < len(vo) and vo[j] == vo[i]: j += 1
        if not vo[i] and j - i >= 12: gaps.append((i * 10, j * 10))  # >=120 ms, in ms
        i = j
    return a, gaps

def align_split(pcm, raw, lang, lines):
    import difflib
    sys.path.insert(0, os.path.dirname(__file__)); import align
    r = align.transcribe(raw, lang)
    words = r.get("words") or []
    tchars, ttimes = [], []
    for w in words:
        n = norm(w["word"], lang)
        for ci, ch in enumerate(n):
            tchars.append(ch); ttimes.append(w["start"] + (w["end"] - w["start"]) * (ci + 0.5) / max(1, len(n)))
    exp = [norm(l, lang) for l in lines]
    E = "".join(exp); T = "".join(tchars)
    sm = difflib.SequenceMatcher(None, E, T, autojunk=False)
    emap = {}
    for blk in sm.get_matching_blocks():
        for k in range(blk.size): emap[blk.a + k] = ttimes[blk.b + k]
    def t_at(ei, before=True):
        rng = range(ei, -1, -1) if before else range(ei, len(E))
        for k in rng:
            if k in emap: return emap[k]
        return None
    a, gaps = silences(pcm)
    bounds = []; pos = 0; prev_ms = None
    for i, e in enumerate(exp):
        start_t = t_at(pos, before=False); end_t = t_at(pos + len(e) - 1, before=True)
        pos += len(e)
        bounds.append((start_t, end_t))
    matched = sum(b.size for b in sm.get_matching_blocks()) / max(1, len(E))
    # cut points: for each pair (end of line i, start of line i+1), the silence gap between them
    cuts = []
    for i in range(len(lines) - 1):
        e_ms = bounds[i][1] * 1000; s_ms = bounds[i+1][0] * 1000
        cand = [g for g in gaps if g[1] - g[0] >= 150 and (not cuts or g[0] >= cuts[-1][1] + 200)]
        dist = lambda g: 0 if g[0] <= e_ms <= g[1] else min(abs(g[0] - e_ms), abs(g[1] - e_ms))
        cand = [g for g in cand if dist(g) <= 700]
        if not cand: return None, f"no gap after line {i} (end {e_ms:.0f} ms), match {matched:.2f}"
        cuts.append(min(cand, key=lambda g: (dist(g), -(g[1] - g[0]))))
    # first line starts at the gap before its start; last ends at the next gap after it
    s0 = bounds[0][0] * 1000
    pre = [g for g in gaps if g[1] <= s0 + 250]; first_ms = pre[-1][1] if pre else 0
    eN = bounds[-1][1] * 1000
    post = [g for g in gaps if g[0] >= eN - 250]; last_ms = post[0][0] if post else len(a) / 24
    edges = [first_ms] + [x for g in cuts for x in g] + [last_ms]
    clips = []
    for i in range(len(lines)):
        s, e = edges[2*i], edges[2*i+1]
        if e - s < 150: return None, f"line {i} too short {e-s} ms"
        s = max(0, s - 80); e = e + 80
        clips.append(a[int(s*24):int(e*24)].tobytes())
    return clips, f"text match {matched:.2f}"

def dp_split(pcm, lang, lines, with_intro):
    import math
    a, gaps = silences(pcm)
    gaps = [g for g in gaps if g[1] - g[0] >= 150]
    env_voiced_ms = None
    # first/last voiced
    total_ms = len(a) / 24
    first = gaps[0][1] if gaps and gaps[0][0] == 0 else 0
    last = gaps[-1][0] if gaps and gaps[-1][1] >= total_ms - 20 else total_ms
    inner = [g for g in gaps if g[0] > first and g[1] < last]
    segs_text = ([STYLE[lang]] if with_intro else []) + lines
    chars = [max(1, len(norm(t, lang))) for t in segs_text]
    K = len(segs_text) - 1
    if len(inner) < K: return None, 1e9
    voiced = (last - first) - sum(g[1] - g[0] for g in inner)
    # expected durations scale with chars; voiced time + short intra pauses
    r = (last - first) / sum(chars) * 0.8
    N = len(inner)
    INF = float("inf")
    def seg_cost(j, s, e):
        d = max(1, e - s); exp = chars[j] * r + 250
        return 3.0 * math.log(d / exp) ** 2
    # best[k][i]: segments 0..k done, cut k is gap i
    best = [[INF] * N for _ in range(K)]; back = [[-1] * N for _ in range(K)]
    for i in range(N):
        best[0][i] = seg_cost(0, first, inner[i][0]) - math.log((inner[i][1] - inner[i][0]) / 100)
    for k in range(1, K):
        for i in range(k, N):
            gl = math.log((inner[i][1] - inner[i][0]) / 100)
            for pi in range(k - 1, i):
                if best[k-1][pi] == INF: continue
                c = best[k-1][pi] + seg_cost(k, inner[pi][1], inner[i][0]) - gl
                if c < best[k][i]: best[k][i] = c; back[k][i] = pi
    bi, bc = -1, INF
    for i in range(N):
        if best[K-1][i] == INF: continue
        c = best[K-1][i] + seg_cost(K, inner[i][1], last)
        if c < bc: bc, bi = c, i
    if bi < 0: return None, INF
    cuts = []; i = bi
    for k in range(K - 1, -1, -1): cuts.append(inner[i]); i = back[k][i]
    cuts.reverse()
    edges = [first] + [x for g in cuts for x in g] + [last]
    spans = [(edges[2*j], edges[2*j+1]) for j in range(len(segs_text))]
    if with_intro: spans = spans[1:]
    clips = [a[int(max(0, s - 80) * 24):int((e + 80) * 24)].tobytes() for s, e in spans]
    return clips, bc

def encode(pcm, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    subprocess.run(["ffmpeg","-y","-loglevel","error","-f","s16le","-ar","24000","-ac","1","-i","-",
        "-af","afade=t=in:d=0.02,areverse,afade=t=in:d=0.05,areverse",
        "-c:a","libopus","-b:a","32k","-application","voip",path], input=pcm, check=True)

if __name__ == "__main__":
    voices = sys.argv[1].split(","); langs = sys.argv[2].split(",")
    k = key()
    for v in voices:
        for lang in langs:
            done = f"{OUT}/{v.lower()}/{lang}/encourage_5.ogg"
            if os.path.exists(done): print("skip", v, lang); continue
            lines = strings(lang)
            text = STYLE[lang] + "\n\n" + "\n\n".join(lines)
            raw = f"{OUT}/raw_{v.lower()}_{lang}.pcm"
            if not os.path.exists(raw):
                pcm = tts(text, v, k)
                if not pcm: print("FAILED", v, lang, flush=True); continue
                open(raw, "wb").write(pcm)
            pcm = open(raw, "rb").read()
            clips, note = align_split(pcm, raw, lang, lines)
            if not clips or (len(sys.argv) > 3 and sys.argv[3] == "dp"):
                c1, s1 = dp_split(pcm, lang, lines, True); c0, s0 = dp_split(pcm, lang, lines, False)
                clips, sc = (c1, s1) if s1 <= s0 else (c0, s0)
                note = f"dp (intro={'yes' if s1 <= s0 else 'no'}) cost {sc:.1f}; align said: {note}"
            print(v, lang, f"{len(pcm)/2/SR:.1f}s", note, flush=True)
            if not clips: print("SPLIT-FAIL", v, lang, flush=True); continue
            for kk, c in zip(KEYS, clips):
                encode(c, f"{OUT}/{v.lower()}/{lang}/{kk}.ogg")
            print("ok", v, lang, [f"{len(c)/2/SR:.1f}" for c in clips], flush=True)
