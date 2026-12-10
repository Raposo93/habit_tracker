package com.raposo.habittracker.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.raposo.habittracker.application.report.HabitReport;
import com.raposo.habittracker.application.report.HabitSummaryRow;
import com.raposo.habittracker.application.report.Trend;
import com.raposo.habittracker.domain.DateRange;
import com.raposo.habittracker.domain.EntryKey;
import com.raposo.habittracker.domain.Habit;
import com.raposo.habittracker.domain.HabitCadence;
import com.raposo.habittracker.domain.HabitId;
import com.raposo.habittracker.domain.StoredEntry;

class HabitReportBuilderTest {

    private static final double ASSERTION_DELTA = 0.000001;

    private final HabitReportBuilder builder = new HabitReportBuilder();

    @Test
    void givenCurrentEntriesWhenBuildThenCalculateCurrentSummaryWithMissingDays() {
        DateRange currentRange = weekStarting(2026, 5, 25);
        DateRange previousRange = weekStarting(2026, 5, 18);
        HabitId sleepId = HabitId.of("Sleep-id");

        Map<EntryKey, StoredEntry> currentEntries = Map.of(
                key(sleepId, 2026, 5, 25), entry(3.0),
                key(sleepId, 2026, 5, 26), entry(1.0));

        HabitReport report = builder.build(
                catalog(sleepId, "Sleep"),
                currentEntries,
                currentRange,
                Map.of(),
                previousRange,
                noTrackingStartDate());

        HabitSummaryRow row = summaryRowFor(report, "Sleep");

        assertEquals("Sleep", row.habitName());
        assertEquals(0.0, row.previousPeriodScore(), ASSERTION_DELTA);
        assertEquals(4.0 / 7.0, row.currentPeriodScore(), ASSERTION_DELTA);
        assertEquals(0.0, row.delta(), ASSERTION_DELTA);
        assertEquals(Trend.NO_BASELINE, row.trend());
        assertEquals(0, row.previousRecordedDays());
        assertEquals(7, row.previousMissingDays());
        assertEquals(2, row.currentRecordedDays());
        assertEquals(5, row.currentMissingDays());
    }

    @Test
    void givenCurrentAndPreviousEntriesWhenBuildThenCompareCurrentRangeWithPreviousRange() {
        DateRange currentRange = weekStarting(2026, 5, 25);
        DateRange previousRange = weekStarting(2026, 5, 18);
        HabitId exerciseId = HabitId.of("Exercise-id");

        Map<EntryKey, StoredEntry> currentEntries = Map.of(
                key(exerciseId, 2026, 5, 25), entry(3.0),
                key(exerciseId, 2026, 5, 26), entry(2.0));

        Map<EntryKey, StoredEntry> previousEntries = Map.of(
                key(exerciseId, 2026, 5, 18), entry(1.0),
                key(exerciseId, 2026, 5, 19), entry(1.0));

        HabitReport report = builder.build(
                catalog(exerciseId, "Exercise"),
                currentEntries,
                currentRange,
                previousEntries,
                previousRange,
                noTrackingStartDate());

        HabitSummaryRow row = summaryRowFor(report, "Exercise");

        assertEquals(2.0 / 7.0, row.previousPeriodScore(), ASSERTION_DELTA);
        assertEquals(5.0 / 7.0, row.currentPeriodScore(), ASSERTION_DELTA);
        assertEquals(3.0 / 7.0, row.delta(), ASSERTION_DELTA);
        assertEquals(Trend.IMPROVED, row.trend());
        assertEquals(2, row.previousRecordedDays());
        assertEquals(5, row.previousMissingDays());
        assertEquals(2, row.currentRecordedDays());
        assertEquals(5, row.currentMissingDays());
    }

    @Test
    void givenCurrentPeriodScoreGreaterThanPreviousPeriodScoreWhenBuildThenMarkImprovedTrend() {
        DateRange currentRange = weekStarting(2026, 5, 25);
        DateRange previousRange = weekStarting(2026, 5, 18);
        HabitId readingId = HabitId.of("Reading-id");

        HabitReport report = builder.build(
                catalog(readingId, "Reading"),
                Map.of(key(readingId, 2026, 5, 25), entry(3.0)),
                currentRange,
                Map.of(key(readingId, 2026, 5, 18), entry(1.0)),
                previousRange,
                noTrackingStartDate());

        HabitSummaryRow row = summaryRowFor(report, "Reading");

        assertEquals(Trend.IMPROVED, row.trend());
        assertEquals(2.0 / 7.0, row.delta(), ASSERTION_DELTA);
    }

    @Test
    void givenCurrentPeriodScoreLessThanPreviousPeriodScoreWhenBuildThenMarkWorsenedTrend() {
        DateRange currentRange = weekStarting(2026, 5, 25);
        DateRange previousRange = weekStarting(2026, 5, 18);
        HabitId readingId = HabitId.of("Reading-id");

        HabitReport report = builder.build(
                catalog(readingId, "Reading"),
                Map.of(key(readingId, 2026, 5, 25), entry(1.0)),
                currentRange,
                Map.of(key(readingId, 2026, 5, 18), entry(3.0)),
                previousRange,
                noTrackingStartDate());

        HabitSummaryRow row = summaryRowFor(report, "Reading");

        assertEquals(Trend.WORSENED, row.trend());
        assertEquals(-2.0 / 7.0, row.delta(), ASSERTION_DELTA);
    }

    @Test
    void givenHabitOnlyExistsInPreviousRangeWhenBuildThenIncludeItInSummary() {
        DateRange currentRange = weekStarting(2026, 5, 25);
        DateRange previousRange = weekStarting(2026, 5, 18);
        HabitId oldHabitId = HabitId.of("Old habit-id");

        HabitReport report = builder.build(
                catalog(oldHabitId, "Old habit"),
                Map.of(),
                currentRange,
                Map.of(key(oldHabitId, 2026, 5, 18), entry(3.0)),
                previousRange,
                noTrackingStartDate());

        HabitSummaryRow row = summaryRowFor(report, "Old habit");

        assertEquals("Old habit", row.habitName());
        assertEquals(3.0 / 7.0, row.previousPeriodScore(), ASSERTION_DELTA);
        assertEquals(0.0, row.currentPeriodScore(), ASSERTION_DELTA);
        assertEquals(-3.0 / 7.0, row.delta(), ASSERTION_DELTA);
        assertEquals(Trend.WORSENED, row.trend());
        assertEquals(1, row.previousRecordedDays());
        assertEquals(6, row.previousMissingDays());
        assertEquals(0, row.currentRecordedDays());
        assertEquals(7, row.currentMissingDays());
    }

    @Test
    void givenPreviousRangeBeforeTrackingStartWhenBuildThenIgnoreDaysBeforeTrackingStart() {
        DateRange currentRange = weekStarting(2026, 5, 25);
        DateRange previousRange = weekStarting(2026, 5, 18);
        HabitId sleepId = HabitId.of("Sleep-id");

        HabitReport report = builder.build(
                catalog(sleepId, "Sleep"),
                Map.of(key(sleepId, 2026, 5, 25), entry(3.0)),
                currentRange,
                Map.of(key(sleepId, 2026, 5, 22), entry(3.0)),
                previousRange,
                Optional.of(LocalDate.of(2026, 5, 22)));

        HabitSummaryRow row = summaryRowFor(report, "Sleep");

        assertEquals(1.0, row.previousPeriodScore(), ASSERTION_DELTA);
        assertEquals(1, row.previousRecordedDays());
        assertEquals(2, row.previousMissingDays());
    }

    @Test
    void givenPreviousRangeAfterTrackingStartWithoutEntriesWhenBuildThenUseZeroBaseline() {
        DateRange currentRange = weekStarting(2026, 5, 25);
        DateRange previousRange = weekStarting(2026, 5, 18);
        HabitId sleepId = HabitId.of("Sleep-id");

        HabitReport report = builder.build(
                catalog(sleepId, "Sleep"),
                Map.of(key(sleepId, 2026, 5, 25), entry(3.0)),
                currentRange,
                Map.of(),
                previousRange,
                Optional.of(LocalDate.of(2026, 5, 18)));

        HabitSummaryRow row = summaryRowFor(report, "Sleep");

        assertEquals(0.0, row.previousPeriodScore(), ASSERTION_DELTA);
        assertEquals(3.0 / 7.0, row.currentPeriodScore(), ASSERTION_DELTA);
        assertEquals(3.0 / 7.0, row.delta(), ASSERTION_DELTA);
        assertEquals(Trend.IMPROVED, row.trend());
        assertEquals(0, row.previousRecordedDays());
        assertEquals(7, row.previousMissingDays());
    }

    @Test
    void givenEntryWithUnknownHabitIdWhenBuildThenThrowIllegalStateException() {
        DateRange currentRange = weekStarting(2026, 5, 25);
        DateRange previousRange = weekStarting(2026, 5, 18);
        HabitId sleepId = HabitId.of("Sleep-id");
        
        Map<EntryKey, StoredEntry> currentEntries = Map.of(
                key(sleepId, 2026, 5, 25), entry(3.0),
                key(sleepId, 2026, 5, 26), entry(1.0));

    	assertThrows(IllegalStateException.class, () -> builder.build(catalog(HabitId.of("wrong-id"), "Sleep"),
                currentEntries,
                currentRange,
                Map.of(),
                previousRange,
                noTrackingStartDate()));
    }

    @Test
    void givenHabitsWithDifferentIdOrderWhenBuildThenSortByHabitName(){
    	DateRange currentRange = weekStarting(2026, 5, 25);
        DateRange previousRange = weekStarting(2026, 5, 18);
        
        HabitId sleepId = HabitId.of("a-id");
        String sleepName = "Sleep";
        Habit sleep = new Habit(sleepId, sleepName, HabitCadence.DAILY, true);

        HabitId exerciseId = HabitId.of("z-id");
        String exerciseName = "Exercise";
        Habit exercise = new Habit(exerciseId, exerciseName, HabitCadence.DAILY, true);
        
        Map<HabitId, Habit> habitsById = Map.of(
        		sleepId, sleep,
        		exerciseId, exercise);
        
        Map<EntryKey, StoredEntry> currentEntries = Map.of(
                key(sleepId, 2026, 5, 25), entry(3.0),
                key(exerciseId, 2026, 5, 25), entry(1.0));

        HabitReport report = builder.build(
        		habitsById,
                currentEntries,
                currentRange,
                Map.of(),
                previousRange,
                noTrackingStartDate());
        
        List<String> entryHabitNames= report.entries().stream().map(entry -> entry.habitName()).toList();
        List<String> summaryHabitNames= report.summary().stream().map(summary -> summary.habitName()).toList();
        
        List<String> expectedOrder = List.of(exerciseName, sleepName);

        assertEquals(expectedOrder, entryHabitNames);
        assertEquals(expectedOrder, summaryHabitNames);
    }

    private static Map<HabitId, Habit> catalog(HabitId habitId, String name) {
        Habit habit = new Habit(habitId, name, HabitCadence.DAILY, true);
        return Map.of(habitId, habit);
    }

    private static HabitSummaryRow summaryRowFor(HabitReport report, String habit) {
        return report.summary().stream()
                .filter(row -> row.habitName().equals(habit))
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        "Missing summary row for habit: " + habit));
    }

    private static DateRange weekStarting(int year, int month, int day) {
        LocalDate start = LocalDate.of(year, month, day);
        return DateRange.of(start, start.plusDays(6));
    }

    private static EntryKey key(HabitId habitId, int year, int month, int day) {
        return new EntryKey(LocalDate.of(year, month, day), habitId);
    }

    private static StoredEntry entry(double score) {
        return new StoredEntry(score, "");
    }

    private static Optional<LocalDate> noTrackingStartDate() {
        return Optional.empty();
    }
}