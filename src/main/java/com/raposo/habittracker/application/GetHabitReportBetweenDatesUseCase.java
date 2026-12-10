package com.raposo.habittracker.application;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import com.raposo.habittracker.application.port.HabitEntryRepository;
import com.raposo.habittracker.application.port.HabitRepository;
import com.raposo.habittracker.application.report.HabitReport;
import com.raposo.habittracker.domain.DateRange;
import com.raposo.habittracker.domain.EntryKey;
import com.raposo.habittracker.domain.Habit;
import com.raposo.habittracker.domain.HabitId;
import com.raposo.habittracker.domain.StoredEntry;

public class GetHabitReportBetweenDatesUseCase {

	private final HabitEntryRepository entryRepository;
	private final HabitRepository habitRepository;
	private final HabitReportBuilder reportBuilder;

	public GetHabitReportBetweenDatesUseCase(HabitEntryRepository entryRepository, HabitRepository habitRepository) {
		this.entryRepository = entryRepository;
		this.habitRepository = habitRepository;
		this.reportBuilder = new HabitReportBuilder();
	}

	public HabitReport execute(DateRange currentRange) {
		List<Habit> habits = habitRepository.findAll();
		Map<HabitId, Habit> habitsById = habits.stream().collect(Collectors.toMap(habit -> habit.id(), habit -> habit));

		DateRange previousRange = currentRange.previousEquivalent();
		Map<EntryKey, StoredEntry> currentEntries = entryRepository.findEntriesBetweenDates(currentRange.startDate(),
				currentRange.endDate());

		Map<EntryKey, StoredEntry> previousEntries = entryRepository.findEntriesBetweenDates(previousRange.startDate(),
				previousRange.endDate());

		Optional<LocalDate> trackingStartDate = entryRepository.findEarliestEntryDate();

		HabitReport report = reportBuilder.build(habitsById, currentEntries, currentRange, previousEntries,
				previousRange, trackingStartDate);
		return new HabitReport(report.context(), report.currentRange(), report.previousRange(), report.entries(),
				report.summary(),
				entryRepository.findScoringGuidesBetweenDates(previousRange.startDate(), currentRange.endDate()));
	}
}
