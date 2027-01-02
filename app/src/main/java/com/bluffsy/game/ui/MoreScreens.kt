package com.bluffsy.game.ui

import android.app.Activity
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bluffsy.game.BuildConfig
import com.bluffsy.game.R
import com.bluffsy.game.data.Mode
import com.bluffsy.game.util.Links
import com.bluffsy.game.util.Share
import java.text.DateFormat
import java.util.Date

@Composable
private fun Page(title: String, onBack: (() -> Unit)?, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        TopBar(title, onBack = onBack)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
            content()
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
fun Ask(title: String, body: String, yes: String, no: String = "Cancel", onYes: () -> Unit, onDismiss: () -> Unit) {
    val p = pal()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
        text = { Text(body, style = MaterialTheme.typography.bodyLarge) },
        confirmButton = { TextButton(onClick = onYes) { Text(yes, color = p.acc, style = MaterialTheme.typography.labelLarge) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(no, color = p.ink, style = MaterialTheme.typography.labelLarge) } },
        containerColor = p.card,
    )
}

@Composable
fun HistoryScreen(s: AppState) {
    val p = pal()
    var clear by remember { mutableStateOf(false) }
    Page("History", null) {
        val h = s.history
        if (h.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(top = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Image(painterResource(R.drawable.ghost), null, Modifier.size(130.dp))
                Text("No rounds yet", style = MaterialTheme.typography.headlineSmall, color = p.ink, modifier = Modifier.padding(top = 10.dp))
                Note("Play a game and every round lands here, with who bluffed and who got caught.", center = true)
                Spacer(Modifier.height(12.dp))
                Btn("Start a game", Modifier.fillMaxWidth()) { s.go(Screen.SETUP) }
            }
            return@Page
        }
        val crew = h.count { it.win == "crew" }
        val imp = h.size - crew
        Text(
            "${h.size} round${if (h.size > 1) "s" else ""} played. The crew won $crew, the impostors got away with $imp.",
            style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 4.dp),
        )
        val escapes = h.filter { it.win == "imp" }.flatMap { it.impostors }.groupingBy { it }.eachCount().maxByOrNull { it.value }
        if (escapes != null) Note("Sneakiest bluffer so far: ${escapes.key}, escaped ${escapes.value} time${if (escapes.value > 1) "s" else ""}.")
        val df = DateFormat.getDateInstance(DateFormat.MEDIUM)
        h.asReversed().forEach { x ->
            val who = if (x.impostors.isEmpty()) "No impostor" else "Impostor: " + x.impostors.joinToString(", ")
            ListRow(null, "${x.word}, in ${x.category}", "${df.format(Date(x.at))}. ${Mode.of(x.mode).title}, ${x.players} players. $who", chevron = false, trailing = {
                Text(
                    if (x.win == "crew") "Caught" else "Escaped", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (x.win == "crew") p.ok else p.acc,
                )
            }, onClick = null)
        }
        AdSlot()
        Spacer(Modifier.height(14.dp))
        OutlineBtn("Clear history", Modifier.fillMaxWidth(), icon = Ic.trash) { clear = true }
    }
    if (clear) Ask("Clear all history?", "Scores stay. This can't be undone.", "Clear", onYes = { s.clearHistory(); clear = false }) { clear = false }
}

@Composable
fun SettingsScreen(s: AppState, askNudge: () -> Unit) {
    val act = LocalContext.current as Activity
    var reset by remember { mutableStateOf(false) }
    Page("Settings", null) {
        Label("Theme")
        Seg(listOf("auto" to "Same as phone", "light" to "Ice blue", "dark" to "Midnight"), s.theme) { s.setThemePref(it) }
        Label("Text size")
        Seg(listOf(1f to "Normal", 1.15f to "Large", 1.3f to "Extra large"), s.textScale) { s.setScale(it) }
        Note("Bigger text makes the chits easier to read across the table.")
        Spacer(Modifier.height(10.dp))
        ToggleRow(Ic.sound, "Sounds", "Paper rustle on the chit, ticks in the last 10 seconds", s.sound) { s.changeSound(it) }
        ToggleRow(Ic.buzz, "Vibration", "A buzz when you peek and when time is up", s.vibration) { s.changeVibration(it) }
        ToggleRow(Ic.bell, "Evening game pack", "One nudge at 7 pm with tonight's pick", s.nudge) { if (it) askNudge() else s.changeNudge(false) }
        ListRow(Ic.pen, "Custom words", "${s.custom.size} list${if (s.custom.size == 1) "" else "s"}") { s.go(Screen.CUSTOM) }
        ListRow(Ic.chat, "Share Bluffsy", "Send it to your family group") { Share.text(act, INVITE) }
        ListRow(Ic.store, "More apps from us", "Our other free apps on Google Play") { Share.openStore(act, Links.EXPLORE_MARKET, Links.EXPLORE_WEB) }
        ListRow(Ic.trash, "Reset scoreboard", "Keeps your players and history", chevron = false) { reset = true }
        Note("Bluffsy ${BuildConfig.VERSION_NAME}. Works fully offline. Your players, words and history stay on this phone. Fonts: Baloo 2 and Atkinson Hyperlegible (SIL Open Font License).")
    }
    if (reset) Ask("Reset the scoreboard?", "Everyone goes back to zero.", "Reset", onYes = { s.resetScores(); reset = false }) { reset = false }
}

@Composable
fun ModesScreen(s: AppState) {
    val p = pal()
    Page("Game modes", { s.go(Screen.HOME) }) {
        Mode.entries.forEach { m ->
            ListRow(null, m.title + if (s.mode == m) "  (picked)" else "", m.blurb) { s.pickMode(m); s.go(Screen.SETUP) }
        }
        Note("Tap a mode to set up a game with it.")
    }
}

@Composable
fun HowScreen(s: AppState) {
    Page("How to play", { s.go(Screen.HOME) }) {
        listOf(
            Triple(Ic.people, "Add everyone", "Type in the names of 3 to 20 players. Pick a mode and a few word categories. Turn on \"Clue for the impostor\" to give them a helping word."),
            Triple(Ic.lens, "Pass and peek", "Pass the phone around. Each person holds the paper chit to peek at their word, then lets go. The impostor gets no word."),
            Triple(Ic.text, "Give clues", "Go round the circle. Each person says one word that fits the secret word. Too obvious and the impostor learns it. Too vague and you look guilty."),
            Triple(Ic.dice, "Vote", "Stop the timer whenever you smell a bluff. Talk it out and pick who you think it is. If the impostor gets caught, they get one guess at the word to steal the win."),
        ).forEach { (ic, t, b) -> ListRow(ic, t, b, chevron = false, onClick = null) }
        Label("Scoring")
        Text(
            "Crew catches the impostor: every crew player gets 1 point. Impostor escapes or guesses the word: the impostor gets 2 points.",
            style = MaterialTheme.typography.bodyLarge, color = pal().ink,
        )
        Spacer(Modifier.height(20.dp))
        Btn("Got it, let's play", Modifier.fillMaxWidth()) { s.go(Screen.SETUP) }
    }
}

@Composable
fun CustomScreen(s: AppState) {
    var name by remember { mutableStateOf("") }
    Page("Custom words", { s.go(Screen.HOME) }) {
        Note("Make your own word list. It needs at least 3 words to show up as a category.")
        s.custom.forEach { c ->
            val more = if (c.words.size < 3) ", add ${3 - c.words.size} more" else ""
            ListRow(Ic.pen, c.name, "${c.words.size} words$more") { s.editing = c.id; s.go(Screen.CUSTOM_EDIT) }
        }
        Row(Modifier.padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Field(name, { name = it }, "New list, like Office gang", Modifier.weight(1f), onDone = { if (s.newList(name)) name = "" })
            SquareIconBtn(Ic.plus, "Create list", filled = true) { if (s.newList(name)) name = "" }
        }
    }
}

@Composable
fun CustomEditScreen(s: AppState) {
    val c = s.custom.firstOrNull { it.id == s.editing }
    if (c == null) {
        LaunchedEffect(Unit) { s.go(Screen.CUSTOM) }
        return
    }
    var word by remember { mutableStateOf("") }
    var del by remember { mutableStateOf(false) }
    Page(c.name, { s.go(Screen.CUSTOM) }) {
        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Field(word, { word = it }, "Add a word or phrase", Modifier.weight(1f), onDone = { if (s.addWord(word)) word = "" }, max = 28)
            SquareIconBtn(Ic.plus, "Add word", filled = true) { if (s.addWord(word)) word = "" }
        }
        Note(if (c.words.size < 3) "${c.words.size} words. Add ${3 - c.words.size} more to play it." else "${c.words.size} words")
        c.words.forEachIndexed { i, w ->
            ListRow(null, w, chevron = false, trailing = { SquareIconBtn(Ic.close, "Remove $w") { s.removeWord(i) } }, onClick = null)
        }
        Spacer(Modifier.height(20.dp))
        OutlineBtn("Delete this list", Modifier.fillMaxWidth(), icon = Ic.trash) { del = true }
    }
    if (del) Ask("Delete \"${c.name}\"?", "All its words go too.", "Delete", onYes = { del = false; s.deleteList() }) { del = false }
}
