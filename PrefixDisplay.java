package ua.easyprefix;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;

/** Applies the prefix to the visible player name; full team/TAB formatting is a follow-up integration step. */
public final class PrefixDisplay {
    private PrefixDisplay() {}
    public static void apply(ServerPlayer player, String prefix) {
        Component name = Component.literal(prefix + player.getGameProfile().name());
        player.setCustomName(name);
        player.setCustomNameVisible(true);
    }
}
