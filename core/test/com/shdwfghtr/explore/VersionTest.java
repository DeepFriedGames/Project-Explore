package com.shdwfghtr.explore;

import org.junit.Test;

import static org.junit.Assert.assertTrue;

public class VersionTest {
    /** Android's own number is made from these three, with two digits for each. */
    @Test
    public void theBuildWritesTheVersion() {
        assertTrue(Version.get(), Version.get().matches("\\d{1,2}\\.\\d{1,2}\\.\\d{1,2}"));
    }
}
