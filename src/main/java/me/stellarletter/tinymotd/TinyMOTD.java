package me.stellarletter.tinymotd;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.status.ServerStatus;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

/**
 * TinyMOTD —— 轻量、纯服务端的服务器列表 MOTD 定制 mod（MC 26.4 Fabric）。
 *
 * <p>通过 {@code MinecraftServer#getStatus()} 的 Mixin 在每次服务端列表 Ping 时
 * 替换 description，并可按配置随机替换 favicon；原版的人数、版本号、安全聊天与
 * contact 信息始终保留。客户端无需安装；配置在 {@code config/tinymotd.json}。</p>
 */
public final class TinyMOTD implements ModInitializer {

    public static final String MOD_ID = "tinymotd";
    public static final Logger LOGGER = LoggerFactory.getLogger("TinyMOTD");

    /** 配置与已加载图标作为一个不可变整体替换，避免重载时出现半新半旧的状态。 */
    private record State(MotdConfig config, List<ServerStatus.Favicon> icons) {
    }

    private static volatile State state = new State(MotdConfig.defaults(), List.of());
    private static volatile Path configPath;

    @Override
    public void onInitialize() {
        configPath = FabricLoader.getInstance().getConfigDir().resolve(MotdConfig.FILE_NAME);
        try {
            MotdConfig loaded = MotdConfig.load(configPath);
            List<ServerStatus.Favicon> icons = loadIcons(loaded);
            state = new State(loaded, icons);
            logActiveConfig("已加载");
        } catch (Exception e) {
            state = new State(MotdConfig.defaults(), List.of());
            LOGGER.error("TinyMOTD 配置加载失败，暂用内置默认值（不含自定义图标）：{}（{}）", configPath, e.toString());
        }
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                TinyMOTDCommands.register(dispatcher));
    }

    public static MotdConfig config() {
        return state.config();
    }

    public static Path configPath() {
        return configPath;
    }

    /**
     * 重新读取配置与图标文件；任一步失败都会抛异常并保留旧的配置和旧图标。
     */
    public static void reload() throws IOException {
        MotdConfig loaded = MotdConfig.load(configPath);
        List<ServerStatus.Favicon> icons = loadIcons(loaded);
        state = new State(loaded, icons);
        logActiveConfig("已重载");
    }

    private static List<ServerStatus.Favicon> loadIcons(MotdConfig cfg) throws IOException {
        List<byte[]> iconBytes = MotdIcons.load(FabricLoader.getInstance().getGameDir(), cfg.icons());
        List<ServerStatus.Favicon> icons = new ArrayList<>(iconBytes.size());
        for (byte[] bytes : iconBytes) {
            icons.add(new ServerStatus.Favicon(bytes));
        }
        return List.copyOf(icons);
    }

    private static void logActiveConfig(String what) {
        State snapshot = state;
        MotdConfig cfg = snapshot.config();
        LOGGER.info("TinyMOTD {}：enabled={} random={} motds={} icons={} randomIcons={} 配置={}",
                what, cfg.enabled(), cfg.random(), cfg.motds().size(), snapshot.icons().size(),
                cfg.randomIcons(), configPath);
    }

    /**
     * 每次 {@code MinecraftServer#getStatus()} 返回前调用：把原版 status 的
     * description 换成配置的 MOTD；配置了 icons 时按 randomIcons 替换 favicon，
     * 否则沿用原版 favicon。其余字段原样保留。
     */
    public static ServerStatus applyStatus(ServerStatus original) {
        State snapshot = state;
        MotdConfig cfg = snapshot.config();
        if (original == null || !cfg.enabled()) {
            return original;
        }

        int online = original.players().map(ServerStatus.Players::online).orElse(0);
        int max = original.players().map(ServerStatus.Players::max).orElse(0);
        String version = original.version()
                .map(ServerStatus.Version::name)
                .orElseGet(() -> ServerStatus.Version.current().name());
        Component description = MotdComponent.render(pick(cfg), online, max, version);
        ServerStatus.Favicon favicon = pickIcon(snapshot.icons(), cfg.randomIcons());

        return new ServerStatus(
                description,
                original.players(),
                original.version(),
                favicon == null ? original.favicon() : Optional.of(favicon),
                original.enforcesSecureChat(),
                original.contact()
        );
    }

    /** 给指令预览用：即使 enabled=false 也渲染配置里的 MOTD。 */
    public static Component preview(MinecraftServer server) {
        ServerStatus status = server.getStatus();
        int online = 0;
        int max = 0;
        String version = server.getServerVersion();
        if (status != null) {
            online = status.players().map(ServerStatus.Players::online).orElse(0);
            max = status.players().map(ServerStatus.Players::max).orElse(0);
            version = status.version().map(ServerStatus.Version::name).orElse(version);
        }
        return MotdComponent.render(pick(state.config()), online, max, version);
    }

    private static String pick(MotdConfig cfg) {
        List<String> motds = cfg.motds();
        if (motds.isEmpty()) {
            return "";
        }
        if (!cfg.random() || motds.size() == 1) {
            return motds.get(0);
        }
        return motds.get(ThreadLocalRandom.current().nextInt(motds.size()));
    }

    private static ServerStatus.Favicon pickIcon(List<ServerStatus.Favicon> icons, boolean randomIcons) {
        if (icons.isEmpty()) {
            return null;
        }
        if (!randomIcons || icons.size() == 1) {
            return icons.get(0);
        }
        return icons.get(ThreadLocalRandom.current().nextInt(icons.size()));
    }
}
