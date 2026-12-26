package com.bombamod.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Ustawienia moda zapisywane do config/bombamod.json. */
public class ModSettings {

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("bombamod.json");

	public static ModSettings INSTANCE = load();

	// --- Motyw ---
	public String themeName = "Czerwony";
	public int accentColor = 0xFFE53935;   // akcent (czerwony - domyslny)
	public int backgroundColor = 0xE6141414; // tlo panelu (ARGB)
	public boolean darkMode = true;

	// --- Mody ---
	public boolean tracerEnabled = true;
	public boolean espBoxEnabled = true;
	public boolean soundsEnabled = true;
	public boolean directionIndicatorEnabled = true;
	public static final double TRACER_RANGE = 40.0; // w blokach / metrach

	public static ModSettings load() {
		if (Files.exists(PATH)) {
			try (Reader reader = Files.newBufferedReader(PATH, StandardCharsets.UTF_8)) {
				ModSettings loaded = GSON.fromJson(reader, ModSettings.class);
				if (loaded != null) {
					return loaded;
				}
			} catch (IOException | RuntimeException e) {
				// Uszkodzony config - wracamy do domyslnych wartosci.
			}
		}
		return new ModSettings();
	}

	public void save() {
		try {
			Files.createDirectories(PATH.getParent());
			try (Writer writer = Files.newBufferedWriter(PATH, StandardCharsets.UTF_8)) {
				GSON.toJson(this, writer);
			}
		} catch (IOException e) {
			com.bombamod.BombaMod.LOGGER.warn("[BOMBAMOD] Nie udalo sie zapisac configu", e);
		}
	}
}
