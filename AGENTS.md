# AGENTS.md — SlimefunCoreProtect

给在本仓库工作的 AI / 协作者的实操指南，动手前先读完。

## 1. 项目概况

Slimefun4 版日志记录/溯源附属（类 CoreProtect）：监听玩家对方块/菜单的操作，把 Slimefun 相关行为写入数据库（支持 HikariCP 连接池、PostgreSQL 等，由 `database` 配置驱动），并提供查询、翻页、检查模式、删除日志等命令。

- Bukkit 插件名：`SlimefunCoreProtect`（见 `src/main/resources/plugin.yml`）
- 主类：`com.balugaq.slimefuncoreprotect.implementation.SlimefunCoreProtect`
- 依赖（plugin.yml）：`Slimefun（强依赖），GuizhanLibPlugin（软依赖）`
- Issue 跟踪：<https://github.com/balugaq/SlimefunCoreProtect/issues>

## 2. 技术栈与构建

- **构建系统**：Gradle（Kotlin DSL，`build.gradle.kts` + `gradle/libs.versions.toml`），由 Maven 迁移而来（`pom.xml` 已删除）。
- **Java 版本**：`options.release = 21`（编译 Java 21 字节码），运行环境建议 Java 21+。
- **构建命令**：`./gradlew clean build`（本地可用系统 `gradle clean build --console=plain`）。
- **产物**：`build/libs/SlimefunCoreProtect-<version>.jar`（shadowJar 产物，已注入版本号），`build/libs/` 之外的 `original`/旧 `target/` 文件不可部署。
- **版本号唯一来源**：`gradle.properties` 的 `version=`，`release.yml` 据此打 `v<version>` 标签发版。
- **plugin.yml 占位符**：为 `${version}`，由 `processResources` 的 `expand(...)` 注入，不要手填固定版本号。

## 3. 代码结构

```
├── src/main/java/com/balugaq/slimefuncoreprotect/
│   ├── api/  (4 类) — ConsoleQueryUser, Language, PlayerQueryUser, QueryUser
│   │   └── 子包: annotations, enums, logs, utils
│   ├── core/  (0 类)
│   │   └── 子包: commands, listeners, managers, services
│   ├── implementation/  (1 类) — SlimefunCoreProtect
```

资源文件：`config.yml`、`lang/en-US.yml`、`lang/zh-CN.yml`、`plugin.yml`

### 核心模块

- `api/logs`：`DatabaseManager`、`LogDao`、`LogEntry`、`SourceManager` 负责持久化与查询。
- `api/enums`：`Action`、`DatabaseType` 等枚举。
- `core/commands/subcommands`：`InspectCommand`、`LookupCommand`、`PageCommand`、`DeleteCommand`、`ReloadCommand`、`HelpCommand` 等。
- 主命令：`/slimefuncoreprotect`（别名 `/sco`）。
- 配置键：`database`（数据库连接）、`max-content-per-page`、`auto-update`、`build-station` 等。
- 依赖含 `HikariCP 5.0.1` 与 `postgresql 42.7.3`（`implementation` 会被 shade 进 jar，用 `minimize()` 裁剪）。

## 4. 依赖与红线

- Slimefun 相关 API 一律通过 `SlimefunAddon` 规范注册；硬依赖写 `depend`，可选联动写 `softdepend`。
- 当前 Gradle 编译依赖：spigot-api 1.20、Slimefun4 2025.1、GuizhanLibPlugin 1.7.6（compileOnly）、HikariCP、postgresql、bstats-bukkit、Lombok。修改依赖请先更新 `gradle/libs.versions.toml`，不要在 `build.gradle.kts` 里硬写坐标。
- `compileJava.options.release` 与 Lombok 版本（当前 1.18.48）需与构建 JDK 匹配；旧 Lombok（<1.18.36）在高版本 JDK 上会注解处理失效。
- 提交前本地验收至少跑通 `gradle clean build`；不要把 `build/`、`.gradle/`、`run/`、`server/` 等产物提交进 git。
- 本仓库的 CI 包含 `build.yml`、`release.yml`、`test-compatibility.yml`，修改 workflow 后确保 `./gradlew` 前有 `chmod +x gradlew`。
