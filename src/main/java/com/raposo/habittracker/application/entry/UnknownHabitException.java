package com.raposo.habittracker.application.entry;

import java.io.Serial;

import com.raposo.habittracker.domain.HabitId;

public class UnknownHabitException extends RuntimeException {

	@Serial
	private static final long serialVersionUID = 1L;

	public UnknownHabitException(HabitId habitId) {
		super("Unknown habit: " + habitId.value());
	}
}
