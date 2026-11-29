package ua.easyprefix;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import java.util.Set;

public final class EasyPrefix implements ModInitializer {
    public static final String MOD_ID = "easyprefix";

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTED.register(PrefixStore::load);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            String prefix = PrefixStore.getPrefix(handler.player.getUUID());
            if (!prefix.isEmpty()) PrefixDisplay.apply(handler.player, prefix);
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(Commands.literal("easyprefix")
                .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                .then(Commands.literal("help").executes(ctx -> {
                    ctx.getSource().sendSuccess(() -> Component.literal(
                        "EasyPrefix: /easyprefix prefix <player> <text>, /easyprefix group <player> <name>, /easyprefix tp <player>"
                    ), false);
                    return 1;
                }))
                .then(Commands.literal("prefix")
                    .then(Commands.argument("player", StringArgumentType.word())
                        .then(Commands.argument("text", StringArgumentType.greedyString()).executes(ctx -> {
                            ServerPlayer target = findPlayer(ctx.getSource(), StringArgumentType.getString(ctx, "player"));
                            if (target == null) return 0;
                            String prefix = StringArgumentType.getString(ctx, "text");
                            PrefixStore.setPrefix(ctx.getSource().getServer(), target.getUUID(), prefix);
                            PrefixDisplay.apply(target, prefix);
                            ctx.getSource().sendSuccess(() -> Component.literal(
                                "Prefix updated for " + target.getGameProfile().name()
                            ), true);
                            return 1;
                        }))))
                .then(Commands.literal("group")
                    .then(Commands.argument("player", StringArgumentType.word())
                        .then(Commands.argument("group", StringArgumentType.word()).executes(ctx -> {
                            ServerPlayer target = findPlayer(ctx.getSource(), StringArgumentType.getString(ctx, "player"));
                            if (target == null) return 0;
                            PrefixStore.setGroup(ctx.getSource().getServer(), target.getUUID(),
                                StringArgumentType.getString(ctx, "group"));
                            ctx.getSource().sendSuccess(() -> Component.literal(
                                "Group updated for " + target.getGameProfile().name()
                            ), true);
                            return 1;
                        }))))
                .then(Commands.literal("tp")
                    .then(Commands.argument("player", StringArgumentType.word()).executes(ctx -> {
                        ServerPlayer target = findPlayer(ctx.getSource(), StringArgumentType.getString(ctx, "player"));
                        if (target == null || !(ctx.getSource().getEntity() instanceof ServerPlayer actor)) return 0;
                        boolean moved = actor.teleportTo((ServerLevel) target.level(), target.getX(), target.getY(), target.getZ(),
                            Set.of(), target.getYRot(), target.getXRot(), true);
                        if (!moved) {
                            ctx.getSource().sendFailure(Component.literal("Teleportation failed."));
                            return 0;
                        }
                        ctx.getSource().sendSuccess(() -> Component.literal("Teleported to " + target.getGameProfile().name()), false);
                        return 1;
                    })))
            )
        );
    }

    private static ServerPlayer findPlayer(CommandSourceStack source, String name) {
        ServerPlayer player = source.getServer().getPlayerList().getPlayerByName(name);
        if (player == null) source.sendFailure(Component.literal("Player is not online: " + name));
        return player;
    }
}
