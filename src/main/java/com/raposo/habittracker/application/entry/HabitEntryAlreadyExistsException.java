package com.raposo.habittracker.application.entry;

import java.io.Serial;
import java.time.LocalDate;

import com.raposo.habittracker.domain.HabitId;

public class HabitEntryAlreadyExistsException extends RuntimeException {

	@Serial
	private static final long serialVersionUID = 1L;

	public HabitEntryAlreadyExistsException(LocalDate date, HabitId habitId) {
		super("Entry already exists for habit " + habitId.value() + " on " + date);
	}
}
