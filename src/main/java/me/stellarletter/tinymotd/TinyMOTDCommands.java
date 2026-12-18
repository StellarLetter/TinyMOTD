package me.stellarletter.tinymotd;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionProviderCheck;
import net.minecraft.server.permissions.Permissions;

import java.util.function.Predicate;

/**
 * {@code /tinymotd status|reload|preview}，需要 OP（权限等级 2 / GAMEMASTERS）及以上。
 */
public final class TinyMOTDCommands {

    // 26.4：Brigadier 的 requires 只接受 vanilla 的 PermissionProviderCheck，不能直接写 lambda。
    private static final PermissionCheck MANAGE_CHECK =
            new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER);

    @SuppressWarnings("unchecked")
    private static final Predicate<CommandSourceStack> MANAGE =
            new PermissionProviderCheck<CommandSourceStack>(MANAGE_CHECK);

    private TinyMOTDCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("tinymotd")
                .requires(MANAGE)
                .then(Commands.literal("status").executes(TinyMOTDCommands::status))
                .then(Commands.literal("reload").executes(TinyMOTDCommands::reload))
                .then(Commands.literal("preview").executes(TinyMOTDCommands::preview))
                .executes(TinyMOTDCommands::usage));
    }

    private static int usage(CommandContext<CommandSourceStack> context) {
        reply(context.getSource(), "用法：/tinymotd status | reload | preview");
        return 1;
    }

    private static int status(CommandContext<CommandSourceStack> context) {
        MotdConfig cfg = TinyMOTD.config();
        reply(context.getSource(), "enabled=" + cfg.enabled()
                + " random=" + cfg.random()
                + " motds=" + cfg.motds().size()
                + " icons=" + cfg.icons().size()
                + " randomIcons=" + cfg.randomIcons()
                + " config=" + TinyMOTD.configPath());
        return 1;
    }

    private static int reload(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        try {
            TinyMOTD.reload();
        } catch (Exception e) {
            source.sendFailure(Component.literal("[TinyMOTD] 重载失败（保留旧配置）：" + e.getMessage()));
            return 0;
        }
        MotdConfig cfg = TinyMOTD.config();
        reply(source, "配置已重载：enabled=" + cfg.enabled()
                + " random=" + cfg.random()
                + " motds=" + cfg.motds().size()
                + " icons=" + cfg.icons().size()
                + " randomIcons=" + cfg.randomIcons());
        return 1;
    }

    private static int preview(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        source.sendSuccess(() -> Component.literal("[TinyMOTD] 预览（按当前配置随机选取）："), false);
        source.sendSuccess(() -> TinyMOTD.preview(source.getServer()), false);
        return 1;
    }

    private static void reply(CommandSourceStack source, String text) {
        source.sendSuccess(() -> Component.literal("[TinyMOTD] " + text), false);
    }
}
