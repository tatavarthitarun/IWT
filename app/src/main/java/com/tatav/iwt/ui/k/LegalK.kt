package com.tatav.iwt.ui.k

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.annotation.StringRes
import com.tatav.iwt.R
import com.tatav.iwt.ui.theme.IWTTheme
import com.tatav.iwt.ui.theme.IwtDimens
import com.tatav.iwt.ui.theme.IwtSans
import com.tatav.iwt.ui.theme.IwtSerif
import com.tatav.iwt.ui.theme.IwtTheme
import com.tatav.iwt.ui.theme.IwtThemeName

/** One heading plus its paragraph. [withContact] fills the contact e-mail into the body (%1$s). */
data class LegalSection(@StringRes val heading: Int, @StringRes val body: Int, val withContact: Boolean = false)

/** The two legal pages: title, the short "this page is in English" note, and the sections in order. */
enum class LegalPage(@StringRes val title: Int, @StringRes val note: Int, val sections: List<LegalSection>) {
    PRIVACY(
        R.string.settings_privacy_policy, R.string.legal_note_privacy,
        listOf(
            LegalSection(R.string.legal_p_h_intro, R.string.legal_p_b_intro),
            LegalSection(R.string.legal_p_h_phone, R.string.legal_p_b_phone),
            LegalSection(R.string.legal_p_h_backup, R.string.legal_p_b_backup),
            LegalSection(R.string.legal_p_h_firebase, R.string.legal_p_b_firebase),
            LegalSection(R.string.legal_p_h_ads, R.string.legal_p_b_ads),
            LegalSection(R.string.legal_p_h_purchases, R.string.legal_p_b_purchases),
            LegalSection(R.string.legal_p_h_sound, R.string.legal_p_b_sound),
            LegalSection(R.string.legal_p_h_children, R.string.legal_p_b_children),
            LegalSection(R.string.legal_p_h_choices, R.string.legal_p_b_choices),
            LegalSection(R.string.legal_p_h_changes, R.string.legal_p_b_changes),
            LegalSection(R.string.legal_h_contact, R.string.legal_b_contact, withContact = true),
        ),
    ),
    TERMS(
        R.string.settings_terms, R.string.legal_note_terms,
        listOf(
            LegalSection(R.string.legal_t_h_using, R.string.legal_t_b_using),
            LegalSection(R.string.legal_t_h_medical, R.string.legal_t_b_medical),
            LegalSection(R.string.legal_t_h_safety, R.string.legal_t_b_safety),
            LegalSection(R.string.legal_t_h_pro, R.string.legal_t_b_pro),
            LegalSection(R.string.legal_t_h_asis, R.string.legal_t_b_asis),
            LegalSection(R.string.legal_t_h_ownership, R.string.legal_t_b_ownership),
            LegalSection(R.string.legal_t_h_changes, R.string.legal_t_b_changes),
            LegalSection(R.string.legal_t_h_law, R.string.legal_t_b_law),
            LegalSection(R.string.legal_h_contact, R.string.legal_b_contact, withContact = true),
        ),
    ),
}

/** Privacy policy / Terms of use: a plain scrolling page with a back arrow (design K). */
@Composable
fun LegalK(page: LegalPage, onBack: () -> Unit) {
    val c = IwtTheme.colors
    val note = stringResource(page.note)
    Column(
        Modifier.fillMaxSize().background(c.background).statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(bottom = 28.dp),
    ) {
        Row(Modifier.padding(start = 12.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            BackArrow(onBack)
            Spacer(Modifier.width(6.dp))
            Text(
                stringResource(page.title),
                style = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 26.sp, color = c.ink),
                modifier = Modifier.semantics { heading() },
            )
        }
        Column(Modifier.padding(horizontal = IwtDimens.screenPadding)) {
            Text(
                stringResource(R.string.legal_updated),
                style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, color = c.muted),
                modifier = Modifier.padding(top = 6.dp),
            )
            // Translated pages say, in the reader's language, that the text below is in English.
            if (note.isNotBlank()) {
                Text(note, style = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 22.sp, color = c.ink), modifier = Modifier.padding(top = 10.dp))
            }
            Hairline(Modifier.padding(top = 14.dp))
            val email = stringResource(R.string.legal_contact_email)
            page.sections.forEach { s ->
                Text(
                    stringResource(s.heading),
                    style = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 18.sp, color = c.ink),
                    modifier = Modifier.padding(top = 20.dp).semantics { heading() },
                )
                Text(
                    if (s.withContact) stringResource(s.body, email) else stringResource(s.body),
                    style = TextStyle(fontFamily = IwtSans, fontSize = 15.sp, lineHeight = 22.sp, color = c.ink),
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Preview(name = "Privacy washi", widthDp = 390, heightDp = 1400)
@Composable
private fun PrivacyPreview() = IWTTheme(IwtThemeName.WASHI) { LegalK(LegalPage.PRIVACY) {} }

@Preview(name = "Terms urushi", widthDp = 390, heightDp = 1200)
@Composable
private fun TermsPreview() = IWTTheme(IwtThemeName.URUSHI) { LegalK(LegalPage.TERMS) {} }
