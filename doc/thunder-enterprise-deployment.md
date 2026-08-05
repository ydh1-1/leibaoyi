# 雷暴后端企业部署与接入说明

## 上线边界

本版本提供企业部署所需的软件机制：设备独立认证、报文防重放与限流、顺序和幂等控制、事务接入、确定性告警规则、证据快照、乐观锁、Outbox 可靠通知、健康探针、指标、生产配置门禁和版本化数据库迁移。

它不能替代现场型式试验、传感器校准和 GB/T 38121-2023 / IEC 62793:2020 的系统性能验收。真实阈值必须使用目标场所数据标定。

## 必需环境变量

生产使用 `SPRING_PROFILES_ACTIVE=prod`，至少配置：

- `DB_URL`（生产建议使用 `sslMode=VERIFY_IDENTITY`）、`DB_USERNAME`、`DB_PASSWORD`
- `REDIS_HOST`、`REDIS_PORT`、`REDIS_PASSWORD`
- `RUOYI_TOKEN_SECRET`：至少 64 个 UTF-8 字节的随机值（当前令牌算法为 HS512）
- `THUNDER_CREDENTIAL_MASTER_KEY_BASE64`：随机 32 字节密钥的 Base64
- `CORS_ALLOWED_ORIGINS`：逗号分隔的明确 HTTPS 来源，不得使用全局 `*`
- 按部署需要设置 `REDIS_DATABASE`、`SERVER_PORT`、`RUOYI_PROFILE`、`LOG_PATH`

主密钥示例生成方式（只在受控终端执行，不把输出提交到仓库）：

```powershell
$bytes = New-Object byte[] 32
[System.Security.Cryptography.RandomNumberGenerator]::Fill($bytes)
[Convert]::ToBase64String($bytes)
```

`prod` Profile 会在上述关键安全配置无效时主动终止启动。开发环境应显式使用 `SPRING_PROFILES_ACTIVE=dev`。

## 数据库升级

数据库变更未被自动执行，`FLYWAY_ENABLED` 默认是 `false`。

1. 对目标库做可恢复备份。
2. 只读执行 `sql/preflight_thunder_enterprise.sql` 和 `sql/preflight_thunder_governance.sql`，处理所有重复活动告警和孤儿数据，并记录大表规模。
3. 在预发布库启用 `FLYWAY_ENABLED=true`，依次执行并验证 V2、V3；V3 会创建治理审计表、增加大表清理索引，并将设备报文→观测、Outbox→告警外键改为 `ON DELETE SET NULL`，从而保留台账而允许主业务历史到期清理。
4. 事件/观测大表必须先评估索引和外键 DDL 的锁表时间，必要时使用组织批准的在线变更工具。
5. 验证设备上报、告警产生/解除、Outbox 投递、治理预览和历史查询，再按变更流程升级生产。

V2/V3 回滚脚本会删除企业扩展结构，属于破坏性脚本，只能在备份可用、停机且经过人工审批后执行。V3 回滚前若 Outbox 已存在空告警引用，必须从备份恢复关联，不得通过删除台账绕过。本次改造没有执行任何迁移、回滚或数据清理 SQL。

## 设备凭据轮换

管理员使用 `POST /thunder/device/{deviceId}/credential`，需要权限 `thunder:device:credential`：

```json
{
  "secret": "至少32字符的随机设备共享密钥",
  "keyVersion": "v2026-08"
}
```

请求体不会写入操作日志，响应也不会返回明文或密文。当前策略是立即轮换，成功提交后旧密钥立即失效，因此应与设备端切换在同一维护窗口完成。

## 设备报文协议

入口：`POST /api/device/report`，`Content-Type: application/json`。

请求头：

- `X-Thunder-Timestamp`：UTC Unix 秒
- `X-Thunder-Nonce`：每次请求唯一，最长 128 字符
- `X-Thunder-Signature`：HMAC-SHA256 小写十六进制

Nonce 必须是 16–128 位字母、数字、下划线或连字符。签名原文严格为：

```text
timestamp + "\n" + nonce + "\n" + 原始HTTP请求体字节
```

服务端依次执行报文大小限制、最小 JSON 信封解析、时钟窗口与 HMAC、Nonce、防重放与限流、完整字段校验、设备行锁、messageId/sequence 幂等与事务入库。`messageId` 和 `sequence` 都必须在设备维度唯一，新 sequence 必须严格递增。

主要状态码：200 成功或成功幂等回执；400 报文不合法；401 签名/时效/Nonce/凭据失败；409 messageId 或 sequence 冲突；413 报文过大；429 已认证设备超过速率限制；500 内部依赖故障。

## 监控与运维

- 匿名探针：`/actuator/health`、`/actuator/health/liveness`、`/actuator/health/readiness`，不显示内部详情。
- 认证后指标：`/actuator/prometheus`。
- 设备报文指标：`thunder_device_reports_total{outcome=...}`。
- 告警投递指标：`thunder_outbox_deliveries_total{result=...}`。
- Outbox 查询：`GET /thunder/outbox/list`，权限 `thunder:outbox:list`。
- DEAD 重试：`POST /thunder/outbox/{outboxId}/retry`，权限 `thunder:outbox:retry`。
- 告警事件通过 Redis Pub/Sub 扇出到各应用实例的本地 WebSocket 会话；Redis Pub/Sub 只负责实时展示，可靠通知仍以数据库 Outbox 与投递台账为准。

建议至少告警：健康状态 DOWN、Outbox DEAD 大于 0、RETRY/PENDING 持续增长、认证拒绝率突增、设备离线、JVM 堆或数据库连接池接近上限。

## 数据治理安全边界

破坏性定时清理默认双重关闭：`thunder.governance.scheduled-enabled=false` 且 cron 为 `-`。手工治理流程为：

1. 使用 `thunder:governance:preview` 权限调用 `POST /thunder/governance/preview`（无请求体）。使用 POST 是因为接口会签发一次性令牌，可避免浏览器预取或代理缓存误触；数据库操作仍完全只读。
2. 核对三个截止时间、预览行数和最大主键；令牌默认 10 分钟有效，并与当前操作人绑定。
3. 确认可恢复备份后，使用 `thunder:governance:clean` 权限调用 `POST /thunder/governance/clean`：

```json
{
  "confirmationToken": "预览返回的一次性UUID"
}
```

服务只删除预览高水位以内的数据，默认每批 1000 行；本批 DELETE 与审计计数增量在同一个独立事务中提交。Redis 锁阻止多实例并发，每批开始前验证所有权并续期。中途失败不会继续后续批次，已经提交的批次不会伪装成整体回滚，运维人员必须按 `runCode` 查看审计记录。定时治理只有同时显式启用开关并配置 cron 才会运行，启用仍须经过备份、预演和变更审批。

拥有 `thunder:governance:audit` 权限的运维人员可通过 `GET /thunder/governance/runs` 分页查询运行编号、触发方式、操作人、冻结范围、预览数量、实际删除数量和失败原因。

`/profile/**` 已改为认证访问。浏览器直接使用不带 Authorization 的图片或附件 URL 将得到 401；调用端必须通过携带登录 Token 的请求获取文件，或者另行设计经过审核的公开文件白名单。

生产 Profile 不注册雷暴模拟器、模拟控制器或 Swagger 内存用户示例；即使错误组合 `prod,simulation`，生产启动门禁也会拒绝 `thunder.simulation.enabled=true`。

## 发布验证

发布前必须完成：完整 Maven 测试；预发布真实格式报文回放；错误签名、过期时间、重复 Nonce、乱序 sequence 和重复 messageId 测试；数据库故障与 Redis 故障测试；Outbox 通道失败/恢复测试；多实例并发同设备报文测试；告警阈值、解除等待和连续样本数的现场评审。
