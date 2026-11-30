package com.adminpanel.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class AdminPanelClient implements ClientModInitializer {
	private static KeyMapping openKey;

	@Override
	public void onInitializeClient() {
		openKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.adminpanel.open",
				InputConstants.Type.KEYBOARD,
				InputConstants.KEY_RSHIFT,
				KeyMapping.Category.register(Identifier.fromNamespaceAndPath("adminpanel", "main"))));

		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (openKey.consumeClick()) {
				if (mc.player == null || mc.getConnection() == null) continue;

				// Сервер надсилає клієнту відфільтроване дерево команд відповідно до прав.
				boolean hasAdminCommands = mc.getConnection().getCommands().getRoot().getChild("kick") != null
						&& mc.getConnection().getCommands().getRoot().getChild("ban") != null;
				if (!hasAdminCommands) {
					mc.player.sendSystemMessage(Component.literal(
							"§cАдмін-панель доступна лише операторам із відповідними правами."));
					continue;
				}
				mc.setScreenAndShow(new AdminScreen());
			}
		});
	}
}
