package com.raposo.habittracker.application.habit;

import java.io.Serial;

public class InvalidHabitNameException extends IllegalArgumentException {

	@Serial
	private static final long serialVersionUID = 1L;

	public InvalidHabitNameException() {
		super("Habit name cannot be null or blank");
	}
}
