package com.tatav.iwt.workout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WalkVoiceTest {
    @Test fun defaultIsPuck() {
        assertEquals(WalkVoice.PUCK, WalkVoice.DEFAULT)
        assertEquals(WalkVoice.PUCK, WalkVoice.fromKey(null))
        assertEquals(WalkVoice.PUCK, WalkVoice.fromKey("garbage"))
        assertEquals(WalkVoice.PUCK, com.tatav.iwt.AppSettings().walkVoice)
    }

    @Test fun keysRoundTrip() {
        WalkVoice.entries.forEach { assertEquals(it, WalkVoice.fromKey(it.storageKey)) }
    }

    @Test fun folderResolvesVoiceAndLanguage() {
        assertEquals("voice/puck/en", VoiceClips.folder(WalkVoice.PUCK, "en"))
        assertEquals("voice/sulafat/hi", VoiceClips.folder(WalkVoice.SULAFAT, "hi"))
        assertEquals("voice/puck/te", VoiceClips.folder(WalkVoice.PUCK, "te-IN"))
        assertEquals("voice/sulafat/ja", VoiceClips.folder(WalkVoice.SULAFAT, "ja_JP"))
        assertEquals("voice/puck/en/phase_fast.ogg", VoiceClips.assetPath(WalkVoice.PUCK, "en", "phase_fast"))
    }

    @Test fun unsupportedLanguageFallsBackToEnglish() {
        assertEquals("voice/puck/en", VoiceClips.folder(WalkVoice.PUCK, "fr"))
        assertEquals("voice/sulafat/en", VoiceClips.folder(WalkVoice.SULAFAT, ""))
        assertEquals("voice/sulafat/en", VoiceClips.folder(WalkVoice.SULAFAT, null))
    }

    @Test fun phoneVoiceHasNoFolder() {
        assertNull(VoiceClips.folder(WalkVoice.PHONE, "en"))
        assertNull(VoiceClips.assetPath(WalkVoice.PHONE, "hi", "phase_fast"))
    }

    @Test fun twentyClipKeysIncludingCountdown() {
        val keys = VoiceClips.CLIP_KEYS
        assertEquals(20, keys.size)
        assertEquals(20, keys.toSet().size)
        listOf("countdown_1", "countdown_2", "countdown_3", "phase_fast", "started_slow", "ten_seconds_left", "encourage_2")
            .forEach { assertTrue("missing $it", it in keys) }
        assertTrue("countdown" !in keys)
    }

    /** Guards against a recording that was forgotten: every voice+language folder that exists must be complete. */
    @Test fun everyShippedClipFolderIsComplete() {
        val root = listOf(File("src/main/assets/voice"), File("app/src/main/assets/voice")).firstOrNull { it.isDirectory } ?: return
        var folders = 0
        for (voice in WalkVoice.entries.filter { it.isRecorded }) {
            for (lang in VoiceClips.LANGUAGES) {
                val dir = File(root, "${voice.assetFolder}/$lang")
                if (!dir.isDirectory) continue
                folders++
                VoiceClips.CLIP_KEYS.forEach { key ->
                    val f = File(dir, "$key.ogg")
                    assertTrue("missing clip ${f.path}", f.isFile && f.length() > 0)
                }
            }
        }
        assertTrue("no clip folders found under $root", folders > 0)
    }
}
