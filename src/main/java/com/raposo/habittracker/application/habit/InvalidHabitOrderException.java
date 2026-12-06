package com.raposo.habittracker.application.habit;

import java.io.Serial;

public class InvalidHabitOrderException extends IllegalArgumentException {

	@Serial
	private static final long serialVersionUID = 1L;

	public InvalidHabitOrderException() {
		super("Habit order must contain valid, unique habit identities");
	}
}
