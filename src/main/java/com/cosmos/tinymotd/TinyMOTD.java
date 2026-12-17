package com.cosmos.tinymotd;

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
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * TinyMOTD —— 轻量、纯服务端的服务器列表 MOTD 定制 mod（MC 26.4 Fabric）。
 *
 * <p>通过 {@code MinecraftServer#getStatus()} 的 Mixin 在每次服务端列表 Ping 时
 * 替换 description，同时保留原版的人数、版本号、favicon、安全聊天与 contact 信息。
 * 客户端无需安装；配置在 {@code config/tinymotd.json}。</p>
 */
public final class TinyMOTD implements ModInitializer {

    public static final String MOD_ID = "tinymotd";
    public static final Logger LOGGER = LoggerFactory.getLogger("TinyMOTD");

    private static volatile MotdConfig config = MotdConfig.defaults();
    private static volatile Path configPath;

    @Override
    public void onInitialize() {
        configPath = FabricLoader.getInstance().getConfigDir().resolve(MotdConfig.FILE_NAME);
        try {
            config = MotdConfig.load(configPath);
            logActiveConfig("已加载");
        } catch (Exception e) {
            config = MotdConfig.defaults();
            LOGGER.error("TinyMOTD 配置加载失败，暂用内置默认值：{}（{}）", configPath, e.toString());
        }
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                TinyMOTDCommands.register(dispatcher));
    }

    public static MotdConfig config() {
        return config;
    }

    public static Path configPath() {
        return configPath;
    }

    /** 重新读取配置；失败时抛异常并保留旧配置。 */
    public static void reload() throws IOException {
        MotdConfig loaded = MotdConfig.load(configPath);
        config = loaded;
        logActiveConfig("已重载");
    }

    private static void logActiveConfig(String what) {
        LOGGER.info("TinyMOTD {}：enabled={} random={} motds={} 配置={}",
                what, config.enabled(), config.random(), config.motds().size(), configPath);
    }

    /**
     * 每次 {@code MinecraftServer#getStatus()} 返回前调用：把原版 status 的
     * description 换成配置的 MOTD，其余字段原样保留。
     */
    public static ServerStatus applyStatus(ServerStatus original) {
        MotdConfig cfg = config;
        if (original == null || !cfg.enabled()) {
            return original;
        }

        int online = original.players().map(ServerStatus.Players::online).orElse(0);
        int max = original.players().map(ServerStatus.Players::max).orElse(0);
        String version = original.version()
                .map(ServerStatus.Version::name)
                .orElseGet(() -> ServerStatus.Version.current().name());
        Component description = MotdComponent.render(pick(cfg), online, max, version);

        return new ServerStatus(
                description,
                original.players(),
                original.version(),
                original.favicon(),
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
        return MotdComponent.render(pick(config), online, max, version);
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
}
