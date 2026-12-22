# TinyMOTD（Fabric 26.4 / Paper 26.4 插件）

轻量、纯服务端的 **服务器列表 MOTD（Message of the Day）** 定制 mod / 插件。客户端无需安装。

同一套配置语义，两种加载方式：

- **Fabric**：Minecraft 26.4 + Fabric Loader 0.20.1 + Fabric API 0.169.4+26.4，Java 25；产物 `TinyMOTD-1.1.0.jar`
- **Paper**：Minecraft 26.4（Paper 26.4，当前为 alpha；也支持 26.4.1 服务端），Paper API 26.4，Java 25；
  产物 `TinyMOTD-Paper-1.1.0.jar`；不依赖 Fabric API，也没有 Mixin

功能：

- Fabric 通过 Mixin 在 `MinecraftServer#getStatus()` 返回前替换 `description`；Paper 通过
  `PaperServerListPingEvent` 替换 `description` 与 `favicon`；**原样保留**原版生成的
  `players`（人数与玩家样本）、`version`、`enforcesSecureChat`、`contact` 等字段
- 每次服务器列表 Ping 都可以从多套 MOTD 中随机选一套；热重载、指令预览
- 支持多张 64×64 PNG 图标随机轮换（`icons` + `randomIcons`）；未配置 `icons` 时沿用原版
  `server-icon.png` 的 favicon
- 样式：`&` / `§` 经典颜色与格式码、`&#RRGGBB` 十六进制色、逐字符渐变、逐字符彩虹
- 占位符：`{online}`、`{max}`、`{version}`

> 不要和 **MiniMOTD** 同时装：两者都修改服务器列表的 description，功能重叠。
> 26.4 上已有的 MiniMOTD 2.2.5（mc26.3 构建）本身也因内嵌的
> `adventure-platform-fabric 7.2.0` 只支持 `~26.3` 而无法加载。

---

## 安装

### Fabric

1. 把 `TinyMOTD-1.1.0.jar` 放进服务端的 `mods/` 目录。
2. 确保服务端已安装 **Fabric API**（本 mod 不打包 Fabric API）。
3. 如果 `mods/` 里还有 MiniMOTD，移除或停用它。
4. 启动服务器，首次启动会生成 `config/tinymotd.json`。
5. 修改配置后执行 `/tinymotd reload`，或重启服务器。

### Paper

1. 把 `TinyMOTD-Paper-1.1.0.jar` 放进服务端的 `plugins/` 目录；不需要 Fabric API 或其它依赖插件。
2. 如果 `plugins/` 里还有 MiniMOTD，移除或停用它。
3. 启动服务器（Paper 26.4 或 26.4.1），首次启动会生成 `plugins/TinyMOTD/tinymotd.json`。
4. 修改配置后执行 `/tinymotd reload`，或重启服务器。
5. 同一台服务端不要同时装 Fabric 版和 Paper 版（Paper 不使用 Fabric）。

客户端（原版客户端）无需安装任何东西。

## 配置

Fabric 使用 `config/tinymotd.json`，Paper 使用 `plugins/TinyMOTD/tinymotd.json`；两者使用同一 JSON schema：

```json
{
  "enabled": true,
  "random": true,
  "motd": [
    "<gradient:#4facfe:#00f2fe>COSMOS SMP</gradient>\n&7欢迎回来，&f{online}&7/&f{max}&7 人在线",
    "&6&lCOSMOS SMP\n&7搭个友好的小窝，一起玩吧"
  ],
  "icons": ["icons/event-red.png", "icons/event-blue.png"],
  "randomIcons": true
}
```

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `enabled` | boolean | `false` 时完全回退为原版：`server.properties` 的 `motd` 与原版 `server-icon.png` |
| `random` | boolean | `true` 时每次列表 Ping 从 `motd` 中随机选一条；`false` 固定用第一条 |
| `motd` | string 或 string[] | 一套或多套 MOTD。字符串数组最多 64 条，单条最长 512 字符 |
| `icons` | string 或 string[] | 服务器图标路径。缺省/空数组表示沿用原版 favicon；最多 32 个 |
| `randomIcons` | boolean | 默认 `true`：有多个 `icons` 时每次 Ping 随机选一个；`false` 固定第一个 |

- 换行用 JSON 字符串里的 `\n`（例如 `"第一行\n第二行"`）。Minecraft 服务器列表
  最多只显示两行，建议每条控制在两行以内。
- 配置不合法时：启动阶段记录错误日志并使用内置默认值（不会覆盖你的文件）；
  `/tinymotd reload` 失败时保留旧配置并报错。
- 配置文件上限 64 KB，支持 UTF-8 BOM。
- 不自动监听文件变化；改完请 `/tinymotd reload` 或重启。

### 服务器图标

- 在 `icons` 中列出 PNG 文件；相对路径相对**服务端根目录**（`server-icon.png`、`server.jar`
  所在目录，也是服务器启动时的工作目录），Fabric 与 Paper 一致，也可以写绝对路径。
- 每个图标必须是 **64×64 PNG**，单文件不超过 1 MB；Fabric 在加载时读取并缓存字节，
  Paper 在加载时交给 `Server#loadServerIcon` 缓存，生成列表 Ping 的 `favicon`。
- `icons` 为空/不写：继续使用原版 `server-icon.png` 自动加载的结果。
- `randomIcons=true`：每次 Ping 从 `icons` 中随机选一个；`randomIcons=false`：始终用第一个。
  图标随机与 `random`（MOTD 随机）相互独立，可以固定 MOTD、只随机图标。
- `icons` 中只要有一项路径不存在、不是 PNG、尺寸不是 64×64 或过大，整次加载/重载失败：
  启动时回退为内置默认配置（不含自定义图标），`/tinymotd reload` 时保留旧的配置与图标。
- 图标在加载/重载时读入内存；之后替换磁盘文件不会立即生效，执行 `/tinymotd reload` 后才会重新读取。
- `enabled=false` 时不使用自定义图标，继续使用原版 favicon。

示例目录（服务端根目录）：

```text
server/
├── server-icon.png                  # 原版图标（icons 为空时的回退）
├── config/tinymotd.json             # Fabric 配置
├── plugins/TinyMOTD/tinymotd.json   # Paper 配置
└── icons/
    ├── event-red.png
    └── event-blue.png
```

### 占位符

在 MOTD 文本中可用：

| 占位符 | 含义 |
| --- | --- |
| `{online}` | 当前在线人数（取自列表 Ping 的 players.online） |
| `{max}` | 最大玩家数（取自列表 Ping 的 players.max） |
| `{version}` | 版本显示名：Fabric 上 26.4 为 `26.4`；Paper 上为 Ping 中的版本显示名（如 `Paper 26.4` / `Paper 26.4.1`） |

占位符在样式解析之前替换。

## 样式语法

### 经典颜色/格式码（`&` 或 `§` 开头）

| 码 | 含义 |
| --- | --- |
| `&0`–`&9`、`&a`–`&f` | 原版 16 色 |
| `&k` / `&l` / `&m` / `&n` / `&o` | 随机 / 加粗 / 删除线 / 下划线 / 斜体 |
| `&r` | 重置颜色与格式 |

- 与服务器内原版行为一致：**颜色码会清除之前的格式**；`&l` 等格式会一直保持到
  下一次颜色码或 `&r`。
- 十六进制颜色：`&#RRGGBB`（6 位）或 `&#RGB`（3 位，如 `&#f80`），也支持 `§#...`。

### 渐变与彩虹标签

```text
<gradient:#ff0000:#0000ff>渐变文字</gradient>
<gradient:#000000:#ff0000:#ffffff>三色渐变</gradient>
<rainbow>彩虹文字</rainbow>
```

- 渐变支持 2–8 个 `#RRGGBB` / `#RGB` 停靠色，按**可见字符**逐字插值；
  首字符取第一色、末字符取最后一色。颜色码和标签本身不计入渐变长度。
- 彩虹按字符均匀改变色相。
- 渐变/彩虹只负责颜色，不改变 `&l` 等格式开关。
- 标签必须成对并正确嵌套；未匹配的标签按普通文本输出。
- 渐变标签内可以再写 `&l` 等格式码，也可以嵌套渐变（内层覆盖外层的颜色）。
- 注意经典格式码是全局保持的：例如 `<gradient:#...>...</gradient>&l` 之后的文本
  会持续加粗，直到下一个颜色码或 `&r`。渐变中插入的 `&r` 会清除经典颜色，
  之后仍继续使用当前渐变色；插入经典颜色码（如 `&c`）则覆盖渐变色，直到 `&r`。

示例：

```json
{
  "enabled": true,
  "random": true,
  "motd": [
    "<gradient:#ff8a00:#e52e71>&lCOSMOS SMP</gradient>&r\n&7在线 &a{online}&7/&b{max} &8| &d{version}",
    "&6欢迎来到 &lCOSMOS SMP&r\n&7今日也要玩得开心！"
  ]
}
```

## 指令

需要 OP：Fabric 为权限等级 2（`GAMEMASTERS`）及以上；Paper 为权限节点 `tinymotd.admin`
（`plugin.yml` 中 `default: op`，默认所有 OP 拥有）。控制台同样可用：

| 指令 | 说明 |
| --- | --- |
| `/tinymotd status` | 查看 enabled、random、MOTD 套数、icons/randomIcons 与配置文件路径 |
| `/tinymotd reload` | 重新读取配置文件（Fabric：`config/tinymotd.json`；Paper：`plugins/TinyMOTD/tinymotd.json`）；失败时保留旧配置 |
| `/tinymotd preview` | 在聊天栏预览一套按当前配置随机选取的 MOTD（即使 `enabled=false` 也会渲染） |
| `/tinymotd` | 打印用法 |

## 构建与测试

环境与服务器一致：Minecraft 26.4、Java 25。Fabric 侧还需要 Fabric Loader 0.20.1、
Fabric API 0.169.4+26.4；Paper 侧使用 Paper API 26.4（`io.papermc.paper:paper-api:26.4.build.71-alpha`，
`compileOnly`），测试使用 JUnit 5。

```powershell
$env:JAVA_HOME='D:\Java\jdk-25.0.4.1+1'
$env:GRADLE_USER_HOME='D:\Gradle\home'

# Fabric：49 个单元测试
.\gradlew.bat test
.\gradlew.bat build            # build/libs/TinyMOTD-1.1.0.jar
.\gradlew.bat deployToServer   # 可选：复制到 ../../server/26.4-fabric/mods

# Paper：22 个单元测试，复用父工程的纯 Java 类（无需独立 wrapper）
.\gradlew.bat -p paper test
.\gradlew.bat -p paper build   # paper/build/libs/TinyMOTD-Paper-1.1.0.jar
```

`build` 不会自动部署；`deployToServer` 是单独任务，避免构建时意外改动服务端目录。

### 无客户端 Ping 验证

```powershell
python scripts/status_ping.py --host 127.0.0.1 --port 25565 --ping-check
# 也可把 JSON 写到 UTF-8 文件：--output status.json
```

`scripts/status_ping.py` 只使用 Python 标准库，默认握手协议版本 778（26.4），
方便在控制台/CI 里验证 MOTD、玩家数、版本与 Pong。Fabric 与 Paper 服务端通用。

## 目录结构

```text
mods/TinyMOTD/                       # 独立 git 仓库
├── build.gradle.kts / settings.gradle.kts / gradle.properties   # Fabric（Loom）
├── scripts/status_ping.py           # Server List Ping 验证脚本
├── src/main/java/me/stellarletter/tinymotd/
│   ├── TinyMOTD.java                # Fabric ModInitializer：配置加载/重载、状态替换、随机选取
│   ├── TinyMOTDCommands.java        # Fabric：/tinymotd status|reload|preview
│   ├── MotdConfig.java              # 纯 Java，两端共用
│   ├── MotdParser.java              # 纯 Java，两端共用
│   ├── MotdText.java                # 纯 Java，两端共用
│   ├── MotdIcons.java               # 纯 Java，两端共用
│   ├── MotdComponent.java           # Fabric：解析结果 -> Minecraft Component
│   └── mixin/MinecraftServerMixin.java
├── src/main/resources/
│   ├── fabric.mod.json
│   └── tinymotd.mixins.json
├── src/test/java/me/stellarletter/tinymotd/   # Fabric JUnit 5（49 个）
└── paper/                           # Paper 插件子工程（独立 Gradle 构建）
    ├── build.gradle.kts / settings.gradle.kts
    ├── src/main/resources/plugin.yml
    ├── src/main/java/me/stellarletter/tinymotd/paper/
    │   ├── TinyMOTDPlugin.java      # JavaPlugin：配置/图标加载与重载、监听器与指令注册
    │   ├── TinyMOTDCommand.java     # /tinymotd status|reload|preview
    │   ├── ServerListPingListener.java  # PaperServerListPingEvent 处理
    │   ├── PaperMotdComponent.java  # 解析结果 -> Adventure Component
    │   ├── MotdSnapshot.java        # 不可变配置 + 图标快照
    │   └── MotdSelection.java       # MOTD/图标随机选取（纯逻辑）
    └── src/test/java/me/stellarletter/tinymotd/paper/   # Paper JUnit 5（22 个）
```

## 验证记录

在 Minecraft 26.4 Fabric 测试服（Fabric Loader 0.20.1 + Fabric API 0.169.4+26.4 + Java 25）上验证：

- `gradlew test`：49 个单元测试全部通过。
- 启动后自动生成默认配置，列表 Ping 返回自定义 description；`players/version` 与原版一致；
  `icons` 为空时 favicon 与原版 `server-icon.png` 的 base64 完全一致。
- 默认两套随机 MOTD 在多次 Ping 中出现两种结果。
- 热重载后渐变颜色（`#FF0000` / `#0000FF`）、经典 `&a` 颜色、`{online}/{max}/{version}` 占位符均生效。
- 配置两张图标后，多次 Ping 的 favicon 在两张图之间随机轮换；`randomIcons=false` 固定第一张。
- `enabled=false` 后回退为 `server.properties` 的 `Vanilla 26.4 MOTD` 与 `server-icon.png`。
- 服务器正常停止，退出码 0，无 `TinyMOTD` 相关错误。

Paper 侧的 22 个单元测试覆盖事件描述选取、占位符、样式转换、图标选取与“disabled/无图标时保持原样”
等逻辑。

## 设计说明与限制

- **Fabric**：`fabric.mod.json` 中 `"environment": "server"`；通过 Mixin 改原版
  Server List Ping 响应中的 `description` 与 `favicon` 组件。未配置 `icons` 时 `server-icon.png`
  仍由原版照常加载；配置后使用 `icons` 中的 64×64 PNG 替换 favicon。
- **Paper**：`plugin.yml` 使用 `api-version: '26.4'`；不使用 Mixin，而是监听 Paper 的
  `PaperServerListPingEvent`，用 `ServerListPingEvent#motd(Component)` 写 description、
  用 `ServerListPingEvent#setServerIcon(CachedServerIcon)` 写 favicon（图标在启动/重载时由
  `Server#loadServerIcon(BufferedImage)` 缓存，未配置时保留事件原有的 favicon）。
  该事件在网络线程触发、可能并发：处理器只读取不可变快照、在内存中渲染并选取已缓存图标，
  不做阻塞 I/O；配置与图标的加载/重载由主线程执行，失败时保留旧的快照。
- 每次列表 Ping 时才替换 description/favicon；不修改服务器的状态缓存、玩家列表或版本号。
  不支持伪造人数、伪造版本号（这些由原版/其他插件另行处理）。
- 支持 Minecraft **26.4** 的 Fabric 服务端与 Paper **26.4 / 26.4.1** 服务端；不是 Spigot/Velocity 插件。
- 不监听配置文件改动，改完请 `/tinymotd reload` 或重启。
- 配置由服务器管理员维护，所有连到服务器的玩家都能看到 MOTD 与图标内容。
