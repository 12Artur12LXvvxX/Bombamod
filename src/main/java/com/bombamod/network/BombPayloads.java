package com.bombamod.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

import java.util.UUID;

/**
 * Pakiety sieciowe BOMBAMOD.
 * Kanal dziala WYLACZNIE miedzy graczami, ktorzy maja zainstalowany ten sam mod
 * (serwer wysyla broadcast tylko do klientow, ktore same zarejestrowaly ten kanal -
 * patrz ServerPlayNetworking#canSend w BombaMod). Zaden pakiet nie jest wysylany
 * do graczy bez moda i zaden pakiet nie wplywa na polaczenie sieciowe innych graczy.
 *
 * Kodeki pisane sa recznie (PacketCodec.of) zamiast przez PacketCodec.tuple,
 * zeby uniknac problemow z liczba przeciazen tuple() przy wiekszej liczbie pol.
 */
public final class BombPayloads {

	private BombPayloads() {
	}

	/** Klient -> serwer: "odpal bombe na gracza o danym UUID". */
	public record BombRequestC2SPayload(UUID targetUuid) implements CustomPayload {
		public static final CustomPayload.Id<BombRequestC2SPayload> ID =
				new CustomPayload.Id<>(Identifier.of("bombamod", "bomb_request"));

		public static final PacketCodec<RegistryByteBuf, BombRequestC2SPayload> CODEC = PacketCodec.of(
				(value, buf) -> buf.writeUuid(value.targetUuid()),
				buf -> new BombRequestC2SPayload(buf.readUuid())
		);

		@Override
		public Id<? extends CustomPayload> getId() {
			return ID;
		}
	}

	/** Serwer -> wszyscy klienci z modem: "u gracza X wystartowala bomba, odpalil ja gracz Y". */
	public record BombStartS2CPayload(UUID targetUuid, String targetName,
									   UUID attackerUuid, String attackerName,
									   int durationSeconds) implements CustomPayload {
		public static final CustomPayload.Id<BombStartS2CPayload> ID =
				new CustomPayload.Id<>(Identifier.of("bombamod", "bomb_start"));

		public static final PacketCodec<RegistryByteBuf, BombStartS2CPayload> CODEC = PacketCodec.of(
				(value, buf) -> {
					buf.writeUuid(value.targetUuid());
					buf.writeString(value.targetName());
					buf.writeUuid(value.attackerUuid());
					buf.writeString(value.attackerName());
					buf.writeVarInt(value.durationSeconds());
				},
				buf -> new BombStartS2CPayload(
						buf.readUuid(), buf.readString(),
						buf.readUuid(), buf.readString(),
						buf.readVarInt()
				)
		);

		@Override
		public Id<? extends CustomPayload> getId() {
			return ID;
		}
	}
}
