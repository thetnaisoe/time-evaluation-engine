package de.thetnaingsoe.timeeval.time;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * A set of minutes within one day, stored as a list of intervals.
 *
 * <p>The constructor always sorts the intervals and merges the ones that overlap or touch.
 * So the same minutes always give the same list, which makes {@code equals} and all operations simple.
 * A TimeSet never changes: every operation returns a new one.
 */
public record TimeSet(List<Interval> intervals) {

    public static final TimeSet EMPTY = new TimeSet(List.of());

    public TimeSet {
        intervals = sortAndMerge(intervals);
    }

    public static TimeSet of(Interval... intervals) {
        return new TimeSet(List.of(intervals));
    }

    /** Minutes that are in this set, in the other set, or in both. */
    public TimeSet union(TimeSet other) {
        List<Interval> all = new ArrayList<>(intervals);
        all.addAll(other.intervals);
        return new TimeSet(all);
    }

    /** Minutes that are in both sets. */
    public TimeSet intersect(TimeSet other) {
        // Walk through both sorted lists side by side and keep the overlapping parts.
        List<Interval> result = new ArrayList<>();
        int i = 0;
        int j = 0;
        while (i < intervals.size() && j < other.intervals.size()) {
            Interval a = intervals.get(i);
            Interval b = other.intervals.get(j);
            int start = Math.max(a.start(), b.start());
            int end = Math.min(a.end(), b.end());
            if (start < end) {
                result.add(new Interval(start, end));
            }
            // The interval that ends first cannot overlap anything later in the other list.
            if (a.end() < b.end()) {
                i++;
            } else {
                j++;
            }
        }
        return new TimeSet(result);
    }

    /** All minutes of the day that are not in this set (the gaps, from 00:00 to 24:00). */
    public TimeSet complement() {
        List<Interval> gaps = new ArrayList<>();
        int gapStart = 0;
        for (Interval interval : intervals) {
            if (gapStart < interval.start()) {
                gaps.add(new Interval(gapStart, interval.start()));
            }
            gapStart = interval.end();
        }
        if (gapStart < Interval.MINUTES_PER_DAY) {
            gaps.add(new Interval(gapStart, Interval.MINUTES_PER_DAY));
        }
        return new TimeSet(gaps);
    }

    /** Minutes in this set but not in the other one. Same as: this intersect (complement of other). */
    public TimeSet minus(TimeSet other) {
        return intersect(other.complement());
    }

    /** Total minutes. Gaps between intervals are not counted. */
    public int duration() {
        return intervals.stream().mapToInt(Interval::duration).sum();
    }

    /** Prints as "[08:00-12:00, 13:00-17:00]". */
    @Override
    public String toString() {
        return intervals.toString();
    }

    private static List<Interval> sortAndMerge(List<Interval> input) {
        List<Interval> sorted = new ArrayList<>(input);
        sorted.sort(Comparator.comparingInt(Interval::start));

        List<Interval> merged = new ArrayList<>();
        for (Interval next : sorted) {
            boolean overlapsOrTouchesLast = !merged.isEmpty() && next.start() <= merged.getLast().end();
            if (overlapsOrTouchesLast) {
                Interval last = merged.removeLast();
                merged.add(new Interval(last.start(), Math.max(last.end(), next.end())));
            } else {
                merged.add(next);
            }
        }
        return List.copyOf(merged);
    }
}
