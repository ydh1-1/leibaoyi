# CLAUDE.md

## 项目环境说明

本项目为 **RuoYi-Vue（Spring Boot 4.0.6 / JDK 17）** 后端多模块 Maven 工程。

## ✅ Java/Maven 工具链（已自动激活，无需手动操作）

本项目的沙盒环境每次会话都是全新的，系统内没有 JDK 17 也没有 Maven。
工具链已以**便携版**形式放在 `.tools/` 目录，随项目持久化。

**`.claude/settings.json` 已配置 SessionStart 钩子，每次会话开始会自动激活工具链**
（通过 `.claude/hooks/session-start.sh` 输出环境变量）。因此：

- `java` / `javac` → JDK 17（Temurin 17.0.20），路径 `.tools/jdk17`
- `mvn` → Maven 3.9.9，路径 `.tools/maven`
- Maven 本地仓库 → `.tools/m2-repo`（跨会话复用，依赖只下载一次）
- 阿里云镜像：`.tools/maven/conf/settings.xml`
- 本地仓库路径由 `setenv.sh` 动态计算（`-Dmaven.repo.local`），不依赖固定挂载路径

> 若自动激活未生效（例如钩子未被触发），可手动执行：
> `source .tools/setenv.sh`（必须 source，不能用 `bash setenv.sh`）

## 常用命令

```bash
# 编译打包（跳过测试）
mvn clean package -DskipTests

# 只编译
mvn clean compile

# 启动后端（模块）
cd ruoyi-admin && mvn spring-boot:run

# 前端（node 已随系统自带，进入 ruoyi-ui 后）
cd ruoyi-ui && npm install && npm run dev
```

## 项目结构

- `ruoyi-admin` — 启动入口（Web 模块）
- `ruoyi-common` — 通用工具模块
- `ruoyi-framework` — 框架核心配置
- `ruoyi-system` — 系统业务模块
- `ruoyi-generator` — 代码生成模块
- `ruoyi-quartz` — 定时任务模块
- `ruoyi-ui` — 前端（Vue3）
- `sql/` — 数据库脚本
- `bin/` — 启动脚本
