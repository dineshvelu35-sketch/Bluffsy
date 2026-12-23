# Bluffsy

Bluff smart. Trust no one.

A pass-the-phone party game for 3 to 20 players. Everyone gets the same secret word except the impostor, who has to bluff. Give clues, talk it out, vote. Fully offline.

- Kotlin + Jetpack Compose (Material3, activity-compose, core-ktx, coroutines). No INTERNET permission.
- Modes: Classic, Undercover, Double trouble, Question time, Chaos. Difficulty Easy, Medium, Hard.
- 17 categories, 356 words (`data/Words.kt`), plus custom word lists.
- Signature interaction: hold the folded paper chit to peek, let go and it folds back.
- Scoreboard, history, result picture card for WhatsApp, optional 7 pm "Tonight's pick" nudge.

## Build

CI (`.github/workflows/android.yml`) runs unit tests, builds the debug APK and an unsigned release bundle, then walks every feature on an offline emulator (`tools/emulator_tour.py`). APK, logs and screenshots land on the `builds` branch.

`tools/make_assets.py` regenerates the mascot, launcher icons and sounds from `docs/brand/bluffsy-logo.png`.
