package com.bluffsy.game.ui

import android.app.Activity
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.bluffsy.game.R
import com.bluffsy.game.data.Diff
import com.bluffsy.game.data.Game
import com.bluffsy.game.data.Mode
import com.bluffsy.game.util.Links
import com.bluffsy.game.util.Share

const val INVITE = "Come play Bluffsy with us! One phone, everyone gets a secret word except the impostor. Can you catch the bluffer?\n\nBluff smart. Trust no one.\n${Links.INVITE_URL}"

@Composable
fun HomeScreen(s: AppState) {
    val p = pal()
    val act = LocalContext.current as Activity
    val pick = s.tonight()
    val bob by rememberInfiniteTransition(label = "bob").animateFloat(0f, 1f, infiniteRepeatable(tween(2000), RepeatMode.Reverse), label = "b")
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        // Hero: flat ice band, the ghost peeking in from the right, wordmark underneath.
        Box(Modifier.fillMaxWidth().background(p.ice).statusBarsPadding().padding(start = 20.dp, end = 12.dp, top = 8.dp, bottom = 44.dp)) {
            Canvas(Modifier.padding(top = 10.dp).size(80.dp, 44.dp)) {
                val path = Path().apply {
                    moveTo(4f, size.height * 0.75f)
                    cubicTo(size.width * 0.2f, 0f, size.width * 0.45f, 0f, size.width * 0.38f, size.height * 0.5f)
                    cubicTo(size.width * 0.32f, size.height * 0.9f, size.width * 0.6f, 0f, size.width - 4f, size.height * 0.4f)
                }
                drawPath(path, p.pri.copy(alpha = 0.35f), style = Stroke(width = 5f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f, 18f))))
                drawCircle(p.pri.copy(alpha = 0.35f), 6f, Offset(size.width - 4f, size.height * 0.4f))
            }
            Column(Modifier.fillMaxWidth()) {
                Image(
                    painterResource(R.drawable.ghost), contentDescription = "Bluffsy the detective ghost",
                    modifier = Modifier.align(Alignment.End).size(210.dp)
                        .graphicsLayer { translationY = -10f * bob; rotationZ = -2f * bob },
                )
                Text("Bluffsy", style = MaterialTheme.typography.displayLarge, color = p.ink)
                Text("Bluff smart. Trust no one.", style = MaterialTheme.typography.titleMedium, color = p.ink)
            }
        }
        Column(Modifier.padding(horizontal = 18.dp)) {
            Btn("Start a game", Modifier.fillMaxWidth().offset(y = (-30).dp), icon = Ic.play, tall = true) { s.go(Screen.SETUP) }
            // Tonight's pick: one category a day, the same one the evening nudge talks about
            Row(
                Modifier.offset(y = (-12).dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(p.card)
                    .border(2.dp, p.line, RoundedCornerShape(16.dp)).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Tonight's pick", style = MaterialTheme.typography.labelMedium, color = p.onTag,
                        modifier = Modifier.rotate(-3f).clip(RoundedCornerShape(6.dp)).background(p.tag).padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(pick.name, style = MaterialTheme.typography.titleLarge, color = p.ink)
                    Text("${pick.words.size} words. A new pack every evening.", style = MaterialTheme.typography.bodyMedium, color = p.mute)
                }
                Spacer(Modifier.width(10.dp))
                OutlineBtn("Play it") { s.onlyCat(pick.id); s.go(Screen.SETUP) }
            }
            if (s.players.isNotEmpty()) {
                val names = s.players.take(4).joinToString(", ") + if (s.players.size > 4) " and ${s.players.size - 4} more" else ""
                Note("Last time: $names")
            }
            Spacer(Modifier.height(6.dp))
            ListRow(Ic.dice, "Game modes", "5 ways to play, from Classic to Chaos") { s.go(Screen.MODES) }
            ListRow(Ic.book, "How to play", "New here? It takes a minute") { s.go(Screen.HOW) }
            ListRow(Ic.pen, "Custom words", "Inside jokes, family names, anything") { s.go(Screen.CUSTOM) }
            ListRow(Ic.chat, "Invite the gang on WhatsApp", "More players, better bluffs") { Share.text(act, INVITE) }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun SetupScreen(s: AppState) {
    val p = pal()
    var newName by remember { mutableStateOf("") }
    val n = s.players.size
    val cap = Game.maxImpostors(n)
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            TopBar("New game") { s.go(Screen.HOME) }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
                Label("Players", "$n of 20, min 3")
                s.players.forEachIndexed { i, name ->
                    Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Field(name, { s.renamePlayer(i, it) }, "Player ${i + 1} name", Modifier.weight(1f), max = 16)
                        SquareIconBtn(Ic.close, "Remove $name") { s.removePlayer(i) }
                    }
                }
                if (n < 20) {
                    Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Field(newName, { newName = it }, "Add a name", Modifier.weight(1f), onDone = { if (s.addPlayer(newName)) newName = "" }, max = 16)
                        SquareIconBtn(Ic.plus, "Add player", filled = true) { if (s.addPlayer(newName)) newName = "" }
                    }
                }

                Label("Mode")
                Chips(Mode.entries.map { it.id to it.title }, { it == s.mode.id }) { s.pickMode(Mode.of(it)) }
                Note(s.mode.blurb)

                if (s.mode != Mode.DOUBLE) {
                    Label("Impostors", if (s.mode == Mode.CHAOS) "up to" else null)
                    Seg(listOf(1 to "1", 2 to "2", 3 to "3"), minOf(s.impostors, cap), enabled = { it <= cap }) { s.pickImpostors(it) }
                }

                Label("Difficulty")
                Seg(Diff.entries.map { it to it.title }, s.diff) { s.pickDiff(it) }
                Note(s.diff.blurb)

                if (s.mode != Mode.UNDERCOVER) {
                    Spacer(Modifier.height(8.dp))
                    ToggleRow(
                        Ic.lens, "Clue for the impostor",
                        if (s.clue) "They see the category and one clue word" else "No clue at all. Much harder to bluff",
                        s.clue,
                    ) { s.toggleClue(it) }
                }

                val cats = s.categories()
                Label("Categories", "${cats.count { it.id in s.cats }} picked")
                Chips(cats.map { it.id to it.name } + ("*" to if (s.cats.size >= cats.size) "Clear all" else "Pick all"), { it in s.cats }) {
                    if (it == "*") s.allCats() else s.toggleCat(it)
                }

                Label("Round timer")
                Seg(listOf(60 to "1m", 120 to "2m", 180 to "3m", 300 to "5m", 480 to "8m"), s.seconds) { s.pickSeconds(it) }
                Spacer(Modifier.height(120.dp))
            }
        }
        val problem = s.startProblem()
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(p.bg).padding(horizontal = 18.dp, vertical = 12.dp)) {
            Btn(problem ?: "Deal the chits", Modifier.fillMaxWidth(), icon = if (problem == null) Ic.play else null, enabled = problem == null) { s.deal() }
        }
    }
}
