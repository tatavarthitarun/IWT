package com.tatav.iwt.ui.k

/** The three seals on the Sounds page. */
enum class SoundSeal(val kanji: String) { VOICE("声"), AMBIENT("環"), MUSIC("楽") }

/** What a seal tap should do. */
sealed interface SealAction {
    /** Show this seal's panel. */
    data class Select(val seal: SoundSeal) : SealAction

    /** Turn this seal's sound on or off. */
    data class Toggle(val seal: SoundSeal) : SealAction
}

/** Tap on an unselected seal selects it; tap on the already selected seal toggles it. */
fun sealTap(selected: SoundSeal, tapped: SoundSeal): SealAction =
    if (tapped == selected) SealAction.Toggle(tapped) else SealAction.Select(tapped)

/** Long-press (and the accessibility action) always toggles, and never needs a prior selection. */
fun sealLongPress(tapped: SoundSeal): SealAction = SealAction.Toggle(tapped)
