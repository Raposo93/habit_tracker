package com.raposo.habittracker.application.habit;

import java.io.Serial;

public class HabitNameAlreadyExistsException extends RuntimeException {

	@Serial
	private static final long serialVersionUID = 1L;

	public HabitNameAlreadyExistsException(String name) {
		super("Habit name already exists: " + name);
	}
}
