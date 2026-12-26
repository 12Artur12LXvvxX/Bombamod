package com.bombamod.stats;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Comparator;

/**
 * Lokalne (nieserwerowe) liczniki do zakladki "Statystyki" w GUI.
 * Zliczane na podstawie zdarzen widzianych przez tego klienta od uruchomienia gry.
 */
public final class BombStats {

	public record Entry(String name, int count) {
	}

	private static final Map<String, Integer> PLANTED = new LinkedHashMap<>(); // kto odpalil bombe
	private static final Map<String, Integer> BOMBED = new LinkedHashMap<>();  // kto oberwal bomba

	private BombStats() {
	}

	public static void recordBombStart(String attackerName, String targetName) {
		PLANTED.merge(attackerName, 1, Integer::sum);
		BOMBED.merge(targetName, 1, Integer::sum);
	}

	public static List<Entry> topPlanters(int limit) {
		return top(PLANTED, limit);
	}

	public static List<Entry> topVictims(int limit) {
		return top(BOMBED, limit);
	}

	private static List<Entry> top(Map<String, Integer> map, int limit) {
		return map.entrySet().stream()
				.sorted(Comparator.<Map.Entry<String, Integer>>comparingInt(Map.Entry::getValue).reversed())
				.limit(limit)
				.map(e -> new Entry(e.getKey(), e.getValue()))
				.toList();
	}

	public static void clear() {
		PLANTED.clear();
		BOMBED.clear();
	}
}
