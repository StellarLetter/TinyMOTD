# CHANGELOG — TinyMOTD

> 项目唯一允许记录历史的地方，按会话记录；写明本次会话改了什么、为什么、验证结果与遗留问题。非必要不读，需要时按关键词检索。当前状态见 `docs/facts/`，意图见 `docs/intent.md`，入口与代码地图见 `AGENTS.md`。

## 2026-12-27 — 按用户级约定规范化项目文档

- 改了什么：新增 `AGENTS.md`（阅读顺序、Windows/Ubuntu 构建与验证命令、文档索引、代码地图与“改 X 看 Y”、测试地图、红线）、`docs/intent.md`（据 `README.md` 整理的目标、非目标、约束、设计决定与长期指令，待用户确认）、`docs/facts/plugin.md`（平台/构建/入口/配置路径/命令/当前约束）、`docs/facts/runtime.md`（启动/重载、快照与线程模型、样式渲染、图标加载、无客户端 Ping 验证）、本文件。`README.md` 原样保留；未改代码、构建文件与配置。
- 为什么：原仓库只有 `README.md`，不符合用户级 `$DSH_HOME/AGENTS.md` 的“项目文档协作”约定（入口 `AGENTS.md` 与代码地图、意图/事实/日志分离）；本次补齐，并记录与本机 Windows/Ubuntu 环境一致的构建命令。
- 验证结果：文件存在性检查通过（`AGENTS.md`、`docs/intent.md`、`docs/facts/plugin.md`、`docs/facts/runtime.md`、`CHANGELOG.md`，以及代码地图与事实文档中引用的源码、测试、构建与脚本路径均存在）；引用检查通过；`git status --short` 仅显示本次新增文件；`git diff --stat` 无已跟踪文件改动（本次全部为新增）；暂存后 `git diff --cached --stat` 显示 5 个新增文件；文档改动未运行构建。
- 遗留问题：`docs/intent.md` 为草案，待用户确认；`README.md` 的“目录结构”把平台层类（`TinyMOTDPlugin` 等）画在 `me/stellarletter/tinymotd/` 下，实际在 `paper/` 子包，本次按“不改 README 正文”的约束未修正；`MotdConfig` 类注释写 `config/tinymotd.json`，实际路径是 `plugins/TinyMOTD/tinymotd.json`（未改代码）；README 称图标路径相对“服务端根目录”，代码使用 `getServer().getWorldContainer()`，默认配置下一致，是否需要在 README 统一待用户确认。
