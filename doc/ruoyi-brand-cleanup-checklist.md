# RuoYi/若依 品牌标识清理清单

> 清理范围：用户可见的品牌展示层 + 注释作者名。工程标识层（包名 `com.ruoyi`、模块目录 `ruoyi-admin`、`@/utils/ruoyi`、配置键 `ruoyi.name`、`RUOYI_PROFILE` 等）**全部保留**——它们被代码、构建和启动脚本引用，删除会导致系统无法编译/运行。

## 一、用户可见界面（前端）

| 文件 | 修改内容 |
| --- | --- |
| `ruoyi-ui/src/settings.js` | 底部版权 `Copyright © 2018-2026 RuoYi. All Rights Reserved.` → `Copyright © 2026 雷暴综合监控系统. All Rights Reserved.` |
| `ruoyi-ui/src/views/index.vue` | 整个若依首页宣传页（若依后台管理框架、官网、QQ群、微信/支付宝打赏、若依更新日志）→ 雷暴综合监控系统简洁首页 |
| `ruoyi-ui/src/layout/components/Navbar.vue` | 移除顶部导航栏的"源码地址/文档地址"按钮（指向若依 gitee 和 doc.ruoyi.vip），删除对应组件注册和 import |
| `ruoyi-ui/src/components/RuoYi/` | **删除整个目录**（Git/Doc 两个指向若依外部链接的组件，已无引用） |
| `ruoyi-ui/package.json` | name `ruoyi`→`thunder-ui`；description `若依管理系统`→`雷暴综合监控系统`；author `若依`→`雷暴综合监控系统开发团队`；repository 指向 gitee 的若依地址清空 |
| `ruoyi-ui/vue.config.js` | 网页标题默认值 `若依管理系统`→`雷暴综合监控系统`；注释中的 ruoyi.vip 链接清理 |
| `ruoyi-ui/.env.development/.staging/.production` | 注释 `若依管理系统`→`雷暴综合监控系统` |
| `ruoyi-ui/src/views/tool/gen/index.vue` | 代码生成 zip 文件名 `ruoyi.zip`→`thunder.zip` |

## 二、后端（启动/接口文档）

| 文件 | 修改内容 |
| --- | --- |
| `ruoyi-admin/src/main/resources/application.yml` | 项目名称 `RuoYi`→`雷暴综合监控系统`；防盗链域名清理 `ruoyi.vip,www.ruoyi.vip` |
| `ruoyi-admin/src/main/resources/banner.txt` | `Application Version`→`雷暴综合监控系统 Version` |
| `ruoyi-admin/src/main/java/com/ruoyi/RuoYiApplication.java` | 启动控制台文字 `若依启动成功`→`雷暴综合监控系统启动成功` |
| `ruoyi-admin/src/main/java/com/ruoyi/web/core/config/SwaggerConfig.java` | Swagger 标题 `若依管理系统_接口文档`→`雷暴综合监控系统_接口文档` |
| `ruoyi-generator/src/main/java/com/ruoyi/generator/util/GenUtils.java` | 函数名清洗正则 `(?:表\|若依)`→`(?:表\|雷暴)` |

## 三、前端 JS/SCSS 版权头注释（删除 `Copyright (c) 20xx ruoyi` 行）

`ruoyi-ui/src/utils/ruoyi.js`、`ruoyi-ui/src/assets/styles/ruoyi.scss`、
`ruoyi-ui/src/directive/permission/hasPermi.js`、`hasRole.js`、
`ruoyi-ui/src/directive/dialog/drag.js`、`dragHeight.js`、`dragWidth.js`、
`ruoyi-ui/src/directive/module/clipboard.js`

## 四、Java `@author ruoyi` 注释（265 个文件）

`ruoyi-admin/ruoyi-common/ruoyi-framework/ruoyi-generator/ruoyi-quartz/ruoyi-system` 各模块 `src/main/java` 下全部删除，共 265 处。纯注释，不影响编译。

## 五、文档与版权

| 文件 | 修改内容 |
| --- | --- |
| `README.md` | 整个若依项目介绍 → 雷暴综合监控系统说明 |
| `LICENSE` | **删除文件**（按你的要求；注意 MIT 协议通常要求保留原版权声明，如后续有合规顾虑可补回） |
| `.github/FUNDING.yml` | **删除文件**（指向若依捐赠页） |
| `doc/thunder-enterprise-deployment.md` | `若依操作日志`→`操作日志` |
| `doc/thunder-demo-design.md` | 项目描述改为"雷暴综合监控系统（基于 RuoYi-Vue 3.9.2 改造）"；数据库名 `ryvue`→`thunder` |

## 六、SQL 初始化脚本（`sql/ry_20260417.sql`）

| 修改内容 |
| --- |
| 删除"若依官网"外链菜单（菜单ID=4，指向 http://ruoyi.vip，无子菜单，删除安全） |
| 部门演示数据 `若依科技`→`雷暴科技`、负责人 `若依`→`雷暴` |
| 用户昵称 `若依`→`雷暴` |
| 三条公告中的若依文案 → 雷暴系统文案（含长 HTML 公告整段替换） |

> 注意：这些改动只影响**全新部署**的数据库。已初始化的旧库不受影响，如需清理需手动处理库内数据。

## 保留的工程标识（不能删）

`com.ruoyi` 包名、`ruoyi-admin/-common/-framework/-generator/-quartz/-system` 模块名、
`ruoyi-ui` 前端目录、`@/utils/ruoyi`、`@/assets/styles/ruoyi.scss`（文件名）、
`ruoyi-admin.jar`（构建产物名）、`RUOYI_PROFILE`/`RUOYI_TOKEN_SECRET`/`ruoyi.name` 等配置键、
`com.ruoyi.quartz.task.RyTask`（代码生成示例）、`sql/ry_20260417.sql`（文件名，来自 ry_ 前缀惯例）。
这些一旦删除，Maven 模块引用、Spring 组件扫描、前端 import、启动脚本将全部断裂。

## 验证结果

- 前端：改动的 .vue 模板经 vue-template-compiler 编译通过；script 块经 babel 解析通过；settings.js/ruoyi.js 语法通过；package.json JSON 有效。
- 后端：3 个手改 Java 文件括号/引号结构校验通过（沙箱无 mvn/javac，无法完整编译；改动均为注释删除和字符串字面量替换，不影响语法）。
- 残留复核：源码全量搜索 `若依`/`ruoyi.vip`/`Copyright.*RuoYi` 无匹配。
