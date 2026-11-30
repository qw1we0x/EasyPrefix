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

/** Адмін-меню: пошук гравців, вибір, команди. Стиль: графіт / сіро-блакитний / чорний. */
public class AdminScreen extends Screen {
	private static final int C_BG = 0xFF0B0F14;
	private static final int C_PANEL = 0xFF151B23;
	private static final int C_HEADER = 0xFF1E2A38;
	private static final int C_BORDER = 0xFF2B3748;
	private static final int C_ACCENT = 0xFF4C8DDB;
	private static final int C_TEXT = 0xFFE4EAF1;
	private static final int C_MUTED = 0xFF8794A6;

	private static final int W = 360, H = 230, MAX_ROWS = 7;

	private EditBox search;
	private EditBox reason;
	private String selected = null;
	private final List<Button> rows = new ArrayList<>();
	private final List<Button> actions = new ArrayList<>();
	private int left, top;

	public AdminScreen() {
		super(Component.literal("Admin Panel"));
	}

	@Override
	protected void init() {
		left = (this.width - W) / 2;
		top = (this.height - H) / 2;

		search = new EditBox(this.font, left + 12, top + 40, 150, 18, Component.literal("Пошук"));
		search.setHint(Component.literal("Пошук гравця…"));
		search.setResponder(s -> refreshList());
		addRenderableWidget(search);
		setInitialFocus(search);

		reason = new EditBox(this.font, left + 178, top + 40, W - 190, 18, Component.literal("Причина"));
		reason.setHint(Component.literal("Причина (необов'язково)"));
		reason.setMaxLength(100);
		addRenderableWidget(reason);

		int bx = left + 178, bw = (W - 190 - 6) / 2, by = top + 100;
		addAction("Кік", bx, by, bw, () -> run("kick " + selected + reasonSuffix()));
		addAction("Бан", bx + bw + 6, by, bw, () -> run("ban " + selected + reasonSuffix()));
		addAction("Блискавка", bx, by + 26, bw, () -> run("execute at " + selected + " run summon minecraft:lightning_bolt"));
		addAction("ТП до нього", bx + bw + 6, by + 26, bw, () -> run("tp " + selected));
		addAction("Мут", bx, by + 52, bw, () -> run("mute " + selected + reasonSuffix()));
		addAction("Закрити", bx + bw + 6, by + 52, bw, this::onClose);

		refreshList();
	}

	private void addAction(String label, int x, int y, int w, Runnable r) {
		Button b = Button.builder(Component.literal(label), btn -> r.run()).bounds(x, y, w, 20).build();
		b.active = false;
		actions.add(b);
		addRenderableWidget(b);
	}

	private String reasonSuffix() {
		String r = reason.getValue().replaceAll("[\\r\\n]", " ").trim();
		return r.isEmpty() ? "" : " " + r;
	}

	private void run(String command) {
		if (selected == null || Minecraft.getInstance().getConnection() == null) return;
		Minecraft.getInstance().getConnection().sendCommand(command);
	}

	private List<String> onlineNames() {
		var conn = Minecraft.getInstance().getConnection();
		List<String> names = new ArrayList<>();
		if (conn == null) return names;
		String q = search == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);
		for (PlayerInfo info : conn.getOnlinePlayers()) {
			String n = info.getProfile().name();
			if (q.isEmpty() || n.toLowerCase(Locale.ROOT).contains(q)) names.add(n);
		}
		names.sort(Comparator.comparing(s -> s.toLowerCase(Locale.ROOT)));
		return names;
	}

	private void refreshList() {
		for (Button b : rows) removeWidget(b);
		rows.clear();
		List<String> names = onlineNames();
		for (int i = 0; i < Math.min(MAX_ROWS, names.size()); i++) {
			String n = names.get(i);
			String label = n.equals(selected) ? "▶ " + n : n;
			Button b = Button.builder(Component.literal(label), btn -> {
				selected = n;
				for (Button a : actions) a.active = true;
				refreshList();
			}).bounds(left + 12, top + 64 + i * 22, 150, 20).build();
			rows.add(b);
			addRenderableWidget(b);
		}
		boolean has = selected != null;
		for (int i = 0; i < actions.size() - 1; i++) actions.get(i).active = has;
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
		g.text(this.font, "Онлайн: " + online, left + W - 70, top + 10, C_MUTED, true);
		g.text(this.font, selected == null ? "Гравець не вибраний" : "Вибрано: " + selected,
				left + 178, top + 72, selected == null ? C_MUTED : C_ACCENT, true);
		if (online == 0) g.text(this.font, "Нікого не знайдено", left + 14, top + 68, C_MUTED, true);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
