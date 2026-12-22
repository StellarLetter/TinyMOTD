package me.stellarletter.tinymotd.paper;

import me.stellarletter.tinymotd.MotdConfig;
import me.stellarletter.tinymotd.MotdIcons;
import net.kyori.adventure.text.Component;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.CachedServerIcon;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * TinyMOTD —— 轻量、纯服务端的服务器列表 MOTD 定制（Paper 26.4 插件）。
 *
 * <p>监听 Paper 的 {@code PaperServerListPingEvent}，在每次服务器列表 Ping 时替换
 * description 与 favicon；原版的玩家数、版本号、安全聊天与 contact 信息保持不变。
 * 配置在 {@code plugins/TinyMOTD/tinymotd.json}，图标路径相对服务器根目录
 * （{@code server-icon.png} 所在目录）。</p>
 */
public final class TinyMOTDPlugin extends JavaPlugin {

    public static final String PERMISSION = "tinymotd.admin";

    private final Object reloadLock = new Object();
    /** 配置与已加载图标作为一个不可变整体替换，避免重载时出现半新半旧的状态。 */
    private volatile MotdSnapshot snapshot = MotdSnapshot.defaults();
    private Path configPath;
    private Path serverRoot;

    @Override
    public void onEnable() {
        configPath = getDataFolder().toPath().toAbsolutePath().normalize().resolve(MotdConfig.FILE_NAME);
        serverRoot = getServer().getWorldContainer().toPath();
        try {
            replaceState("已加载");
        } catch (Exception e) {
            snapshot = MotdSnapshot.defaults();
            getLogger().severe("TinyMOTD 配置加载失败，暂用内置默认值（不含自定义图标）："
                    + configPath + "（" + e + "）");
        }

        getServer().getPluginManager().registerEvents(new ServerListPingListener(this), this);
        PluginCommand command = getCommand("tinymotd");
        if (command != null) {
            TinyMOTDCommand executor = new TinyMOTDCommand(this);
            command.setExecutor(executor);
            command.setTabCompleter(executor);
        } else {
            getLogger().warning("未在 plugin.yml 中找到 /tinymotd 指令，指令不可用");
        }
    }

    public MotdSnapshot snapshot() {
        return snapshot;
    }

    public Path configPath() {
        return configPath;
    }

    /**
     * 重新读取配置与图标文件；任一步失败都会抛异常并保留旧的配置和旧图标。
     */
    public void reload() throws IOException {
        synchronized (reloadLock) {
            replaceState("已重载");
        }
    }

    private void replaceState(String what) throws IOException {
        MotdConfig loaded = MotdConfig.load(configPath);
        List<CachedServerIcon> icons = loadIcons(loaded);
        snapshot = new MotdSnapshot(loaded, icons);
        getLogger().info("TinyMOTD " + what + "：enabled=" + loaded.enabled()
                + " random=" + loaded.random()
                + " motds=" + loaded.motds().size()
                + " icons=" + icons.size()
                + " randomIcons=" + loaded.randomIcons()
                + " 配置=" + configPath);
    }

    /**
     * 按配置读取并校验 PNG（64x64、≤1MB），再交给 Paper 缓存在内存中。
     * 只在启动/重载时调用；Ping 事件里只使用已缓存的图标。
     */
    private List<CachedServerIcon> loadIcons(MotdConfig config) throws IOException {
        List<byte[]> files = MotdIcons.load(serverRoot, config.icons());
        List<CachedServerIcon> icons = new ArrayList<>(files.size());
        for (byte[] bytes : files) {
            try {
                BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
                if (image == null) {
                    throw new IllegalArgumentException("PNG 无法解码");
                }
                icons.add(getServer().loadServerIcon(image));
            } catch (IOException e) {
                throw e;
            } catch (Exception e) {
                throw new IOException("图标加载失败：" + e.getMessage(), e);
            }
        }
        return List.copyOf(icons);
    }

    /** 给指令预览用：即使 enabled=false 也渲染配置里的 MOTD。 */
    public Component preview() {
        MotdConfig config = snapshot.config();
        int online = getServer().getOnlinePlayers().size();
        int max = getServer().getMaxPlayers();
        // 与 Ping 事件里的 getVersion() 一致（Paper 的版本显示名，如 “Paper 26.4”）
        String version = getServer().getName() + " " + getServer().getMinecraftVersion();
        return PaperMotdComponent.render(MotdSelection.pickMotd(config, ThreadLocalRandom.current()),
                online, max, version);
    }
}
