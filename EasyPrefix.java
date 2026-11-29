package ua.easyprefix;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.commands.CommandSourceStack;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import java.util.UUID;

public final class EasyPrefix implements ModInitializer {
    public static final String MOD_ID = "easyprefix";

    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(Commands.literal("easyprefix")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("help").executes(ctx -> {
                    ctx.getSource().sendSuccess(() -> Component.literal(
                        "EasyPrefix: /easyprefix prefix <player> <text>, /easyprefix group <player> <name>, /easyprefix tp <player>, /easyprefix vanish-tp <player>"), false);
                    return 1;
                }))
                .then(Commands.literal("prefix")
                    .then(Commands.argument("player", StringArgumentType.word())
                    .then(Commands.argument("text", StringArgumentType.greedyString())
                    .executes(ctx -> {
                        ServerPlayer target = findPlayer(ctx.getSource(), StringArgumentType.getString(ctx, "player"));
                        if (target == null) return 0;
                        String prefix = StringArgumentType.getString(ctx, "text");
                        PrefixStore.setPrefix(ctx.getSource().getServer(), target.getUUID(), prefix);
                        PrefixDisplay.apply(target, prefix);
                        ctx.getSource().sendSuccess(() -> Component.literal("Prefix updated for " + target.getGameProfile().name()), true);
                        return 1;
                    }))))
                .then(Commands.literal("group")
                    .then(Commands.argument("player", StringArgumentType.word())
                    .then(Commands.argument("group", StringArgumentType.word())
                    .executes(ctx -> {
                        ServerPlayer target = findPlayer(ctx.getSource(), StringArgumentType.getString(ctx, "player"));
                        if (target == null) return 0;
                        String group = StringArgumentType.getString(ctx, "group");
                        PrefixStore.setGroup(ctx.getSource().getServer(), target.getUUID(), group);
                        ctx.getSource().sendSuccess(() -> Component.literal("Group updated for " + target.getGameProfile().name()), true);
                        return 1;
                    }))))
                .then(Commands.literal("tp")
                    .then(Commands.argument("player", StringArgumentType.word())
                    .executes(ctx -> {
                        ServerPlayer target = findPlayer(ctx.getSource(), StringArgumentType.getString(ctx, "player"));
                        if (target == null || !(ctx.getSource().getEntity() instanceof ServerPlayer actor)) return 0;
                        actor.teleportTo((ServerLevel) target.level(), target.getX(), target.getY(), target.getZ(), target.getYRot(), target.getXRot());
                        return 1;
                    })))
                .then(Commands.literal("vanish-tp")
                    .then(Commands.argument("player", StringArgumentType.word())
                    .executes(ctx -> {
                        ServerPlayer target = findPlayer(ctx.getSource(), StringArgumentType.getString(ctx, "player"));
                        if (target == null || !(ctx.getSource().getEntity() instanceof ServerPlayer actor)) return 0;
                        actor.setGameMode(GameType.SPECTATOR);
                        actor.teleportTo((ServerLevel) target.level(), target.getX(), target.getY(), target.getZ(), target.getYRot(), target.getXRot());
                        return 1;
                    }))));
        });
    }

    private static ServerPlayer findPlayer(CommandSourceStack source, String name) {
        ServerPlayer player = source.getServer().getPlayerList().getPlayerByName(name);
        if (player == null) source.sendFailure(Component.literal("Player is not online: " + name));
        return player;
    }
}
