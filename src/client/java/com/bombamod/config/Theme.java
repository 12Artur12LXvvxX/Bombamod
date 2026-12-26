package com.bombamod.config;

import java.util.List;

/** Gotowe presety kolorystyczne do zakladki "Motyw". */
public record Theme(String name, int accentColor, int backgroundColor) {

	public static final List<Theme> PRESETS = List.of(
			new Theme("Czerwony", 0xFFE53935, 0xE6141414),
			new Theme("Niebieski", 0xFF2196F3, 0xE610161E),
			new Theme("Fioletowy", 0xFF9C27B0, 0xE6160a1e),
			new Theme("Zielony", 0xFF43A047, 0xE60f1a10),
			new Theme("Zloty", 0xFFFFB300, 0xE61a1710),
			new Theme("Mono", 0xFFBDBDBD, 0xE60d0d0d)
	);

	public void applyTo(ModSettings settings) {
		settings.themeName = name;
		settings.accentColor = accentColor;
		settings.backgroundColor = backgroundColor;
	}
}
