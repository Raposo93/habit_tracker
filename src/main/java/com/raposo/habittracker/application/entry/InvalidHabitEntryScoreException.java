package com.raposo.habittracker.application.entry;

import java.io.Serial;

public final class InvalidHabitEntryScoreException extends IllegalArgumentException {

	@Serial
	private static final long serialVersionUID = 1L;

	private InvalidHabitEntryScoreException(String message) {
		super(message);
	}

	public static InvalidHabitEntryScoreException missing() {
		return new InvalidHabitEntryScoreException("Score cannot be null");
	}

	public static InvalidHabitEntryScoreException outsideAllowedRange() {
		return new InvalidHabitEntryScoreException("Score must be between 0 and 3");
	}
}
