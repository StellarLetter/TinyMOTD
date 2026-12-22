package me.stellarletter.tinymotd.paper;

import me.stellarletter.tinymotd.MotdConfig;
import net.kyori.adventure.text.Component;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.List;
import java.util.Locale;

/**
 * {@code /tinymotd status|reload|preview}，需要 OP（权限节点 tinymotd.admin，
 * plugin.yml 中默认 op）；控制台可用。
 */
public final class TinyMOTDCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBCOMMANDS = List.of("status", "reload", "preview");
    private static final String USAGE = "用法：/tinymotd status | reload | preview";

    private final TinyMOTDPlugin plugin;

    public TinyMOTDCommand(TinyMOTDPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            reply(sender, USAGE);
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "status" -> status(sender);
            case "reload" -> reload(sender);
            case "preview" -> preview(sender);
            default -> reply(sender, USAGE);
        }
        return true;
    }

    private void status(CommandSender sender) {
        MotdConfig config = plugin.snapshot().config();
        reply(sender, "enabled=" + config.enabled()
                + " random=" + config.random()
                + " motds=" + config.motds().size()
                + " icons=" + config.icons().size()
                + " randomIcons=" + config.randomIcons()
                + " config=" + plugin.configPath());
    }

    private void reload(CommandSender sender) {
        try {
            plugin.reload();
        } catch (Exception e) {
            sender.sendMessage(Component.text("[TinyMOTD] 重载失败（保留旧配置）：" + e.getMessage()));
            return;
        }
        MotdConfig config = plugin.snapshot().config();
        reply(sender, "配置已重载：enabled=" + config.enabled()
                + " random=" + config.random()
                + " motds=" + config.motds().size()
                + " icons=" + config.icons().size()
                + " randomIcons=" + config.randomIcons());
    }

    private void preview(CommandSender sender) {
        sender.sendMessage(Component.text("[TinyMOTD] 预览（按当前配置随机选取）："));
        sender.sendMessage(plugin.preview());
    }

    private static void reply(CommandSender sender, String text) {
        sender.sendMessage(Component.text("[TinyMOTD] " + text));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (args.length != 1) {
            return List.of();
        }
        String prefix = args[0].toLowerCase(Locale.ROOT);
        return SUBCOMMANDS.stream().filter(sub -> sub.startsWith(prefix)).toList();
    }
}
