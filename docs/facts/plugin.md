# 插件当前状态

> 只记录当前可验证状态；行为、配置字段、图标、占位符、样式语法与指令用法以 `README.md` 为准，这里不重复；意图见 `docs/intent.md`；历史见 `CHANGELOG.md`；构建与验证命令见 `AGENTS.md` §2。

## 平台与构建

| 项 | 值 |
|---|---|
| 仓库 | `plugins/TinyMOTD`，独立 git 仓库 |
| 形态 | 纯服务端 Paper 插件；无客户端模组；无 Fabric 工程；源码全部在 `paper/` |
| Paper | API `io.papermc.paper:paper-api:26.4.build.71-alpha`（`compileOnly` 与 `testImplementation`）；`api-version: '26.4'` |
| Java | Gradle toolchain 25，`options.release = 25` |
| 插件版本 | `1.1.0`（`paper/build.gradle.kts` 的 `version`）；`archivesName = "TinyMOTD-Paper"`；产物 `paper/build/libs/TinyMOTD-Paper-1.1.0.jar` |
| Gradle | 9.9.1；wrapper 的 `distributionUrl=file:///D:/Gradle/gradle-9.9.1-bin.zip`（Windows 本地分发包） |
| 测试 | JUnit Jupiter 5.11.4 + platform launcher 1.11.4，`useJUnitPlatform()`；7 个测试类（见 `AGENTS.md` §4.4） |
| 部署 | `build` 不自动部署到测试服 |

## 入口、命令与配置路径

- 主类：`me.stellarletter.tinymotd.paper.TinyMOTDPlugin`（`plugin.yml`）。
- 命令：`/tinymotd status | reload | preview`；权限 `tinymotd.admin`（`default: op`）；控制台可用（见 `README.md`）。
- 配置：`getDataFolder()/tinymotd.json`，即 `plugins/TinyMOTD/tinymotd.json`；首次加载且文件不存在时创建父目录并写入默认 JSON。不使用 `config.yml`。
- 图标基准目录：`getServer().getWorldContainer()`；相对图标路径以它为基准，绝对路径原样使用（`README.md` 描述为服务端根目录，默认配置下与 `getWorldContainer()` 相同）。
- 监听事件：`PaperServerListPingEvent`，优先级 `NORMAL`（`ServerListPingListener`）。
- 插件启用：`TinyMOTDPlugin.onEnable()` 读取配置与图标、注册监听器，并设置 `/tinymotd` 执行器与 Tab 补全。

## 当前约束（代码与配置可验证）

- 配置文件上限 64 KB（`MotdConfig.MAX_FILE_BYTES`）；支持 UTF-8 BOM。
- `motd` 必填：单字符串或字符串数组，1–64 条（`MAX_ENTRIES = 64`），每条非空且 ≤512 字符（`MAX_LENGTH = 512`）。
- `icons` 可省略或为空数组：单字符串或字符串数组，最多 32 个（`MAX_ICON_ENTRIES = 32`），路径非空且 ≤512 字符（`MAX_ICON_PATH_LENGTH = 512`）。
- 每个图标必须是 64×64 PNG（`MotdIcons.ICON_SIZE = 64`）、单文件 ≤1 MB（`MAX_ICON_BYTES = 1024 * 1024`）；任一项不合法会使整次加载/重载失败。
- 布尔字段 `enabled`、`random`、`randomIcons` 缺省或为 JSON null 时取 `true`；非布尔值报错。`motd` 缺失/空数组/元素非字符串报错；`icons` 类型错误或元素为空报错。
- `random=true` 且多套 MOTD 时随机，否则第一条；`randomIcons=true` 且多张图标时随机，否则第一张。无图标时不改事件原有 favicon。
- 图标在启动/重载时解码并经 `Server#loadServerIcon` 缓存为 `CachedServerIcon`；Ping 时只用已缓存图标，不读文件。
- 配置文件与图标文件没有自动监听；变更需 `/tinymotd reload` 或重启（见 `README.md`）。
- 不与 MiniMOTD 同时启用；不修改 `players`、`version`、`enforcesSecureChat`、`contact` 等字段；不支持伪造人数/版本号（见 `README.md` 与 `docs/intent.md`）。
