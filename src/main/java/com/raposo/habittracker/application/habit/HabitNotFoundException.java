package com.raposo.habittracker.application.habit;

import java.io.Serial;

import com.raposo.habittracker.domain.HabitId;

public class HabitNotFoundException extends RuntimeException {

	@Serial
	private static final long serialVersionUID = 1L;

	public HabitNotFoundException(HabitId habitId) {
		super("Habit not found: " + habitId.value());
	}
}
