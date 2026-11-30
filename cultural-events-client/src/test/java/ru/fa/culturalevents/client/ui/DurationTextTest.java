package ru.fa.culturalevents.client.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DurationTextTest {

    @Test
    void showsMinutesBelowOneHour() {
        assertEquals("45 мин", DurationText.ofMinutes(45));
    }

    @Test
    void showsHoursAndMinutesBelowOneDay() {
        assertEquals("2 ч 5 мин", DurationText.ofMinutes(125));
        assertEquals("3 ч", DurationText.ofMinutes(180));
    }

    @Test
    void showsDaysAndHoursFromOneDay() {
        assertEquals("11 дн. 11 ч", DurationText.ofMinutes(16_513));
        assertEquals("2 дн.", DurationText.ofMinutes(2 * 24 * 60 + 20));
    }

    @Test
    void treatsNegativeValuesAsZero() {
        assertEquals("0 мин", DurationText.ofMinutes(-5));
    }
}
