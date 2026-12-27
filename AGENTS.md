# AGENTS.md — TinyMOTD 协作规范

本文件是 `plugins/TinyMOTD`（独立 git 仓库）的入口与唯一代码地图。行为、配置字段、样式语法与指令用法以 `README.md` 为准；目标与约束见 `docs/intent.md`；当前可验证状态见 `docs/facts/`；历史只写入 `CHANGELOG.md`。

## 项目概览

| 项 | 值 |
|---|---|
| 仓库根 | `plugins/TinyMOTD`（独立 git 仓库） |
| 形态 | 纯服务端 Paper 插件，无客户端模组；源码全部在 `paper/`（无 `fabric/` 工程） |
| 平台 | Minecraft 26.4；Paper 26.4 / 26.4.1；Paper API `26.4.build.71-alpha`；Java 25；`api-version: '26.4'` |
| 版本与产物 | `1.1.0`；`paper/build/libs/TinyMOTD-Paper-1.1.0.jar` |
| 插件入口 | `paper/src/main/java/me/stellarletter/tinymotd/paper/TinyMOTDPlugin.java` |
| 插件元数据 | `paper/src/main/resources/plugin.yml`（主类、`/tinymotd`、权限 `tinymotd.admin` 默认 OP） |
| 运行时配置 | `plugins/TinyMOTD/tinymotd.json`（首次启动生成）；图标路径相对服务端根目录 |
| 测试 | JUnit 5，`paper/src/test/java/` |
| 本地测试服 | 构建不自动部署；手工把 jar 放进 Paper 测试服的 `plugins/` |

## 1. 阅读顺序

1. 本文件：构建与验证、文档索引、代码地图、红线。
2. `docs/intent.md`：目标、非目标、约束、设计决定与长期指令（由现有 README 整理，待用户确认）。
3. 与本次改动相关的 `docs/facts/*.md`。
4. `README.md`：行为、配置字段、图标、占位符、样式语法、指令与限制。
5. 代码与构建文件。

用户级约定见 `$DSH_HOME/AGENTS.md` 的“项目文档协作”：Git 管理、一个逻辑变更一次提交；入口 `AGENTS.md` 是代码地图唯一出处；意图、事实、日志分离；代码地图与受影响的事实文档随代码在同一提交更新；历史只写入 `CHANGELOG.md`。根仓库文档（`/mnt/d/COSMOS/SMP/AGENTS.md`、`docs/`）只在根仓库维护，本仓库只写本仓库文件。

## 2. 构建与验证

先按根仓库 `docs/facts/environment.md` 设置 `JAVA_HOME` 与 `GRADLE_USER_HOME`。本机路径：

| 环境 | `JAVA_HOME` | `GRADLE_USER_HOME` |
|---|---|---|
| Windows | `D:\Java\jdk-25.0.4.1+1` | `D:\Gradle\home` |
| Ubuntu | `/home/sky/.jdks/jdk-25.0.5.1+2` | `/mnt/d/Gradle/home` |

Windows / PowerShell（wrapper 使用本地分发包 `D:\Gradle\gradle-9.9.1-bin.zip`）：

```powershell
$env:JAVA_HOME='D:\Java\jdk-25.0.4.1+1'
$env:GRADLE_USER_HOME='D:\Gradle\home'
.\gradlew.bat -p paper test
.\gradlew.bat -p paper build   # 含测试；产物 paper/build/libs/TinyMOTD-Paper-1.1.0.jar
```

Ubuntu（本机原生）：wrapper 的 `distributionUrl` 是 Windows 路径 `file:///D:/Gradle/gradle-9.9.1-bin.zip`，Linux 下不可用；改用本地 Gradle 9.9.1：

```bash
export JAVA_HOME=/home/sky/.jdks/jdk-25.0.5.1+2
export GRADLE_USER_HOME=/mnt/d/Gradle/home
/mnt/d/Gradle/gradle-9.9.1/bin/gradle -p paper test
/mnt/d/Gradle/gradle-9.9.1/bin/gradle -p paper build
```

- `-p paper test` 运行 JUnit 5 单元测试；`-p paper build` 也会跑测试并打包。没有单独的 lint/format 任务。
- `build` 不会自动部署；本地验证需手工把 jar 放进 Paper 测试服的 `plugins/` 并启动服务器。
- 对运行中的服务器可做无客户端 Ping 验证（只用 Python 标准库，默认协议版本 778 = 26.4）：

```bash
python scripts/status_ping.py --host 127.0.0.1 --port 25565 --ping-check
# 可选：--output status.json 把 JSON 写到 UTF-8 文件
```

- 只改文档时不需要跑构建；至少检查文件存在性、引用路径、`git status` 与 `git diff --stat`。

## 3. 文档索引

| 文档 | 内容 |
|---|---|
| `docs/intent.md` | 意图：目标、非目标、约束、设计决定、长期指令（草案，待用户确认） |
| `docs/facts/plugin.md` | 当前状态：平台、构建、入口、配置路径、命令、当前约束 |
| `docs/facts/runtime.md` | 当前状态：加载/重载、快照与线程模型、Ping 处理、图标加载、预览、验证脚本 |
| `README.md` | 行为、配置字段、图标、占位符、样式语法、指令、构建与限制（既有说明，保持原样） |
| `CHANGELOG.md` | 项目日志（按会话）；非必要不读 |

## 4. 代码地图

### 4.1 源码布局

```text
paper/src/main/java/me/stellarletter/tinymotd/
├── MotdConfig.java            # 纯 Java：tinymotd.json 读取与校验
├── MotdText.java              # 纯 Java：占位符替换
├── MotdParser.java            # 纯 Java：样式解析 -> Run 列表
├── MotdIcons.java             # 纯 Java：图标读取与 PNG 校验
└── paper/
    ├── TinyMOTDPlugin.java    # 插件入口：生命周期、加载/重载、快照、预览
    ├── ServerListPingListener.java
    ├── MotdSnapshot.java
    ├── MotdSelection.java
    ├── PaperMotdComponent.java
    └── TinyMOTDCommand.java
```

### 4.2 模块职责、入口与关键文件

| 文件 | 职责 | 入口 / 关键点 |
|---|---|---|
| `MotdConfig.java` | 配置读取与校验（纯 Java，无 Minecraft 依赖） | `load(Path)`、`defaults()`、`defaultJson()`；字段 `enabled`/`random`/`motds`/`icons`/`randomIcons`；常量 `FILE_NAME`、`MAX_*`。文件缺失时写出默认 JSON；配置字段、当前上限与默认值见 `docs/facts/plugin.md` |
| `MotdText.java` | 占位符替换 | `expand(raw, online, max, version)`；替换 `{online}`、`{max}`、`{version}`，在样式解析前执行；`version` 为 null 时替换为空串 |
| `MotdParser.java` | 样式解析（纯 Java） | `parseRuns(String) -> List<Run>`；`Run` 含 text/color/bold/italic/underlined/strikethrough/obfuscated；支持 `&`/`§` 经典颜色与格式码、`&#RRGGBB`/`&#RGB`、`<gradient:...>`（2–8 个停靠色）与 `<rainbow>`；未匹配标签按普通文本 |
| `MotdIcons.java` | 图标读取与校验（纯 Java） | `load(gameDir, paths)`；相对路径相对 `gameDir`，绝对路径直接使用；校验 PNG 签名、64×64 尺寸与文件大小；常量 `ICON_SIZE`、`MAX_ICON_BYTES` |
| `paper/TinyMOTDPlugin.java` | 插件生命周期与状态 | 运行入口 `onEnable()`；`reload()`（`reloadLock` 同步）、`preview()`、`snapshot()`、`configPath()`；`replaceState()` 组装并替换新快照；`loadIcons()` 调 `Server#loadServerIcon` |
| `paper/ServerListPingListener.java` | 服务器列表 Ping 处理 | `@EventHandler(priority = NORMAL)` 的 `onServerListPing`；静态 `apply(event, snapshot, random)` 便于测试；`event.motd(Component)`；选到图标时 `event.setServerIcon` |
| `paper/MotdSnapshot.java` | 不可变状态快照 | record `(MotdConfig, List<CachedServerIcon>)`，构造时复制图标列表；`defaults()` = 内置默认配置 + 无自定义图标 |
| `paper/MotdSelection.java` | MOTD / 图标随机选择（纯逻辑） | `pickMotd(config, random)`、`pickIcon(icons, randomIcons, random)`；MOTD 与图标独立抽取 |
| `paper/PaperMotdComponent.java` | 解析结果转 Adventure Component | `render(raw, online, max, version)`：`MotdText.expand` → `MotdParser.parseRuns` → 逐 `Run` 构造 `Component` 并 append |
| `paper/TinyMOTDCommand.java` | `/tinymotd` 命令 | `status` / `reload` / `preview`；`reload` 失败时向发送者报错；Tab 补全三个子命令 |
| `paper/src/main/resources/plugin.yml` | 插件元数据 | 主类、`api-version: '26.4'`、命令、权限 `tinymotd.admin`（默认 OP）；`${version}` 由构建展开 |
| `paper/build.gradle.kts` | 构建配置 | Java 25 toolchain 与 `release = 25`；Paper API `26.4.build.71-alpha`（`compileOnly` + `testImplementation`）；JUnit 5；`processResources` 展开版本 |
| `paper/settings.gradle.kts` | Gradle 子工程名 | `rootProject.name = "TinyMOTD-Paper"` |
| `scripts/status_ping.py` | 无客户端 Server List Ping 验证 | 仅标准库；默认协议 778；`--host`/`--port`/`--protocol`/`--timeout`、`--ping-check`、`--output` |

运行入口：`TinyMOTDPlugin.onEnable()` → `ServerListPingListener.onServerListPing` / `TinyMOTDCommand.onCommand`。数据流：`onEnable/reload` → `MotdConfig.load` → `MotdIcons.load` → `Server#loadServerIcon` → `MotdSnapshot`；Ping → `apply` → `MotdSelection` + `PaperMotdComponent` → `event.motd`/`setServerIcon`；`/tinymotd preview` → `TinyMOTDPlugin.preview`。

### 4.3 改 X 看 Y

| 改动 | 先看 | 同步更新 |
|---|---|---|
| 配置字段、校验规则、默认值 | `MotdConfig.java`、`MotdConfigTest.java` | `README.md` 配置表（仅在失效时）、`docs/facts/plugin.md` |
| 占位符 | `MotdText.java`、`MotdTextTest.java` | `README.md` 占位符段 |
| 样式语法、渐变、彩虹 | `MotdParser.java`、`MotdParserTest.java` | `README.md` 样式语法段 |
| 图标读取、路径与 PNG 校验 | `MotdIcons.java`、`MotdIconsTest.java`，以及 `TinyMOTDPlugin.loadIcons` | `README.md` 服务器图标段、`docs/facts/plugin.md`、`docs/facts/runtime.md` |
| 列表 Ping 行为、保留原版字段 | `ServerListPingListener.java`、`ServerListPingListenerTest.java` | `docs/facts/runtime.md` |
| MOTD / 图标随机选取 | `MotdSelection.java`、`MotdSelectionTest.java` | `docs/facts/runtime.md` |
| Adventure 显示转换与样式 | `PaperMotdComponent.java`、`PaperMotdComponentTest.java` | `README.md` 样式语法段（如行为变化） |
| 启动/重载、失败兜底、快照切换 | `TinyMOTDPlugin.java`、`docs/facts/runtime.md` | `docs/facts/runtime.md`、本文件代码地图 |
| `/tinymotd` 指令、权限、Tab 补全 | `TinyMOTDCommand.java`、`plugin.yml`、`README.md` 指令段 | `docs/facts/plugin.md` |
| 构建、依赖、版本、产物名 | `paper/build.gradle.kts`、`gradle/wrapper/gradle-wrapper.properties` | `README.md` 构建段与本文第 2 节（如命令变化） |
| 无客户端 Ping 验证 | `scripts/status_ping.py`、`README.md` 验证段 | 本文第 2 节（如命令变化） |
| 文档与约定 | `README.md`、`docs/intent.md`、`docs/facts/`、本文件 | 受影响文档；历史写入 `CHANGELOG.md` |

### 4.4 测试地图

`paper/src/test/java/` 共 7 个测试类，均随 `-p paper test` 运行：

| 测试类 | 覆盖 |
|---|---|
| `me.stellarletter.tinymotd.MotdConfigTest` | 缺失文件时创建默认配置、单字符串/数组、字段与图标解析、BOM、各类非法配置拒绝、默认 JSON 往返 |
| `me.stellarletter.tinymotd.MotdIconsTest` | 空列表、相对/绝对路径、缺失文件、非 PNG、错误尺寸/截断 PNG/过大文件/目录拒绝 |
| `me.stellarletter.tinymotd.MotdParserTest` | 普通文本、经典颜色与格式码、十六进制色、渐变（2/3 色、Unicode、嵌套）、彩虹、未闭合标签、换行 |
| `me.stellarletter.tinymotd.MotdTextTest` | 三个占位符替换、null 版本 |
| `me.stellarletter.tinymotd.paper.MotdSelectionTest` | 固定/随机 MOTD 与图标、单条目、空列表、独立抽取 |
| `me.stellarletter.tinymotd.paper.PaperMotdComponentTest` | 占位符、换行、空文本、颜色与格式、十六进制色、渐变、颜色码重置格式 |
| `me.stellarletter.tinymotd.paper.ServerListPingListenerTest` | Ping 替换并保留其他字段、`enabled=false` 不改动、固定/随机选取、带样式 MOTD 渲染 |

## 5. 红线与约束

### README 明确的

- **不要和 MiniMOTD 同时装**：两者都修改服务器列表的 `description`，功能重叠。
- 只替换服务器列表 Ping 的 `description` 与 `favicon`；原版生成的 `players`（人数与玩家样本）、`version`、`enforcesSecureChat`、`contact` 等字段必须保持原样；不支持伪造人数或版本号。
- 纯服务端插件，无客户端模组，客户端无需安装；只支持 Minecraft 26.4 的 Paper 26.4 / 26.4.1 服务端，不是 Spigot/Velocity 插件。
- 不自动监听配置文件改动；改完需 `/tinymotd reload` 或重启。
- 列表 Ping 事件在网络线程触发、可能并发；处理器只读取不可变快照、在内存中渲染并选取已缓存图标，不做阻塞 I/O；配置与图标的加载/重载在主线程，失败时保留旧的快照。
- 配置与图标内容会展示给所有连到服务器的玩家，由服务器管理员维护。

### 用户级与仓库约定

- 一个逻辑变更一个提交；只 `git add` 具体文件（禁止 `git add -A` / `git add .`）；未经用户明确要求不 push。
- 不提交 `build/`、`.gradle/`、日志、密钥与非源码 jar；凭据不写入文档、日志、提交或工具输出。
- `README.md` 为既有行为说明，保持原样；仅修正失效引用。新写或实质修改的文档遵守用户级“项目文档协作”约定。
- 代码地图以本文件为唯一出处，随代码在同一提交更新；受影响的事实文档也在同一提交更新；历史只写入 `CHANGELOG.md`；`docs/intent.md` 只按用户确认修改。
- 动手前先 `git status --short`、看最近提交；有他人未提交改动时先停下并报告。
- 只修改本仓库文件，不修改根仓库文件与其他子项目；本仓库代码地图/事实文档与根仓库描述重叠时，以本仓库实际内容为准。

## 6. 改动与文档维护

1. 开工前：`git status --short`、`git log --oneline -5`；确认没有他人未提交改动。
2. 改代码时：同步更新本文件 §4 代码地图与受影响的 `docs/facts/*.md`，在同一提交完成；有历史价值的内容写入 `CHANGELOG.md`。
3. 改文档时：核对引用路径与文件名；只改本仓库文件；不修改根仓库文件与其他子项目。
4. 提交：一个逻辑变更一个 commit，只 `git add` 本次的具体文件，提交信息用 `type(scope): 描述` 格式。
5. 验证：代码改动跑 `-p paper test` 与 `-p paper build`（按 §2 选择本机命令）；只改文档时无需构建，至少检查文件存在性、引用、`git status`、`git diff --stat`。
