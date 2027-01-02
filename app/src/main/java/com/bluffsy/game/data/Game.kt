package com.bluffsy.game.data

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

data class Word(val w: String, val h: String, val s: String, val l: Int)
data class Category(val id: String, val name: String, val words: List<Word>, val custom: Boolean = false)

enum class Mode(val id: String, val title: String, val blurb: String) {
    CLASSIC("classic", "Classic", "One impostor, one secret word. The impostor knows they are bluffing."),
    UNDERCOVER("undercover", "Undercover", "The impostor gets a close but different word and has no idea they are the odd one out."),
    DOUBLE("double", "Double trouble", "Two impostors who know each other. Needs 5 or more players."),
    QUESTION("question", "Question time", "No clue words. Take turns asking anyone one question about the word."),
    CHAOS("chaos", "Chaos", "Could be one impostor, two, or nobody at all. Trust no one.");

    companion object {
        fun of(id: String?) = entries.firstOrNull { it.id == id } ?: CLASSIC
    }
}

enum class Diff(val id: String, val title: String, val blurb: String, val levels: Set<Int>) {
    EASY("easy", "Easy", "Everyday words everyone knows.", setOf(1)),
    MEDIUM("medium", "Medium", "A mix of easy and trickier words.", setOf(1, 2)),
    HARD("hard", "Hard", "Tricky words that take real thinking.", setOf(2, 3));

    companion object {
        fun of(id: String?) = entries.firstOrNull { it.id == id } ?: MEDIUM
    }
}

enum class Outcome { CREW, IMPOSTOR, GHOST }

/** What a player sees on their chit. [clue] is only set for an impostor when clues are on. */
data class Chit(val impostor: Boolean, val word: String?, val category: String, val clue: String?, val partners: List<String>)

data class Round(
    val mode: Mode,
    val diff: Diff,
    val players: List<String>,
    val word: String,
    val hint: String,
    val twin: String,
    val category: String,
    val impostors: List<Int>,
    val start: Int,
    val seconds: Int,
    /** How many names the group may accuse at once. */
    val voteMax: Int,
    /** Impostor sees the category and a clue word (setup switch "Clue for the impostor"). */
    val clue: Boolean = true,
)

object Game {
    const val MIN_PLAYERS = 3
    const val MAX_PLAYERS = 20

    fun maxImpostors(n: Int) = max(1, (n - 1) / 2)

    fun canStart(mode: Mode, n: Int) = n >= MIN_PLAYERS && (mode != Mode.DOUBLE || n >= 5)

    /** Custom lists count as one level-1 category: every word is fair game at any difficulty. */
    fun customCategory(id: String, name: String, words: List<String>): Category =
        Category(id, name, words.mapIndexed { i, w -> Word(w, name, words[(i + 1) % words.size], 1) }, custom = true)

    fun pool(cats: List<Category>, diff: Diff, recent: Collection<String>): List<Pair<Category, Word>> {
        val all = cats.flatMap { c -> c.words.map { c to it } }
        val byLevel = all.filter { (c, w) -> c.custom || w.l in diff.levels }.ifEmpty { all }
        val fresh = byLevel.filter { it.second.w !in recent }
        return fresh.ifEmpty { byLevel }
    }

    /** Chaos deals anywhere from 0 up to this many impostors. */
    fun chaosMax(n: Int, wanted: Int) = if (n >= 5) min(max(wanted, 2), maxImpostors(n)) else 1

    fun impostorCount(mode: Mode, n: Int, wanted: Int, rnd: Random): Int {
        val cap = maxImpostors(n)
        return when (mode) {
            Mode.DOUBLE -> 2
            Mode.CHAOS -> rnd.nextInt(0, chaosMax(n, wanted) + 1)
            else -> min(max(1, wanted), cap)
        }
    }

    fun deal(
        mode: Mode, diff: Diff, players: List<String>, cats: List<Category>, wanted: Int, seconds: Int,
        recent: Collection<String> = emptyList(), rnd: Random = Random.Default, clue: Boolean = true,
    ): Round {
        require(canStart(mode, players.size)) { "not enough players" }
        val p = pool(cats, diff, recent)
        require(p.isNotEmpty()) { "no words" }
        val (cat, w) = p[rnd.nextInt(p.size)]
        val k = impostorCount(mode, players.size, wanted, rnd)
        val imps = players.indices.shuffled(rnd).take(k).sorted()
        val voteMax = when (mode) {
            Mode.DOUBLE -> 2
            Mode.CHAOS -> chaosMax(players.size, wanted)
            else -> max(1, k)
        }
        return Round(mode, diff, players, w.w, w.h, w.s, cat.name, imps, rnd.nextInt(players.size), seconds, voteMax, clue)
    }

    fun chit(r: Round, i: Int): Chit {
        val imp = i in r.impostors
        if (!imp) return Chit(false, r.word, r.category, null, emptyList())
        // Undercover impostors don't know: their chit looks exactly like everyone else's, with the twin word.
        if (r.mode == Mode.UNDERCOVER) return Chit(false, r.twin, r.category, null, emptyList())
        val partners = if (r.mode == Mode.DOUBLE) r.impostors.filter { it != i }.map { r.players[it] } else emptyList()
        // Custom lists have no real clue word (the "hint" is just the list name), so they show the category alone.
        val clue = if (r.clue && !r.hint.equals(r.category, true)) r.hint else null
        return Chit(true, null, if (r.clue) r.category else "", clue, partners)
    }

    /** Clue order, starting with the player picked to go first. */
    fun order(r: Round): List<String> = r.players.indices.map { r.players[(r.start + it) % r.players.size] }

    /**
     * Judges the vote. -1 in [accused] means "Nobody" (Chaos only).
     * Returns null when the impostors were caught and still get their last guess at the word.
     */
    fun judge(r: Round, accused: Set<Int>): Outcome? {
        val nobody = -1 in accused
        if (r.impostors.isEmpty()) return if (nobody) Outcome.CREW else Outcome.GHOST
        if (nobody) return Outcome.IMPOSTOR
        val caught = accused == r.impostors.toSet()
        if (!caught) return Outcome.IMPOSTOR
        return if (r.mode == Mode.UNDERCOVER) Outcome.CREW else null
    }

    /** Points per player: crew win gives every crew player 1, an impostor win gives each impostor 2. */
    fun points(r: Round, o: Outcome): Map<String, Int> = r.players.mapIndexedNotNull { i, p ->
        val imp = i in r.impostors
        when {
            o == Outcome.CREW && !imp -> p to 1
            o == Outcome.IMPOSTOR && imp -> p to 2
            else -> null
        }
    }.toMap()

    /** Same pick for everyone on the same local day. */
    fun dayIndex(nowMillis: Long, zoneOffsetMillis: Int): Long = Math.floorDiv(nowMillis + zoneOffsetMillis, 86_400_000L)

    fun tonight(day: Long): Category = Words.all[Math.floorMod(day, Words.all.size.toLong()).toInt()]

    fun clock(sec: Int): String {
        val s = max(0, sec)
        return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
    }
}
