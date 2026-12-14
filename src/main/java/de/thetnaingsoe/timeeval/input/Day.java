package de.thetnaingsoe.timeeval.input;

import de.thetnaingsoe.timeeval.time.TimeSet;

import java.time.DayOfWeek;
import java.time.LocalDate;

/**
 * Everything the rules need to know about one day.
 *
 * @param date            the calendar day
 * @param holiday         true if the day is a public holiday
 * @param expectedMinutes expected working duration in minutes (0 on days off)
 * @param expectedWindow  expected working time window (empty on days off)
 * @param attendance      the minutes actually worked
 */
public record Day(LocalDate date, boolean holiday, int expectedMinutes, TimeSet expectedWindow, TimeSet attendance) {

    /** The weekday always comes from the date, so the two can never disagree. */
    public DayOfWeek weekday() {
        return date.getDayOfWeek();
    }
}
