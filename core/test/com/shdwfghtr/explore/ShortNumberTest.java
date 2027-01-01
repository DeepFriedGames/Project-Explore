package com.shdwfghtr.explore;

import com.shdwfghtr.FakeGdx;
import com.shdwfghtr.asset.Text;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class ShortNumberTest {
    @BeforeClass
    public static void loadText() {
        FakeGdx.install();
        Text.load();
    }

    @Test
    public void smallNumbersAreWrittenInFull() {
        assertEquals("0", ShortNumber.format(0));
        assertEquals("9999", ShortNumber.format(9999));
    }

    @Test
    public void largeNumbersAreShortenedAndRoundedDown() {
        assertEquals("10K", ShortNumber.format(10000));
        assertEquals("12.3K", ShortNumber.format(12399));
        assertEquals("999.9K", ShortNumber.format(999999));
        assertEquals("1.2M", ShortNumber.format(1200000));
        assertEquals("3.4B", ShortNumber.format(3400000000L));
        assertEquals("5000T", ShortNumber.format(5000000000000000L));
    }

    @Test
    public void negativeNumbersKeepTheirSign() {
        assertEquals("-12.3K", ShortNumber.format(-12300));
    }
}
