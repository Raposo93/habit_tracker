package com.raposo.habittracker.application.habit;

import java.io.Serial;

public class InvalidHabitCadenceException extends IllegalArgumentException {

	@Serial
	private static final long serialVersionUID = 1L;

	private InvalidHabitCadenceException(String message) {
		super(message);
	}

	public static InvalidHabitCadenceException missing() {
		return new InvalidHabitCadenceException("Habit cadence cannot be null or blank");
	}

	public static InvalidHabitCadenceException unsupported(String cadence) {
		return new InvalidHabitCadenceException("Unsupported habit cadence: " + cadence);
	}
}
