package com.bluffsy.game.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.bluffsy.game.data.Category
import com.bluffsy.game.data.CustomList
import com.bluffsy.game.data.Diff
import com.bluffsy.game.data.Game
import com.bluffsy.game.data.Mode
import com.bluffsy.game.data.Outcome
import com.bluffsy.game.data.Played
import com.bluffsy.game.data.Round
import com.bluffsy.game.data.Store
import com.bluffsy.game.data.Words
import com.bluffsy.game.util.Feedback
import com.bluffsy.game.util.Nudge
import com.bluffsy.game.util.Sfx

enum class Screen(val tab: Boolean = false, val inGame: Boolean = false) {
    HOME(tab = true), HISTORY(tab = true), SETTINGS(tab = true),
    SETUP, MODES, HOW, CUSTOM, CUSTOM_EDIT,
    REVEAL(inGame = true), ROUND(inGame = true), VOTE(inGame = true), GUESS(inGame = true), RESULT,
}

class AppState(private val ctx: Context, val store: Store, val fx: Feedback) {
    var screen by mutableStateOf(Screen.HOME)
    var toast by mutableStateOf<String?>(null)
    var confirmLeave by mutableStateOf(false)

    // settings
    var theme by mutableStateOf(store.theme)
    var textScale by mutableFloatStateOf(store.textScale)
    var sound by mutableStateOf(store.sound)
    var vibration by mutableStateOf(store.vibration)
    var nudge by mutableStateOf(store.nudge && Nudge.canPost(ctx))
    var nudgeOffered by mutableStateOf(store.nudgeOffered)

    // setup
    var mode by mutableStateOf(Mode.of(store.mode))
    var diff by mutableStateOf(Diff.of(store.diff))
    var impostors by mutableIntStateOf(store.impostors)
    var clue by mutableStateOf(store.clue)
    var seconds by mutableIntStateOf(store.seconds)
    val cats = mutableStateListOf<String>().apply { addAll(store.cats) }
    val players = mutableStateListOf<String>().apply { addAll(store.players) }
    val custom = mutableStateListOf<CustomList>().apply { addAll(store.custom) }
    val history = mutableStateListOf<Played>().apply { addAll(store.history) }
    val scores = mutableStateListOf<Pair<String, Int>>().apply { addAll(store.scores.toList()) }
    var editing by mutableStateOf<String?>(null)

    // the round being played
    var round by mutableStateOf<Round?>(null)
    var chitIndex by mutableIntStateOf(0)
    val seen = mutableStateListOf<Int>()
    var left by mutableFloatStateOf(0f)
    var paused by mutableStateOf(false)
    /** Counts clue turns from 0; turn % players is whose turn it is, turn / players the lap. */
    var turn by mutableIntStateOf(0)
    var timeUp by mutableStateOf(false)
    val accused = mutableStateListOf<Int>()
    var showWord by mutableStateOf(false)
    var outcome by mutableStateOf<Outcome?>(null)
    var stole by mutableStateOf(false)
    var used by mutableIntStateOf(0)

    init {
        fx.soundOn = sound; fx.vibrationOn = vibration
        if (store.nudge && !Nudge.canPost(ctx)) store.nudge = false
    }

    fun categories(): List<Category> = Words.all + custom.filter { it.words.size >= 3 }.map { Game.customCategory(it.id, it.name, it.words) }

    fun tonight(): Category = Game.tonight(Nudge.today())

    fun go(s: Screen) { screen = s }

    // ---- settings
    fun setThemePref(v: String) { theme = v; store.theme = v }
    fun setScale(v: Float) { textScale = v; store.textScale = v }
    fun changeSound(v: Boolean) { sound = v; store.sound = v; fx.soundOn = v }
    fun changeVibration(v: Boolean) { vibration = v; store.vibration = v; fx.vibrationOn = v; if (v) fx.buzz(30) }
    fun changeNudge(v: Boolean) {
        nudge = v; store.nudge = v; nudgeOffered = true; store.nudgeOffered = true
        if (v) Nudge.schedule(ctx) else Nudge.cancel(ctx)
    }
    fun declineNudge() { nudgeOffered = true; store.nudgeOffered = true }

    // ---- setup
    fun pickMode(m: Mode) { mode = m; store.mode = m.id }
    fun pickDiff(d: Diff) { diff = d; store.diff = d.id }
    fun toggleClue(on: Boolean) { clue = on; store.clue = on }
    fun pickImpostors(n: Int) { impostors = n; store.impostors = n }
    fun pickSeconds(s: Int) { seconds = s; store.seconds = s }
    fun toggleCat(id: String) { if (id in cats) cats.remove(id) else cats.add(id); store.cats = cats.toList() }
    fun allCats() {
        val all = categories().map { it.id }
        val target = if (cats.size == all.size) emptyList() else all
        cats.clear(); cats.addAll(target); store.cats = target
    }
    fun onlyCat(id: String) { cats.clear(); cats.add(id); store.cats = listOf(id) }

    fun addPlayer(name: String): Boolean {
        val n = name.trim()
        if (n.isEmpty()) return false
        if (players.size >= Game.MAX_PLAYERS) { toast = "20 players is the most one phone can take"; return false }
        if (players.any { it.equals(n, true) }) { toast = "$n is already playing"; return false }
        players.add(n); store.players = players.toList(); return true
    }
    fun renamePlayer(i: Int, name: String) {
        if (i !in players.indices) return
        players[i] = name
        val clean = players.map { it.trim() }
        if (clean.none { it.isEmpty() }) store.players = clean
    }
    fun removePlayer(i: Int) { if (i in players.indices) { players.removeAt(i); store.players = players.toList() } }

    fun startProblem(): String? {
        val names = players.map { it.trim() }
        return when {
            names.size < Game.MIN_PLAYERS -> "Add at least 3 players"
            names.any { it.isEmpty() } -> "Every player needs a name"
            names.map { it.lowercase() }.toSet().size != names.size -> "Two players have the same name"
            mode == Mode.DOUBLE && names.size < 5 -> "Double trouble needs 5 players"
            categories().none { it.id in cats } -> "Pick a category"
            else -> null
        }
    }

    // ---- the game
    fun deal() {
        startProblem()?.let { toast = it; return }
        val names = players.map { it.trim() }
        store.players = names
        val recent = history.takeLast(40).map { it.word }
        round = Game.deal(mode, diff, names, categories().filter { it.id in cats }, impostors, seconds, recent, clue = clue)
        chitIndex = 0; seen.clear(); accused.clear(); paused = false; timeUp = false; turn = 0
        showWord = false; outcome = null; stole = false; left = seconds.toFloat()
        screen = Screen.REVEAL
    }

    fun peeked() {
        val r = round ?: return
        if (chitIndex !in seen) seen.add(chitIndex)
        val imp = Game.chit(r, chitIndex).impostor
        fx.play(Sfx.PAPER); fx.buzz(if (imp) 60 else 25)
        if (imp) fx.play(Sfx.SNEAKY, 0.5f)
    }

    fun nextChit() {
        val r = round ?: return
        if (chitIndex !in seen) return
        if (chitIndex < r.players.size - 1) chitIndex++
        else { fx.play(Sfx.DING); screen = Screen.ROUND }
    }

    fun nextTurn() { turn++; fx.play(Sfx.TICK); fx.buzz(15) }

    fun stopRound() { fx.play(Sfx.DING); screen = Screen.VOTE }

    fun timeIsUp() {
        left = 0f; timeUp = true
        fx.play(Sfx.BUZZ); fx.buzz(400)
        screen = Screen.VOTE
    }

    fun accuse(i: Int) {
        val r = round ?: return
        if (i == -1) { val had = -1 in accused; accused.clear(); if (!had) accused.add(-1); return }
        accused.remove(-1)
        if (i in accused) accused.remove(i) else {
            accused.add(i)
            while (accused.size > r.voteMax) accused.removeAt(0)
        }
        fx.buzz(15)
    }

    fun reveal() {
        val r = round ?: return
        when (val o = Game.judge(r, accused.toSet())) {
            null -> { showWord = false; screen = Screen.GUESS; fx.play(Sfx.DING) }
            else -> finish(o, false)
        }
    }

    fun guessed(right: Boolean) = finish(if (right) Outcome.IMPOSTOR else Outcome.CREW, right)

    private fun finish(o: Outcome, stoleIt: Boolean) {
        val r = round ?: return
        outcome = o; stole = stoleIt; used = (r.seconds - left).toInt().coerceAtLeast(0)
        val pts = Game.points(r, o)
        val map = scores.toMap().toMutableMap()
        pts.forEach { (k, v) -> map[k] = (map[k] ?: 0) + v }
        scores.clear(); scores.addAll(map.toList()); store.scores = map
        history.add(
            Played(
                System.currentTimeMillis(), r.word, r.category, r.mode.id, r.players.size, r.impostors.map { r.players[it] },
                when (o) { Outcome.CREW -> "crew"; Outcome.IMPOSTOR -> "imp"; Outcome.GHOST -> "ghost" }, used,
            )
        )
        while (history.size > 200) history.removeAt(0)
        store.history = history.toList()
        fx.play(if (o == Outcome.CREW) Sfx.WIN else Sfx.LOSE); fx.buzz(60)
        screen = Screen.RESULT
    }

    fun leaveGame() { round = null; confirmLeave = false; screen = Screen.HOME }

    fun resetScores() { scores.clear(); store.scores = emptyMap(); toast = "Scoreboard reset" }
    fun clearHistory() { history.clear(); store.history = emptyList() }

    // ---- custom words
    fun newList(name: String): Boolean {
        val n = name.trim()
        if (n.isEmpty()) return false
        val id = "c" + System.currentTimeMillis()
        custom.add(CustomList(id, n, emptyList())); store.custom = custom.toList()
        editing = id; screen = Screen.CUSTOM_EDIT
        return true
    }
    fun addWord(word: String): Boolean {
        val w = word.trim()
        val i = custom.indexOfFirst { it.id == editing }
        if (w.isEmpty() || i < 0) return false
        if (custom[i].words.any { it.equals(w, true) }) { toast = "Already in the list"; return false }
        custom[i] = custom[i].copy(words = custom[i].words + w); store.custom = custom.toList()
        return true
    }
    fun removeWord(at: Int) {
        val i = custom.indexOfFirst { it.id == editing }
        if (i < 0) return
        custom[i] = custom[i].copy(words = custom[i].words.filterIndexed { k, _ -> k != at }); store.custom = custom.toList()
    }
    fun deleteList() {
        val id = editing ?: return
        custom.removeAll { it.id == id }; store.custom = custom.toList()
        if (id in cats) { cats.remove(id); store.cats = cats.toList() }
        editing = null; screen = Screen.CUSTOM
    }
}
