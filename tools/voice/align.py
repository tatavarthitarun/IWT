"""Transcribe a raw take with Groq Whisper (word timestamps) -> json next to it."""
import json, subprocess, sys, urllib.request, wave, io, uuid, os
def groq_key():
    return subprocess.run(["security","find-generic-password","-s","com.tatavarthitarun.KehDo","-a","groq-api-key","-w"],capture_output=True,text=True).stdout.strip()
def transcribe(pcm_path, lang):
    out = pcm_path.replace(".pcm", ".words.json")
    if os.path.exists(out): return json.load(open(out))
    buf = io.BytesIO()
    with wave.open(buf, "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(24000); w.writeframes(open(pcm_path,"rb").read())
    b = uuid.uuid4().hex; body = io.BytesIO()
    def field(n, v): body.write(f'--{b}\r\nContent-Disposition: form-data; name="{n}"\r\n\r\n{v}\r\n'.encode())
    field("model","whisper-large-v3"); field("response_format","verbose_json"); field("language",lang)
    field("timestamp_granularities[]","word"); field("timestamp_granularities[]","segment"); field("temperature","0")
    body.write(f'--{b}\r\nContent-Disposition: form-data; name="file"; filename="take.wav"\r\nContent-Type: audio/wav\r\n\r\n'.encode())
    body.write(buf.getvalue()); body.write(f'\r\n--{b}--\r\n'.encode())
    req = urllib.request.Request("https://api.groq.com/openai/v1/audio/transcriptions", data=body.getvalue(),
        headers={"Authorization":"Bearer "+groq_key(),"Content-Type":f"multipart/form-data; boundary={b}","User-Agent":"curl/8"})
    r = json.load(urllib.request.urlopen(req, timeout=120))
    json.dump(r, open(out,"w"), ensure_ascii=False, indent=1)
    return r
if __name__ == "__main__":
    r = transcribe(sys.argv[1], sys.argv[2])
    print(r.get("text"))
    for s in r.get("segments", []): print(f'{s["start"]:6.2f}-{s["end"]:6.2f} {s["text"]}')
