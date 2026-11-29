package ua.easyprefix;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.TeamColor;

import java.util.Optional;

public final class PrefixDisplay {
    private PrefixDisplay() {}

    public static void apply(ServerPlayer player, String rawPrefix) {
        MinecraftServer server = player.level().getServer();
        if (server == null) return;

        Scoreboard scoreboard = server.getScoreboard();
        String playerName = player.getGameProfile().name();
        scoreboard.removePlayerFromTeam(playerName);

        if (rawPrefix == null || rawPrefix.isEmpty()) return;

        String teamName = "ep_" + player.getUUID().toString().replace("-", "").substring(0, 13);
        PlayerTeam team = scoreboard.getPlayerTeam(teamName);
        if (team == null) {
            team = scoreboard.addPlayerTeam(teamName);
            team.setDisplayName(Component.literal("EasyPrefix"));
        }

        team.setPlayerPrefix(parseLegacyColors(rawPrefix));
        team.setColor(teamColorFromLastCode(rawPrefix));
        scoreboard.addPlayerToTeam(playerName, team);
    }

    static Component parseLegacyColors(String input) {
        MutableComponent result = Component.empty();
        Style style = Style.EMPTY;
        StringBuilder segment = new StringBuilder();

        for (int i = 0; i < input.length(); i++) {
            char current = input.charAt(i);
            if (current == '&' && i + 1 < input.length()) {
                ChatFormatting formatting = ChatFormatting.getByCode(input.charAt(i + 1));
                if (formatting != null) {
                    if (!segment.isEmpty()) {
                        result.append(Component.literal(segment.toString()).withStyle(style));
                        segment.setLength(0);
                    }
                    style = formatting == ChatFormatting.RESET
                        ? Style.EMPTY
                        : style.applyLegacyFormat(formatting);
                    i++;
                    continue;
                }
            }
            segment.append(current);
        }

        if (!segment.isEmpty()) result.append(Component.literal(segment.toString()).withStyle(style));
        return result;
    }

    private static Optional<TeamColor> teamColorFromLastCode(String input) {
        TeamColor lastColor = null;
        for (int i = 0; i + 1 < input.length(); i++) {
            if (input.charAt(i) == '&') {
                ChatFormatting formatting = ChatFormatting.getByCode(input.charAt(i + 1));
                if (formatting != null) {
                    TeamColor color = toTeamColor(formatting);
                    if (color != null) lastColor = color;
                    else if (formatting == ChatFormatting.RESET) lastColor = null;
                }
            }
        }
        return Optional.ofNullable(lastColor);
    }

    private static TeamColor toTeamColor(ChatFormatting formatting) {
        if (formatting == ChatFormatting.BLACK) return TeamColor.BLACK;
        if (formatting == ChatFormatting.DARK_BLUE) return TeamColor.DARK_BLUE;
        if (formatting == ChatFormatting.DARK_GREEN) return TeamColor.DARK_GREEN;
        if (formatting == ChatFormatting.DARK_AQUA) return TeamColor.DARK_AQUA;
        if (formatting == ChatFormatting.DARK_RED) return TeamColor.DARK_RED;
        if (formatting == ChatFormatting.DARK_PURPLE) return TeamColor.DARK_PURPLE;
        if (formatting == ChatFormatting.GOLD) return TeamColor.GOLD;
        if (formatting == ChatFormatting.GRAY) return TeamColor.GRAY;
        if (formatting == ChatFormatting.DARK_GRAY) return TeamColor.DARK_GRAY;
        if (formatting == ChatFormatting.BLUE) return TeamColor.BLUE;
        if (formatting == ChatFormatting.GREEN) return TeamColor.GREEN;
        if (formatting == ChatFormatting.AQUA) return TeamColor.AQUA;
        if (formatting == ChatFormatting.RED) return TeamColor.RED;
        if (formatting == ChatFormatting.LIGHT_PURPLE) return TeamColor.LIGHT_PURPLE;
        if (formatting == ChatFormatting.YELLOW) return TeamColor.YELLOW;
        if (formatting == ChatFormatting.WHITE) return TeamColor.WHITE;
        return null;
    }
}
