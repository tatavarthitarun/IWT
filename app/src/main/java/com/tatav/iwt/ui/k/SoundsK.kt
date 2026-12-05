package com.tatav.iwt.ui.k

import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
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
import com.tatav.iwt.ui.theme.IwtSerifJp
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
    // Looking up which voice clips exist reads the app's assets: do it off the main thread; chips show a soft placeholder meanwhile.
    var previewable by remember(clipLanguage) { mutableStateOf<Set<WalkVoice>?>(null) }
    LaunchedEffect(clipLanguage) {
        previewable = withContext(Dispatchers.IO) {
            WalkVoice.entries.filter { v -> preview.available(v, clipLanguage, PREVIEW_CLIP) }.toSet()
        }
    }
    val tourTargets = remember { TourTargets() }
    Box(Modifier.fillMaxSize()) {
    SoundsKContent(
        settings = settings,
        onSettingsChange = onSettingsChange,
        onBack = onBack,
        tourTargets = tourTargets,
        previewable = previewable.orEmpty(),
        previewLoading = previewable == null,
        onPreviewVoice = { preview.play(it, clipLanguage, PREVIEW_CLIP) },
        voiceMissing = voiceMissing,
        onInstallVoice = { installVoice(context) },
    )
    // First visit: circle the three seals.
    TourHost(
        tip = TourTip.SOUNDS, steps = listOf(TourLogic.SOUNDS_STEP), targets = tourTargets,
        walkVoice = settings.walkVoice, voiceEnabled = settings.voiceEnabled,
    )
    }
}

/** Opens the phone's "install voice data" screen. Not every phone has one, so failure is silent. */
private fun installVoice(context: Context) {
    try {
        context.startActivity(Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SoundsKContent(
    settings: AppSettings,
    onSettingsChange: (AppSettings) -> Unit,
    onBack: () -> Unit,
    previewable: Set<WalkVoice> = emptySet(),
    /** True while the voice clip list is still being read: the voice chips show a soft placeholder. */
    previewLoading: Boolean = false,
    onPreviewVoice: (WalkVoice) -> Unit = {},
    voiceMissing: Boolean = false,
    onInstallVoice: () -> Unit = {},
    /** Where the app tour finds the three seals. Null in previews. */
    tourTargets: TourTargets? = null,
) {
    val c = IwtTheme.colors
    val view = LocalView.current
    var selected by rememberSaveable { mutableStateOf(SoundSeal.VOICE) }
    fun isOn(seal: SoundSeal) = when (seal) {
        SoundSeal.VOICE -> settings.voiceEnabled
        SoundSeal.AMBIENT -> settings.ambientEnabled
        SoundSeal.MUSIC -> settings.musicEnabled
    }
    val names = mapOf(
        SoundSeal.VOICE to stringResource(R.string.sounds_seal_voice),
        SoundSeal.AMBIENT to stringResource(R.string.sounds_seal_ambient),
        SoundSeal.MUSIC to stringResource(R.string.sounds_seal_music),
    )
    val announceOn = stringResource(R.string.sounds_announce_on, "%s")
    val announceOff = stringResource(R.string.sounds_announce_off, "%s")
    fun toggle(seal: SoundSeal) {
        val now = !isOn(seal)
        onSettingsChange(when (seal) {
            SoundSeal.VOICE -> settings.copy(voiceEnabled = now)
            SoundSeal.AMBIENT -> settings.copy(ambientEnabled = now)
            SoundSeal.MUSIC -> settings.copy(musicEnabled = now)
        })
        @Suppress("DEPRECATION")
        view.announceForAccessibility((if (now) announceOn else announceOff).format(names.getValue(seal)))
    }
    fun act(a: SealAction) = when (a) {
        is SealAction.Select -> selected = a.seal
        is SealAction.Toggle -> { selected = a.seal; toggle(a.seal) }
    }
    val voiceName = stringResource(when (settings.walkVoice) {
        WalkVoice.PUCK -> R.string.settings_walk_voice_puck
        WalkVoice.SULAFAT -> R.string.settings_walk_voice_sulafat
        WalkVoice.PHONE -> R.string.sounds_chip_phone
    })
    val ambientName = stringResource(if (settings.ambientChoice == AmbientChoice.SHAKUHACHI) R.string.sounds_chip_shakuhachi else R.string.sounds_chip_bansuri)
    val musicName = stringResource(if (settings.musicChoice == MusicChoice.BAMBOO) R.string.settings_music_bamboo else R.string.sounds_chip_bansuri)
    val subs = mapOf(SoundSeal.VOICE to voiceName, SoundSeal.AMBIENT to ambientName, SoundSeal.MUSIC to musicName)
    val offText = stringResource(R.string.sounds_sub_off)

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
            Text(
                stringResource(R.string.sounds_note_seals),
                style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, lineHeight = 18.sp, color = c.muted),
                modifier = Modifier.padding(top = 4.dp, bottom = 10.dp),
            )
            Hairline()
            Row(Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 8.dp).tourTarget(tourTargets, TourTarget.SOUND_SEALS), horizontalArrangement = Arrangement.SpaceAround) {
                SoundSeal.entries.forEach { seal ->
                    SoundSealButton(
                        seal = seal,
                        label = names.getValue(seal),
                        subtitle = if (isOn(seal)) subs.getValue(seal) else offText,
                        on = isOn(seal),
                        selected = selected == seal,
                        onTap = { act(sealTap(selected, seal)) },
                        onLongPress = { act(sealLongPress(seal)) },
                    )
                }
            }
            Column(Modifier.padding(top = 14.dp)) {
                Hairline()
                val on = isOn(selected)
                Column(Modifier.padding(top = 14.dp).alpha(if (on) 1f else 0.4f)) {
                    Text(
                        names.getValue(selected),
                        style = TextStyle(fontFamily = IwtSerif, fontSize = 20.sp, color = c.ink),
                        modifier = Modifier.padding(bottom = 10.dp).semantics { heading() },
                    )
                    when (selected) {
                        SoundSeal.VOICE -> {
                            LoadGateBox(
                                previewLoading,
                                placeholder = {
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        repeat(WalkVoice.entries.size) {
                                            PulsePlaceholder(Modifier.size(width = 104.dp, height = IwtDimens.minTouch), shape = RoundedCornerShape(10.dp))
                                        }
                                    }
                                },
                            ) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    WalkVoice.entries.forEach { option ->
                                        val name = stringResource(when (option) {
                                            WalkVoice.PUCK -> R.string.settings_walk_voice_puck
                                            WalkVoice.SULAFAT -> R.string.settings_walk_voice_sulafat
                                            WalkVoice.PHONE -> R.string.sounds_chip_phone
                                        })
                                        val canHear = option in previewable
                                        SoundChip(name, selected = settings.walkVoice == option, trailing = if (canHear) "▶" else null) {
                                            onSettingsChange(settings.copy(walkVoice = option))
                                            if (canHear) onPreviewVoice(option)
                                        }
                                    }
                                }
                            }
                            if (voiceMissing && settings.walkVoice == WalkVoice.PHONE) VoiceMissingNote(onInstallVoice)
                            Text(
                                stringResource(R.string.sounds_also_say),
                                style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, color = c.muted),
                                modifier = Modifier.padding(top = 20.dp, bottom = 8.dp),
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SoundChip(stringResource(R.string.sounds_chip_halfway), settings.halfwayCall, toggle = true) { onSettingsChange(settings.copy(halfwayCall = !settings.halfwayCall)) }
                                SoundChip(stringResource(R.string.sounds_chip_countdown), settings.finalCountdown, toggle = true) { onSettingsChange(settings.copy(finalCountdown = !settings.finalCountdown)) }
                                SoundChip(stringResource(R.string.sounds_chip_cheers), settings.encouragement, toggle = true) { onSettingsChange(settings.copy(encouragement = !settings.encouragement)) }
                            }
                        }
                        SoundSeal.AMBIENT -> {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                AmbientChoice.entries.forEach { option ->
                                    SoundChip(
                                        stringResource(if (option == AmbientChoice.SHAKUHACHI) R.string.sounds_chip_shakuhachi else R.string.sounds_chip_bansuri),
                                        settings.ambientChoice == option,
                                    ) { onSettingsChange(settings.copy(ambientChoice = option)) }
                                }
                            }
                            VolumeLine(R.string.settings_ambient_volume, names.getValue(selected), settings.ambientVolume, onLive = { AmbientPlayer.previewVolume(it) }) { onSettingsChange(settings.copy(ambientVolume = it)) }
                        }
                        SoundSeal.MUSIC -> {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                MusicChoice.entries.forEach { option ->
                                    SoundChip(
                                        stringResource(if (option == MusicChoice.BAMBOO) R.string.settings_music_bamboo else R.string.sounds_chip_bansuri),
                                        settings.musicChoice == option,
                                    ) { onSettingsChange(settings.copy(musicChoice = option)) }
                                }
                            }
                            VolumeLine(R.string.settings_music_volume, names.getValue(selected), settings.musicVolume) { onSettingsChange(settings.copy(musicVolume = it)) }
                            Text(
                                stringResource(R.string.sounds_music_hint),
                                style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, lineHeight = 18.sp, color = c.muted),
                                modifier = Modifier.padding(top = 14.dp),
                            )
                        }
                    }
                }
                if (!isOn(selected)) {
                    Text(
                        stringResource(R.string.sounds_panel_off),
                        style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, lineHeight = 18.sp, color = c.muted),
                        modifier = Modifier.padding(top = 14.dp),
                    )
                }
            }
        }
    }
}

private const val PREVIEW_CLIP = "started_slow"

/**
 * One hanko seal. On = filled red, tilted like a stamp; off = faint dashed outline. Selected = thin ink ring.
 * One semantic element: switch role, "On/Off, selected" state, and a "Turn on/off" custom action.
 */
@Composable
private fun SoundSealButton(
    seal: SoundSeal,
    label: String,
    subtitle: String,
    on: Boolean,
    selected: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
) {
    val c = IwtTheme.colors
    val reduceMotion = rememberReduceMotion()
    val stamp = remember { Animatable(1f) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(on) {
        if (first) { first = false; return@LaunchedEffect }
        if (on && !reduceMotion) {
            stamp.snapTo(1.15f)
            stamp.animateTo(1f, tween(260))
        }
    }
    val rotation = if (on) -4f + (stamp.value - 1f) * -40f else 0f
    val stateOn = stringResource(R.string.settings_on)
    val stateOff = stringResource(R.string.settings_off)
    val stateSelected = stringResource(R.string.sounds_seal_selected)
    val stateText = (if (on) stateOn else stateOff) + if (selected) ", $stateSelected" else ""
    val actionLabel = stringResource(if (on) R.string.sounds_seal_action_off else R.string.sounds_seal_action_on)
    val shape = RoundedCornerShape(10.dp)
    val faint = c.muted.copy(alpha = 0.5f)
    Column(
        Modifier
            .widthIn(min = 96.dp)
            .heightIn(min = IwtDimens.minTouch)
            .combinedClickable(role = Role.Switch, onClick = onTap, onLongClick = onLongPress, onLongClickLabel = actionLabel)
            .semantics(mergeDescendants = true) {
                role = Role.Switch
                stateDescription = stateText
                toggleableState = if (on) ToggleableState.On else ToggleableState.Off
                customActions = listOf(CustomAccessibilityAction("$actionLabel $label") { onLongPress(); true })
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.padding(4.dp)
                .then(if (selected) Modifier.border(1.5.dp, c.ink, RoundedCornerShape(13.dp)).padding(3.dp) else Modifier.padding(3.dp))
                .size(84.dp)
                .graphicsLayer { scaleX = stamp.value; scaleY = stamp.value; rotationZ = rotation }
                .then(if (on) Modifier.background(c.red, shape) else Modifier.dashedBorder(faint, shape)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                seal.kanji,
                style = TextStyle(fontFamily = IwtSerifJp, fontSize = 40.sp, color = if (on) c.onRed else faint),
            )
        }
        Text(label, style = TextStyle(fontFamily = IwtSans, fontSize = 14.sp, color = c.ink), modifier = Modifier.padding(top = 4.dp))
        Text(subtitle, style = TextStyle(fontFamily = IwtSans, fontSize = 12.sp, color = c.muted), maxLines = 1)
    }
}

private fun Modifier.dashedBorder(color: androidx.compose.ui.graphics.Color, shape: RoundedCornerShape): Modifier =
    this.drawBehind {
        val outline = shape.createOutline(size, layoutDirection, this)
        val path = (outline as? androidx.compose.ui.graphics.Outline.Rounded)?.let { Path().apply { addRoundRect(it.roundRect) } } ?: return@drawBehind
        drawPath(path, color, style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 6.dp.toPx()))))
    }

/** Rounded choice chip. Single choice (radio) by default, or an independent on/off chip when [toggle]. */
@Composable
private fun SoundChip(text: String, selected: Boolean, trailing: String? = null, toggle: Boolean = false, onClick: () -> Unit) {
    val c = IwtTheme.colors
    val shape = RoundedCornerShape(10.dp)
    val mod = Modifier.heightIn(min = IwtDimens.minTouch).clip(shape)
        .background(if (selected) c.ink else c.surface, shape)
        .border(1.dp, if (selected) c.ink else c.line2, shape)
    val clickable = if (toggle) mod.toggleable(value = selected, role = Role.Checkbox, onValueChange = { onClick() })
    else mod.selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
    Row(clickable.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        val fg = if (selected) c.background else c.ink
        Text(text, style = TextStyle(fontFamily = IwtSans, fontSize = 15.sp, color = fg))
        if (trailing != null) Text(trailing, style = TextStyle(fontSize = 12.sp, color = fg), modifier = Modifier.clearAndSetSemantics { })
    }
}

/** Slim one-line volume control. [onLive] follows the finger; the value is saved when the finger lifts. */
@Composable
private fun VolumeLine(label: Int, soundName: String, value: Float, onLive: (Float) -> Unit = {}, onCommit: (Float) -> Unit) {
    val c = IwtTheme.colors
    var local by remember(value) { mutableStateOf(value) }
    val title = stringResource(label)
    val desc = stringResource(R.string.sounds_volume_desc, soundName)
    Row(Modifier.fillMaxWidth().padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, color = c.muted))
        Slider(
            value = local,
            onValueChange = { local = it; onLive(it) },
            onValueChangeFinished = { onCommit(local) },
            modifier = Modifier.weight(1f).semantics { contentDescription = desc },
            colors = SliderDefaults.colors(thumbColor = c.red, activeTrackColor = c.red, inactiveTrackColor = c.line2),
        )
    }
}

/** Shown under the voice chips when the phone has no voice for the app language. */
@Composable
private fun VoiceMissingNote(onInstall: () -> Unit) {
    val c = IwtTheme.colors
    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Text(stringResource(R.string.settings_voice_missing), style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, lineHeight = 18.sp, color = c.muted))
        TextButton(
            onClick = onInstall,
            modifier = Modifier.heightIn(min = IwtDimens.minTouch),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 0.dp),
            colors = ButtonDefaults.textButtonColors(contentColor = c.red),
        ) { Text(stringResource(R.string.settings_voice_install), style = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)) }
    }
}

@Preview(name = "Sounds washi", widthDp = 390, heightDp = 1100)
@Composable
private fun SoundsWashi() = IWTTheme(IwtThemeName.WASHI) {
    SoundsKContent(AppSettings(), onSettingsChange = {}, onBack = {}, previewable = WalkVoice.entries.toSet())
}
