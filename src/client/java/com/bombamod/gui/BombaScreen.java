package com.bombamod.gui;

import com.bombamod.config.ModSettings;
import com.bombamod.config.Theme;
import com.bombamod.network.BombPayloads.BombRequestC2SPayload;
import com.bombamod.state.BombState;
import com.bombamod.stats.BombHistory;
import com.bombamod.stats.BombStats;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** Glowne, klikane klawiszem L okno GUI BOMBAMOD. */
public class BombaScreen extends Screen {

	private enum Tab { PLAYERS, MODS, THEME, STATS, HISTORY }

	private Tab currentTab = Tab.PLAYERS;
	private TextFieldWidget searchField;

	// Panel glowny
	private int panelX, panelY, panelW, panelH;

	// Lista graczy / scroll
	private final List<Row> rows = new ArrayList<>();
	private double scroll = 0;
	private static final int ROW_HEIGHT = 26;

	// Podwojny klik
	private UUID lastClickedUuid = null;
	private long lastClickTime = 0;

	// Popup ze statystykami
	private PlayerEntity statsTarget = null;

	public BombaScreen() {
		super(Text.literal("BOMBAMOD"));
	}

	@Override
	protected void init() {
		panelW = Math.min(620, width - 40);
		panelH = Math.min(400, height - 40);
		panelX = (width - panelW) / 2;
		panelY = (height - panelH) / 2;

		searchField = new TextFieldWidget(textRenderer, panelX + panelW - 160, panelY + 30, 140, 18, Text.literal("Szukaj..."));
		searchField.setPlaceholder(Text.literal("Szukaj gracza...").formatted(Formatting.GRAY));
		searchField.setChangedListener(s -> rebuildRows());
		addDrawableChild(searchField);

		int tabW = 72, gap = 4, tx = panelX + 16;
		addDrawableChild(tabButton("Gracze", Tab.PLAYERS, tx, tabW));
		tx += tabW + gap;
		addDrawableChild(tabButton("Mody", Tab.MODS, tx, tabW));
		tx += tabW + gap;
		addDrawableChild(tabButton("Motyw", Tab.THEME, tx, tabW));
		tx += tabW + gap;
		addDrawableChild(tabButton("Statystyki", Tab.STATS, tx, tabW + 20));
		tx += tabW + 20 + gap;
		addDrawableChild(tabButton("Historia", Tab.HISTORY, tx, tabW));

		rebuildVisibility();
		rebuildRows();
	}

	private ButtonWidget tabButton(String label, Tab tab, int x, int w) {
		return ButtonWidget.builder(Text.literal(label), b -> {
			currentTab = tab;
			rebuildVisibility();
		}).dimensions(x, panelY + 4, w, 20).build();
	}

	private void rebuildVisibility() {
		searchField.setVisible(currentTab == Tab.PLAYERS);
	}

	private void rebuildRows() {
		rows.clear();
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.getNetworkHandler() == null) return;

		String query = searchField == null ? "" : searchField.getText().toLowerCase();
		List<PlayerListEntry> entries = new ArrayList<>(client.getNetworkHandler().getPlayerList());
		entries.sort(Comparator.comparing(e -> e.getProfile().getName().toLowerCase()));

		for (PlayerListEntry entry : entries) {
			String name = entry.getProfile().getName();
			if (!query.isEmpty() && !name.toLowerCase().contains(query)) continue;
			rows.add(new Row(entry.getProfile().getId(), name));
		}
	}

	@Override
	public void tick() {
		super.tick();
		// Odswiez liste co kilka klatek (gracze doczaja/wychodza) - lekko i tanio.
		if (MinecraftClient.getInstance().player != null && MinecraftClient.getInstance().player.age % 20 == 0) {
			rebuildRows();
		}
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		renderBackground(context, mouseX, mouseY, delta);

		int accent = ModSettings.INSTANCE.accentColor;
		int bg = ModSettings.INSTANCE.backgroundColor;

		// Panel glowny z cieniem i obwodka w kolorze akcentu
		context.fill(panelX - 3, panelY - 3, panelX + panelW + 3, panelY + panelH + 3, 0x80000000);
		context.fill(panelX, panelY, panelX + panelW, panelY + panelH, bg);
		drawBorder(context, panelX, panelY, panelW, panelH, accent, 2);

		// Naglowek
		context.drawTextWithShadow(textRenderer, Text.literal("BOMBAMOD").formatted(Formatting.BOLD), panelX + 16, panelY + 8, accent);

		super.render(context, mouseX, mouseY, delta);

		int contentY = panelY + 30;
		switch (currentTab) {
			case PLAYERS -> renderPlayersTab(context, mouseX, mouseY, contentY);
			case MODS -> renderModsTab(context, contentY);
			case THEME -> renderThemeTab(context, contentY);
			case STATS -> renderStatsTab(context, contentY);
			case HISTORY -> renderHistoryTab(context, contentY);
		}

		if (statsTarget != null) {
			renderStatsPopup(context, mouseX, mouseY);
		}
	}

	// ---------------------------------------------------------------- GRACZE

	private void renderPlayersTab(DrawContext context, int mouseX, int mouseY, int top) {
		int listX = panelX + 16;
		int listY = top + 24;
		int listW = panelW - 32;
		int listH = panelH - (listY - panelY) - 16;

		context.enableScissor(listX, listY, listX + listW, listY + listH);

		int y = listY - (int) scroll;
		for (Row row : rows) {
			if (y + ROW_HEIGHT >= listY && y <= listY + listH) {
				renderRow(context, row, listX, y, listW, mouseX, mouseY);
			}
			y += ROW_HEIGHT;
		}
		context.disableScissor();

		if (rows.isEmpty()) {
			context.drawCenteredTextWithShadow(textRenderer, Text.literal("Brak graczy online").formatted(Formatting.GRAY),
					listX + listW / 2, listY + 10, 0xAAAAAA);
		}
	}

	private void renderRow(DrawContext context, Row row, int x, int y, int w, int mouseX, int mouseY) {
		boolean hovered = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + ROW_HEIGHT - 2;
		int rowBg = hovered ? 0x33FFFFFF : 0x22000000;
		context.fill(x, y, x + w, y + ROW_HEIGHT - 2, rowBg);

		boolean bombed = BombState.isBombed(row.uuid);
		Formatting color = bombed ? Formatting.RED : Formatting.WHITE;
		context.drawTextWithShadow(textRenderer, Text.literal(row.name).formatted(color), x + 8, y + 8, color == Formatting.RED ? 0xFF5555 : 0xFFFFFF);

		if (bombed) {
			BombState.ActiveBomb bomb = BombState.get(row.uuid);
			if (bomb != null) {
				context.drawTextWithShadow(textRenderer, Text.literal(bomb.secondsLeft() + "s").formatted(Formatting.GOLD),
						x + 8 + textRenderer.getWidth(row.name) + 10, y + 8, 0xFFAA00);
			}
		}

		// Przycisk BOMBA po prawej stronie wiersza
		int btnW = 64, btnH = ROW_HEIGHT - 6;
		int btnX = x + w - btnW - 4;
		int btnY = y + 1;
		boolean btnHovered = mouseX >= btnX && mouseX <= btnX + btnW && mouseY >= btnY && mouseY <= btnY + btnH;
		int btnColor = bombed ? 0xFF552222 : (btnHovered ? 0xFFCC2222 : 0xFF992222);
		context.fill(btnX, btnY, btnX + btnW, btnY + btnH, btnColor);
		drawBorder(context, btnX, btnY, btnW, btnH, 0xFFFF5555, 1);
		context.drawCenteredTextWithShadow(textRenderer, Text.literal("BOMBA"), btnX + btnW / 2, btnY + 4, 0xFFFFFF);

		row.bombButtonX = btnX;
		row.bombButtonY = btnY;
		row.bombButtonW = btnW;
		row.bombButtonH = btnH;
	}

	private void renderStatsPopup(DrawContext context, int mouseX, int mouseY) {
		int w = 240, h = 150;
		int x = (width - w) / 2;
		int y = (height - h) / 2;
		context.fill(x - 2, y - 2, x + w + 2, y + h + 2, 0xCC000000);
		drawBorder(context, x - 2, y - 2, w + 4, h + 4, ModSettings.INSTANCE.accentColor, 2);

		context.drawTextWithShadow(textRenderer, Text.literal(statsTarget.getName().getString()).formatted(Formatting.BOLD),
				x + 10, y + 8, ModSettings.INSTANCE.accentColor);

		context.drawTextWithShadow(textRenderer, Text.literal("Zdrowie: " + String.format("%.1f", statsTarget.getHealth()) + " / " + String.format("%.1f", statsTarget.getMaxHealth())),
				x + 10, y + 26, 0xFFFFFF);

		int itemY = y + 46;
		context.drawTextWithShadow(textRenderer, Text.literal("Ekwipunek widoczny publicznie:"), x + 10, itemY, 0xAAAAAA);
		itemY += 14;

		ItemStack main = statsTarget.getMainHandStack();
		context.drawItem(main, x + 10, itemY);
		context.drawTextWithShadow(textRenderer, Text.literal("W rece: " + (main.isEmpty() ? "-" : main.getName().getString())), x + 34, itemY + 4, 0xFFFFFF);
		itemY += 22;

		EquipmentSlot[] armorSlots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
		String[] armorLabels = {"Helm", "Klata", "Nogi", "Buty"};
		int ax = x + 10;
		for (int i = 0; i < armorSlots.length; i++) {
			ItemStack stack = statsTarget.getEquippedStack(armorSlots[i]);
			context.drawItem(stack, ax + i * 50, itemY);
		}
		itemY += 20;
		for (int i = 0; i < armorLabels.length; i++) {
			context.drawTextWithShadow(textRenderer, Text.literal(armorLabels[i]).formatted(Formatting.GRAY), ax + i * 50, itemY, 0x999999);
		}

		context.drawTextWithShadow(textRenderer, Text.literal("(kliknij gdziekolwiek by zamknac)").formatted(Formatting.ITALIC),
				x + 10, y + h - 14, 0x777777);
	}

	// ---------------------------------------------------------------- MODY

	private void renderModsTab(DrawContext context, int top) {
		int x = panelX + 16;
		int y = top + 10;
		context.drawTextWithShadow(textRenderer, Text.literal("Dodatkowe funkcje:").formatted(Formatting.BOLD), x, y, 0xFFFFFF);
		y += 20;

		drawToggleRow(context, x, y, "Tracer do zbombardowanego gracza (zasieg " + (int) ModSettings.TRACER_RANGE + " bloków)", ModSettings.INSTANCE.tracerEnabled);
		y += 26;
		drawToggleRow(context, x, y, "Ramka (ESP-box) wokol gracza", ModSettings.INSTANCE.espBoxEnabled);
	}

	private void drawToggleRow(DrawContext context, int x, int y, String label, boolean enabled) {
		context.drawTextWithShadow(textRenderer, Text.literal(label), x, y + 5, 0xDDDDDD);
		int toggleW = 36, toggleH = 18;
		int toggleX = panelX + panelW - toggleW - 16;
		context.fill(toggleX, y, toggleX + toggleW, y + toggleH, enabled ? 0xFF2E7D32 : 0xFF555555);
		int knobX = enabled ? toggleX + toggleW - toggleH : toggleX;
		context.fill(knobX, y, knobX + toggleH, y + toggleH, 0xFFEEEEEE);
	}

	// ---------------------------------------------------------------- MOTYW

	private void renderThemeTab(DrawContext context, int top) {
		int x = panelX + 16;
		int y = top + 10;
		context.drawTextWithShadow(textRenderer, Text.literal("Wybierz motyw kolorystyczny:").formatted(Formatting.BOLD), x, y, 0xFFFFFF);
		y += 22;

		int boxSize = 50;
		int gap = 10;
		int i = 0;
		for (Theme theme : Theme.PRESETS) {
			int bx = x + i * (boxSize + gap);
			int by = y;
			context.fill(bx, by, bx + boxSize, by + boxSize, theme.accentColor());
			boolean selected = theme.name().equals(ModSettings.INSTANCE.themeName);
			drawBorder(context, bx, by, boxSize, boxSize, selected ? 0xFFFFFFFF : 0xFF000000, selected ? 3 : 1);
			i++;
		}

		context.drawTextWithShadow(textRenderer, Text.literal("Aktualny: " + ModSettings.INSTANCE.themeName),
				x, y + boxSize + 14, ModSettings.INSTANCE.accentColor);
	}

	// ---------------------------------------------------------- STATYSTYKI

	private void renderStatsTab(DrawContext context, int top) {
		int colW = (panelW - 48) / 2;
		int leftX = panelX + 16;
		int rightX = panelX + 32 + colW;
		int y = top + 10;

		context.drawTextWithShadow(textRenderer, Text.literal("Najczesciej bombarduja:").formatted(Formatting.BOLD), leftX, y, 0xFFAA00);
		context.drawTextWithShadow(textRenderer, Text.literal("Najczesciej oberwali:").formatted(Formatting.BOLD), rightX, y, 0xFF5555);

		List<BombStats.Entry> planters = BombStats.topPlanters(8);
		List<BombStats.Entry> victims = BombStats.topVictims(8);

		int rowY = y + 16;
		for (int i = 0; i < Math.max(planters.size(), victims.size()) && i < 8; i++) {
			if (i < planters.size()) {
				BombStats.Entry e = planters.get(i);
				context.drawTextWithShadow(textRenderer, Text.literal((i + 1) + ". " + e.name() + " - " + e.count()), leftX, rowY, 0xDDDDDD);
			}
			if (i < victims.size()) {
				BombStats.Entry e = victims.get(i);
				context.drawTextWithShadow(textRenderer, Text.literal((i + 1) + ". " + e.name() + " - " + e.count()), rightX, rowY, 0xDDDDDD);
			}
			rowY += 14;
		}

		if (planters.isEmpty() && victims.isEmpty()) {
			context.drawTextWithShadow(textRenderer, Text.literal("Brak danych - statystyki zbieraja sie na biezaco w tej sesji gry.").formatted(Formatting.GRAY),
					leftX, y + 16, 0x999999);
		}
	}

	// ------------------------------------------------------------ HISTORIA

	private void renderHistoryTab(DrawContext context, int top) {
		int x = panelX + 16;
		int y = top + 10;
		context.drawTextWithShadow(textRenderer, Text.literal("Ostatnie zdarzenia:").formatted(Formatting.BOLD), x, y, 0xFFFFFF);
		y += 16;

		int listH = panelH - (y - panelY) - 16;
		context.enableScissor(x, y, panelX + panelW - 16, y + listH);
		List<BombHistory.Entry> entries = BombHistory.recent();
		int rowY = y;
		for (BombHistory.Entry e : entries) {
			context.drawTextWithShadow(textRenderer, Text.literal("[" + e.time() + "] ").formatted(Formatting.GRAY)
					.append(Text.literal(e.text()).formatted(Formatting.WHITE)), x, rowY, 0xDDDDDD);
			rowY += 12;
		}
		context.disableScissor();

		if (entries.isEmpty()) {
			context.drawTextWithShadow(textRenderer, Text.literal("Brak zdarzen do pokazania.").formatted(Formatting.GRAY), x, y, 0x999999);
		}
	}

	// ---------------------------------------------------------------- INPUT

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (statsTarget != null) {
			statsTarget = null;
			return true;
		}

		if (currentTab == Tab.PLAYERS) {
			int listX = panelX + 16;
			int listY = panelY + 30 + 24;
			int y = listY - (int) scroll;
			for (Row row : rows) {
				boolean rowHovered = mouseY >= y && mouseY <= y + ROW_HEIGHT - 2 && mouseX >= listX && mouseX <= listX + (panelW - 32);
				if (rowHovered) {
					boolean onButton = mouseX >= row.bombButtonX && mouseX <= row.bombButtonX + row.bombButtonW
							&& mouseY >= row.bombButtonY && mouseY <= row.bombButtonY + row.bombButtonH;
					if (onButton && button == 0) {
						sendBombRequest(row.uuid);
						return true;
					}
					if (button == 0) {
						long now = System.currentTimeMillis();
						if (row.uuid.equals(lastClickedUuid) && now - lastClickTime < 400) {
							openStats(row.uuid);
						}
						lastClickedUuid = row.uuid;
						lastClickTime = now;
						return true;
					}
				}
				y += ROW_HEIGHT;
			}
		} else if (currentTab == Tab.MODS) {
			int x = panelX + 16;
			int top = panelY + 30 + 10 + 20;
			if (isInToggle(mouseX, mouseY, top)) {
				ModSettings.INSTANCE.tracerEnabled = !ModSettings.INSTANCE.tracerEnabled;
				ModSettings.INSTANCE.save();
				return true;
			}
			if (isInToggle(mouseX, mouseY, top + 26)) {
				ModSettings.INSTANCE.espBoxEnabled = !ModSettings.INSTANCE.espBoxEnabled;
				ModSettings.INSTANCE.save();
				return true;
			}
		} else if (currentTab == Tab.THEME) {
			int x = panelX + 16;
			int y = panelY + 30 + 10 + 22;
			int boxSize = 50, gap = 10;
			int i = 0;
			for (Theme theme : Theme.PRESETS) {
				int bx = x + i * (boxSize + gap);
				if (mouseX >= bx && mouseX <= bx + boxSize && mouseY >= y && mouseY <= y + boxSize) {
					theme.applyTo(ModSettings.INSTANCE);
					ModSettings.INSTANCE.save();
					return true;
				}
				i++;
			}
		}

		return super.mouseClicked(mouseX, mouseY, button);
	}

	private boolean isInToggle(double mouseX, double mouseY, int y) {
		int toggleW = 36, toggleH = 18;
		int toggleX = panelX + panelW - toggleW - 16;
		return mouseX >= toggleX && mouseX <= toggleX + toggleW && mouseY >= y && mouseY <= y + toggleH;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		if (currentTab == Tab.PLAYERS) {
			scroll -= verticalAmount * ROW_HEIGHT;
			int maxScroll = Math.max(0, rows.size() * ROW_HEIGHT - (panelH - 70));
			scroll = Math.max(0, Math.min(scroll, maxScroll));
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
	}

	private void openStats(UUID uuid) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.world == null) return;
		statsTarget = client.world.getPlayerByUuid(uuid);
	}

	private void sendBombRequest(UUID uuid) {
		ClientPlayNetworking.send(new BombRequestC2SPayload(uuid));
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	private void drawBorder(DrawContext context, int x, int y, int w, int h, int color, int thickness) {
		context.fill(x, y, x + w, y + thickness, color);
		context.fill(x, y + h - thickness, x + w, y + h, color);
		context.fill(x, y, x + thickness, y + h, color);
		context.fill(x + w - thickness, y, x + w, y + h, color);
	}

	private static class Row {
		final UUID uuid;
		final String name;
		int bombButtonX, bombButtonY, bombButtonW, bombButtonH;

		Row(UUID uuid, String name) {
			this.uuid = uuid;
			this.name = name;
		}
	}
}
