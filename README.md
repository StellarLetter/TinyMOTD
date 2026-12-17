# TinyMOTD（Fabric 26.4）

轻量、纯服务端的 **服务器列表 MOTD（Message of the Day）** 定制 mod。客户端无需安装。

- 服务端：**Minecraft 26.4 + Fabric Loader 0.20.1 + Fabric API 0.169.4+26.4**，Java 25
- jar 约 28 KB；仅依赖 Fabric API（JSON 解析用 Minecraft 自带的 Gson）
- 通过 Mixin 在 `MinecraftServer#getStatus()` 返回前替换 `description`，**原样保留**原版生成的
  `players`（人数与玩家样本）、`version`、`favicon`、`enforcesSecureChat`、`contact`
- 每次服务器列表 Ping 都可以从多套 MOTD 中随机选一套；热重载、指令预览
- 样式：`&` / `§` 经典颜色与格式码、`&#RRGGBB` 十六进制色、逐字符渐变、逐字符彩虹
- 占位符：`{online}`、`{max}`、`{version}`

> 不要和 **MiniMOTD** 同时装：两者都修改服务器列表的 description，功能重叠。
> 26.4 上已有的 MiniMOTD 2.2.5（mc26.3 构建）本身也因内嵌的
> `adventure-platform-fabric 7.2.0` 只支持 `~26.3` 而无法加载。

---

## 安装

1. 把 `TinyMOTD-1.0.0.jar` 放进服务端的 `mods/` 目录。
2. 确保服务端已安装 **Fabric API**（本 mod 不打包 Fabric API）。
3. 如果 `mods/` 里还有 MiniMOTD，移除或停用它。
4. 启动服务器，首次启动会生成 `config/tinymotd.json`。
5. 修改配置后执行 `/tinymotd reload`，或重启服务器。

客户端（原版客户端）无需安装任何东西。

## 配置

`config/tinymotd.json`：

```json
{
  "enabled": true,
  "random": true,
  "motd": [
    "<gradient:#4facfe:#00f2fe>COSMOS SMP</gradient>\n&7欢迎回来，&f{online}&7/&f{max}&7 人在线",
    "&6&lCOSMOS SMP\n&7搭个友好的小窝，一起玩吧"
  ]
}
```

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `enabled` | boolean | `false` 时完全回退为 `server.properties` 的原版 `motd` |
| `random` | boolean | `true` 时每次列表 Ping 从 `motd` 中随机选一条；`false` 固定用第一条 |
| `motd` | string 或 string[] | 一套或多套 MOTD。字符串数组最多 64 条，单条最长 512 字符 |

- 换行用 JSON 字符串里的 `\n`（例如 `"第一行\n第二行"`）。Minecraft 服务器列表
  最多只显示两行，建议每条控制在两行以内。
- 配置不合法时：启动阶段记录错误日志并使用内置默认值（不会覆盖你的文件）；
  `/tinymotd reload` 失败时保留旧配置并报错。
- 配置文件上限 64 KB，支持 UTF-8 BOM。
- 不自动监听文件变化；改完请 `/tinymotd reload` 或重启。

### 占位符

在 MOTD 文本中可用：

| 占位符 | 含义 |
| --- | --- |
| `{online}` | 当前在线人数（取自 status 的 players.online） |
| `{max}` | 最大玩家数（取自 status 的 players.max） |
| `{version}` | 版本显示名，26.4 为 `26.4` |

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

需要 OP（权限等级 2 / `GAMEMASTERS`）及以上，控制台同样可用：

| 指令 | 说明 |
| --- | --- |
| `/tinymotd status` | 查看 enabled、random、MOTD 套数与配置文件路径 |
| `/tinymotd reload` | 重新读取 `config/tinymotd.json`（失败时保留旧配置） |
| `/tinymotd preview` | 在聊天栏预览一套按当前配置随机选取的 MOTD（即使 `enabled=false` 也会渲染） |
| `/tinymotd` | 打印用法 |

## 构建与测试

环境与服务器一致：Minecraft 26.4、Fabric Loader 0.20.1、Fabric API 0.169.4+26.4、Java 25。

```powershell
$env:JAVA_HOME='D:\Java\jdk-25.0.4.1+1'
$env:GRADLE_USER_HOME='D:\Gradle\home'
.\gradlew.bat test        # 32 个单元测试
.\gradlew.bat build       # 生成 build/libs/TinyMOTD-1.0.0.jar
.\gradlew.bat deployToServer   # 可选：复制到 ../../server/26.4-fabric/mods
```

`build` 不会自动部署；`deployToServer` 是单独任务，避免构建时意外改动服务端目录。

### 无客户端 Ping 验证

```powershell
python scripts/status_ping.py --host 127.0.0.1 --port 25565 --ping-check
# 也可把 JSON 写到 UTF-8 文件：--output status.json
```

`scripts/status_ping.py` 只使用 Python 标准库，默认握手协议版本 778（26.4），
方便在控制台/CI 里验证 MOTD、玩家数、版本与 Pong。

## 目录结构

```text
mods/TinyMOTD/                       # 独立 git 仓库
├── build.gradle.kts / settings.gradle.kts / gradle.properties
├── scripts/status_ping.py           # Server List Ping 验证脚本
├── src/main/java/com/cosmos/tinymotd/
│   ├── TinyMOTD.java                # ModInitializer：配置加载/重载、状态替换、随机选取
│   ├── TinyMOTDCommands.java        # /tinymotd status|reload|preview
│   ├── MotdConfig.java              # config/tinymotd.json（纯 Java）
│   ├── MotdParser.java              # 颜色/格式/渐变/彩虹解析（纯 Java）
│   ├── MotdText.java                # 占位符替换（纯 Java）
│   ├── MotdComponent.java           # 解析结果 -> Minecraft Component
│   └── mixin/MinecraftServerMixin.java
├── src/main/resources/
│   ├── fabric.mod.json
│   └── tinymotd.mixins.json
└── src/test/java/com/cosmos/tinymotd/   # JUnit 5：配置、占位符、样式解析
```

## 验证记录

在 Minecraft 26.4 Fabric 测试服（Fabric Loader 0.20.1 + Fabric API 0.169.4+26.4 + Java 25）上验证：

- `gradlew test`：32 个单元测试全部通过。
- 启动后自动生成默认配置，列表 Ping 返回自定义 description；`players/version` 与原版一致。
- 默认两套随机 MOTD 在多次 Ping 中出现两种结果。
- 热重载后渐变颜色（`#FF0000` / `#0000FF`）、经典 `&a` 颜色、`{online}/{max}/{version}` 占位符均生效。
- `enabled=false` 后回退为 `server.properties` 的 `Vanilla 26.4 MOTD`。
- 服务器正常停止，退出码 0，无 `TinyMOTD` 相关错误。

## 设计说明与限制

- 纯服务端：`fabric.mod.json` 中 `"environment": "server"`；改的是原版
  Server List Ping 响应中的 `description` 组件，原版客户端可直接显示。
- 每次调用 `MinecraftServer#getStatus()` 时才替换 description；不修改服务器的
  状态缓存、玩家列表、版本号或 favicon。因此 `server-icon.png` 仍由原版照常加载。
- 不支持伪造人数、伪造版本号、自定义 favicon（这些原版/其他 mod 可以另行处理）。
- 仅支持 Minecraft **26.4** 的服务端；不是 Paper/Spigot/Velocity 插件。
- 不监听配置文件改动，改完请 `/tinymotd reload` 或重启。
- 配置由服务器管理员维护，所有连到服务器的玩家都能看到 MOTD 内容。
