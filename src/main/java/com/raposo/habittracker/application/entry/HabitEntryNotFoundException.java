package com.raposo.habittracker.application.entry;

import java.io.Serial;
import java.time.LocalDate;

import com.raposo.habittracker.domain.HabitId;

public class HabitEntryNotFoundException extends RuntimeException {

	@Serial
	private static final long serialVersionUID = 1L;

	public HabitEntryNotFoundException(LocalDate date, HabitId habitId) {
		super("Entry not found for habit " + habitId.value() + " on " + date);
	}
}
