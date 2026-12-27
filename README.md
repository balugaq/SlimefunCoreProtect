# SlimefunCoreProtect

面向 Slimefun4 的行为日志与溯源附属：记录玩家在 Slimefun 方块/菜单上的相关操作并写入数据库（支持 MySQL/HikariCP、PostgreSQL），提供查询、检查、删除、翻页等命令。

- 主命令：`/slimefuncoreprotect`（别名 `/sco`）
- 数据库配置位于 `config.yml` 的 `database` 段

## 环境要求

- Paper / Spigot 1.17 及以上（`plugin.yml` `api-version: 1.17`）
- Java 21+（构建产物为 Java 21 字节码）
- 依赖：Slimefun4（必须）；GuizhanLibPlugin（可选，软依赖）

## 安装

1. 从 Releases 或 CI 构建产物下载插件 jar（GitHub Releases 会自动随版本号递增发布）。
2. 放入服务器 `plugins/` 目录，确保 Slimefun4 等前置已安装。
3. 重启服务器；配置文件位于 `plugins/SlimefunCoreProtect/`。

## 从源码构建

本仓库使用 Gradle（Kotlin DSL）构建：

```bash
gradle clean build
# 或
./gradlew clean build
```

产物位于 `build/libs/` 目录下的 shadow jar。

## 问题反馈

请在 <https://github.com/balugaq/SlimefunCoreProtect/issues> 提交 Issue，日志建议上传至 <https://mclo.gs>，环境信息请附游戏内 `/sf versions` 的完整输出。

## 开源协议

见仓库根目录 `LICENSE`。
