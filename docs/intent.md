# 意图 — TinyMOTD

> 本文件只记录用户确认的目标、非目标、约束、设计决定与长期指令，不写实现细节和过程。当前状态见 `docs/facts/` 与 `AGENTS.md` 代码地图；历史见 `CHANGELOG.md`。本文件由现有项目说明（`README.md`）整理，待用户确认；Agent 可起草但不得自行改写。

## 目标

- 为 Minecraft 26.4 的 Paper 26.4 / 26.4.1 服务端提供轻量、纯服务端的服务器列表 MOTD 定制插件。
- 在服务器列表 Ping 时替换 MOTD（`description`）与图标（`favicon`）。
- 支持多套 MOTD 随机或固定选取、多张图标随机轮换、热重载与聊天栏预览。
- 支持 `&`/`§` 经典颜色与格式码、`&#RRGGBB` 十六进制色、逐字符渐变与彩虹，以及 `{online}`、`{max}`、`{version}` 占位符。
- 客户端无需安装任何东西。

## 非目标

- 不提供客户端模组；不面向 Spigot/Velocity。
- 不支持伪造玩家数量或版本号；不修改服务器的状态缓存、玩家列表或版本号。
- 不自动监听配置文件（或图标文件）的变化；改动通过 `/tinymotd reload` 或重启生效。
- 除服务器列表 Ping 的 `description` 与 `favicon` 外，不替换其他信息：原版生成的 `players`、`version`、`enforcesSecureChat`、`contact` 等字段保持原样。

## 约束

- 不要与 MiniMOTD 同时启用：两者都修改服务器列表的 `description`，功能重叠。
- 只支持 Minecraft 26.4 的 Paper 26.4 / 26.4.1 服务端。
- 配置由服务器管理员维护；所有连到服务器的玩家都能看到 MOTD 与图标内容。

## 设计决定

- 占位符在样式解析之前替换。
- `enabled=false` 时完全回退为原版：使用 `server.properties` 的 `motd` 与原版 `server-icon.png`。
- 未配置 `icons` 时沿用原版 favicon；配置了图标时按 `randomIcons` 随机或固定选取；MOTD 与图标的随机相互独立。
- 图标在启动/重载时读入内存；之后替换磁盘文件不会立即生效。
- 配置不合法时：启动阶段使用内置默认值且不覆盖你的文件；`/tinymotd reload` 失败时保留旧配置与旧图标。

## 长期指令

（`README.md` 未明确列出长期指令；待用户确认后补充。）
