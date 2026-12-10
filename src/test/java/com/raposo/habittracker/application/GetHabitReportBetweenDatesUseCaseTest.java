package com.raposo.habittracker.application;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.raposo.habittracker.application.port.HabitEntryRepository;
import com.raposo.habittracker.application.port.HabitRepository;
import com.raposo.habittracker.application.report.HabitScoringGuide;
import com.raposo.habittracker.application.report.HabitReport;
import com.raposo.habittracker.application.report.HabitSummaryRow;
import com.raposo.habittracker.domain.DateRange;
import com.raposo.habittracker.domain.EntryKey;
import com.raposo.habittracker.domain.Habit;
import com.raposo.habittracker.domain.HabitCadence;
import com.raposo.habittracker.domain.HabitId;
import com.raposo.habittracker.domain.StoredEntry;

class GetHabitReportBetweenDatesUseCaseTest {

	@Test
	void givenDateRangeWhenExecuteThenQueryCurrentAndPreviousRanges() {
		DateRange currentRange = DateRange.of(LocalDate.of(2026, 5, 25), LocalDate.of(2026, 5, 31));
		DateRange previousRange = DateRange.of(LocalDate.of(2026, 5, 18), LocalDate.of(2026, 5, 24));
		SpyHabitEntryRepository entryRepository = new SpyHabitEntryRepository();
		HabitRepository habitRepository = new StubHabitRepository(List.of());

		GetHabitReportBetweenDatesUseCase useCase = new GetHabitReportBetweenDatesUseCase(entryRepository,
				habitRepository);

		useCase.execute(currentRange);

		assertEquals(List.of(currentRange, previousRange), entryRepository.queriedRanges());
	}

	@Test
	void givenTrackingStartDateWhenExecuteThenIgnorePreviousDaysBeforeTrackingStarted() {
		DateRange currentRange = DateRange.of(LocalDate.of(2026, 5, 25), LocalDate.of(2026, 5, 31));
		DateRange previousRange = DateRange.of(LocalDate.of(2026, 5, 18), LocalDate.of(2026, 5, 24));
		SpyHabitEntryRepository entryRepository = new SpyHabitEntryRepository();
		Habit sleep = new Habit(HabitId.of("Sleep-id"), "Sleep", HabitCadence.DAILY, true);
		HabitRepository habitRepository = new StubHabitRepository(List.of(sleep));
		entryRepository.earliestEntryDate = Optional.of(LocalDate.of(2026, 5, 22));
		entryRepository.entriesByRange.put(previousRange,
				Map.of(new EntryKey(LocalDate.of(2026, 5, 22), sleep.id()), new StoredEntry(3.0, "")));
		entryRepository.entriesByRange.put(currentRange,
				Map.of(new EntryKey(LocalDate.of(2026, 5, 25), sleep.id()), new StoredEntry(3.0, "")));

		GetHabitReportBetweenDatesUseCase useCase = new GetHabitReportBetweenDatesUseCase(entryRepository,
				habitRepository);

		HabitReport report = useCase.execute(currentRange);

		HabitSummaryRow row = report.summary().stream().filter(summaryRow -> summaryRow.habitName().equals("Sleep"))
				.findFirst().orElseThrow();

		assertEquals(1.0, row.previousPeriodScore(), 0.000001);
		assertEquals(1, row.previousRecordedDays());
		assertEquals(2, row.previousMissingDays());
	}

	private static class SpyHabitEntryRepository implements HabitEntryRepository {
		private final List<DateRange> queriedRanges = new ArrayList<>();
		private final Map<DateRange, Map<EntryKey, StoredEntry>> entriesByRange = new HashMap<>();
		private Optional<LocalDate> earliestEntryDate = Optional.empty();

		@Override
		public Map<EntryKey, StoredEntry> findEntriesBetweenDates(LocalDate startDate, LocalDate endDate) {

			DateRange range = DateRange.of(startDate, endDate);
			queriedRanges.add(range);

			return entriesByRange.getOrDefault(range, Map.of());
		}

		@Override
		public Map<HabitId, StoredEntry> findEntriesByDate(LocalDate date) {
			throw new UnsupportedOperationException();
		}

		@Override
		public Optional<StoredEntry> findEntry(LocalDate date, HabitId habitId) {
			throw new UnsupportedOperationException();
		}

		@Override
		public boolean createEntry(LocalDate date, HabitId habitId, StoredEntry entry) {
			throw new UnsupportedOperationException();
		}

		@Override
		public boolean updateEntry(LocalDate date, HabitId habitId, StoredEntry entry) {
			throw new UnsupportedOperationException();
		}

		@Override
		public List<HabitScoringGuide> findScoringGuidesBetweenDates(LocalDate startDate, LocalDate endDate) {
			return List.of();
		}

		@Override
		public Optional<LocalDate> findEarliestEntryDate() {
			return earliestEntryDate;
		}

		List<DateRange> queriedRanges() {
			return queriedRanges;
		}
	}

	private static class StubHabitRepository implements HabitRepository {

		private final List<Habit> habits;

		StubHabitRepository(List<Habit> habits) {
			this.habits = List.copyOf(habits);
		}

		@Override
		public List<Habit> findAll() {
			return habits;
		}

		@Override
		public boolean create(Habit habit) {
			throw new UnsupportedOperationException();
		}

		@Override
		public boolean setActive(HabitId habitId, boolean active) {
			throw new UnsupportedOperationException();
		}

		@Override
		public RenameResult rename(HabitId habitId, String name) {
			throw new UnsupportedOperationException();
		}

		@Override
		public boolean reorder(List<HabitId> habitIds) {
			throw new UnsupportedOperationException();
		}

		@Override
		public boolean setScoringGuide(HabitId habitId, String scoringGuide) {
			throw new UnsupportedOperationException();
		}

		@Override
		public Optional<Habit> findById(HabitId id) {
			throw new UnsupportedOperationException();
		}

		@Override
		public List<Habit> findActive() {
			throw new UnsupportedOperationException();
		}
	}
}
