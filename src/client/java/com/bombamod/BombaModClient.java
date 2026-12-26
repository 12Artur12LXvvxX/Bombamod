package com.bombamod;

import com.bombamod.config.ModSettings;
import com.bombamod.effect.ScreenShakeEffect;
import com.bombamod.gui.BombaScreen;
import com.bombamod.network.BombPayloads.BombStartS2CPayload;
import com.bombamod.render.WorldRenderHandler;
import com.bombamod.state.BombState;
import com.bombamod.stats.BombHistory;
import com.bombamod.stats.BombStats;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

import java.util.Map;
import java.util.UUID;

public class BombaModClient implements ClientModInitializer {

	private static KeyBinding openGuiKey;

	// Niektore pola w SoundEvents sa typu SoundEvent, a inne RegistryEntry<SoundEvent> -
	// te dwa przeciazenia dobieraja wlasciwy wariant automatycznie w czasie kompilacji,
	// wiec nie trzeba zgadywac, ktore pole jest jakiego typu.
	private static SoundEvent resolveSound(SoundEvent event) {
		return event;
	}

	private static SoundEvent resolveSound(RegistryEntry<SoundEvent> entry) {
		return entry.value();
	}

	@Override
	public void onInitializeClient() {
		// Upewnij sie, ze config jest zaladowany.
		ModSettings.INSTANCE = ModSettings.load();

		openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
				"key.bombamod.open_gui",
				InputUtil.Type.KEYSYM,
				GLFW.GLFW_KEY_L,
				"category.bombamod"
		));

		// Odbior startu bomby z serwera (serwer wysyla to TYLKO do klientow z modem).
		ClientPlayNetworking.registerGlobalReceiver(BombStartS2CPayload.ID, (payload, context) -> {
			context.client().execute(() -> {
				BombState.start(payload.targetUuid(), payload.targetName(),
						payload.attackerUuid(), payload.attackerName(), payload.durationSeconds());

				BombStats.recordBombStart(payload.attackerName(), payload.targetName());
				BombHistory.add(payload.attackerName() + " odpalil BOMBE na " + payload.targetName()
						+ " (" + payload.durationSeconds() + "s)");

				MinecraftClient client = context.client();
				if (client.player != null && client.player.getUuid().equals(payload.targetUuid())) {
					// To Ty jestes celem - pokaz duze ostrzezenie na ekranie.
					client.inGameHud.setTitle(Text.literal("ZOSTALES ZBOMBARDOWANY!").formatted(Formatting.RED, Formatting.BOLD));
					client.inGameHud.setSubtitle(Text.literal("Masz " + payload.durationSeconds() + " sekund!").formatted(Formatting.GOLD));
					client.inGameHud.setTitleTicks(5, 40, 10);
					client.player.playSound(resolveSound(SoundEvents.ENTITY_WITHER_SPAWN), 0.5f, 1.6f);
				}
			});
		});

		WorldRenderHandler.register();

		ClientTickEvents.END_CLIENT_TICK.register(BombaModClient::onClientTick);
		HudRenderCallback.EVENT.register(BombaModClient::onHudRender);
	}

	private static void onClientTick(MinecraftClient client) {
		if (openGuiKey.wasPressed() && client.currentScreen == null) {
			client.setScreen(new BombaScreen());
		}

		ScreenShakeEffect.tick();

		if (client.world == null || client.player == null) {
			return;
		}

		for (Map.Entry<UUID, BombState.ActiveBomb> entry : BombState.all().entrySet()) {
			BombState.ActiveBomb bomb = entry.getValue();
			handleHeartbeatAndParticles(client, bomb);
			handleDetonation(client, bomb);
		}

		// Sprzatanie: kazda bomba, ktora wybuchla, zostaje widoczna (napis "BUM!")
		// jeszcze przez ok. 2 sekundy u wszystkich obserwujacych, a potem znika.
		long now = System.currentTimeMillis();
		BombState.all().entrySet().removeIf(e -> e.getValue().isDone() && now - e.getValue().endTimeMillis > 2000);
	}

	/** Tykajacy dzwiek (przyspieszajacy) + dym/iskry wokol zbombardowanego gracza - czysto lokalne, klienckie. */
	private static void handleHeartbeatAndParticles(MinecraftClient client, BombState.ActiveBomb bomb) {
		if (bomb.isDone()) return;

		PlayerEntity target = client.world.getPlayerByUuid(bomb.targetUuid);
		if (target == null) return;

		int secondsLeft = bomb.secondsLeft();
		if (secondsLeft != bomb.lastHeartbeatSecond) {
			bomb.lastHeartbeatSecond = secondsLeft;
			float pitch = 1.0f + (1f - secondsLeft / (float) BombaMod.BOMB_DURATION_SECONDS) * 1.1f;
			client.world.playSound(client.player, target.getX(), target.getY(), target.getZ(),
					resolveSound(SoundEvents.BLOCK_NOTE_BLOCK_HAT), SoundCategory.PLAYERS, 0.6f, pitch);
		}

		// Delikatny dym/iskry nad glowa - tylko lokalny efekt graficzny, bez sieci.
		if (client.world.getTime() % 3 == 0) {
			double x = target.getX() + (client.world.random.nextDouble() - 0.5) * 0.4;
			double y = target.getY() + target.getHeight() + 0.2;
			double z = target.getZ() + (client.world.random.nextDouble() - 0.5) * 0.4;
			client.world.addParticle(ParticleTypes.SMOKE, x, y, z, 0.0, 0.02, 0.0);
			if (bomb.progress(BombaMod.BOMB_DURATION_SECONDS) > 0.7f) {
				client.world.addParticle(ParticleTypes.LAVA, x, y, z, 0.0, 0.01, 0.0);
			}
		}
	}

	private static void handleDetonation(MinecraftClient client, BombState.ActiveBomb bomb) {
		if (!bomb.isDone()) return;

		if (!bomb.detonationLogged) {
			bomb.detonationLogged = true;
			BombHistory.add("BUM! " + bomb.targetName + " oberwal bomba od " + bomb.attackerName);
		}

		if (bomb.targetUuid.equals(client.player.getUuid()) && !bomb.detonationEffectPlayed) {
			bomb.detonationEffectPlayed = true;
			ScreenShakeEffect.trigger();
			client.player.playSound(resolveSound(SoundEvents.ENTITY_GENERIC_EXPLODE), 1.0f, 0.9f);
		}
	}

	private static void onHudRender(DrawContext context, net.minecraft.client.render.RenderTickCounter tickCounter) {
		float alpha = ScreenShakeEffect.currentFlashAlpha();
		if (alpha > 0.001f) {
			int a = (int) (alpha * 255) << 24;
			context.fill(0, 0, context.getScaledWindowWidth(), context.getScaledWindowHeight(), a | 0xFF2222);
		}
	}
}
