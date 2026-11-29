package ua.easyprefix.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

public final class EasyPrefixScreen extends Screen {
    private EditBox prefixField;
    private EditBox groupField;
    private String prefixDraft = "";
    private String groupDraft = "";
    private boolean showPlayers;
    private int page;
    private String status = "Потрібен OP для керування.";

    public EasyPrefixScreen() {
        super(Component.literal("EasyPrefix — панель адміністратора"));
    }

    @Override
    protected void init() {
        int center = this.width / 2;
        int left = center - 160;
        int top = Math.max(12, this.height / 2 - 145);

        prefixField = new EditBox(this.font, left, top + 24, 320, 20, Component.literal("Префікс"));
        prefixField.setMaxLength(64);
        prefixField.setHint(Component.literal("Префікс: &7[Модератор] &6"));
        prefixField.setValue(prefixDraft);
        addRenderableWidget(prefixField);

        groupField = new EditBox(this.font, left, top + 52, 320, 20, Component.literal("Група"));
        groupField.setMaxLength(32);
        groupField.setHint(Component.literal("Назва групи, наприклад moderator"));
        groupField.setValue(groupDraft);
        addRenderableWidget(groupField);

        List<String> players = getOnlinePlayers();
        addRenderableWidget(Button.builder(
            Component.literal(showPlayers ? "Сховати список гравців" : "Показати гравців (" + players.size() + ")"),
            button -> {
                saveDrafts();
                showPlayers = !showPlayers;
                page = 0;
                rebuild();
            }).bounds(left, top + 82, 320, 20).build());

        if (showPlayers) {
            int listTop = top + 112;
            int rows = visibleRows(top);
            int start = page * rows;
            int end = Math.min(players.size(), start + rows);

            for (int i = start; i < end; i++) {
                String playerName = players.get(i);
                int y = listTop + (i - start) * 23;
                addRenderableWidget(Button.builder(Component.literal(playerName), button -> {
                    status = "Обрано гравця: " + playerName;
                }).bounds(left, y, 132, 20).build());

                addRenderableWidget(Button.builder(Component.literal("Префікс"), button -> applyPrefix(playerName))
                    .bounds(left + 136, y, 66, 20).build());

                addRenderableWidget(Button.builder(Component.literal("Група"), button -> applyGroup(playerName))
                    .bounds(left + 206, y, 62, 20).build());

                addRenderableWidget(Button.builder(Component.literal("ТП"), button -> teleport(playerName))
                    .bounds(left + 272, y, 48, 20).build());
            }

            int pageY = listTop + rows * 23 + 2;
            addRenderableWidget(Button.builder(Component.literal("Оновити"), button -> rebuild())
                .bounds(left, pageY, 100, 20).build());

            addRenderableWidget(Button.builder(Component.literal("Назад"), button -> {
                saveDrafts();
                page = Math.max(0, page - 1);
                rebuild();
            }).bounds(left + 108, pageY, 96, 20).build());

            addRenderableWidget(Button.builder(Component.literal("Наст. сторінка"), button -> {
                saveDrafts();
                int maxPage = Math.max(0, (players.size() - 1) / rows);
                page = Math.min(maxPage, page + 1);
                rebuild();
            }).bounds(left + 212, pageY, 108, 20).build());
        }

        addRenderableWidget(Button.builder(Component.literal("Далі → Групи"), button ->
            Minecraft.getInstance().gui.setScreen(new GroupsScreen(this)))
            .bounds(left, this.height - 52, 320, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Закрити"), button -> onClose())
            .bounds(left, this.height - 28, 320, 20).build());
    }

    private void saveDrafts() {
        if (prefixField != null) prefixDraft = prefixField.getValue();
        if (groupField != null) groupDraft = groupField.getValue();
    }

    private void rebuild() {
        saveDrafts();
        clearWidgets();
        init();
    }

    private int visibleRows(int top) {
        return Math.max(1, Math.min(5, (this.height - (top + 174)) / 23));
    }

    private List<String> getOnlinePlayers() {
        Minecraft client = Minecraft.getInstance();
        if (client.getConnection() == null) return List.of();

        List<String> names = new ArrayList<>();
        for (PlayerInfo info : client.getConnection().getOnlinePlayers()) {
            names.add(info.getProfile().name());
        }
        names.sort(Comparator.comparing(String::toLowerCase));
        return names;
    }

    private void send(String command, String successMessage) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.getConnection() == null) {
            status = "Немає підключення до сервера.";
            return;
        }
        client.getConnection().sendCommand(command);
        status = successMessage;
    }

    private void applyPrefix(String playerName) {
        String prefix = prefixField.getValue();
        if (prefix.isBlank()) {
            status = "Спочатку введи префікс у верхнє поле.";
            return;
        }
        send("easyprefix prefix " + playerName + " " + prefix,
            "Команду встановлення префікса надіслано для " + playerName + ".");
    }

    private void applyGroup(String playerName) {
        String group = groupField.getValue().trim();
        if (group.isBlank() || group.contains(" ")) {
            status = "Введи назву групи одним словом.";
            return;
        }
        send("easyprefix groupadd " + playerName + " " + group,
            "Команду призначення групи надіслано для " + playerName + ".");
    }

    private void teleport(String playerName) {
        send("tp @s " + playerName, "Команду телепортації надіслано для " + playerName + ".");
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        int center = this.width / 2;
        int top = Math.max(12, this.height / 2 - 145);
        graphics.centeredText(this.font, this.title, center, top + 5, 0xFFFFFFFF);
        Component statusText = Component.literal(status);
        int statusWidth = this.font.width(statusText);
        int statusX = Math.max(6, this.width - statusWidth - 8);
        graphics.text(this.font, statusText, statusX, this.height - 14, 0xFFB8B8B8);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
