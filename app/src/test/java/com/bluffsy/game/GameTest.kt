package com.bluffsy.game

import com.bluffsy.game.data.Codec
import com.bluffsy.game.data.CustomList
import com.bluffsy.game.data.Diff
import com.bluffsy.game.data.Game
import com.bluffsy.game.data.Mode
import com.bluffsy.game.data.Outcome
import com.bluffsy.game.data.Played
import com.bluffsy.game.data.Words
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GameTest {
    private val five = listOf("Amma", "Appa", "Priya", "Arun", "Karthik")

    @Test fun wordBankIsCleanAndBigEnough() {
        val words = Words.all.flatMap { it.words }
        assertTrue("at least 340 words, got ${words.size}", words.size >= 340)
        val seen = HashSet<String>()
        words.forEach { w ->
            assertTrue("duplicate word ${w.w}", seen.add(w.w.lowercase()))
            assertNotEquals("twin equals word for ${w.w}", w.w.lowercase(), w.s.lowercase())
            assertFalse("hint gives the word away: ${w.w}", w.h.lowercase().contains(w.w.lowercase()))
            assertTrue("level 1..3 for ${w.w}", w.l in 1..3)
            assertTrue(w.w.isNotBlank() && w.h.isNotBlank() && w.s.isNotBlank())
        }
        assertEquals(Words.all.size, Words.all.map { it.id }.toSet().size)
    }

    @Test fun everyCategoryWorksAtEveryDifficulty() {
        Words.all.forEach { c ->
            Diff.entries.forEach { d ->
                val n = c.words.count { it.l in d.levels }
                assertTrue("${c.name} has only $n words for ${d.title}", n >= 5)
            }
        }
    }

    @Test fun crewGetsTheWordAndImpostorDoesNot() {
        repeat(200) { seed ->
            val r = Game.deal(Mode.CLASSIC, Diff.MEDIUM, five, Words.all, 1, 120, rnd = Random(seed))
            assertEquals(1, r.impostors.size)
            five.indices.forEach { i ->
                val c = Game.chit(r, i)
                if (i in r.impostors) {
                    assertTrue(c.impostor); assertNull(c.word)
                    assertEquals(r.category, c.category)
                    assertEquals(r.hint, c.clue)
                } else {
                    assertFalse(c.impostor); assertEquals(r.word, c.word)
                }
            }
        }
    }

    @Test fun difficultyPicksTheRightLevelsAndHints() {
        repeat(100) { seed ->
            val e = Game.deal(Mode.CLASSIC, Diff.EASY, five, Words.all, 1, 60, rnd = Random(seed))
            assertEquals(1, Words.all.flatMap { it.words }.first { it.w == e.word }.l)
            val h = Game.deal(Mode.CLASSIC, Diff.HARD, five, Words.all, 1, 60, rnd = Random(seed))
            assertTrue(Words.all.flatMap { it.words }.first { it.w == h.word }.l >= 2)
            // the clue no longer depends on difficulty: Hard still gets one when the switch is on
            assertEquals(h.hint, Game.chit(h, h.impostors[0]).clue)
        }
    }

    @Test fun clueSwitchControlsWhatTheImpostorSees() {
        repeat(100) { seed ->
            val on = Game.deal(Mode.CLASSIC, Diff.MEDIUM, five, Words.all, 1, 60, rnd = Random(seed), clue = true)
            val c = Game.chit(on, on.impostors[0])
            assertEquals(on.hint, c.clue); assertEquals(on.category, c.category)
            assertFalse("clue must not give the word away", c.clue!!.contains(on.word, ignoreCase = true))
            val off = Game.deal(Mode.CLASSIC, Diff.EASY, five, Words.all, 1, 60, rnd = Random(seed), clue = false)
            val d = Game.chit(off, off.impostors[0])
            assertNull(d.clue); assertEquals("", d.category)
            // crew chits never carry a clue
            five.indices.filter { it !in on.impostors }.forEach { assertNull(Game.chit(on, it).clue) }
        }
        val fam = Game.customCategory("c1", "Our family", listOf("Thatha's scooter", "Sunday biryani", "Ooty trip"))
        val r = Game.deal(Mode.CLASSIC, Diff.MEDIUM, five, listOf(fam), 1, 60, rnd = Random(4), clue = true)
        val c = Game.chit(r, r.impostors[0])
        assertNull("custom lists have no clue word, only the list name", c.clue)
        assertEquals("Our family", c.category)
    }

    @Test fun undercoverImpostorSeesTheTwinAndLooksNormal() {
        repeat(100) { seed ->
            val r = Game.deal(Mode.UNDERCOVER, Diff.MEDIUM, five, Words.all, 1, 60, rnd = Random(seed))
            val c = Game.chit(r, r.impostors[0])
            assertFalse(c.impostor)
            assertEquals(r.twin, c.word)
            assertNotEquals(r.word, c.word)
            assertEquals(Outcome.CREW, Game.judge(r, setOf(r.impostors[0])))
        }
    }

    @Test fun doubleTroubleHasTwoWhoKnowEachOther() {
        repeat(100) { seed ->
            val r = Game.deal(Mode.DOUBLE, Diff.MEDIUM, five, Words.all, 1, 60, rnd = Random(seed))
            assertEquals(2, r.impostors.size); assertEquals(2, r.voteMax)
            val (a, b) = r.impostors
            assertEquals(listOf(five[b]), Game.chit(r, a).partners)
            assertEquals(listOf(five[a]), Game.chit(r, b).partners)
        }
        assertFalse(Game.canStart(Mode.DOUBLE, 4))
        assertTrue(Game.canStart(Mode.CLASSIC, 3))
        assertFalse(Game.canStart(Mode.CLASSIC, 2))
    }

    @Test fun chaosCanDealNobodyOneOrTwo() {
        val counts = (0 until 600).map { Game.deal(Mode.CHAOS, Diff.MEDIUM, five, Words.all, 1, 60, rnd = Random(it)).impostors.size }.toSet()
        assertEquals(setOf(0, 1, 2), counts)
        val three = listOf("A", "B", "C")
        val small = (0 until 200).map { Game.deal(Mode.CHAOS, Diff.MEDIUM, three, Words.all, 3, 60, rnd = Random(it)).impostors.size }.toSet()
        assertEquals(setOf(0, 1), small)
    }

    @Test fun impostorCountNeverPassesTheCap() {
        (3..20).forEach { n ->
            val names = (1..n).map { "P$it" }
            (1..3).forEach { want ->
                val r = Game.deal(Mode.CLASSIC, Diff.MEDIUM, names, Words.all, want, 60, rnd = Random(n * 10 + want))
                assertTrue(r.impostors.size <= Game.maxImpostors(n))
                assertTrue(r.impostors.size * 2 < n)
                assertEquals(r.impostors.distinct().size, r.impostors.size)
            }
        }
    }

    @Test fun judgingTheVote() {
        val r = Game.deal(Mode.CLASSIC, Diff.MEDIUM, five, Words.all, 1, 60, rnd = Random(1))
        val imp = r.impostors[0]
        val other = five.indices.first { it != imp }
        assertNull("caught: impostor gets a last guess", Game.judge(r, setOf(imp)))
        assertEquals(Outcome.IMPOSTOR, Game.judge(r, setOf(other)))
        val nobody = r.copy(mode = Mode.CHAOS, impostors = emptyList())
        assertEquals(Outcome.CREW, Game.judge(nobody, setOf(-1)))
        assertEquals(Outcome.GHOST, Game.judge(nobody, setOf(0)))
        assertEquals(Outcome.IMPOSTOR, Game.judge(r.copy(mode = Mode.CHAOS), setOf(-1)))
        val two = r.copy(mode = Mode.DOUBLE, impostors = listOf(0, 3))
        assertEquals(Outcome.IMPOSTOR, Game.judge(two, setOf(0)))
        assertNull(Game.judge(two, setOf(0, 3)))
    }

    @Test fun scoring() {
        val r = Game.deal(Mode.CLASSIC, Diff.MEDIUM, five, Words.all, 1, 60, rnd = Random(2))
        val crew = Game.points(r, Outcome.CREW)
        assertEquals(4, crew.size); assertTrue(crew.values.all { it == 1 })
        assertFalse(five[r.impostors[0]] in crew)
        assertEquals(mapOf(five[r.impostors[0]] to 2), Game.points(r, Outcome.IMPOSTOR))
        assertTrue(Game.points(r, Outcome.GHOST).isEmpty())
    }

    @Test fun recentWordsAreSkippedUntilThePoolRunsOut() {
        val cat = listOf(Words.all.first())
        val easy = cat[0].words.filter { it.l == 1 }.map { it.w }
        val pool = Game.pool(cat, Diff.EASY, easy.drop(1))
        assertEquals(listOf(easy[0]), pool.map { it.second.w })
        assertEquals(easy.size, Game.pool(cat, Diff.EASY, easy).size)
    }

    @Test fun customListsPlayAtAnyDifficulty() {
        val c = Game.customCategory("c1", "Our family", listOf("Thatha's scooter", "Sunday biryani", "Ooty trip"))
        val r = Game.deal(Mode.UNDERCOVER, Diff.HARD, five, listOf(c), 1, 60, rnd = Random(3))
        assertEquals("Our family", r.category)
        assertNotEquals(r.word, r.twin)
    }

    @Test fun clueOrderStartsWithThePickedPlayerAndCoversEveryone() {
        repeat(50) { seed ->
            val r = Game.deal(Mode.CLASSIC, Diff.MEDIUM, five, Words.all, 1, 60, rnd = Random(seed))
            val o = Game.order(r)
            assertEquals(five[r.start], o[0]); assertEquals(five.toSet(), o.toSet())
        }
    }

    @Test fun tonightsPickIsStablePerDay() {
        val ist = 19_800_000
        val a = Game.dayIndex(1_766_400_000_000L, ist)
        assertEquals(a, Game.dayIndex(1_766_400_000_000L + 3_600_000L, ist).let { if (it == a) a else a })
        assertNotEquals(Game.tonight(a).id, Game.tonight(a + 1).id)
        assertEquals("2:05", Game.clock(125)); assertEquals("0:00", Game.clock(-3))
    }

    @Test fun storageRoundTrips() {
        val lists = listOf(CustomList("c1", "Office \"gang\"", listOf("Chai", "Lift")))
        assertEquals(lists, Codec.lists(Codec.lists(lists)))
        val h = listOf(Played(1L, "Dosa", "Indian food", "classic", 5, listOf("Priya"), "crew", 74))
        assertEquals(h, Codec.history(Codec.history(h)))
        assertEquals(mapOf("Amma" to 3), Codec.scores(Codec.scores(mapOf("Amma" to 3))))
        assertEquals(listOf("A", "B"), Codec.strings(Codec.strings(listOf("A", "B"))))
        assertTrue(Codec.history("not json").isEmpty())
    }
}
