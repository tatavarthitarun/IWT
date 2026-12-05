package com.tatav.iwt.ui.k

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tatav.iwt.R
import com.tatav.iwt.WorkoutViewModel
import com.tatav.iwt.ui.theme.IWTTheme
import com.tatav.iwt.ui.theme.IwtCorners
import com.tatav.iwt.ui.theme.IwtDimens
import com.tatav.iwt.ui.theme.IwtSans
import com.tatav.iwt.ui.theme.IwtSerif
import com.tatav.iwt.ui.theme.IwtTheme
import com.tatav.iwt.ui.theme.IwtThemeName
import com.tatav.iwt.ui.theme.iwtSpacing
import com.tatav.iwt.workout.IntervalPreset
import com.tatav.iwt.workout.IntervalPresets

/** Your own intervals (Pro): list of saved presets and an editor. Wired to the view model. */
@Composable
fun PresetsK(viewModel: WorkoutViewModel, onBack: () -> Unit) {
    val presets by viewModel.presets.collectAsState()
    PresetsKContent(
        presets = presets,
        onSave = viewModel::savePreset,
        onDelete = viewModel::deletePreset,
        newId = viewModel::newPresetId,
        onBack = onBack,
    )
}

@Composable
fun PresetsKContent(
    presets: List<IntervalPreset>,
    onSave: (IntervalPreset) -> Boolean,
    onDelete: (String) -> Unit,
    newId: () -> String,
    onBack: () -> Unit,
    /** Start in the editor (previews, screenshots). */
    startEditing: IntervalPreset? = null,
) {
    val c = IwtTheme.colors
    var editing by remember { mutableStateOf(startEditing) }
    var isNew by remember { mutableStateOf(startEditing != null) }
    // Back from the editor returns to the list; back from the list leaves the screen.
    BackHandler(enabled = editing != null) { editing = null }

    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding().navigationBarsPadding().imePadding()) {
        Row(Modifier.padding(start = 12.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            BackArrow(onBack = { if (editing != null) editing = null else onBack() })
            Spacer(Modifier.width(6.dp))
            Text(
                stringResource(if (editing == null) R.string.presets_title else if (isNew) R.string.presets_new_title else R.string.presets_edit_title),
                style = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 26.sp, color = c.ink),
                modifier = Modifier.semantics { heading() },
            )
        }
        val current = editing
        if (current == null) {
            PresetList(
                presets,
                onNew = { editing = IntervalPreset(newId(), "", 3, 3, 30); isNew = true },
                onEdit = { editing = it; isNew = false },
            )
        } else {
            PresetEditor(
                initial = current,
                isNew = isNew,
                onSave = { if (onSave(it)) editing = null },
                onDelete = { onDelete(current.id); editing = null },
                onCancel = { editing = null },
            )
        }
    }
}

@Composable
private fun PresetList(presets: List<IntervalPreset>, onNew: () -> Unit, onEdit: (IntervalPreset) -> Unit) {
    val c = IwtTheme.colors
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = IwtDimens.screenPadding).padding(top = 8.dp, bottom = 28.dp)) {
        Text(stringResource(R.string.presets_intro), style = TextStyle(fontFamily = IwtSans, fontSize = 15.sp, lineHeight = 22.sp, color = c.muted), modifier = Modifier.padding(bottom = 16.dp))
        Hairline()
        if (presets.isEmpty()) {
            Text(stringResource(R.string.presets_empty), style = TextStyle(fontFamily = IwtSans, fontSize = 15.sp, lineHeight = 22.sp, color = c.ink), modifier = Modifier.padding(vertical = 20.dp))
            Hairline()
        }
        presets.forEach { p ->
            val summary = stringResource(R.string.presets_summary, p.slowMin, p.fastMin, p.rounds, p.totalMin)
            val desc = stringResource(R.string.presets_row_desc, p.name, summary)
            Row(
                Modifier.fillMaxWidth().heightIn(min = 68.dp)
                    .semantics(mergeDescendants = true) { contentDescription = desc }
                    .clickable(role = Role.Button) { onEdit(p) }.padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(p.name, style = TextStyle(fontFamily = IwtSerif, fontSize = 19.sp, color = c.ink))
                    Text(summary, style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, color = c.muted), modifier = Modifier.padding(top = 2.dp))
                }
                Text("›", style = TextStyle(fontSize = 22.sp, color = c.muted))
            }
            Hairline()
        }
        Spacer(Modifier.height(20.dp))
        if (presets.size >= IntervalPresets.MAX_PRESETS) {
            Text(stringResource(R.string.presets_limit, IntervalPresets.MAX_PRESETS), style = TextStyle(fontFamily = IwtSans, fontSize = 14.sp, lineHeight = 20.sp, color = c.muted))
        } else {
            OutlineAction(stringResource(R.string.presets_new), onNew)
        }
    }
}

@Composable
private fun PresetEditor(initial: IntervalPreset, isNew: Boolean, onSave: (IntervalPreset) -> Unit, onDelete: () -> Unit, onCancel: () -> Unit) {
    val c = IwtTheme.colors
    var name by rememberSaveable { mutableStateOf(initial.name) }
    var slow by rememberSaveable { mutableStateOf(initial.slowMin) }
    var fast by rememberSaveable { mutableStateOf(initial.fastMin) }
    var total by rememberSaveable { mutableStateOf(initial.totalMin) }
    var warm by rememberSaveable { mutableStateOf(initial.warmUp) }
    var cool by rememberSaveable { mutableStateOf(initial.coolDown) }
    var confirmDelete by remember { mutableStateOf(false) }
    val draft = IntervalPreset(initial.id, name, slow, fast, total, warm, cool)
    val valid = IntervalPresets.isValidName(name)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = IwtDimens.screenPadding).padding(top = 8.dp, bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(R.string.presets_name).uppercase(), style = TextStyle(fontFamily = IwtSans, fontSize = 12.sp, letterSpacing = iwtSpacing(2.sp), color = c.muted), modifier = Modifier.padding(top = 8.dp))
        val nameDesc = stringResource(R.string.presets_name)
        BasicTextField(
            value = name,
            onValueChange = { name = it.take(IntervalPresets.MAX_NAME) },
            singleLine = true,
            textStyle = TextStyle(fontFamily = IwtSans, fontSize = 18.sp, color = c.ink),
            cursorBrush = SolidColor(c.red),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = nameDesc },
            decorationBox = { inner ->
                Box(Modifier.fillMaxWidth().heightIn(min = 56.dp).border(1.dp, c.line2, IwtCorners.button).padding(horizontal = 14.dp), contentAlignment = Alignment.CenterStart) {
                    if (name.isEmpty()) Text(stringResource(R.string.presets_name_hint), style = TextStyle(fontFamily = IwtSans, fontSize = 18.sp, color = c.muted))
                    inner()
                }
            },
        )
        Spacer(Modifier.height(8.dp))
        Hairline()
        Stepper(stringResource(R.string.presets_slow), stringResource(R.string.presets_value_min, slow), slow > IntervalPresets.MIN_PART, slow < IntervalPresets.MAX_PART, { slow -= 1 }, { slow += 1 })
        Stepper(stringResource(R.string.presets_fast), stringResource(R.string.presets_value_min, fast), fast > IntervalPresets.MIN_PART, fast < IntervalPresets.MAX_PART, { fast -= 1 }, { fast += 1 })
        Stepper(stringResource(R.string.presets_total), stringResource(R.string.presets_value_min, total), total > IntervalPresets.MIN_TOTAL, total < IntervalPresets.MAX_TOTAL, { total -= IntervalPresets.TOTAL_STEP }, { total += IntervalPresets.TOTAL_STEP })
        SwitchRow(R.string.settings_warm_up, R.string.settings_warm_up_sub, warm) { warm = it }
        SwitchRow(R.string.settings_cool_down, R.string.settings_cool_down_sub, cool) { cool = it }
        Text(
            stringResource(R.string.presets_summary, slow, fast, draft.rounds, total),
            style = TextStyle(fontFamily = IwtSerif, fontSize = 17.sp, color = c.ink, textAlign = TextAlign.Center),
            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
        )
        Box(
            Modifier.fillMaxWidth().height(IwtDimens.primaryButtonHeight).alpha(if (valid) 1f else 0.4f).clip(IwtCorners.button).background(c.red)
                .clickable(enabled = valid, role = Role.Button) { onSave(draft) },
            contentAlignment = Alignment.Center,
        ) { Text(stringResource(R.string.presets_save), style = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, color = c.onRed)) }
        if (!valid) Text(stringResource(R.string.presets_name_needed), style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, color = c.muted, textAlign = TextAlign.Center), modifier = Modifier.fillMaxWidth())
        OutlineAction(stringResource(R.string.presets_cancel), onCancel)
        if (!isNew) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TextButton(onClick = { confirmDelete = true }, modifier = Modifier.heightIn(min = IwtDimens.minTouch), colors = ButtonDefaults.textButtonColors(contentColor = c.red)) {
                    Text(stringResource(R.string.presets_delete), style = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.SemiBold, fontSize = 16.sp))
                }
            }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = c.background, titleContentColor = c.ink, textContentColor = c.ink,
            title = { Text(stringResource(R.string.presets_delete_title, initial.name), style = TextStyle(fontFamily = IwtSerif, fontSize = 20.sp)) },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }, modifier = Modifier.heightIn(min = IwtDimens.minTouch), colors = ButtonDefaults.textButtonColors(contentColor = c.red)) {
                    Text(stringResource(R.string.presets_delete), style = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.SemiBold, fontSize = 15.sp))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }, modifier = Modifier.heightIn(min = IwtDimens.minTouch), colors = ButtonDefaults.textButtonColors(contentColor = c.ink)) {
                    Text(stringResource(R.string.presets_cancel), style = TextStyle(fontFamily = IwtSans, fontSize = 15.sp))
                }
            },
        )
    }
}

/** Label on the left, "−  value  +" on the right. Buttons are 48 dp. */
@Composable
private fun Stepper(label: String, valueText: String, canDec: Boolean, canInc: Boolean, onDec: () -> Unit, onInc: () -> Unit) {
    val c = IwtTheme.colors
    val dec = stringResource(R.string.presets_dec_desc, label)
    val inc = stringResource(R.string.presets_inc_desc, label)
    Column {
        Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = TextStyle(fontFamily = IwtSans, fontSize = 16.sp, color = c.ink), modifier = Modifier.weight(1f))
            StepButton("−", dec, canDec, onDec)
            Text(
                valueText,
                style = TextStyle(fontFamily = IwtSerif, fontSize = 20.sp, color = c.ink, textAlign = TextAlign.Center),
                modifier = Modifier.width(84.dp).semantics { contentDescription = "$label $valueText" },
            )
            StepButton("+", inc, canInc, onInc)
        }
        Hairline()
    }
}

@Composable
private fun StepButton(symbol: String, desc: String, enabled: Boolean, onClick: () -> Unit) {
    val c = IwtTheme.colors
    Box(
        Modifier.size(48.dp).clip(IwtCorners.button).border(1.dp, if (enabled) c.ink else c.line, IwtCorners.button).alpha(if (enabled) 1f else 0.35f)
            .semantics { contentDescription = desc }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(symbol, style = TextStyle(fontFamily = IwtSans, fontSize = 24.sp, color = c.ink)) }
}

@Composable
internal fun OutlineAction(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = IwtTheme.colors
    Box(
        modifier.fillMaxWidth().height(IwtDimens.secondaryButtonHeight).clip(IwtCorners.button).border(1.5.dp, c.ink, IwtCorners.button)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(label, style = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = c.ink)) }
}

private val previewPresets = listOf(
    IntervalPreset("p1", "Morning", 3, 3, 30),
    IntervalPreset("p2", "Knee-friendly", 4, 1, 20, warmUp = true),
)

@Preview(name = "Presets list", widthDp = 390, heightDp = 800)
@Composable
private fun PresetsListPreview() = IWTTheme(IwtThemeName.WASHI) { PresetsKContent(previewPresets, { true }, {}, { "p3" }, {}) }

@Preview(name = "Preset editor", widthDp = 390, heightDp = 900)
@Composable
private fun PresetEditorPreview() = IWTTheme(IwtThemeName.WASHI) { PresetsKContent(previewPresets, { true }, {}, { "p3" }, {}, startEditing = previewPresets[1]) }
