package com.bombamod.stats;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/** Krotki log ostatnich zdarzen BOMBAMOD, pokazywany w zakladce "Historia". */
public final class BombHistory {

	public record Entry(String text, String time) {
	}

	private static final int MAX_ENTRIES = 40;
	private static final Deque<Entry> ENTRIES = new ArrayDeque<>();
	private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

	private BombHistory() {
	}

	public static void add(String text) {
		ENTRIES.addFirst(new Entry(text, LocalTime.now().format(FORMAT)));
		while (ENTRIES.size() > MAX_ENTRIES) {
			ENTRIES.removeLast();
		}
	}

	public static List<Entry> recent() {
		return List.copyOf(ENTRIES);
	}

	public static void clear() {
		ENTRIES.clear();
	}
}
