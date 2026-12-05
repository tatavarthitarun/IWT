package com.tatav.iwt.ui.k

import com.tatav.iwt.ui.theme.iwtSpacing
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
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
import com.tatav.iwt.BuildConfig
import com.tatav.iwt.R
import com.tatav.iwt.billing.ProPlan
import com.tatav.iwt.billing.manageSubscriptionUrl
import com.tatav.iwt.ClipPreview
import com.tatav.iwt.i18n.AppLanguage
import com.tatav.iwt.sound.AmbientChoice
import com.tatav.iwt.sound.AmbientPlayer
import com.tatav.iwt.sound.MusicChoice
import com.tatav.iwt.workout.VoiceClips
import com.tatav.iwt.workout.WalkVoice
import com.tatav.iwt.ui.theme.IWTTheme
import com.tatav.iwt.ui.theme.IwtCorners
import com.tatav.iwt.ui.theme.IwtDimens
import com.tatav.iwt.ui.theme.IwtPalettes
import com.tatav.iwt.ui.theme.IwtSans
import com.tatav.iwt.ui.theme.IwtSerif
import com.tatav.iwt.ui.theme.IwtTheme
import com.tatav.iwt.ui.theme.IwtThemeName

private const val PLAY_STORE_URL = "https://play.google.com/store/apps/details?id=com.tatav.iwt"

/** What the Settings screen needs to know about IWT Pro. */
data class SettingsProState(
    val isPro: Boolean = false,
    /** Plan the user bought on this phone, null when unknown. */
    val plan: ProPlan? = null,
    /** True when there is a real Play subscription to manage (not lifetime, not Pretend Pro). */
    val canManage: Boolean = false,
    /** Debug builds only. */
    val pretendPro: Boolean = false,
    /** Show the "Privacy choices" row (consent form can be reopened). */
    val privacyOptions: Boolean = false,
)

/** Settings (design K). Every change is saved at once; there is no Save button. */
@Composable
fun SettingsK(
    settings: AppSettings,
    onSettingsChange: (AppSettings) -> Unit,
    onBack: () -> Unit,
    pro: SettingsProState = SettingsProState(),
    onOpenPaywall: () -> Unit = {},
    onPretendProChange: (Boolean) -> Unit = {},
    onPrivacyOptions: () -> Unit = {},
) {
    val context = LocalContext.current
    var language by remember { mutableStateOf(AppLanguage.selected()) }
    var voiceMissing by remember { mutableStateOf(false) }
    // Ask the phone's voice engine if it can speak the app language (result is also logged, tag IwtTts).
    DisposableEffect(language) {
        val engine = AppLanguage.probeVoice(context, AppLanguage.effective(context)) { voiceMissing = it.missing }
        onDispose { engine.shutdown() }
    }
    val preview = remember { ClipPreview(context) }
    DisposableEffect(Unit) { onDispose { preview.stop() } }
    val clipLanguage = VoiceClips.languageFor(AppLanguage.effective(context).tag)
    val previewable = remember(clipLanguage) {
        WalkVoice.entries.filter { v -> preview.available(v, clipLanguage, PREVIEW_CLIP) }.toSet()
    }
    SettingsKContent(
        language = language,
        previewable = previewable,
        onPreviewVoice = { preview.play(it, clipLanguage, PREVIEW_CLIP) },
        onLanguageChange = { language = it; AppLanguage.select(context, it) },
        voiceMissing = voiceMissing,
        onInstallVoice = { installVoice(context) },
        settings = settings,
        versionName = BuildConfig.VERSION_NAME,
        showDeveloper = BuildConfig.DEBUG,
        onSettingsChange = onSettingsChange,
        onBack = onBack,
        onRate = {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PLAY_STORE_URL)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: ActivityNotFoundException) {
            }
        },
        onTestCrash = { throw RuntimeException("Test crash from IWT Settings") },
        pro = pro,
        onOpenPaywall = onOpenPaywall,
        onManageSubscription = {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(manageSubscriptionUrl(context.packageName))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: ActivityNotFoundException) {
            }
        },
        onPretendProChange = onPretendProChange,
        onPrivacyOptions = onPrivacyOptions,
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
fun SettingsKContent(
    settings: AppSettings,
    versionName: String,
    showDeveloper: Boolean,
    onSettingsChange: (AppSettings) -> Unit,
    onBack: () -> Unit,
    onRate: () -> Unit,
    onTestCrash: () -> Unit,
    language: AppLanguage = AppLanguage.SYSTEM,
    onLanguageChange: (AppLanguage) -> Unit = {},
    voiceMissing: Boolean = false,
    /** Recorded voices that have a clip to preview in the current language. */
    previewable: Set<WalkVoice> = emptySet(),
    onPreviewVoice: (WalkVoice) -> Unit = {},
    onInstallVoice: () -> Unit = {},
    pro: SettingsProState = SettingsProState(),
    onOpenPaywall: () -> Unit = {},
    onManageSubscription: () -> Unit = {},
    onPretendProChange: (Boolean) -> Unit = {},
    onPrivacyOptions: () -> Unit = {},
) {
    val c = IwtTheme.colors
    var languageDialog by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().background(c.background).statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(bottom = 28.dp),
    ) {
        Row(Modifier.padding(start = 12.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            BackArrow(onBack)
            Spacer(Modifier.width(6.dp))
            Text(
                stringResource(R.string.settings_title),
                style = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 26.sp, color = c.ink),
                modifier = Modifier.semantics { heading() },
            )
        }
        Column(Modifier.padding(horizontal = IwtDimens.screenPadding)) {
            Head(R.string.settings_head_walk)
            Row(Modifier.fillMaxWidth().padding(top = 13.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.settings_session_length), style = TextStyle(fontFamily = IwtSans, fontSize = 16.sp, color = c.ink))
                Text(
                    stringResource(R.string.settings_session_minutes, settings.workoutDuration),
                    style = TextStyle(fontFamily = IwtSerif, fontSize = 18.sp, color = c.ink),
                )
            }
            Text(stringResource(R.string.settings_session_recommended), style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, color = c.muted), modifier = Modifier.padding(top = 2.dp, bottom = 10.dp))
            DurationPicker(settings.workoutDuration) { onSettingsChange(settings.copy(workoutDuration = it)) }
            Spacer(Modifier.height(4.dp))
            SwitchRow(R.string.settings_warm_up, R.string.settings_warm_up_sub, settings.includeWarmUp) { onSettingsChange(settings.copy(includeWarmUp = it)) }
            SwitchRow(R.string.settings_cool_down, R.string.settings_cool_down_sub, settings.includeCoolDown) { onSettingsChange(settings.copy(includeCoolDown = it)) }

            Head(R.string.settings_head_cues)
            SwitchRow(R.string.settings_voice, R.string.settings_voice_sub, settings.voiceEnabled) { onSettingsChange(settings.copy(voiceEnabled = it)) }
            if (settings.voiceEnabled) {
                WalkVoicePicker(settings.walkVoice, previewable, onPreviewVoice) { onSettingsChange(settings.copy(walkVoice = it)) }
                // "Voice not installed" is about the phone's own voice only.
                if (voiceMissing && settings.walkVoice == WalkVoice.PHONE) VoiceMissingNote(onInstallVoice)
                SwitchRow(R.string.settings_halfway, R.string.settings_halfway_sub, settings.halfwayCall) { onSettingsChange(settings.copy(halfwayCall = it)) }
                SwitchRow(R.string.settings_countdown, R.string.settings_countdown_sub, settings.finalCountdown) { onSettingsChange(settings.copy(finalCountdown = it)) }
                SwitchRow(R.string.settings_encourage, R.string.settings_encourage_sub, settings.encouragement) { onSettingsChange(settings.copy(encouragement = it)) }
            }
            SwitchRow(R.string.settings_vibration, R.string.settings_vibration_sub, settings.hapticEnabled) { onSettingsChange(settings.copy(hapticEnabled = it)) }

            Head(R.string.settings_head_sounds)
            Text(stringResource(R.string.settings_sounds_note), style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, lineHeight = 18.sp, color = c.muted), modifier = Modifier.padding(top = 4.dp))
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

            Head(R.string.settings_pro_row)
            if (pro.isPro) {
                InfoRow(
                    stringResource(R.string.settings_pro_row),
                    null,
                    stringResource(when (pro.plan) {
                        ProPlan.YEARLY -> R.string.settings_pro_active_yearly
                        ProPlan.MONTHLY -> R.string.settings_pro_active_monthly
                        ProPlan.LIFETIME -> R.string.settings_pro_active_lifetime
                        null -> R.string.settings_pro_active
                    }),
                )
                if (pro.canManage) {
                    InfoRow(stringResource(R.string.settings_pro_manage), stringResource(R.string.settings_pro_manage_sub), null, onClick = onManageSubscription, chevron = true)
                }
            } else {
                InfoRow(stringResource(R.string.settings_pro_get), stringResource(R.string.settings_pro_get_sub), null, onClick = onOpenPaywall, chevron = true)
            }

            Head(R.string.settings_head_look)
            InfoRow(
                stringResource(R.string.settings_language),
                null,
                language.nativeName ?: stringResource(R.string.settings_language_system),
                onClick = { languageDialog = true },
                chevron = true,
            )
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IwtThemeName.entries.forEach { name ->
                    ThemeTile(name, selected = settings.themeName == name, modifier = Modifier.weight(1f)) {
                        when (themeTapResult(name, pro.isPro)) {
                            ThemeTapResult.APPLY -> onSettingsChange(settings.copy(themeName = name))
                            ThemeTapResult.OPEN_PAYWALL -> onOpenPaywall()
                        }
                    }
                }
            }

            Head(R.string.settings_head_about)
            InfoRow(stringResource(R.string.settings_version), null, versionName)
            InfoRow(stringResource(R.string.settings_privacy), stringResource(R.string.settings_privacy_sub), null)
            if (pro.privacyOptions) {
                InfoRow(stringResource(R.string.settings_privacy_choices), stringResource(R.string.settings_privacy_choices_sub), null, onClick = onPrivacyOptions, chevron = true)
            }
            InfoRow(stringResource(R.string.settings_rate), stringResource(R.string.settings_rate_sub), null, onClick = onRate, chevron = true)

            if (showDeveloper) {
                Head(R.string.settings_dev_title)
                SwitchRow(R.string.settings_dev_pretend, R.string.settings_dev_pretend_sub, pro.pretendPro, onPretendProChange)
                Box(
                    Modifier.padding(top = 10.dp).fillMaxWidth().height(IwtDimens.secondaryButtonHeight).clip(IwtCorners.button)
                        .border(1.5.dp, c.red, IwtCorners.button)
                        .clickable(role = Role.Button, onClick = onTestCrash),
                    contentAlignment = Alignment.Center,
                ) { Text(stringResource(R.string.settings_dev_crash), style = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = c.red)) }
                Text(stringResource(R.string.settings_dev_crash_sub), style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, color = c.muted), modifier = Modifier.padding(top = 6.dp))
            }
        }
    }

    if (languageDialog) {
        AlertDialog(
            onDismissRequest = { languageDialog = false },
            containerColor = c.background,
            titleContentColor = c.ink,
            textContentColor = c.ink,
            title = { Text(stringResource(R.string.settings_language), style = TextStyle(fontFamily = IwtSerif, fontSize = 20.sp)) },
            text = {
                Column {
                    AppLanguage.entries.forEach { option ->
                        val label = option.nativeName ?: stringResource(R.string.settings_language_system)
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = IwtDimens.minTouch)
                                .selectable(selected = option == language, role = Role.RadioButton, onClick = {
                                    languageDialog = false
                                    if (option != language) onLanguageChange(option)
                                })
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            RadioButton(
                                selected = option == language,
                                onClick = null,
                                colors = RadioButtonDefaults.colors(selectedColor = c.red, unselectedColor = c.muted),
                            )
                            Text(label, style = TextStyle(fontFamily = IwtSans, fontSize = 17.sp, color = c.ink))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { languageDialog = false },
                    modifier = Modifier.heightIn(min = IwtDimens.minTouch),
                    colors = ButtonDefaults.textButtonColors(contentColor = c.ink),
                ) { Text(stringResource(R.string.settings_cancel), style = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)) }
            },
        )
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

@Composable
private fun Head(res: Int) {
    Text(
        stringResource(res),
        style = TextStyle(fontFamily = IwtSans, fontSize = 12.sp, letterSpacing = iwtSpacing(2.sp), color = IwtTheme.colors.muted),
        modifier = Modifier.padding(top = 22.dp).semantics { heading() },
    )
}

@Composable
internal fun SwitchRow(label: Int, sub: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = IwtTheme.colors
    val title = stringResource(label)
    Column {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp)
                .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
                .semantics(mergeDescendants = true) { contentDescription = title }
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = TextStyle(fontFamily = IwtSans, fontSize = 16.sp, color = c.ink))
                Text(stringResource(sub), style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, lineHeight = 18.sp, color = c.muted), modifier = Modifier.padding(top = 2.dp))
            }
            Switch(
                checked = checked,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = c.onRed, checkedTrackColor = c.red, checkedBorderColor = c.red,
                    uncheckedThumbColor = c.muted, uncheckedTrackColor = c.background, uncheckedBorderColor = c.line2,
                ),
            )
        }
        Hairline()
    }
}

@Composable
private fun InfoRow(label: String, sub: String?, value: String?, onClick: (() -> Unit)? = null, chevron: Boolean = false) {
    val c = IwtTheme.colors
    val click = if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier
    Column {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).then(click).padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(label, style = TextStyle(fontFamily = IwtSans, fontSize = 16.sp, color = c.ink))
                if (sub != null) Text(sub, style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, lineHeight = 18.sp, color = c.muted), modifier = Modifier.padding(top = 2.dp))
            }
            if (value != null) Text(value, style = TextStyle(fontFamily = IwtSans, fontSize = 15.sp, color = c.muted))
            if (chevron) Text("›", style = TextStyle(fontSize = 22.sp, color = c.muted), modifier = Modifier.clearAndSetSemantics { })
        }
        Hairline()
    }
}

@Composable
private fun ThemeTile(name: IwtThemeName, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = IwtTheme.colors
    val p = IwtPalettes.of(name)
    val label = stringResource(
        when (name) {
            IwtThemeName.WASHI -> R.string.settings_theme_washi
            IwtThemeName.URUSHI -> R.string.settings_theme_urushi
            IwtThemeName.SAKURA -> R.string.settings_theme_sakura
        },
    )
    val plainName = label.substringBefore(' ')
    val desc = stringResource(if (name.isPro) R.string.settings_theme_desc_pro else R.string.settings_theme_desc, plainName)
    Column(
        modifier.heightIn(min = IwtDimens.minTouch)
            .semantics(mergeDescendants = true) { contentDescription = desc }
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            Modifier.fillMaxWidth().height(74.dp)
                .background(p.background, IwtCorners.button)
                .border(if (selected) 2.dp else 1.dp, if (selected) c.ink else c.line2, IwtCorners.button),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(26.dp).background(p.red, androidx.compose.foundation.shape.CircleShape))
            if (name.isPro) {
                Box(
                    Modifier.align(Alignment.TopEnd).padding(5.dp)
                        .border(1.dp, p.goldLine, IwtCorners.tag).padding(horizontal = 5.dp, vertical = 1.dp),
                ) {
                    Text(stringResource(R.string.settings_theme_pro), style = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.Bold, fontSize = 10.sp, letterSpacing = iwtSpacing(1.sp), color = p.gold))
                }
            }
        }
        Text(label, style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, color = c.ink))
    }
}

private val previewSettings = AppSettings(workoutDuration = 30, includeWarmUp = true, includeCoolDown = false)

@Preview(name = "Settings washi", widthDp = 390, heightDp = 1100)
@Composable
private fun SettingsWashi() = IWTTheme(IwtThemeName.WASHI) {
    SettingsKContent(previewSettings, versionName = "3.1.0", showDeveloper = true, onSettingsChange = {}, onBack = {}, onRate = {}, onTestCrash = {})
}

@Preview(name = "Settings urushi", widthDp = 390, heightDp = 1100)
@Composable
private fun SettingsUrushi() = IWTTheme(IwtThemeName.URUSHI) {
    SettingsKContent(previewSettings.copy(themeName = IwtThemeName.URUSHI), pro = SettingsProState(isPro = true, plan = ProPlan.YEARLY, canManage = true), versionName = "3.1.0", showDeveloper = false, onSettingsChange = {}, onBack = {}, onRate = {}, onTestCrash = {})
}
