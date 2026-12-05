package com.tatav.iwt.ui.k

import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tatav.iwt.AppSettings
import com.tatav.iwt.ClipPreview
import com.tatav.iwt.R
import com.tatav.iwt.i18n.AppLanguage
import com.tatav.iwt.sound.AmbientChoice
import com.tatav.iwt.sound.AmbientPlayer
import com.tatav.iwt.sound.MusicChoice
import com.tatav.iwt.ui.theme.IWTTheme
import com.tatav.iwt.ui.theme.IwtCorners
import com.tatav.iwt.ui.theme.IwtDimens
import com.tatav.iwt.ui.theme.IwtSans
import com.tatav.iwt.ui.theme.IwtSerif
import com.tatav.iwt.ui.theme.IwtTheme
import com.tatav.iwt.ui.theme.IwtThemeName
import com.tatav.iwt.workout.VoiceClips
import com.tatav.iwt.workout.WalkVoice

/** Sounds sub-page (design K): voice coach, ambient sound and walk music. Every change is saved at once. */
@Composable
fun SoundsK(settings: AppSettings, onSettingsChange: (AppSettings) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    var voiceMissing by remember { mutableStateOf(false) }
    // Ask the phone's voice engine if it can speak the app language (result is also logged, tag IwtTts).
    DisposableEffect(Unit) {
        val engine = AppLanguage.probeVoice(context, AppLanguage.effective(context)) { voiceMissing = it.missing }
        onDispose { engine.shutdown() }
    }
    val preview = remember { ClipPreview(context) }
    DisposableEffect(Unit) { onDispose { preview.stop() } }
    val clipLanguage = VoiceClips.languageFor(AppLanguage.effective(context).tag)
    val previewable = remember(clipLanguage) {
        WalkVoice.entries.filter { v -> preview.available(v, clipLanguage, PREVIEW_CLIP) }.toSet()
    }
    SoundsKContent(
        settings = settings,
        onSettingsChange = onSettingsChange,
        onBack = onBack,
        previewable = previewable,
        onPreviewVoice = { preview.play(it, clipLanguage, PREVIEW_CLIP) },
        voiceMissing = voiceMissing,
        onInstallVoice = { installVoice(context) },
    )
}

/** Opens the phone's "install voice data" screen. Not every phone has one, so failure is silent. */
private fun installVoice(context: Context) {
    try {
        context.startActivity(Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
    }
}

@Composable
fun SoundsKContent(
    settings: AppSettings,
    onSettingsChange: (AppSettings) -> Unit,
    onBack: () -> Unit,
    previewable: Set<WalkVoice> = emptySet(),
    onPreviewVoice: (WalkVoice) -> Unit = {},
    voiceMissing: Boolean = false,
    onInstallVoice: () -> Unit = {},
) {
    val c = IwtTheme.colors
    Column(
        Modifier.fillMaxSize().background(c.background).statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(bottom = 28.dp),
    ) {
        Row(Modifier.padding(start = 12.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            BackArrow(onBack)
            Spacer(Modifier.width(6.dp))
            Text(
                stringResource(R.string.settings_sounds_title),
                style = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 26.sp, color = c.ink),
                modifier = Modifier.semantics { heading() },
            )
        }
        Column(Modifier.padding(horizontal = IwtDimens.screenPadding)) {
            Text(stringResource(R.string.settings_sounds_note), style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, lineHeight = 18.sp, color = c.muted), modifier = Modifier.padding(top = 4.dp, bottom = 4.dp))
            Hairline()
            SwitchRow(R.string.settings_voice, R.string.settings_voice_sub, settings.voiceEnabled) { onSettingsChange(settings.copy(voiceEnabled = it)) }
            if (settings.voiceEnabled) {
                WalkVoicePicker(settings.walkVoice, previewable, onPreviewVoice) { onSettingsChange(settings.copy(walkVoice = it)) }
                // "Voice not installed" is about the phone's own voice only.
                if (voiceMissing && settings.walkVoice == WalkVoice.PHONE) VoiceMissingNote(onInstallVoice)
                SwitchRow(R.string.settings_halfway, R.string.settings_halfway_sub, settings.halfwayCall) { onSettingsChange(settings.copy(halfwayCall = it)) }
                SwitchRow(R.string.settings_countdown, R.string.settings_countdown_sub, settings.finalCountdown) { onSettingsChange(settings.copy(finalCountdown = it)) }
                SwitchRow(R.string.settings_encourage, R.string.settings_encourage_sub, settings.encouragement) { onSettingsChange(settings.copy(encouragement = it)) }
            }
            SwitchRow(R.string.settings_ambient, R.string.settings_ambient_sub, settings.ambientEnabled) { onSettingsChange(settings.copy(ambientEnabled = it)) }
            if (settings.ambientEnabled) {
                SoundChoiceRows(
                    title = R.string.settings_ambient_choice,
                    options = AmbientChoice.entries.map { stringResource(if (it == AmbientChoice.SHAKUHACHI) R.string.settings_flute_shakuhachi else R.string.settings_flute_bansuri) },
                    selected = AmbientChoice.entries.indexOf(settings.ambientChoice),
                    onSelect = { onSettingsChange(settings.copy(ambientChoice = AmbientChoice.entries[it])) },
                )
                VolumeRow(R.string.settings_ambient_volume, settings.ambientVolume, onLive = { AmbientPlayer.previewVolume(it) }) { onSettingsChange(settings.copy(ambientVolume = it)) }
            }
            SwitchRow(R.string.settings_music, R.string.settings_music_sub, settings.musicEnabled) { onSettingsChange(settings.copy(musicEnabled = it)) }
            if (settings.musicEnabled) {
                SoundChoiceRows(
                    title = R.string.settings_music_choice,
                    options = MusicChoice.entries.map { stringResource(if (it == MusicChoice.BAMBOO) R.string.settings_music_bamboo else R.string.settings_flute_bansuri) },
                    selected = MusicChoice.entries.indexOf(settings.musicChoice),
                    onSelect = { onSettingsChange(settings.copy(musicChoice = MusicChoice.entries[it])) },
                )
                VolumeRow(R.string.settings_music_volume, settings.musicVolume) { onSettingsChange(settings.copy(musicVolume = it)) }
            }
        }
    }
}

private const val PREVIEW_CLIP = "started_slow"

/** "Walk voice": pick who speaks. Each recorded voice has a small play button to hear a sample. */
@Composable
private fun WalkVoicePicker(selected: WalkVoice, previewable: Set<WalkVoice>, onPreview: (WalkVoice) -> Unit, onSelect: (WalkVoice) -> Unit) {
    val c = IwtTheme.colors
    Text(
        stringResource(R.string.settings_walk_voice),
        style = TextStyle(fontFamily = IwtSans, fontSize = 16.sp, color = c.ink),
        modifier = Modifier.padding(top = 10.dp, bottom = 2.dp).semantics { heading() },
    )
    WalkVoice.entries.forEach { option ->
        val name = stringResource(when (option) {
            WalkVoice.PUCK -> R.string.settings_walk_voice_puck
            WalkVoice.SULAFAT -> R.string.settings_walk_voice_sulafat
            WalkVoice.PHONE -> R.string.settings_walk_voice_phone
        })
        val sub = stringResource(when (option) {
            WalkVoice.PUCK -> R.string.settings_walk_voice_puck_sub
            WalkVoice.SULAFAT -> R.string.settings_walk_voice_sulafat_sub
            WalkVoice.PHONE -> R.string.settings_walk_voice_phone_sub
        })
        Column {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 56.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    Modifier.weight(1f).heightIn(min = 56.dp)
                        .selectable(selected = option == selected, role = Role.RadioButton, onClick = { onSelect(option) })
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    RadioButton(
                        selected = option == selected,
                        onClick = null,
                        colors = RadioButtonDefaults.colors(selectedColor = c.red, unselectedColor = c.muted),
                    )
                    Column {
                        Text(name, style = TextStyle(fontFamily = IwtSans, fontSize = 16.sp, color = c.ink))
                        Text(sub, style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, lineHeight = 18.sp, color = c.muted), modifier = Modifier.padding(top = 2.dp))
                    }
                }
                if (option in previewable) {
                    val hear = stringResource(R.string.settings_walk_voice_preview, name)
                    Box(
                        Modifier.size(IwtDimens.minTouch).clip(IwtCorners.button)
                            .border(1.dp, c.line2, IwtCorners.button)
                            .clickable(role = Role.Button, onClickLabel = hear) { onPreview(option) }
                            .semantics { contentDescription = hear },
                        contentAlignment = Alignment.Center,
                    ) { Text("▶", style = TextStyle(fontSize = 16.sp, color = c.ink), modifier = Modifier.clearAndSetSemantics { }) }
                }
            }
            Hairline()
        }
    }
}

/** Radio list for a sound choice (same look as the walk-voice picker, without the preview button). */
@Composable
private fun SoundChoiceRows(title: Int, options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val c = IwtTheme.colors
    Text(
        stringResource(title),
        style = TextStyle(fontFamily = IwtSans, fontSize = 16.sp, color = c.ink),
        modifier = Modifier.padding(top = 10.dp, bottom = 2.dp).semantics { heading() },
    )
    options.forEachIndexed { i, name ->
        Column {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 56.dp)
                    .selectable(selected = i == selected, role = Role.RadioButton, onClick = { onSelect(i) })
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RadioButton(
                    selected = i == selected,
                    onClick = null,
                    colors = RadioButtonDefaults.colors(selectedColor = c.red, unselectedColor = c.muted),
                )
                Text(name, style = TextStyle(fontFamily = IwtSans, fontSize = 16.sp, color = c.ink))
            }
            Hairline()
        }
    }
}

/** Volume slider row. [onLive] follows the finger; the value is saved when the finger lifts. */
@Composable
private fun VolumeRow(label: Int, value: Float, onLive: (Float) -> Unit = {}, onCommit: (Float) -> Unit) {
    val c = IwtTheme.colors
    var local by remember(value) { mutableStateOf(value) }
    val title = stringResource(label)
    Column {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = TextStyle(fontFamily = IwtSans, fontSize = 16.sp, color = c.ink), modifier = Modifier.weight(0.45f))
            Slider(
                value = local,
                onValueChange = { local = it; onLive(it) },
                onValueChangeFinished = { onCommit(local) },
                modifier = Modifier.weight(0.55f).semantics { contentDescription = title },
                colors = SliderDefaults.colors(thumbColor = c.red, activeTrackColor = c.red, inactiveTrackColor = c.line2),
            )
        }
        Hairline()
    }
}

/** Shown under the Voice row when the phone has no voice for the app language. */
@Composable
private fun VoiceMissingNote(onInstall: () -> Unit) {
    val c = IwtTheme.colors
    Column(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
        Text(stringResource(R.string.settings_voice_missing), style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, lineHeight = 18.sp, color = c.muted))
        TextButton(
            onClick = onInstall,
            modifier = Modifier.heightIn(min = IwtDimens.minTouch),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 0.dp),
            colors = ButtonDefaults.textButtonColors(contentColor = c.red),
        ) { Text(stringResource(R.string.settings_voice_install), style = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)) }
        Hairline()
    }
}

@Preview(name = "Sounds washi", widthDp = 390, heightDp = 1100)
@Composable
private fun SoundsWashi() = IWTTheme(IwtThemeName.WASHI) {
    SoundsKContent(AppSettings(), onSettingsChange = {}, onBack = {}, previewable = WalkVoice.entries.toSet())
}
