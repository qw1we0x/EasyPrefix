package com.adminpanel.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Адмін-меню: пошук онлайн-гравців і надсилання команд серверу. */
public class AdminScreen extends Screen {
	private static final int C_BG = 0xFF0B0F14;
	private static final int C_PANEL = 0xFF151B23;
	private static final int C_HEADER = 0xFF1E2A38;
	private static final int C_BORDER = 0xFF2B3748;
	private static final int C_ACCENT = 0xFF4C8DDB;
	private static final int C_TEXT = 0xFFE4EAF1;
	private static final int C_MUTED = 0xFF8794A6;

	private static final int W = 360, H = 230;
	private static final int ROWS_TOP = 64, ROW_HEIGHT = 22, VISIBLE_ROWS = 6;

	private EditBox search;
	private EditBox reason;
	private EditBox muteDuration;
	private String selected;
	private final List<Button> rows = new ArrayList<>();
	private final List<Button> targetActions = new ArrayList<>();
	private int left, top;
	private int scrollOffset;
	private List<String> lastOnlineNames = List.of();

	public AdminScreen() {
		super(Component.literal("Admin Panel"));
	}

	@Override
	protected void init() {
		left = (this.width - W) / 2;
		top = (this.height - H) / 2;

		search = new EditBox(this.font, left + 12, top + 40, 150, 18, Component.literal("Пошук"));
		search.setHint(Component.literal("Пошук гравця…"));
		search.setResponder(s -> {
			scrollOffset = 0;
			refreshList();
		});
		addRenderableWidget(search);
		setInitialFocus(search);

		reason = new EditBox(this.font, left + 178, top + 40, W - 190, 18, Component.literal("Причина"));
		reason.setHint(Component.literal("Причина (необов'язково)"));
		reason.setMaxLength(100);
		addRenderableWidget(reason);

		muteDuration = new EditBox(this.font, left + 178, top + 64, W - 190, 18, Component.literal("Тривалість мута"));
		muteDuration.setHint(Component.literal("Час мута/бану: 1m / 10m / 1h / 1d"));
		muteDuration.setMaxLength(8);
		addRenderableWidget(muteDuration);

		int bx = left + 178, gap = 6, bw = (W - 190 - gap) / 2, by = top + 100;
		addTargetAction("Кік", bx, by, bw, "kick");
		addTimedBanAction(bx + bw + gap, by, bw);
		addMuteAction(bx, by + 26, bw);
		addTargetAction("Виживання", bx + bw + gap, by + 26, bw, "gamemode survival");
		addTargetAction("Спостерігач", bx, by + 52, bw, "gamemode spectator");
		addAction("Vanish (/v)", bx + bw + gap, by + 52, bw, () -> run("v"));
		addTargetAction("Креатив", bx, by + 78, bw, "gamemode creative");
		addTargetAction("Телепорт", bx + bw + gap, by + 78, bw, "tp");
		addAction("Закрити", bx, by + 104, W - 190, this::onClose);

		refreshList();
	}

	private void addTargetAction(String label, int x, int y, int w, String command) {
		Button button = Button.builder(Component.literal(label), btn ->
				runTarget(command.startsWith("gamemode ") ? command + " " + selected : command + " " + selected + reasonSuffix()))
				.bounds(x, y, w, 20).build();
		button.active = false;
		targetActions.add(button);
		addRenderableWidget(button);
	}

	private void addTimedBanAction(int x, int y, int w) {
		Button button = Button.builder(Component.literal("Бан"), btn -> {
			if (selected == null) return;
			String duration = muteDuration.getValue().trim();
			if (!duration.matches("(?i)\\d+[smhd]")) {
				Minecraft.getInstance().player.sendSystemMessage(Component.literal("§cВкажи час: 1m, 10m, 1h або 1d"));
				return;
			}
			// Тимчасовий бан: /tempban <гравець> <час> [причина].
			run("tempban " + selected + " " + duration + reasonSuffix());
		}).bounds(x, y, w, 20).build();
		button.active = false;
		targetActions.add(button);
		addRenderableWidget(button);
	}

	private void addMuteAction(int x, int y, int w) {
		Button button = Button.builder(Component.literal("Мут"), btn -> {
			if (selected == null) return;
			String duration = muteDuration.getValue().trim();
			if (!duration.matches("(?i)\\d+[smhd]")) {
				Minecraft.getInstance().player.sendSystemMessage(Component.literal("§cВкажи час: 1m, 10m, 1h або 1d"));
				return;
			}
			// EssentialsX: /mute <гравець> [час] [причина].
			run("mute " + selected + " " + duration + reasonSuffix());
		}).bounds(x, y, w, 20).build();
		button.active = false;
		targetActions.add(button);
		addRenderableWidget(button);
	}

	private void addAction(String label, int x, int y, int w, Runnable action) {
		addRenderableWidget(Button.builder(Component.literal(label), btn -> action.run())
				.bounds(x, y, w, 20).build());
	}

	private String reasonSuffix() {
		String value = reason.getValue().replaceAll("[\\r\\n]", " ").trim();
		return value.isEmpty() ? "" : " " + value;
	}

	private void runTarget(String command) {
		if (selected == null) return;
		if (command.equals("tp")) {
			run("tp " + selected);
		} else {
			run(command);
		}
	}

	private void run(String command) {
		var connection = Minecraft.getInstance().getConnection();
		if (connection == null) return;
		// Команду надсилаємо серверу; остаточну перевірку виконує сервер.
		connection.sendCommand(command);
	}

	private List<String> allOnlineNames() {
		var connection = Minecraft.getInstance().getConnection();
		List<String> names = new ArrayList<>();
		if (connection == null) return names;
		for (PlayerInfo info : connection.getOnlinePlayers()) names.add(info.getProfile().name());
		names.sort(Comparator.comparing(name -> name.toLowerCase(Locale.ROOT)));
		return names;
	}

	private List<String> onlineNames() {
		String query = search == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);
		List<String> names = allOnlineNames();
		if (query.isEmpty()) return names;
		return names.stream().filter(name -> name.toLowerCase(Locale.ROOT).contains(query)).toList();
	}

	private void refreshList() {
		lastOnlineNames = List.copyOf(allOnlineNames());
		for (Button button : rows) removeWidget(button);
		rows.clear();

		List<String> names = onlineNames();
		int maxOffset = Math.max(0, names.size() - VISIBLE_ROWS);
		scrollOffset = Math.max(0, Math.min(scrollOffset, maxOffset));

		int end = Math.min(names.size(), scrollOffset + VISIBLE_ROWS);
		for (int index = scrollOffset; index < end; index++) {
			String name = names.get(index);
			String label = name.equals(selected) ? "▶ " + name : name;
			int row = index - scrollOffset;
			Button button = Button.builder(Component.literal(label), btn -> {
				selected = name;
				refreshList();
			}).bounds(left + 12, top + ROWS_TOP + row * ROW_HEIGHT, 150, 20).build();
			rows.add(button);
			addRenderableWidget(button);
		}

		for (Button button : targetActions) button.active = selected != null;
	}

	@Override
	public void tick() {
		super.tick();
		List<String> currentNames = allOnlineNames();
		if (!currentNames.equals(lastOnlineNames)) {
			if (selected != null && !currentNames.contains(selected)) selected = null;
			refreshList();
		}
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		boolean overPlayerList = mouseX >= left + 6 && mouseX <= left + 168
				&& mouseY >= top + 34 && mouseY <= top + H - 6;
		if (overPlayerList) {
			int total = onlineNames().size();
			int maxOffset = Math.max(0, total - VISIBLE_ROWS);
			if (maxOffset > 0 && verticalAmount != 0) {
				scrollOffset = Math.max(0, Math.min(maxOffset,
						scrollOffset + (verticalAmount < 0 ? 1 : -1)));
				refreshList();
			}
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		g.fill(0, 0, this.width, this.height, 0x99000000);
		g.fill(left - 1, top - 1, left + W + 1, top + H + 1, C_BORDER);
		g.fill(left, top, left + W, top + H, C_BG);
		g.fill(left, top, left + W, top + 28, C_HEADER);
		g.fill(left, top + 28, left + W, top + 29, C_ACCENT);
		g.fill(left + 6, top + 34, left + 168, top + H - 6, C_PANEL);
		g.fill(left + 172, top + 34, left + W - 6, top + H - 6, C_PANEL);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(g, mouseX, mouseY, partialTick);
		g.text(this.font, "ADMIN PANEL", left + 12, top + 10, C_TEXT, true);
		int online = onlineNames().size();
		String onlineLabel = "Онлайн: " + online;
		g.text(this.font, onlineLabel, left + W - this.font.width(onlineLabel) - 12, top + 10, C_MUTED, true);
		g.text(this.font, selected == null ? "Гравець не вибраний" : "Вибрано: " + selected,
				left + 178, top + 86, selected == null ? C_MUTED : C_ACCENT, true);
		if (online == 0) {
			g.text(this.font, "Нікого не знайдено", left + 14, top + 68, C_MUTED, true);
		} else if (online > VISIBLE_ROWS) {
			g.text(this.font, "↑↓ Прокрутка", left + 14, top + H - 17, C_MUTED, true);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
