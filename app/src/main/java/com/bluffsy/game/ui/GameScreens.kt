package com.bluffsy.game.ui

import android.app.Activity
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bluffsy.game.R
import com.bluffsy.game.data.Chit
import com.bluffsy.game.data.Game
import com.bluffsy.game.data.Mode
import com.bluffsy.game.data.Outcome
import com.bluffsy.game.util.Links
import com.bluffsy.game.util.Share
import com.bluffsy.game.util.Sfx
import kotlinx.coroutines.delay
import kotlin.math.ceil

@Composable
private fun GameColumn(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) { content() }
}

// ---------------------------------------------------------------- reveal

@Composable
fun RevealScreen(s: AppState) {
    val r = s.round ?: return
    val p = pal()
    val i = s.chitIndex
    val last = i == r.players.size - 1
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        TopBar("Chit ${i + 1} of ${r.players.size}", close = true) { s.confirmLeave = true }
        GameColumn {
            Text("Pass the phone to", style = MaterialTheme.typography.bodyLarge, color = p.mute, modifier = Modifier.padding(top = 8.dp))
            Text(r.players[i], style = MaterialTheme.typography.displayMedium, color = p.ink, textAlign = TextAlign.Center)
            Spacer(Modifier.height(18.dp))
            PaperChit(i, Game.chit(r, i), onPeek = { s.peeked() })
            Note("Let go and it folds back up.", center = true)
            Spacer(Modifier.height(14.dp))
            Btn(
                if (last) "Everyone has seen it. Start" else "Done. Pass to ${r.players[i + 1]}",
                Modifier.fillMaxWidth(), enabled = i in s.seen,
            ) { s.nextChit() }
            Spacer(Modifier.height(24.dp))
        }
    }
}

private val Zigzag = GenericShape { size, _ ->
    val teeth = 12
    moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(size.width, size.height * 0.95f)
    for (k in teeth downTo 1) {
        val x = size.width * (k - 0.5f) / teeth
        lineTo(x, size.height); lineTo(size.width * (k - 1f) / teeth, size.height * 0.95f)
    }
    close()
}

/** The signature interaction: a folded paper chit. Hold to unfold and peek, let go and it folds back. */
@Composable
fun PaperChit(key: Int, chit: Chit, onPeek: () -> Unit) {
    val p = pal()
    var open by remember(key) { mutableStateOf(false) }
    val rot by animateFloatAsState(if (open) 176f else 0f, tween(300), label = "flap")
    Box(
        Modifier.widthIn(max = 330.dp).fillMaxWidth().height(270.dp)
            .pointerInput(key) {
                detectTapGestures(onPress = {
                    open = true; onPeek()
                    tryAwaitRelease()
                    open = false
                })
            }
            .semantics { contentDescription = "Hold to see your secret word, let go to hide it" },
    ) {
        Box(
            Modifier.fillMaxSize().shadow(10.dp, RoundedCornerShape(6.dp)).clip(RoundedCornerShape(6.dp)).background(p.paper)
                .drawBehind {
                    var y = 34.dp.toPx()
                    while (y < size.height) {
                        drawLine(p.rule, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.5f); y += 34.dp.toPx()
                    }
                }
                .padding(18.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (open) ChitFace(chit)
        }
        if (rot < 90f) {
            Box(
                Modifier.fillMaxSize()
                    .graphicsLayer { transformOrigin = TransformOrigin(0.5f, 0f); rotationX = rot; cameraDistance = 16f * density }
                    .shadow(4.dp, Zigzag).clip(Zigzag).background(p.flap)
                    .drawBehind {
                        val step = 9.dp.toPx()
                        var y = step / 2
                        while (y < size.height) {
                            var x = step / 2
                            while (x < size.width) { drawCircle(Color(0xFFE6DABA), 1.6f, Offset(x, y)); x += step }
                            y += step
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "Bluffsy", style = MaterialTheme.typography.headlineSmall, color = Color(0xFF2C6FA3),
                        modifier = Modifier.rotate(-6f).border(3.dp, Color(0xFF2C6FA3), RoundedCornerShape(8.dp)).padding(horizontal = 14.dp),
                    )
                    Spacer(Modifier.height(14.dp))
                    Text("Hold to peek", style = MaterialTheme.typography.titleMedium, color = Color(0xFF3E4E66))
                    Text("Others, look away", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF6B7A8F))
                }
            }
        }
    }
}

@Composable
private fun ChitFace(c: Chit) {
    val p = pal()
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (!c.impostor) {
            Text("Your secret word", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF55657C))
            Text(c.word ?: "", style = MaterialTheme.typography.displaySmall, color = p.paperInk, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 6.dp))
            Text(c.category, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF55657C))
        } else {
            Text("Shh...", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF55657C))
            Text("You're the impostor", style = MaterialTheme.typography.displaySmall, color = Color(0xFFC43424), textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 6.dp))
            if (c.category.isNotEmpty()) {
                Text("Category: ${c.category}", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF55657C), textAlign = TextAlign.Center)
            }
            if (c.clue != null) {
                Text(
                    "Clue: ${c.clue}", style = MaterialTheme.typography.titleLarge, color = p.paperInk, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFFFFF0C2)).padding(horizontal = 12.dp, vertical = 4.dp),
                )
            } else if (c.category.isEmpty()) {
                Text(
                    "No clue this time. Listen carefully and bluff.", style = MaterialTheme.typography.bodyMedium, color = p.paperInk,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(Color(0xFFFFF0C2)).padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
            if (c.partners.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text("Your partner in crime: ${c.partners.joinToString(", ")}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = p.paperInk, textAlign = TextAlign.Center)
            }
        }
    }
}

// ---------------------------------------------------------------- round

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoundScreen(s: AppState) {
    val r = s.round ?: return
    val p = pal()
    LaunchedEffect(r) {
        var last = System.nanoTime()
        var lastSec = ceil(s.left).toInt()
        while (s.left > 0f) {
            delay(100)
            val now = System.nanoTime()
            if (!s.paused) s.left -= (now - last) / 1e9f
            last = now
            val sec = ceil(s.left).toInt()
            if (sec != lastSec) {
                lastSec = sec
                if (sec in 1..10) { s.fx.play(Sfx.TICK); s.fx.buzz(10) }
            }
        }
        if (s.screen == Screen.ROUND) s.timeIsUp()
    }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        TopBar("${r.mode.title}, ${r.category}", close = true) { s.confirmLeave = true }
        GameColumn {
            val q = r.mode == Mode.QUESTION
            Text(if (q) "Ask away" else "Clue time", style = MaterialTheme.typography.displaySmall, color = p.ink)
            Note(
                if (q) "Take turns asking anyone one question about the word. Keep answers short."
                else "Go round the circle. One word each that fits the secret word.", center = true,
            )
            // Whose turn it is. The yellow mark moves with each "Next player" tap and loops round the circle.
            val order = Game.order(r)
            val n = order.size
            val cur = s.turn % n
            val lap = s.turn / n + 1
            Column(
                Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(p.card)
                    .border(2.dp, p.line, RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    if (lap > 1) "${if (q) "Question" else "Clue"} round $lap" else if (q) "Asking now" else "Giving a clue now",
                    style = MaterialTheme.typography.bodyMedium, color = p.mute,
                )
                Text(
                    order[cur], style = MaterialTheme.typography.displaySmall, color = p.onTag, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 4.dp).clip(RoundedCornerShape(8.dp)).background(p.tag).padding(horizontal = 14.dp, vertical = 2.dp),
                )
                Text("Then ${order[(cur + 1) % n]}", style = MaterialTheme.typography.bodyMedium, color = p.mute)
                FlowRow(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    order.forEachIndexed { k, name ->
                        val now = k == cur
                        val done = k < cur
                        Text(
                            name, style = MaterialTheme.typography.titleMedium,
                            color = if (now) p.onTag else if (done) p.mute else p.ink,
                            modifier = (if (now) Modifier.clip(RoundedCornerShape(6.dp)).background(p.tag) else Modifier)
                                .clip(RoundedCornerShape(6.dp)).clickable { s.turn = (lap - 1) * n + k }
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                        if (k < n - 1) Text("\u2192", style = MaterialTheme.typography.titleMedium, color = p.mute, modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp))
                    }
                }
                Spacer(Modifier.height(10.dp))
                Btn(if (cur == n - 1) "Next round, start again" else "Next player: ${order[(cur + 1) % n]}", Modifier.fillMaxWidth()) { s.nextTurn() }
            }
            val frac = (s.left / r.seconds).coerceIn(0f, 1f)
            val low = s.left <= 20f
            Box(Modifier.padding(vertical = 14.dp).size(210.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val w = 16.dp.toPx()
                    drawCircle(p.ice, radius = size.minDimension / 2 - w / 2, style = Stroke(w))
                    drawArc(
                        if (low) p.acc else p.pri, -90f, 360f * frac, false,
                        topLeft = Offset(w / 2, w / 2), size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w),
                        style = Stroke(w, cap = StrokeCap.Round),
                    )
                }
                Text(Game.clock(ceil(s.left).toInt()), style = MaterialTheme.typography.displayLarge, color = if (low) p.acc else p.ink)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlineBtn(if (s.paused) "Resume" else "Pause", Modifier.weight(1f).heightIn(min = 58.dp), icon = if (s.paused) Ic.play else Ic.pause) { s.paused = !s.paused }
                Btn("Stop, let's vote", Modifier.weight(1.6f), bg = p.acc, fg = Color.White) { s.stopRound() }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

// ---------------------------------------------------------------- vote

@Composable
fun VoteScreen(s: AppState) {
    val r = s.round ?: return
    val p = pal()
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        TopBar(if (s.timeUp) "Time is up!" else "Round stopped at ${Game.clock(ceil(s.left).toInt())}", close = true) { s.confirmLeave = true }
        GameColumn {
            Text("Who's bluffing?", style = MaterialTheme.typography.displayMedium, color = p.ink, textAlign = TextAlign.Center)
            Note(if (r.voteMax > 1) "Talk it out, then tap up to ${r.voteMax} names together." else "Talk it out, then tap one name together.", center = true)
            Spacer(Modifier.height(8.dp))
            r.players.indices.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { i -> VoteTile(r.players[i], i in s.accused, Modifier.weight(1f)) { s.accuse(i) } }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            if (r.mode == Mode.CHAOS) {
                VoteTile("Nobody. It's a trap!", -1 in s.accused, Modifier.fillMaxWidth().padding(vertical = 5.dp)) { s.accuse(-1) }
            }
            Spacer(Modifier.height(14.dp))
            Btn("Reveal the truth", Modifier.fillMaxWidth(), enabled = s.accused.isNotEmpty(), bg = p.acc, fg = Color.White) { s.reveal() }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun VoteTile(name: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val p = pal()
    Box(
        modifier.heightIn(min = 66.dp).clip(RoundedCornerShape(14.dp)).background(if (on) p.acc else p.card)
            .border(2.dp, if (on) p.acc else p.line, RoundedCornerShape(14.dp)).clickable(onClick = onClick)
            .semantics { selected = on }.padding(8.dp),
        contentAlignment = Alignment.Center,
    ) { Text(name, style = MaterialTheme.typography.titleLarge, color = if (on) Color.White else p.ink, textAlign = TextAlign.Center) }
}

// ---------------------------------------------------------------- last guess

@Composable
fun GuessScreen(s: AppState) {
    val r = s.round ?: return
    val p = pal()
    val names = r.impostors.joinToString(" and ") { r.players[it] }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Spacer(Modifier.height(24.dp))
        GameColumn {
            Image(painterResource(R.drawable.ghost), null, Modifier.size(130.dp).rotate(-6f))
            Text("Caught you, $names!", style = MaterialTheme.typography.displaySmall, color = p.ink, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text(
                "One last chance. Say your guess for the secret word out loud, then tap to see the word.",
                style = MaterialTheme.typography.bodyLarge, color = p.ink, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(18.dp))
            if (!s.showWord) {
                Btn("Show the word", Modifier.fillMaxWidth()) { s.showWord = true; s.fx.play(Sfx.PAPER) }
            } else {
                Note("The word was", center = true)
                Text(r.word, style = MaterialTheme.typography.displayMedium, color = p.ok, textAlign = TextAlign.Center)
                Text("Did they guess it?", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(vertical = 10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlineBtn("Yes, they got it", Modifier.weight(1f).heightIn(min = 58.dp)) { s.guessed(true) }
                    Btn("No, crew wins", Modifier.weight(1f)) { s.guessed(false) }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

// ---------------------------------------------------------------- result

@Composable
fun ResultScreen(s: AppState, dark: Boolean, askNudge: () -> Unit) {
    val r = s.round ?: return
    val o = s.outcome ?: return
    val p = pal()
    val act = LocalContext.current as Activity
    val names = r.impostors.map { r.players[it] }
    val who = names.joinToString(" and ")
    val crew = o == Outcome.CREW
    val head = when (o) {
        Outcome.CREW -> "Crew wins!"
        Outcome.IMPOSTOR -> if (names.size > 1) "The impostors win!" else "The impostor wins!"
        Outcome.GHOST -> "Bluffsy fooled you all"
    }
    val line = when {
        names.isEmpty() -> "There was no impostor this time."
        s.stole -> "$who ${if (names.size > 1) "were" else "was"} caught but guessed the word."
        else -> "$who ${if (names.size > 1) "were the impostors" else "was the impostor"}."
    }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        GameColumn {
            Spacer(Modifier.height(20.dp))
            Image(
                painterResource(R.drawable.ghost), null,
                Modifier.size(150.dp).graphicsLayer { if (!crew) { scaleX = -1f; rotationZ = 8f } },
            )
            Text(head, style = MaterialTheme.typography.displayMedium, color = if (crew) p.ok else p.acc, textAlign = TextAlign.Center)
            Text(line, style = MaterialTheme.typography.bodyLarge, color = p.ink, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
            val twin = if (r.mode == Mode.UNDERCOVER && names.isNotEmpty()) ", the impostor had ${r.twin}" else ""
            Note("The word was ${r.word}$twin. Round time ${Game.clock(s.used)}.", center = true)
            Spacer(Modifier.height(14.dp))
            Btn("Play again, same gang", Modifier.fillMaxWidth(), icon = Ic.play) { s.deal() }
            Spacer(Modifier.height(10.dp))
            Btn("Brag on WhatsApp", Modifier.fillMaxWidth(), icon = Ic.chat, bg = p.wa, fg = Color.White) {
                val brag = when {
                    crew && names.isNotEmpty() -> "We caught $who in ${Game.clock(s.used)}!"
                    names.isEmpty() -> "No impostor this round, and we still blamed someone."
                    else -> "$who fooled all of us."
                }
                Share.result(act, head, line, r.word, "Bluffsy round: $brag The word was \"${r.word}\".\nBluff smart. Trust no one.\n${Links.RESULT_URL}", dark)
            }
            Spacer(Modifier.height(10.dp))
            OutlineBtn("Change setup", Modifier.fillMaxWidth()) { s.round = null; s.go(Screen.SETUP) }

            if (!s.nudgeOffered && !s.nudge) {
                Column(
                    Modifier.padding(top = 20.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(p.ice).padding(16.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Ic.bell, null, tint = p.ink); Spacer(Modifier.width(10.dp))
                        Text("Fancy a round tomorrow?", style = MaterialTheme.typography.titleLarge, color = p.ink)
                    }
                    Text(
                        "We can send one nudge at 7 pm with tonight's word pack. Just one a day, nothing else.",
                        style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.padding(vertical = 8.dp),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlineBtn("No thanks", Modifier.weight(1f)) { s.declineNudge() }
                        Btn("Yes, remind me", Modifier.weight(1f)) { askNudge() }
                    }
                }
            }

            Scoreboard(s, r.players)
            AdSlot()
            Spacer(Modifier.height(10.dp))
            OutlineBtn("Back home", Modifier.fillMaxWidth()) { s.round = null; s.go(Screen.HOME) }
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun Scoreboard(s: AppState, players: List<String>) {
    val p = pal()
    val map = s.scores.toMap()
    val rows = players.map { it to (map[it] ?: 0) }.sortedByDescending { it.second }
    val max = (rows.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)
    Column(Modifier.fillMaxWidth()) {
        Label("Scoreboard")
        rows.forEach { (name, v) ->
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(name, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f))
                Box(Modifier.width(120.dp).height(8.dp).clip(RoundedCornerShape(4.dp)).background(p.ice)) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(v / max.toFloat()).background(p.pri))
                }
                Text("$v", style = MaterialTheme.typography.titleMedium, color = p.ink, textAlign = TextAlign.End, modifier = Modifier.width(44.dp))
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(p.line))
        }
    }
}
