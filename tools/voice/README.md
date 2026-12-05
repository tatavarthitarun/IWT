# Voice and sound tools (IWT 3.1)

Scripts used to record the walk voice cues, the app-tour lines and the ambient/music loops.
API keys are never stored here: they are read from the macOS Keychain
(`security find-generic-password -s com.tatavarthitarun.KehDo -a gemini-api-key|groq-api-key -w`).

Output goes to `~/iwt-voice-work/` (override with `VOICE_OUT`, `LYRIA_OUT`, `SAMPLES_OUT`).
Copy finished clips into `app/src/main/assets/voice/<puck|sulafat>/<en|hi|te|ja>/` or `assets/sounds/`.

| Script | What it does |
|---|---|
| `cue_clips.py <Puck,Sulafat> <en,hi,te,ja>` | One long Gemini TTS take per voice+language for the 20 walk cues, split on silences (Groq Whisper alignment, DP fallback) |
| `per_line.py <Voice> <lang>` | Same cues, one request per line (use when a long take splits badly) |
| `tour_lines.py <Voice> <lang>` | The 8 app-tour lines (`tour_line_1..8` from strings.xml) → `tour/<voice>/<lang>/tour_N.ogg` |
| `verify_clips.py <voices> <langs>` | Whisper transcribes every cue clip and flags low text matches |
| `click_fix.py <dir> [--fix]` | Finds and removes the loud end-of-recording burst (skips `sulafat/hi/stopped`, a real word) |
| `tail_clean.py`, `align.py` | Helpers (decode, silence detection, word alignment) |
| `lyria.py`, `prep_sounds.py` | Lyria music generation and loudness/loop prep for ambient (−26 LUFS) and music (−20 LUFS) |
| `tts_samples.py` | Voice audition samples |

Voices: Haru = Gemini `Puck`, Sakura = Gemini `Sulafat`. Model `gemini-3.8-flash-tts` (24 kHz PCM) → Opus 32k.
Walk words must be native: Hindi सैर/चलना, Telugu నడక/నడవడం (never a transliterated "walk").
