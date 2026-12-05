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
    onOpenSounds: () -> Unit = {},
    onOpenPlans: () -> Unit = {},
    onOpenPrivacy: () -> Unit = {},
    onOpenTerms: () -> Unit = {},
    /** Resets the app tour and goes back Home so it starts. */
    onShowTour: () -> Unit = {},
) {
    val context = LocalContext.current
    var language by remember { mutableStateOf(AppLanguage.selected()) }
    SettingsKContent(
        language = language,
        onLanguageChange = { language = it; AppLanguage.select(context, it) },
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
        onOpenSounds = onOpenSounds,
        onOpenPlans = onOpenPlans,
        onOpenPrivacy = onOpenPrivacy,
        onOpenTerms = onOpenTerms,
        onShowTour = onShowTour,
    )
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
    pro: SettingsProState = SettingsProState(),
    onOpenPaywall: () -> Unit = {},
    onManageSubscription: () -> Unit = {},
    onPretendProChange: (Boolean) -> Unit = {},
    onPrivacyOptions: () -> Unit = {},
    onOpenSounds: () -> Unit = {},
    onOpenPlans: () -> Unit = {},
    onOpenPrivacy: () -> Unit = {},
    onOpenTerms: () -> Unit = {},
    onShowTour: () -> Unit = {},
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
            if (pro.isPro) {
                Head(R.string.settings_pro_row, top = 14.dp)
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
                ProCard(onOpenPaywall)
            }

            Head(R.string.settings_language)
            InfoRow(
                stringResource(R.string.settings_language),
                null,
                language.nativeName ?: stringResource(R.string.settings_language_system),
                onClick = { languageDialog = true },
                chevron = true,
            )

            Head(R.string.settings_head_cues)
            val on = stringResource(R.string.settings_on)
            val off = stringResource(R.string.settings_off)
            val voiceName = if (!settings.voiceEnabled) off else stringResource(when (settings.walkVoice) {
                WalkVoice.PUCK -> R.string.settings_walk_voice_puck
                WalkVoice.SULAFAT -> R.string.settings_walk_voice_sulafat
                WalkVoice.PHONE -> R.string.settings_walk_voice_phone
            })
            InfoRow(
                stringResource(R.string.settings_sounds_title),
                stringResource(R.string.settings_sounds_summary, voiceName, if (settings.ambientEnabled) on else off, if (settings.musicEnabled) on else off),
                null,
                onClick = onOpenSounds,
                chevron = true,
            )
            SwitchRow(R.string.settings_vibration, R.string.settings_vibration_sub, settings.hapticEnabled) { onSettingsChange(settings.copy(hapticEnabled = it)) }

            Head(R.string.settings_head_walk)
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.settings_session_length), style = TextStyle(fontFamily = IwtSans, fontSize = 16.sp, color = c.ink))
                Text(
                    stringResource(R.string.settings_session_minutes, settings.workoutDuration),
                    style = TextStyle(fontFamily = IwtSerif, fontSize = 18.sp, color = c.ink),
                )
            }
            Text(stringResource(R.string.settings_session_recommended), style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, color = c.muted), modifier = Modifier.padding(top = 2.dp, bottom = 8.dp))
            DurationPicker(settings.workoutDuration, onSelect = { onSettingsChange(settings.copy(workoutDuration = it)) })
            Spacer(Modifier.height(4.dp))
            SwitchRow(R.string.settings_warm_up, R.string.settings_warm_up_sub, settings.includeWarmUp) { onSettingsChange(settings.copy(includeWarmUp = it)) }
            SwitchRow(R.string.settings_cool_down, R.string.settings_cool_down_sub, settings.includeCoolDown) { onSettingsChange(settings.copy(includeCoolDown = it)) }
            InfoRow(
                stringResource(R.string.home_plans_title),
                stringResource(R.string.home_plans_sub),
                null,
                onClick = if (pro.isPro) onOpenPlans else onOpenPaywall,
                chevron = pro.isPro,
                proTag = !pro.isPro,
            )

            Head(R.string.settings_head_look)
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
            InfoRow(stringResource(R.string.settings_privacy_policy), null, null, onClick = onOpenPrivacy, chevron = true)
            InfoRow(stringResource(R.string.settings_terms), null, null, onClick = onOpenTerms, chevron = true)
            if (pro.privacyOptions) {
                InfoRow(stringResource(R.string.settings_privacy_choices), stringResource(R.string.settings_privacy_choices_sub), null, onClick = onPrivacyOptions, chevron = true)
            }
            InfoRow(stringResource(R.string.settings_rate), stringResource(R.string.settings_rate_sub), null, onClick = onRate, chevron = true)
            InfoRow(stringResource(R.string.tour_again), null, null, onClick = onShowTour, chevron = true)
            InfoRow(stringResource(R.string.settings_version), null, versionName)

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

@Composable
internal fun Head(res: Int, top: androidx.compose.ui.unit.Dp = 22.dp) {
    Text(
        stringResource(res).uppercase(),
        style = TextStyle(fontFamily = IwtSans, fontSize = 12.sp, letterSpacing = iwtSpacing(2.sp), color = IwtTheme.colors.muted),
        modifier = Modifier.padding(top = top).semantics { heading() },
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
internal fun InfoRow(label: String, sub: String?, value: String?, onClick: (() -> Unit)? = null, chevron: Boolean = false, proTag: Boolean = false) {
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
            if (proTag) ProTag()
            if (value != null) Text(value, style = TextStyle(fontFamily = IwtSans, fontSize = 15.sp, color = c.muted))
            if (chevron) Text("›", style = TextStyle(fontSize = 22.sp, color = c.muted), modifier = Modifier.clearAndSetSemantics { })
        }
        Hairline()
    }
}

/** Free users: the dark IWT Pro card from the mockup, one tap to the paywall. */
@Composable
private fun ProCard(onClick: () -> Unit) {
    val gold = IwtPalettes.of(IwtThemeName.URUSHI).gold
    val bg = IwtPalettes.of(IwtThemeName.URUSHI).background
    val ink = IwtPalettes.of(IwtThemeName.URUSHI).ink
    val muted = IwtPalettes.of(IwtThemeName.URUSHI).muted
    Row(
        Modifier.padding(top = 12.dp).fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp)).background(bg)
            .clickable(role = Role.Button, onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(40.dp).border(1.dp, gold, IwtCorners.tag), contentAlignment = Alignment.Center) {
            Text("\u6b69", style = TextStyle(fontFamily = IwtSerif, fontSize = 20.sp, color = gold), modifier = Modifier.clearAndSetSemantics { })
        }
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.settings_pro_row), style = TextStyle(fontFamily = IwtSerif, fontSize = 18.sp, color = ink))
            Text(stringResource(R.string.settings_pro_card_sub), style = TextStyle(fontFamily = IwtSans, fontSize = 14.sp, lineHeight = 20.sp, color = muted))
        }
        Text("\u203a", style = TextStyle(fontSize = 22.sp, color = gold), modifier = Modifier.clearAndSetSemantics { })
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
