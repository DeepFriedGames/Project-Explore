package com.shdwfghtr.entity;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class GoldFlecksTest {
    @Test
    public void biggerFindsGiveMoreAndLargerFlecks() {
        long[] values = {1, 9, 10, 99, 100, 499, 500, 2000};
        int[] sizes = {0, 0, 1, 1, 2, 2, 3, 3};
        for(int i = 0; i < values.length; i++)
            assertEquals("worth " + values[i], sizes[i], GoldFlecks.sizeOfFind(values[i]));
    }
}
