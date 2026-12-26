package com.bombamod.state;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Trzyma informacje o aktualnie tykajacych bombach, zsynchronizowane
 * pakietem BombStartS2CPayload. Kazdy klient z modem liczy czas lokalnie.
 */
public final class BombState {

	public static final class ActiveBomb {
		public final UUID targetUuid;
		public final String targetName;
		public final UUID attackerUuid;
		public final String attackerName;
		public final long endTimeMillis;
		public final long startTimeMillis;

		public boolean detonationEffectPlayed = false;
		public boolean detonationLogged = false;
		/** Ostatnia pelna sekunda, dla ktorej zagrano dzwiek "tyk" (heartbeat). */
		public int lastHeartbeatSecond = Integer.MIN_VALUE;

		public ActiveBomb(UUID targetUuid, String targetName, UUID attackerUuid, String attackerName, long endTimeMillis) {
			this.targetUuid = targetUuid;
			this.targetName = targetName;
			this.attackerUuid = attackerUuid;
			this.attackerName = attackerName;
			this.endTimeMillis = endTimeMillis;
			this.startTimeMillis = System.currentTimeMillis();
		}

		/** Sekundy pozostale do wybuchu, zaokraglone w gore, min. 0. */
		public int secondsLeft() {
			long diff = endTimeMillis - System.currentTimeMillis();
			if (diff <= 0) return 0;
			return (int) Math.ceil(diff / 1000.0);
		}

		/** Ulamkowy postep 0..1 do animacji (0 = start, 1 = wybuch). */
		public float progress(int totalDurationSeconds) {
			long totalMs = totalDurationSeconds * 1000L;
			long elapsed = totalMs - (endTimeMillis - System.currentTimeMillis());
			float p = (float) elapsed / (float) totalMs;
			return Math.max(0f, Math.min(1f, p));
		}

		public boolean isDone() {
			return System.currentTimeMillis() >= endTimeMillis;
		}
	}

	private static final Map<UUID, ActiveBomb> ACTIVE = new ConcurrentHashMap<>();

	private BombState() {
	}

	public static void start(UUID target, String targetName, UUID attacker, String attackerName, int durationSeconds) {
		ACTIVE.put(target, new ActiveBomb(target, targetName, attacker, attackerName,
				System.currentTimeMillis() + durationSeconds * 1000L));
	}

	public static ActiveBomb get(UUID target) {
		return ACTIVE.get(target);
	}

	public static boolean isBombed(UUID target) {
		return ACTIVE.containsKey(target);
	}

	public static Map<UUID, ActiveBomb> all() {
		return ACTIVE;
	}

	public static void remove(UUID target) {
		ACTIVE.remove(target);
	}
}
