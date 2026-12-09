package edu.hitsz.game;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

public class DifficultyTest {
    @Test
    public void difficultyKeysRemainCompatible() {
        assertEquals("easy", Difficulty.EASY.key);
        assertEquals("medium", Difficulty.MEDIUM.key);
        assertEquals("hell", Difficulty.HELL.key);
        for (Difficulty difficulty : Difficulty.values()) {
            assertSame(difficulty, Difficulty.fromKey(difficulty.key));
        }
    }

    @Test
    public void missingOrUnknownKeyUsesEasy() {
        assertSame(Difficulty.EASY, Difficulty.fromKey(null));
        assertSame(Difficulty.EASY, Difficulty.fromKey("unknown"));
    }
}
