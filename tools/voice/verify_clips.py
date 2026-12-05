import sys, os, json, subprocess, difflib, urllib.request, uuid, io, time
sys.path.insert(0, os.path.dirname(__file__)); import cue_clips as C, align
OUT = C.OUT
def tr(path, lang):
    wav = subprocess.run(["ffmpeg","-loglevel","error","-i",path,"-f","wav","-ar","16000","-ac","1","-"],capture_output=True).stdout
    b = uuid.uuid4().hex; body = io.BytesIO()
    def field(n, v): body.write(f'--{b}\r\nContent-Disposition: form-data; name="{n}"\r\n\r\n{v}\r\n'.encode())
    field("model","whisper-large-v3"); field("language",lang); field("response_format","json"); field("temperature","0")
    body.write(f'--{b}\r\nContent-Disposition: form-data; name="file"; filename="c.wav"\r\nContent-Type: audio/wav\r\n\r\n'.encode()); body.write(wav); body.write(f'\r\n--{b}--\r\n'.encode())
    for _ in range(5):
        try:
            req = urllib.request.Request("https://api.groq.com/openai/v1/audio/transcriptions", data=body.getvalue(),
                headers={"Authorization":"Bearer "+align.groq_key(),"Content-Type":f"multipart/form-data; boundary={b}","User-Agent":"curl/8"})
            return json.load(urllib.request.urlopen(req, timeout=60))["text"]
        except urllib.error.HTTPError as e:
            if e.code == 429: time.sleep(20); continue
            raise
for v in sys.argv[1].split(","):
    for lang in sys.argv[2].split(","):
        lines = C.strings(lang); bad = 0; rep = []
        for k, l in zip(C.KEYS, lines):
            p = f"{OUT}/{v.lower()}/{lang}/{k}.ogg"
            if not os.path.exists(p): rep.append((k, "MISSING", 0)); bad += 1; continue
            t = tr(p, lang)
            sc = difflib.SequenceMatcher(None, C.norm(l, lang), C.norm(t, lang)).ratio()
            rep.append((k, t.strip(), sc))
            if sc < 0.75: bad += 1
        json.dump(rep, open(f"{OUT}/verify_{v.lower()}_{lang}.json","w"), ensure_ascii=False, indent=1)
        print(v, lang, "low:", bad, flush=True)
        for k, t, sc in rep:
            if sc < 0.75: print("   ", k, f"{sc:.2f}", t)
