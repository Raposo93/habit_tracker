package com.raposo.habittracker.application;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.time.temporal.TemporalAdjusters;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import com.raposo.habittracker.application.report.EntryReportRow;
import com.raposo.habittracker.application.report.HabitReport;
import com.raposo.habittracker.application.report.HabitSummaryRow;
import com.raposo.habittracker.application.report.ReportContext;
import com.raposo.habittracker.application.report.Trend;
import com.raposo.habittracker.domain.DateRange;
import com.raposo.habittracker.domain.EntryKey;
import com.raposo.habittracker.domain.Habit;
import com.raposo.habittracker.domain.HabitId;
import com.raposo.habittracker.domain.StoredEntry;

public class HabitReportBuilder {

	public HabitReport build(Map<HabitId, Habit> habitsById, Map<EntryKey, StoredEntry> currentEntries,
			DateRange currentRange, Map<EntryKey, StoredEntry> previousEntries, DateRange previousRange,
			Optional<LocalDate> trackingStartDate) {
		ReportContext context = new ReportContext("0 = bad, 1 = weak, 2 = acceptable, 3 = good",
				"Week starts on Monday and ends on Sunday",
				"Missing entry means no stored data; period score treats it as 0");

		List<EntryReportRow> entryRows = currentEntries.entrySet().stream()
				.sorted(Comparator.comparing((Map.Entry<EntryKey, StoredEntry> entry) -> entry.getKey().entryDate())
						.thenComparing(entry -> {
							HabitId habitId = entry.getKey().habitId();
							return resolveHabitName(habitsById, habitId);
						}))
				.map(entry -> {
					HabitId habitId = entry.getKey().habitId();
					String habitName = resolveHabitName(habitsById, habitId);
					return toEntryReportRow(entry.getKey(), entry.getValue(), habitName);
				}).toList();

		List<HabitSummaryRow> summaryRows = buildSummaryRows(currentEntries, currentRange, previousEntries,
				previousRange, trackingStartDate, habitsById);
		return new HabitReport(context, currentRange, previousRange, entryRows, summaryRows);
	}

	private String resolveHabitName(Map<HabitId, Habit> habitsById, HabitId habitId) {
		Habit habit = habitsById.get(habitId);
		if (habit == null) {
			throw new IllegalStateException("habitId: " + habitId + " not found in created Habits");
		}
		return habit.name();
	}

	private EntryReportRow toEntryReportRow(EntryKey key, StoredEntry entry, String habitName) {
		LocalDate entryDate = key.entryDate();

		String weekday = entryDate.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH);

		LocalDate weekStart = entryDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));

		return new EntryReportRow(entryDate, weekday, weekStart, habitName, entry.score(), entry.note());
	}

	private List<HabitSummaryRow> buildSummaryRows(Map<EntryKey, StoredEntry> currentEntries, DateRange currentRange,
			Map<EntryKey, StoredEntry> previousEntries, DateRange previousRange, Optional<LocalDate> trackingStartDate,
			Map<HabitId, Habit> habitsById) {
		return Stream.concat(currentEntries.keySet().stream(), previousEntries.keySet().stream()).map(EntryKey::habitId)
				.distinct().sorted(
						Comparator.comparing(habitId -> resolveHabitName(habitsById, habitId))
						).map(habitId -> {
					String habitName = resolveHabitName(habitsById, habitId);
					return toHabitSummaryRow(habitId, currentEntries, currentRange, previousEntries, previousRange,
							trackingStartDate, habitName);
				}).toList();
	}

	private HabitSummaryRow toHabitSummaryRow(HabitId habitId, Map<EntryKey, StoredEntry> currentEntries,
			DateRange currentRange, Map<EntryKey, StoredEntry> previousEntries, DateRange previousRange,
			Optional<LocalDate> trackingStartDate, String habitName) {

		int previousEvaluableDays = evaluableDays(previousRange, trackingStartDate);
		int currentEvaluableDays = evaluableDays(currentRange, trackingStartDate);

		double previousPeriodScore = periodScoreForHabit(habitId, previousEntries, trackingStartDate,
				previousEvaluableDays);

		double currentPeriodScore = periodScoreForHabit(habitId, currentEntries, trackingStartDate,
				currentEvaluableDays);

		int previousRecordedDays = recordedDaysForHabit(habitId, previousEntries, trackingStartDate);
		int previousMissingDays = previousEvaluableDays - previousRecordedDays;

		int currentRecordedDays = recordedDaysForHabit(habitId, currentEntries, trackingStartDate);
		int currentMissingDays = currentEvaluableDays - currentRecordedDays;

		boolean hasBaseline = trackingStartDate.map(startDate -> previousEvaluableDays > 0)
				.orElse(previousRecordedDays > 0);

		double delta = hasBaseline ? currentPeriodScore - previousPeriodScore : 0;

		return new HabitSummaryRow(habitName, previousPeriodScore, currentPeriodScore, delta,
				trendFrom(delta, hasBaseline), previousRecordedDays, previousMissingDays, currentRecordedDays,
				currentMissingDays);
	}

	private double periodScoreForHabit(HabitId habitId, Map<EntryKey, StoredEntry> entries,
			Optional<LocalDate> trackingStartDate, int evaluableDays) {
		if (evaluableDays == 0) {
			return 0;
		}

		double totalScore = entries.entrySet().stream().filter(entry -> entry.getKey().habitId().equals(habitId))
				.filter(entry -> isEvaluableDate(entry.getKey().entryDate(), trackingStartDate))
				.mapToDouble(entry -> entry.getValue().score()).sum();

		return totalScore / evaluableDays;
	}

	private int recordedDaysForHabit(HabitId habitId, Map<EntryKey, StoredEntry> entries,
			Optional<LocalDate> trackingStartDate) {

		return (int) entries.keySet().stream().filter(key -> key.habitId().equals(habitId))
				.filter(key -> isEvaluableDate(key.entryDate(), trackingStartDate)).count();
	}

	private Trend trendFrom(double delta, boolean hasBaseline) {
		if (!hasBaseline) {
			return Trend.NO_BASELINE;
		}

		if (delta > 0) {
			return Trend.IMPROVED;
		}

		if (delta < 0) {
			return Trend.WORSENED;
		}

		return Trend.STABLE;
	}

	private int evaluableDays(DateRange range, Optional<LocalDate> trackingStartDate) {

		LocalDate effectiveStartDate = trackingStartDate.filter(startDate -> startDate.isAfter(range.startDate()))
				.orElse(range.startDate());

		if (effectiveStartDate.isAfter(range.endDate())) {
			return 0;
		}

		return (int) DateRange.of(effectiveStartDate, range.endDate()).daysInclusive();
	}

	private boolean isEvaluableDate(LocalDate date, Optional<LocalDate> trackingStartDate) {

		return trackingStartDate.map(startDate -> !date.isBefore(startDate)).orElse(true);
	}
}
