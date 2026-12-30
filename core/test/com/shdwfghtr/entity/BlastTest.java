package com.shdwfghtr.entity;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** Which explosion something gets from its height. */
public class BlastTest {
    @Test
    public void underTenHighIsTiny() {
        assertEquals(Blast.TINY, Blast.sizeFor(2));
        assertEquals(Blast.TINY, Blast.sizeFor(9));
    }

    @Test
    public void tenToNineteenHighIsSmall() {
        assertEquals(Blast.SMALL, Blast.sizeFor(10));
        assertEquals(Blast.SMALL, Blast.sizeFor(19));
    }

    @Test
    public void twentyAndUpIsMedium() {
        assertEquals(Blast.MEDIUM, Blast.sizeFor(20));
        assertEquals(Blast.MEDIUM, Blast.sizeFor(48));
    }
}
