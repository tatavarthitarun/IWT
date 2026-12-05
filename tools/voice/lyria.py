import sys, json, base64, urllib.request, urllib.error, os, time
sys.path.insert(0, os.path.dirname(__file__)); import cue_clips as C
OUT = os.environ.get("LYRIA_OUT", os.path.expanduser("~/iwt-voice-work/ambient"))
def gen(name, prompt, model="lyria-3-clip-preview"):
    k = C.key()
    body = json.dumps({"contents":[{"parts":[{"text":prompt}]}]}).encode()
    req = urllib.request.Request(f"https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent",
        data=body, headers={"Content-Type":"application/json","x-goog-api-key":k})
    try:
        r = json.load(urllib.request.urlopen(req, timeout=300))
    except urllib.error.HTTPError as e:
        print("http", e.code, e.read().decode(errors="ignore")[:300].replace(k,"***")); return
    for i, p in enumerate(r["candidates"][0]["content"]["parts"]):
        if "inlineData" in p:
            mt = p["inlineData"]["mimeType"]; ext = {"audio/mpeg":"mp3","audio/wav":"wav","audio/mp3":"mp3"}.get(mt.split(";")[0], "bin")
            fn = f"{OUT}/{name}.{ext}"; open(fn,"wb").write(base64.b64decode(p["inlineData"]["data"])); print("saved", fn, mt)
        elif "text" in p: print("text:", p["text"][:200])
    print("usage", r.get("usageMetadata"))
if __name__ == "__main__":
    gen(sys.argv[1], sys.argv[2], *(sys.argv[3:4]))
