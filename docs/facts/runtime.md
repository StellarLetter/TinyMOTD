# 运行时当前状态

> 只记录当前可验证状态；行为与配置字段见 `README.md`；构建/验证命令见 `AGENTS.md` §2；意图见 `docs/intent.md`；历史见 `CHANGELOG.md`。

## 启动与重载

- `TinyMOTDPlugin.onEnable()`：用 `getDataFolder()/tinymotd.json` 计算配置路径，用 `getServer().getWorldContainer()` 计算图标根目录；调用 `replaceState("已加载")`；随后注册 `ServerListPingListener` 与 `/tinymotd` 执行器/Tab 补全。
- 启动加载失败：记录 severe 日志，`snapshot` 回退为 `MotdSnapshot.defaults()`（内置默认 MOTD、无自定义图标）；不覆盖配置文件。
- `/tinymotd reload`（控制台同样可用）：`TinyMOTDPlugin.reload()` 在 `reloadLock` 上同步，重新读取配置并加载图标，成功后替换当前快照；任一步失败则保留旧快照并向发送者报错。
- `replaceState` 先 `MotdConfig.load`，再 `loadIcons`（`ImageIO` 解码后交 `Server#loadServerIcon` 缓存），最后 `new MotdSnapshot(config, icons)` 后赋给 `volatile snapshot`。
- `MotdConfig.load` 在配置文件不存在时创建父目录并写出默认 JSON；存在但非法时抛异常且不覆盖。
- 没有文件监听或自动 reload。

## 快照与线程模型

- `TinyMOTDPlugin.snapshot` 为 `volatile MotdSnapshot`；`MotdSnapshot` 为 record（`MotdConfig` + `List<CachedServerIcon>`），构造时复制列表。
- 配置与图标加载/重载由主线程执行（`onEnable`、命令处理）；Ping 处理器只读取当前快照，在内存中渲染并选取已缓存图标，不做阻塞 I/O，也不访问世界或玩家实体。
- `PaperServerListPingEvent` 在网络线程触发、可能并发；事件优先级 `NORMAL`。
- Ping 选取：`MotdSelection.pickMotd`（`random=true` 且多套时随机，否则第一套；空列表兜底返回空串）与 `MotdSelection.pickIcon`（无图标返回 `null`、`randomIcons=true` 且多张时随机，否则第一张）；MOTD 与图标各自独立抽取。
- `enabled=false`：Ping 处理器直接返回，不修改事件（原版 description、players、version、favicon 等保持原样）；`/tinymotd preview` 仍会渲染配置里的 MOTD。
- `/tinymotd preview`：`TinyMOTDPlugin.preview()` 使用 `getServer().getOnlinePlayers().size()`、`getServer().getMaxPlayers()`、`getServer().getName() + " " + getServer().getMinecraftVersion()` 作为占位符值，按当前配置随机选一套渲染；命令先发送一行预览提示，再发送组件。

## 样式渲染

- `PaperMotdComponent.render(raw, online, max, version)`：先 `MotdText.expand` 替换 `{online}`、`{max}`、`{version}`（`version` 为 null 时为空串），再 `MotdParser.parseRuns` 解析，逐 `Run` 构造 Adventure `Component`（color/bold/italic/underlined/strikethrough/obfuscated），按顺序 append。
- `MotdParser.parseRuns(String)` 返回 `Run` 列表；支持 `&`/`§` 经典颜色与格式码、`&#RRGGBB`/`&#RGB`、`<gradient:...>`（2–8 个停靠色）与 `<rainbow>`；未匹配/未闭合标签按普通文本。

## 图标加载

- `MotdIcons.load(gameDir, paths)`：按配置顺序读取；空列表返回空；相对路径相对 `gameDir`，绝对路径直接使用；校验 PNG 签名、IHDR、64×64 尺寸与 ≤1 MB 大小；返回 `List<byte[]>`。
- `TinyMOTDPlugin.loadIcons` 对每个字节数组再 `ImageIO.read` 解码；解码失败时 `IOException` 直接上抛、其余异常包装为带“图标加载失败”信息的 `IOException`；成功后 `Server#loadServerIcon` 缓存为 `CachedServerIcon`。
- 图标只在启动/重载时读入内存；之后替换磁盘文件不会立即生效。

## 无客户端 Ping 验证

- `scripts/status_ping.py` 只使用 Python 标准库；默认 `--host 127.0.0.1 --port 25565 --protocol 778 --timeout 10`；`--ping-check` 同时校验 Ping/Pong 往返；`--output <文件>` 把 JSON 写到 UTF-8 文件。
