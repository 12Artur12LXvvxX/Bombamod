package com.bombamod.render;

import com.bombamod.BombaMod;
import com.bombamod.config.ModSettings;
import com.bombamod.state.BombState;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.Map;

/** Caly rendering 3D moda: nametag "BOMBA" z animacja, tracer, ESP-box. */
public final class WorldRenderHandler {

	private WorldRenderHandler() {
	}

	public static void register() {
		WorldRenderEvents.AFTER_ENTITIES.register(WorldRenderHandler::onAfterEntities);
	}

	private static void onAfterEntities(WorldRenderContext context) {
		if (BombState.all().isEmpty()) {
			return;
		}

		MinecraftClient client = MinecraftClient.getInstance();
		if (client.world == null || client.player == null) {
			return;
		}

		MatrixStack matrices = context.matrixStack();
		VertexConsumerProvider.Immediate consumers = client.getBufferBuilders().getEntityVertexConsumers();
		Camera camera = context.camera();
		Vec3d camPos = camera.getPos();
		float tickDelta = context.tickCounter().getTickDelta(true);

		for (Map.Entry<java.util.UUID, BombState.ActiveBomb> entry : BombState.all().entrySet()) {
			BombState.ActiveBomb bomb = entry.getValue();
			PlayerEntity target = client.world.getPlayerByUuid(bomb.targetUuid);
			if (target == null) {
				continue;
			}

			Vec3d targetPos = target.getLerpedPos(tickDelta);
			renderBombLabel(matrices, consumers, camera, target, bomb, targetPos);

			double distance = camPos.distanceTo(targetPos);
			if (ModSettings.INSTANCE.tracerEnabled && distance <= ModSettings.TRACER_RANGE) {
				renderTracer(matrices, consumers, camPos, targetPos.add(0, target.getHeight() / 2.0, 0));
			}
			if (ModSettings.INSTANCE.espBoxEnabled) {
				renderEspBox(matrices, consumers, target, tickDelta);
			}
		}

		consumers.draw();
	}

	/** Pulsujacy, animowany napis "BOMBA" + liczba sekund nad glowa gracza. */
	private static void renderBombLabel(MatrixStack matrices, VertexConsumerProvider consumers, Camera camera,
										 PlayerEntity target, BombState.ActiveBomb bomb, Vec3d targetPos) {
		MinecraftClient client = MinecraftClient.getInstance();
		TextRenderer textRenderer = client.textRenderer;

		int secondsLeft = bomb.secondsLeft();
		float progress = bomb.progress(BombaMod.BOMB_DURATION_SECONDS); // 0..1

		// Puls mocniejszy im blizej wybuchu.
		float pulseSpeed = 4f + progress * 14f;
		float pulse = 1f + 0.12f * (float) Math.sin(System.nanoTime() / 1_000_000_000.0 * pulseSpeed);
		if (progress > 0.8f) {
			pulse += 0.10f * (float) Math.sin(System.nanoTime() / 60_000_000.0);
		}

		// Kolor: zolty -> pomaranczowy -> czerwony w miare odliczania.
		int color = interpolateColor(progress);

		boolean detonated = bomb.isDone();
		String label = detonated ? "BUM!" : "BOMBA";
		String timeLabel = detonated ? "" : secondsLeft + "s";

		double x = targetPos.x;
		double y = targetPos.y + target.getHeight() + 0.65;
		double z = targetPos.z;

		matrices.push();
		matrices.translate(x - camera.getPos().x, y - camera.getPos().y, z - camera.getPos().z);
		matrices.multiply(new Quaternionf().rotateY((float) Math.toRadians(-camera.getYaw())));
		matrices.multiply(new Quaternionf().rotateX((float) Math.toRadians(camera.getPitch())));
		float scale = -0.028f * pulse;
		matrices.scale(scale, scale, scale);

		Matrix4f matrix = matrices.peek().getPositionMatrix();
		int light = 0xF000F0;

		int labelWidth = textRenderer.getWidth(label);
		int timeWidth = textRenderer.getWidth(timeLabel);

		textRenderer.draw(label, -labelWidth / 2f, -14f, color, false, matrix, consumers,
				TextRenderer.TextLayerType.SEE_THROUGH, 0, light);
		textRenderer.draw(timeLabel, -timeWidth / 2f, 0f, color, false, matrix, consumers,
				TextRenderer.TextLayerType.SEE_THROUGH, 0, light);

		matrices.pop();
	}

	private static int interpolateColor(float progress) {
		// 0.0 -> zolty (FFEB3B), 0.6 -> pomaranczowy (FF9800), 1.0 -> intensywny czerwony (FF1744)
		int yellow = 0xFFEB3B;
		int orange = 0xFF9800;
		int red = 0xFF1744;
		if (progress < 0.6f) {
			return lerpColor(yellow, orange, progress / 0.6f);
		} else {
			return lerpColor(orange, red, (progress - 0.6f) / 0.4f);
		}
	}

	private static int lerpColor(int a, int b, float t) {
		t = MathHelper.clamp(t, 0f, 1f);
		int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
		int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
		int r = (int) (ar + (br - ar) * t);
		int g = (int) (ag + (bg - ag) * t);
		int bl = (int) (ab + (bb - ab) * t);
		return 0xFF000000 | (r << 16) | (g << 8) | bl;
	}

	private static void renderTracer(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d from, Vec3d to) {
		VertexConsumer buffer = consumers.getBuffer(RenderLayer.getLines());
		matrices.push();
		matrices.translate(-from.x, -from.y, -from.z);
		Matrix4f matrix = matrices.peek().getPositionMatrix();

		int accent = ModSettings.INSTANCE.accentColor;
		float r = ((accent >> 16) & 0xFF) / 255f;
		float g = ((accent >> 8) & 0xFF) / 255f;
		float b = (accent & 0xFF) / 255f;

		buffer.vertex(matrix, (float) from.x, (float) from.y, (float) from.z).color(r, g, b, 0.9f);
		buffer.vertex(matrix, (float) to.x, (float) to.y, (float) to.z).color(r, g, b, 0.9f);
		matrices.pop();
	}

	private static void renderEspBox(MatrixStack matrices, VertexConsumerProvider consumers, PlayerEntity target, float tickDelta) {
		MinecraftClient client = MinecraftClient.getInstance();
		Vec3d camPos = client.gameRenderer.getCamera().getPos();
		Vec3d pos = target.getLerpedPos(tickDelta);
		Box box = target.getBoundingBox().offset(pos.subtract(target.getPos()));

		VertexConsumer buffer = consumers.getBuffer(RenderLayer.getLines());
		matrices.push();
		matrices.translate(-camPos.x, -camPos.y, -camPos.z);
		Matrix4f matrix = matrices.peek().getPositionMatrix();

		int color = ModSettings.INSTANCE.accentColor;
		float r = ((color >> 16) & 0xFF) / 255f;
		float g = ((color >> 8) & 0xFF) / 255f;
		float b = (color & 0xFF) / 255f;

		drawBoxEdges(buffer, matrix, box, r, g, b, 1.0f);
		matrices.pop();
	}

	private static void drawBoxEdges(VertexConsumer buffer, Matrix4f matrix, Box box, float r, float g, float b, float a) {
		float minX = (float) box.minX, minY = (float) box.minY, minZ = (float) box.minZ;
		float maxX = (float) box.maxX, maxY = (float) box.maxY, maxZ = (float) box.maxZ;

		float[][] edges = {
				{minX, minY, minZ, maxX, minY, minZ}, {maxX, minY, minZ, maxX, minY, maxZ},
				{maxX, minY, maxZ, minX, minY, maxZ}, {minX, minY, maxZ, minX, minY, minZ},
				{minX, maxY, minZ, maxX, maxY, minZ}, {maxX, maxY, minZ, maxX, maxY, maxZ},
				{maxX, maxY, maxZ, minX, maxY, maxZ}, {minX, maxY, maxZ, minX, maxY, minZ},
				{minX, minY, minZ, minX, maxY, minZ}, {maxX, minY, minZ, maxX, maxY, minZ},
				{maxX, minY, maxZ, maxX, maxY, maxZ}, {minX, minY, maxZ, minX, maxY, maxZ},
		};

		for (float[] e : edges) {
			buffer.vertex(matrix, e[0], e[1], e[2]).color(r, g, b, a);
			buffer.vertex(matrix, e[3], e[4], e[5]).color(r, g, b, a);
		}
	}
}
