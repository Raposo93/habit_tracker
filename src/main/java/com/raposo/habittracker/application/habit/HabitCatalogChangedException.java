package com.raposo.habittracker.application.habit;

import java.io.Serial;

public class HabitCatalogChangedException extends RuntimeException {

	@Serial
	private static final long serialVersionUID = 1L;

	public HabitCatalogChangedException() {
		super("Habit order must match the current complete catalog");
	}
}
