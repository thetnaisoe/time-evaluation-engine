package de.thetnaingsoe.timeeval.time;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TimeSetTest {

    // --- building sets ---

    @Test
    void sortsIntervalsByStart() {
        assertEquals(set("08:00-12:00", "13:00-17:00"), set("13:00-17:00", "08:00-12:00"));
    }

    @Test
    void mergesOverlappingIntervals() {
        assertEquals(set("08:00-13:00"), set("08:00-12:00", "11:00-13:00"));
    }

    @Test
    void mergesTouchingIntervals() {
        assertEquals(set("08:00-13:00"), set("08:00-12:00", "12:00-13:00"));
    }

    @Test
    void rejectsInvalidIntervals() {
        assertThrows(IllegalArgumentException.class, () -> new Interval(600, 600)); // zero length
        assertThrows(IllegalArgumentException.class, () -> new Interval(720, 600)); // end before start
        assertThrows(IllegalArgumentException.class, () -> new Interval(-1, 600));  // before 00:00
        assertThrows(IllegalArgumentException.class, () -> new Interval(600, 1441)); // after 24:00
    }

    // --- duration ---

    @Test
    void durationSkipsGaps() {
        // 4h + 4h; the lunch hour 12:00-13:00 is not counted
        assertEquals(480, set("08:00-12:00", "13:00-17:00").duration());
    }

    @Test
    void emptySetHasZeroDuration() {
        assertEquals(0, TimeSet.EMPTY.duration());
    }

    // --- union ---

    @Test
    void unionDoesNotCountOverlapTwice() {
        TimeSet union = set("08:00-12:00").union(set("10:00-14:00"));
        assertEquals(set("08:00-14:00"), union);
        assertEquals(360, union.duration());
    }

    @Test
    void unionWithEmptyChangesNothing() {
        assertEquals(set("08:00-12:00"), set("08:00-12:00").union(TimeSet.EMPTY));
    }

    // --- intersect ---

    @Test
    void intersectCutsAttendanceToWindow() {
        TimeSet attendance = set("07:00-12:00", "13:00-19:00");
        TimeSet window = set("08:00-17:00");
        assertEquals(set("08:00-12:00", "13:00-17:00"), attendance.intersect(window));
    }

    @Test
    void intersectWithoutOverlapIsEmpty() {
        assertEquals(TimeSet.EMPTY, set("08:00-12:00").intersect(set("13:00-17:00")));
    }

    @Test
    void intersectWithEmptyIsEmpty() {
        assertEquals(TimeSet.EMPTY, set("08:00-12:00").intersect(TimeSet.EMPTY));
    }

    @Test
    void intersectWorksWhenOneIntervalCoversSeveral() {
        TimeSet several = set("08:00-09:00", "10:00-11:00", "12:00-13:00");
        assertEquals(several, set("07:00-14:00").intersect(several));
    }

    // --- complement ---

    @Test
    void complementIsTheRestOfTheDay() {
        assertEquals(set("00:00-08:00", "17:00-24:00"), set("08:00-17:00").complement());
    }

    @Test
    void complementOfEmptyIsWholeDay() {
        assertEquals(1440, TimeSet.EMPTY.complement().duration());
    }

    @Test
    void complementTwiceGivesOriginal() {
        TimeSet original = set("00:00-02:00", "08:00-12:00", "22:00-24:00");
        assertEquals(original, original.complement().complement());
    }

    // --- minus ---

    @Test
    void minusKeepsWorkBeforeAndAfterWindow() {
        TimeSet attendance = set("07:00-19:00");
        TimeSet window = set("08:00-17:00");
        TimeSet outside = attendance.minus(window);
        assertEquals(set("07:00-08:00", "17:00-19:00"), outside);
        assertEquals(180, outside.duration());
    }

    @Test
    void minusIsEmptyWhenWorkIsInsideWindow() {
        assertEquals(TimeSet.EMPTY, set("09:00-12:00").minus(set("08:00-17:00")));
    }

    @Test
    void minusEmptyWindowKeepsAllAttendance() {
        // A day with no expected window means all attendance is outside it (see README, Assumptions).
        TimeSet attendance = set("10:00-14:00");
        assertEquals(attendance, attendance.minus(TimeSet.EMPTY));
    }

    // --- printing ---

    @Test
    void printsReadableTimes() {
        assertEquals("[08:00-12:00, 13:00-24:00]", set("08:00-12:00", "13:00-24:00").toString());
    }

    // --- reading "HH:mm" times ---

    @Test
    void readsTimes() {
        assertEquals(new Interval(480, 750), Interval.of("08:00", "12:30"));
        assertEquals(new Interval(1320, 1440), Interval.of("22:00", "24:00")); // 24:00 = end of day
        assertEquals(new Interval(480, 540), Interval.of("8:00", "9:00"));     // one-digit hour is fine
    }

    @Test
    void rejectsBadTimes() {
        assertThrows(IllegalArgumentException.class, () -> Interval.of("08:75", "09:00")); // minute > 59
        assertThrows(IllegalArgumentException.class, () -> Interval.of("8", "9"));         // no minutes
        assertThrows(IllegalArgumentException.class, () -> Interval.of(null, "09:00"));
        assertThrows(IllegalArgumentException.class, () -> Interval.of("23:00", "25:00")); // after 24:00
    }

    /** Test helper: set("08:00-12:00", "13:00-17:00"). */
    private static TimeSet set(String... ranges) {
        return new TimeSet(Arrays.stream(ranges)
                .map(range -> range.split("-"))
                .map(parts -> Interval.of(parts[0], parts[1]))
                .toList());
    }
}
