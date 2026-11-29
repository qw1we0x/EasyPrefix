package ua.easyprefix.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Lightweight admin panel. All actions are sent as normal server commands,
 * so the server remains responsible for permission checks and validation.
 */
public final class EasyPrefixScreen extends Screen {
    private EditBox playerField;
    private EditBox prefixField;
    private EditBox groupField;
    private String status = "Дії доступні адміністраторам (OP level 2+)";

    public EasyPrefixScreen() {
        super(Component.literal("EasyPrefix — панель адміністратора"));
    }

    @Override
    protected void init() {
        int center = this.width / 2;
        int left = center - 110;
        int top = Math.max(34, this.height / 2 - 112);

        playerField = new EditBox(this.font, left, top + 24, 220, 20, Component.literal("Нік гравця"));
        playerField.setMaxLength(16);
        playerField.setHint(Component.literal("Нік гравця"));
        addRenderableWidget(playerField);

        prefixField = new EditBox(this.font, left, top + 68, 220, 20, Component.literal("Префікс"));
        prefixField.setMaxLength(48);
        prefixField.setHint(Component.literal("Наприклад: [Admin]"));
        addRenderableWidget(prefixField);

        groupField = new EditBox(this.font, left, top + 112, 220, 20, Component.literal("Група"));
        groupField.setMaxLength(32);
        groupField.setHint(Component.literal("Наприклад: moderator"));
        addRenderableWidget(groupField);

        addRenderableWidget(Button.builder(Component.literal("Застосувати префікс"), button -> setPrefix())
            .bounds(left, top + 94, 220, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Призначити групу"), button -> setGroup())
            .bounds(left, top + 138, 220, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Телепортуватися до гравця"), button -> teleport())
            .bounds(left, top + 166, 220, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Закрити"), button -> onClose())
            .bounds(left, top + 194, 220, 20).build());
    }

    private boolean hasPlayer() {
        if (playerField.getValue().isBlank()) {
            status = "Спочатку введи нік гравця.";
            return false;
        }
        return true;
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

    private void setPrefix() {
        if (!hasPlayer()) return;
        if (prefixField.getValue().isBlank()) {
            status = "Введи текст префікса.";
            return;
        }
        send("easyprefix prefix " + playerField.getValue().trim() + " " + prefixField.getValue(),
            "Команду встановлення префікса надіслано серверу.");
    }

    private void setGroup() {
        if (!hasPlayer()) return;
        if (groupField.getValue().isBlank() || groupField.getValue().contains(" ")) {
            status = "Введи назву групи одним словом.";
            return;
        }
        send("easyprefix group " + playerField.getValue().trim() + " " + groupField.getValue().trim(),
            "Команду призначення групи надіслано серверу.");
    }

    private void teleport() {
        if (!hasPlayer()) return;
        send("easyprefix tp " + playerField.getValue().trim(),
            "Команду телепортації надіслано серверу.");
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int center = this.width / 2;
        int left = center - 110;
        int top = Math.max(34, this.height / 2 - 112);
        graphics.drawCenteredString(this.font, this.title, center, top - 14, 0xFFFFFF);
        graphics.drawString(this.font, Component.literal("Гравець"), left, top + 10, 0xCFCFCF);
        graphics.drawString(this.font, Component.literal("Префікс"), left, top + 54, 0xCFCFCF);
        graphics.drawString(this.font, Component.literal("Група"), left, top + 98, 0xCFCFCF);
        graphics.drawCenteredString(this.font, Component.literal(status), center, top + 222, 0xE0E0E0);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
