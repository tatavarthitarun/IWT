import json, subprocess, sys, base64, wave, time, urllib.request, urllib.error, os
OUT = os.environ.get("SAMPLES_OUT", os.path.expanduser("~/iwt-voice-work/voice_samples"))
key = subprocess.run(["security","find-generic-password","-s","com.tatavarthitarun.KehDo","-a","gemini-api-key","-w"],capture_output=True,text=True).stdout.strip()
if not key: sys.exit("no key")
lines = {
 "en": "Walk started. Now walk slowly. ... Now walk fast. ... Halfway there. Good pace, keep going. ... Walk complete. Well done.",
 "hi": "सैर शुरू हुई। अब धीरे चलिए। ... अब तेज़ चलिए। ... आधा रास्ता पूरा। अच्छी रफ़्तार है, चलते रहिए। ... सैर पूरी हुई। शाबाश।",
 "te": "నడక మొదలైంది. ఇప్పుడు నెమ్మదిగా నడవండి. ... ఇప్పుడు వేగంగా నడవండి. ... సగం పూర్తయింది. బాగా నడుస్తున్నారు, కొనసాగించండి. ... నడక పూర్తయింది. బాగా చేశారు.",
 "ja": "ウォーキングを始めます。ゆっくり歩きましょう。……速く歩きましょう。……半分まで来ました。いいペースです、その調子。……ウォーキング完了です。お疲れさまでした。",
}
voices = sys.argv[1].split(",")
models = ["gemini-3.8-flash-tts"]
for v in voices:
  for lang, text in lines.items():
    fn = f"{OUT}/{v}_{lang}.wav"
    if os.path.exists(fn): continue
    ok=False
    for m in models:
      body = json.dumps({"contents":[{"parts":[{"text":text}]}],"generationConfig":{"responseModalities":["AUDIO"],"speechConfig":{"voiceConfig":{"prebuiltVoiceConfig":{"voiceName":v}}}}}).encode()
      req = urllib.request.Request(f"https://generativelanguage.googleapis.com/v1beta/models/{m}:generateContent", data=body, headers={"Content-Type":"application/json","x-goog-api-key":key})
      try:
        r = json.load(urllib.request.urlopen(req, timeout=90))
        b64 = r["candidates"][0]["content"]["parts"][0]["inlineData"]["data"]
        pcm = base64.b64decode(b64)
        with wave.open(fn,"wb") as w:
          w.setnchannels(1); w.setsampwidth(2); w.setframerate(24000); w.writeframes(pcm)
        print("ok", v, lang, m); ok=True; break
      except urllib.error.HTTPError as e:
        print("http", e.code, v, lang, m)
      except Exception as e:
        print("err", type(e).__name__, v, lang, m)
    if not ok: print("FAILED", v, lang)
