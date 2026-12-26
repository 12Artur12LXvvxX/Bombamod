package com.bombamod;

import com.bombamod.network.BombPayloads.BombRequestC2SPayload;
import com.bombamod.network.BombPayloads.BombStartS2CPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class BombaMod implements ModInitializer {

	public static final String MOD_ID = "bombamod";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	/** Czas odliczania bomby w sekundach. */
	public static final int BOMB_DURATION_SECONDS = 30;

	/** UUID celu -> czas (ms, System.currentTimeMillis) kiedy jego bomba wygasa.
	 *  Zabezpiecza przed zarzuceniem jednego gracza kilkoma bombami naraz. */
	private static final Map<UUID, Long> ACTIVE_BOMBS = new HashMap<>();

	@Override
	public void onInitialize() {
		// Rejestracja typow pakietow - wspolna dla klienta i serwera.
		PayloadTypeRegistry.playC2S().register(BombRequestC2SPayload.ID, BombRequestC2SPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(BombStartS2CPayload.ID, BombStartS2CPayload.CODEC);

		// Serwer odbiera prosbe o odpalenie bomby i rozglasza ja DALEJ TYLKO do graczy,
		// ktorych klient sam zarejestrowal ten kanal (czyli ma zainstalowany BOMBAMOD).
		// Gracze bez moda nigdy nie dostana tego pakietu i w ogole o nim nie wiedza.
		ServerPlayNetworking.registerGlobalReceiver(BombRequestC2SPayload.ID, (payload, context) -> {
			UUID targetUuid = payload.targetUuid();
			ServerPlayerEntity attacker = context.player();
			var server = context.server();

			server.execute(() -> {
				ServerPlayerEntity target = server.getPlayerManager().getPlayer(targetUuid);
				if (target == null || target.getUuid().equals(attacker.getUuid())) {
					return;
				}

				long now = System.currentTimeMillis();
				Long existingEnd = ACTIVE_BOMBS.get(targetUuid);
				if (existingEnd != null && existingEnd > now) {
					// Ten gracz juz ma tykajaca bombe - nie dokladamy drugiej.
					return;
				}
				ACTIVE_BOMBS.put(targetUuid, now + BOMB_DURATION_SECONDS * 1000L);

				BombStartS2CPayload broadcast = new BombStartS2CPayload(
						targetUuid, target.getGameProfile().getName(),
						attacker.getUuid(), attacker.getGameProfile().getName(),
						BOMB_DURATION_SECONDS
				);

				for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
					if (ServerPlayNetworking.canSend(player, BombStartS2CPayload.ID)) {
						ServerPlayNetworking.send(player, broadcast);
					}
				}

				LOGGER.info("[BOMBAMOD] {} odpalil bombe na gracza {}", attacker.getGameProfile().getName(), target.getGameProfile().getName());
			});
		});
	}
}
