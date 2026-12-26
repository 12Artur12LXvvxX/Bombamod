package com.bombamod.effect;

/**
 * Czysto kosmetyczny efekt "wybuchu" na WLASNYM ekranie gracza, u ktorego
 * uplynelo odliczanie. Nie blokuje sterowania, nie wysyla zadnych pakietow
 * do innych graczy ani serwera - to tylko lokalny efekt graficzny/dzwiekowy.
 */
public final class ScreenShakeEffect {

	private static float shakeIntensity = 0f;
	private static float flashAlpha = 0f;
	private static long lastTickNanos = 0;

	private ScreenShakeEffect() {
	}

	public static void trigger() {
		shakeIntensity = 1.0f;
		flashAlpha = 0.85f;
	}

	/** Wywolywane co klatke. Zwraca aktualny offset kamery (x, y) w bardzo malych jednostkach. */
	public static float[] currentCameraOffset(float tickDelta) {
		if (shakeIntensity <= 0f) {
			return new float[]{0f, 0f};
		}
		float t = (float) (System.nanoTime() / 1_000_000L) / 35f;
		float decay = shakeIntensity;
		float x = (float) Math.sin(t * 5.3) * 2.2f * decay;
		float y = (float) Math.cos(t * 7.1) * 1.6f * decay;
		return new float[]{x, y};
	}

	public static float currentFlashAlpha() {
		return flashAlpha;
	}

	public static boolean isActive() {
		return shakeIntensity > 0.001f || flashAlpha > 0.001f;
	}

	/** Wywolywane raz na klatke klienta zeby wygaszac efekt (tzw. decay). */
	public static void tick() {
		if (shakeIntensity > 0f) {
			shakeIntensity -= 0.035f;
			if (shakeIntensity < 0f) shakeIntensity = 0f;
		}
		if (flashAlpha > 0f) {
			flashAlpha -= 0.05f;
			if (flashAlpha < 0f) flashAlpha = 0f;
		}
	}
}
