# 机场雷暴监测预警系统 V1 实施计划

> 版本：V1.0 实施计划（基线清理版）
> 日期：2026-08-05
> 状态：**待用户确认**（确认前不修改任何代码）
> 基线说明：本版为唯一生效版本。表名/字段命名统一以现有项目实际结构为准（thunder_observation / thunder_lightning_event / thunder_alert / thunder_alert_rule）；模拟器枚举、离线流程、规则 VO、解除等待数据源等约束已并入正文，不再使用"后文覆盖前文"的分段写法。

---

## 1. 技术栈版本识别

| 组件 | 版本 | 说明 |
| --- | --- | --- |
| 若依 RuoYi-Vue | 3.9.2 | 前后端分离版 |
| Spring Boot | 4.0.6 | 必须用 `jakarta.*`，禁用 `javax.*` |
| Java | 17 | 编译 `release=17` |
| MyBatis | 4.0.1 | Mapper XML 在 `ruoyi-system/src/main/resources/mapper` |
| Vue | 2.6.12 | vue-router 3.4.9 |
| Element UI | 2.15.14 | |
| ECharts | 5.4.0 | 昌平 GeoJSON 已存在 `src/assets/map/changping.json` |
| MySQL / Redis | - | Druid 连接池 / 缓存与广播 |
| Spring WebSocket | - | 已有 `/websocket/thunder/monitor` |
| fastjson2 | 2.0.62 | 序列化 |
| Excel | POI 4.1.2 | `ExcelUtil` |
| 定时 | `@Scheduled` | `ThunderSchedulingConfig` |

---

## 2. Maven 模块分析

父模块聚合 6 模块。**雷暴业务放入现有模块**：实体/Mapper/Service/XML → `ruoyi-system`；Controller/WebSocket → `ruoyi-admin`。不新建模块、不改父 pom、不动若依原有依赖。

---

## 3. 数据库表名与字段命名（唯一基线）

**统一表名**（以现有项目实际结构为准，全文一律使用）：

| 业务概念 | 实际表名 | 状态 | 旧需求名（不再使用） |
| --- | --- | --- | --- |
| 机场 | `thunder_airport` | 新增 | - |
| 监测站 | `thunder_station` | 现有 + 加列 | - |
| 设备 | `thunder_device` | 现有 + 加列 | - |
| 观测/实时数据 | `thunder_observation` | 现有 + 加列 | ~~thunder_realtime~~ |
| 雷电事件 | `thunder_lightning_event` | 现有 | ~~thunder_event~~ |
| 告警 | `thunder_alert` | 现有 + 加列 | ~~thunder_alarm~~ |
| 告警规则 | `thunder_alert_rule` | 现有 | ~~thunder_alarm_rule~~ |
| 设备日志 | `thunder_device_log` | 新增 | - |
| 告警状态日志 | `thunder_alert_log` | 新增 | - |

**字段复用映射（thunder_alert 与需求概念）：**

| 需求字段 | 实际字段 | 处理 |
| --- | --- | --- |
| alarmNo / alarmCode | `alert_code` | 复用，不新增 |
| triggerReason | `alarm_content` | VO 映射，不新增 trigger_reason |
| releaseTime | `clear_time` | 复用，不新增 |
| releaseStatus | `alert_status` | 复用，不新增 |
| confirmStatus | `alert_status='ACKNOWLEDGED'` | 复用 |
| confirmUser / confirmTime | `acknowledge_user` / `acknowledge_time` | 复用 |
| releaseType | `release_type` | 新增（AUTO/MANUAL） |
| latestDistance / latestDirection | `latest_distance` / `latest_direction` | 新增 |
| disposeStatus / disposeContent / disposeUser / disposeTime | `dispose_*` | 新增 |

**`thunder_alert` 等级字段归属：**

- `thunder_alert` 物理表只保存 `alarm_level`，且只允许 1=BLUE、2=YELLOW、3=ORANGE、4=RED；
- `thunder_alert` 物理表不存在 `level_name`、`level_color`，不得新增这两个字段；
- 接口中的 `levelName`、`levelColor` 通过查询时关联 `thunder_alert_rule` 返回，或由 Service / VO 根据 `alarm_level` 映射生成；
- `UNKNOWN` 和 `NORMAL` 都不得写入 `thunder_alert.alarm_level`。

**设备字段：**
- `thunder_device.status`（'0'启用/'1'停用）**只表示启用/停用**，不新增 `is_enabled`。
- 运行状态由 `online_status`（'1'/'0'）+ `running_status`（NORMAL/FAULT/MAINTENANCE/COMMUNICATION_LOST）表达。
- 新增列：`device_role`（PRIMARY/STANDBY/AUXILIARY）、`protocol_type`、`receive_count`、`communication_error_count`。

**观测字段：**
- `thunder_observation` 新增 `field_change_rate`（V/m/s）、`nearest_direction`。

**解除等待时间唯一来源：**
- `sys_config.thunder.alert.releaseWaitMinutes`（默认 15 分钟）。
- `thunder_alert_rule` 只管理距离阈值；`ThunderAlertRuleVO` 不含 `releaseWaitMinutes`。
- 现有 `thunder_alert_rule.all_clear_minutes` 列保留但不作为 V1 解除依据。

---

## 4. 第一版演示数据（机场场景）

| 对象 | 名称 | 编码 | 落地方式 |
| --- | --- | --- | --- |
| 机场 | 示范机场 | AIRPORT_DEMO | `thunder_airport` 新增，`status='0'` |
| 站点 | 机场雷暴监测站01 | ST001（保留） | `station_name` 改为"机场雷暴监测站01"，`airport_id` 关联示范机场，`status='0'` |
| 设备 | 机场雷暴仪01 | TH001（保留） | `device_name` 改为"机场雷暴仪01"，`device_role='PRIMARY'`，`status='0'` |

**编码保留决策：**
- 默认保留 `station_code=ST001`、`device_code=TH001`，只改显示名称。
- 若最终仍要改 `device_code=THUNDER_001`，必须先全局搜索所有引用位置评估；本计划默认不改编码。

其余站点 ST002/ST003、设备 TH002/TH003：**保留不删**，`status='1'`（停用），`remark` 标注"V1 停用保留"。现有查询 `status='0'` 天然过滤。

---

## 5. 单条活动告警模型（含并发保证）

### 5.1 状态机与等级策略

```
无告警 ──命中任一规则──> ACTIVE(等级=最高命中)
  ^                          │
  │                      雷暴靠近 → 只升级等级(更新同一条 alertId)
  │                      雷暴远离 → 不自动降级(等级保持)
  │                          │
  │                      值班员确认 → ACKNOWLEDGED
  │                          │
  └──自动/人工解除<──满足静默+解除条件 ──> CLEARED
```

- **同一设备同一时刻最多一条活动雷暴告警**（`alert_status IN ('ACTIVE','ACKNOWLEDGED')` 且为雷暴类告警）。
- 活动告警**只允许升级，不自动降级**；满足静默等待 + 解除条件后**直接解除**，中间不降级。
- 设备故障类告警（DEVICE_OFFLINE/DEVICE_FAULT）与雷暴告警分开，不并入统一活动告警。
- 确认、处置、解除均作用于这条统一活动告警。

### 5.2 Dashboard 双等级返回

`GET /thunder/dashboard/summary` 返回：

| 字段 | 含义 | 来源 |
| --- | --- | --- |
| `currentObservedLevel` | 当前观测命中的最高规则等级（含 UNKNOWN） | 规则引擎实时计算 |
| `activeAlarmLevel` | 当前活动告警等级（只升不降） | `thunder_alert` 活动告警 |

`currentObservedLevel` 使用独立枚举 `UNKNOWN / NORMAL / BLUE / YELLOW / ORANGE / RED`。`activeAlarmLevel` 无活动告警时固定返回 `NORMAL`；有活动告警时返回 `BLUE / YELLOW / ORANGE / RED`；不返回 `null`，也不返回 `UNKNOWN`。前端顶部用 `activeAlarmLevel`；态势图实时着色用 `currentObservedLevel`。

### 5.3 并发保证

`ThunderAlertEvaluator.evaluateWeather` / `autoClear` / `manualRelease` 统一锁与事务顺序：

1. `@Transactional`；
2. `SELECT thunder_device ... FOR UPDATE` 锁设备（复用 `selectThunderDeviceByIdForUpdate`）；
3. 重查该设备活动雷暴告警（`selectOpenWeatherAlertByDevice`）；
4. 业务校验；
5. 无则创建、有则更新；
6. 写 `thunder_alert_log`；
7. 提交释放锁。

`acknowledge` 和 `dispose` 也必须在事务中重新检查告警状态（确认只作用于 ACTIVE，处置只作用于已确认告警）。

**并发测试**：`ThunderAlertEvaluatorConcurrencyIT`（真实数据库集成测试，`@SpringBootTest` + 真实 DB + 多线程），断言同一 deviceId 并发上报 N 次后只有一条活动雷暴告警，等级为最高命中。禁止只用 Mock Mapper 模拟多线程。

### 5.4 告警状态变化日志

`thunder_alert_log`：`alert_id, device_id, action, from_level, to_level, alarm_level, content, operator, create_time`。

**action 枚举固定**：`NEW / ESCALATE / ACKNOWLEDGE / DISPOSE / CLEAR / RELEASE`。`CLEAR`=自动解除；`RELEASE`=人工解除。不含 DEESCALATE（V2 预留）。

### 5.5 自动解除

- 系统自动解除适用于 `alert_status IN ('ACTIVE','ACKNOWLEDGED')`。
- 确认（ACKNOWLEDGED）只是人工知悉，不阻断自动解除链路。
- 解除等待读 `sys_config.thunder.alert.releaseWaitMinutes`。

### 5.6 人工解除权限

**普通用户人工解除必须同时满足：**

1. 告警状态为 `ACTIVE` 或 `ACKNOWLEDGED` 中允许解除的状态；
2. 告警已经确认；
3. `lastDataTime` 不为空；
4. 当前时间减 `lastDataTime` 小于等于 `commErrorSeconds`；
5. 设备 `onlineStatus` 为 `ONLINE`；
6. `currentObservedLevel` 为 `NORMAL`；
7. 解除原因非空。

任一条件不满足都必须由后端拒绝，不能只依赖前端禁用按钮。

**管理员强制解除：**管理员在 `currentObservedLevel` 非 `NORMAL` 时允许强制解除，但必须填写解除原因、记录操作人并写入 `RELEASE` 日志。强制解除只关闭当前告警；下一条危险数据仍满足规则时，应重新创建新告警，第一版不设置告警抑制期。

---

## 6. 数据过期策略

第一版不新增 `dataStaleSeconds`，数据有效性阈值复用 `commErrorSeconds`：

| 条件 | currentObservedLevel | onlineStatus | runningStatus |
| --- | --- | --- | --- |
| `lastDataTime` 为空 | `UNKNOWN` | 按设备当前状态 | `COMMUNICATION_LOST` 或 `UNKNOWN` |
| 数据年龄 `<= commErrorSeconds` | 按规则计算 | `ONLINE` | `NORMAL` 或实际故障状态 |
| `commErrorSeconds < 数据年龄 <= offlineSeconds` | `UNKNOWN` | `ONLINE` | `COMMUNICATION_LOST` |
| 数据年龄 `> offlineSeconds` | `UNKNOWN` | `OFFLINE` | `COMMUNICATION_LOST` |

- 没有数据不等于 `NORMAL`；
- 数据过期不等于 `NORMAL`；
- `UNKNOWN` 不触发雷暴告警；
- `UNKNOWN` 不允许普通用户人工解除；
- 第一版不新增 `dataStaleSeconds`；
- 数据有效性阈值复用 `commErrorSeconds`。

`commErrorSeconds` 默认 60s，`offlineSeconds` 默认 120s（`sys_config` 可配；Demo 可临时设 5s/10s）。

---

## 7. 模拟器设计

复用现有状态机；扩展：

- **模式枚举统一**：`NORMAL / APPROACHING / LEAVING / DEVICE_FAULT`（Java 枚举、sys_config `thunder.simulator.mode`、前端下拉、WebSocket `mode` 字段全一致）。
- **intervalSeconds 动态生效**：模拟器调度固定**每秒一次**，每次读 `sys_config.thunder.simulator.intervalSeconds`，未到间隔则本轮跳过；改配置无需重启。
- **offline 流程**：`simulator offline` **只停止生成该设备数据和心跳**（内存态 generationOn=false），**不立即修改 online_status**；由 `ThunderDeviceHealthService` 按阈值依次转换：超 `commErrorSeconds` → `COMMUNICATION_LOST`，超 `offlineSeconds` → `OFFLINE`。`simulator online` 恢复数据生成，由数据接入/健康检查恢复在线。
- 新增命令：`generateLightning()`、`redAlarm()`、`offline()`、`online()`。
- 参数读取全部走 `ISysConfigService.selectConfigByKey`（Redis 缓存），不直接查 Mapper。
- `pull()` 每 tick：生成观测（补 fieldChangeRate/nearestDirection）、按概率生成雷电、`incrementReceiveCount`、写设备日志。

---

## 8. sys_config 配置项

`config_type='N'`（普通可编辑参数；`config_type='Y'` 为内置不可删参数，依据 `UserConstants.YES='Y'`）：

| config_key | 默认值 | 说明 |
| --- | --- | --- |
| thunder.simulator.enabled | true | 模拟器开关 |
| thunder.simulator.intervalSeconds | 2 | 数据间隔（秒） |
| thunder.simulator.mode | NORMAL | NORMAL/APPROACHING/LEAVING/DEVICE_FAULT |
| thunder.simulator.minDistance | 2 | 最小雷电距离 km |
| thunder.simulator.maxDistance | 50 | 最大雷电距离 km |
| thunder.simulator.lightningProbability | 0.2 | 雷电事件概率 |
| thunder.simulator.faultProbability | 0.01 | 故障概率 |
| thunder.simulator.autoAlarm | true | 自动制造告警 |
| thunder.device.commErrorSeconds | 60 | 通信异常阈值（秒） |
| thunder.device.offlineSeconds | 120 | 离线阈值（秒） |
| thunder.alert.releaseWaitMinutes | 15 | 无雷电自动解除等待（分钟） |

读取统一走 `ISysConfigService.selectConfigByKey`（先 Redis 缓存，未命中查库写缓存），不得绕过缓存直接查 Mapper。`application.yml` 仅保留启动级默认值。

---

## 9. ThunderRuleEngine 距离语义

### 9.1 判定过程

```java
boolean distanceOuter = lessOrEqual(distance, rule.getOuterDistance());
boolean distanceInner = lessOrEqual(distance, rule.getInnerDistance());
// triggered = distanceOuter || distanceInner   ⇔  distance <= outerDistance
// type = distanceInner ? "LIGHTNING_DISTANCE_INNER" : "LIGHTNING_DISTANCE"
```

- `outerDistance` = 触发外边界（distance ≤ outer 触发）。
- `innerDistance` = 内圈分界，只影响 alarmType 标记，不单独开关告警。
- **innerDistance=0 语义**：表示该规则没有更内侧的子区域（红色带内不再细分 INNER/OUTER）；红色触发仍由 `outerDistance=5` 决定。

### 9.2 种子规则（thunder_alert_rule）

| 等级 | alarmLevel | innerDistance | outerDistance | 有效区间 |
| --- | --- | --- | --- | --- |
| 红色 | 4 | 0 | 5 | `[0, 5]` |
| 橙色 | 3 | 5 | 10 | `(5, 10]` |
| 黄色 | 2 | 10 | 20 | `(10, 20]` |
| 蓝色 | 1 | 20 | 30 | `(20, 30]` |
| 正常 | 0 | - | - | `(30, ∞)` |

### 9.3 距离验证输出

| 距离 km | 蓝色(≤30) | 黄色(≤20) | 橙色(≤10) | 红色(≤5) | 最高命中等级 |
| --- | --- | --- | --- | --- | --- |
| 4 | ✔ | ✔ | ✔ | ✔ | L4 红色 |
| 5 | ✔ | ✔ | ✔ | ✔ | L4 红色 |
| 8 | ✔ | ✔ | ✔ | ✘ | L3 橙色 |
| 10 | ✔ | ✔ | ✔ | ✘ | L3 橙色 |
| 15 | ✔ | ✔ | ✘ | ✘ | L2 黄色 |
| 20 | ✔ | ✔ | ✘ | ✘ | L2 黄色 |
| 25 | ✔ | ✘ | ✘ | ✘ | L1 蓝色 |
| 30 | ✔ | ✘ | ✘ | ✘ | L1 蓝色 |
| 31 | ✘ | ✘ | ✘ | ✘ | L0 正常 |

边界值因 `≤` 命中本级与更高级，单条告警模型下取最高等级，自动归入更严重等级。

### 9.4 规则配置页面

- 只允许编辑各等级 `maxDistance`（= outerDistance）。
- `minDistance`（= 相邻更严重等级的 maxDistance，红色固定 0）自动推导、只读显示。
- 服务端校验连续性（禁止空档/重叠/倒置）：排序后 `levelN.maxDistance > levelN+1.maxDistance`，外边界 `> 内边界`。
- 保存时转 inner/outer：`innerDistance=minDistance`（红色 0），`outerDistance=maxDistance`。
- `ThunderAlertRuleVO` 字段：`ruleId, ruleName, levelName, alarmLevel, levelColor, minDistance(只读), maxDistance(可编辑), enabled`。**不含 releaseWaitMinutes**。

---

## 10. Controller / Service / Mapper

### 10.1 Controller（统一前缀 `/thunder`）

| 接口 | 方法 | 权限 | 状态 |
| --- | --- | --- | --- |
| `/dashboard/summary` `/dashboard/trend` | GET | thunder:monitor:view | 新增 |
| `/realtime/latest` `/realtime/trend` | GET | thunder:monitor:view | 新增 |
| `/event/list` `/{id}` | GET | thunder:event:list/query | 已有 |
| `/event/export` | POST | thunder:event:export | 新增 |
| `/alarm/current` | GET | thunder:alert:list | 新增 |
| `/alarm/list` `/{id}` | GET | thunder:alert:list/query | 已有 |
| `/alarm/{id}/confirm` | POST | thunder:alert:acknowledge | 复用现有 |
| `/alarm/{id}/dispose` | POST | thunder:alert:dispose | 新增 |
| `/alarm/{id}/release` | POST | thunder:alert:release | 新增（权限见 5.6） |
| `/alarm/{id}/logs` | GET | thunder:alert:query | 新增 |
| `/device/list` `/{id}` | GET | thunder:device:list/query | 已有 |
| `/device/{id}/status` `/logs` | GET | thunder:device:query | 新增 |
| `/rule/list` | GET | thunder:rule:list | 已有，返回 VO |
| `/rule` | PUT | thunder:rule:edit | 已有 |
| `/airport/*` | CRUD | thunder:airport:* | 新增 |
| `/config/simulator` `/device-offline` `/alert-release` | GET/PUT | thunder:config:* | 新增（sys_config） |
| `/simulator/status/start/stop` | - | admin | 已有 |
| `/simulator/lightning/red-alarm/offline/online` | POST | admin | 新增 |

新增权限：`thunder:airport:*`、`thunder:alert:dispose`、`thunder:alert:release`、`thunder:event:export`、`thunder:config:*`。

### 10.2 Service

- 新增：`IThunderAirportService`、`IThunderDeviceLogService`、`IThunderAlertLogService`、`IThunderDashboardService`、`IThunderRealtimeService`、`IThunderConfigService`、`ThunderAirportContextService`。
- 扩展：`IThunderAlertService.dispose/release/currentList/alertLogs`；`IThunderDeviceService.status/logs`；`IThunderSimulationService.generateLightning/redAlarm/offline/online`；`IThunderAlertRuleService.selectListVO/updateFromVO`。

### 10.3 Mapper

- 新增：`ThunderAirportMapper`、`ThunderDeviceLogMapper`、`ThunderAlertLogMapper`（+XML）。
- 修改（加列/加方法）：station（airport_id、byAirport）、device（role/protocol/count、selectPrimaryByStation、复用 selectThunderDeviceByIdForUpdate）、observation（新列）、alert（新列、`selectOpenWeatherAlertByDevice`、`selectActiveByDevice`）。

---

## 11. WebSocket 设计

- 端点：**`/websocket/thunder/realtime`**（前后端、文档、测试地址完全一致）。
- 复用票据/握手/CORS；保留 `/websocket/thunder/monitor` 完全不受影响（独立 handler，不改旧注册）。
- 消息四类：`REALTIME / LIGHTNING_EVENT / ALARM / DEVICE_STATUS`（deviceId 必带）。
- `REALTIME` 消息同时返回 `currentObservedLevel` 与 `activeAlarmLevel`；前者允许 `UNKNOWN`，后者无活动告警时固定为 `NORMAL`，不返回 `null` 或 `UNKNOWN`。
- `ALARM` 消息的 `triggerReason` 由后端从 `thunder_alert.alarm_content` 映射。
- 前端 `src/api/thunder/realtimeSocket.js`：取票据 → 连接 → 断线指数退避重连。

---

## 12. 前端页面设计

### 12.1 6 个主入口

| 菜单 | 路由 | 组件 |
| --- | --- | --- |
| 综合监控 | /thunder/dashboard | `views/thunder/dashboard/index.vue` |
| 实时监测 | /thunder/realtime | `views/thunder/realtime/index.vue` |
| 告警中心 | /thunder/alarm | `views/thunder/alarm/index.vue` |
| 历史数据 | /thunder/history | `views/thunder/history/index.vue` |
| 设备状态 | /thunder/device | `views/thunder/device/index.vue` |
| 系统配置 | /thunder/config | `views/thunder/config/index.vue` |

**基础管理**：站点/设备/事件/规则等现有 CRUD 收拢为系统配置下的管理员子菜单（仅 `hasRole('admin')` 可见），不作为第 7 个普通一级菜单。

**昌平地图**：`monitor/index.vue` 保留文件，不挂主菜单。

### 12.2 机场 SVG 坐标映射

`dashboard/components/AirportSchematic.vue`：

- 固定 viewBox 与雷暴仪中心（如 `viewBox="0 0 800 600"`，雷暴仪 `(400,300)`）。
- **px/km 动态计算**：`scale = min(宽,高) / 2 / maxDistance`，`maxDistance` 取规则最大 outerDistance（30km，从规则接口读）。
- **雷电点坐标**：约定 **0°=北、顺时针增加**；`angleRad = directionAngle * π/180`；`x = centerX + distance*scale*sin(angleRad)`；`y = centerY - distance*scale*cos(angleRad)`（SVG y 轴向下）。
- **中文方位映射**：directionAngle 缺失时用统一映射表（thunderUnit.js）：北0°/东北45°/东90°/东南135°/南180°/西南225°/西270°/西北315°。
- 四级预警圈半径 `km*scale`，颜色从规则接口取（红#B71C1C/橙#F56C6C/黄#E6A23C/蓝#409EFF）。

### 12.3 前端 API / 工具

新增：`dashboard.js`、`realtime.js`、`history.js`、`airport.js`、`config.js`、`simulator.js`、`realtimeSocket.js`、**`utils/thunderUnit.js`**（电场变化率单位换算 + 方位映射）。扩展：`alarm.js`、`device.js`、`rule.js`。

**电场变化率单位**：后端内部 V/m/s；前端展示 kV/m/min，统一由 `thunderUnit.js` 转换（1 kV/m/min ≈ 16.6667 V/m/s），禁止散写公式。

**前端类型与字段约定：**

- `CurrentObservedLevel = UNKNOWN | NORMAL | BLUE | YELLOW | ORANGE | RED`；
- `ActiveAlarmLevel = NORMAL | BLUE | YELLOW | ORANGE | RED`，不得为 `null` 或 `UNKNOWN`；
- 告警对象的 `alarmLevel` 只表示 1～4 级实际告警；
- 告警对象的 `levelName`、`levelColor` 是后端关联 `thunder_alert_rule` 或 Service / VO 映射后的返回值，不是 `thunder_alert` 物理字段；
- 前端不得把 `UNKNOWN` 或 `NORMAL` 作为告警等级提交或写入告警对象。

---

## 13. 计划新增 / 修改文件清单

### 13.1 SQL（4 个）

| 文件 | 内容 | 执行阶段 |
| --- | --- | --- |
| `sql/thunder_v1_schema.sql` | 建 3 新表（airport/device_log/alert_log）+ 幂等 ALTER 现有表加列 | 阶段 1 |
| `sql/thunder_v1_seed.sql` | 改名显示名称、置停用其余站点/设备、4 段距离规则种子、sys_config 插入 | 阶段 1 |
| `sql/thunder_v1_menu.sql` | sys_menu 新权限与菜单 | **仅阶段 9** |
| `sql/thunder_v1_rollback.sql` | 回滚脚本（删除新增表/新增列、还原种子） | 随阶段 1 提供，用于回滚 |

> 阶段 1 不插入可点击但页面不存在的菜单。菜单 SQL 仅阶段 9 执行。

### 13.2 后端新增

```
domain: ThunderAirport, ThunderDeviceLog, ThunderAlertLog
domain/vo: ThunderDashboardSummaryVO, ThunderRealtimeLatestVO, ThunderAlertRuleVO
domain/dto: ThunderAlertDisposeRequest, ThunderAlertReleaseRequest, ThunderRealtimeWsMessage
mapper: ThunderAirportMapper, ThunderDeviceLogMapper, ThunderAlertLogMapper
mapper/xml: ThunderAirportMapper.xml, ThunderDeviceLogMapper.xml, ThunderAlertLogMapper.xml
service: IThunderAirportService, IThunderDeviceLogService, IThunderAlertLogService,
         IThunderDashboardService, IThunderRealtimeService, IThunderConfigService
service/impl: ThunderAirportServiceImpl, ThunderDeviceLogServiceImpl, ThunderAlertLogServiceImpl,
              ThunderDashboardServiceImpl, ThunderRealtimeServiceImpl, ThunderConfigServiceImpl,
              ThunderAirportContextService
controller: ThunderDashboardController, ThunderRealtimeController, ThunderAirportController,
            ThunderConfigController
websocket: ThunderRealtimeWebSocketConfig, ThunderRealtimeWebSocketHandler
test: ThunderAlertEvaluatorConcurrencyIT（真实库并发集成测试）
      ThunderAlertLevelBoundaryTest（5/10/20/30km 边界）
```

### 13.3 后端修改

```
domain: ThunderStation(+airportId), ThunderDevice(+role/protocol/count), ThunderObservation(+rate/direction),
        ThunderAlert(+latest_distance/latest_direction/dispose*/release_type)
mapper: ThunderStationMapper, ThunderDeviceMapper, ThunderObservationMapper, ThunderAlertMapper
mapper/xml: 对应加列/加方法
service: IThunderAlertService, IThunderDeviceService, IThunderSimulationService, IThunderAlertRuleService
service/impl: ThunderAlertServiceImpl, ThunderDeviceServiceImpl, ThunderSimulationServiceImpl,
              ThunderAlertRuleServiceImpl, ThunderAlertEvaluator(★单条活动告警+并发锁)
controller: ThunderAlertController, ThunderDeviceController, ThunderSimulationController, ThunderLightningEventController
resources: application.yml（仅启动级默认值）
```

`ThunderAlert` 实体只把 `alarmLevel` 映射到 `thunder_alert.alarm_level`。`levelName`、`levelColor` 若保留在查询对象中，只能作为关联查询或非持久化返回字段；不得映射为 `thunder_alert.level_name` 或 `thunder_alert.level_color`。Dashboard、Realtime DTO/VO 使用独立的 `currentObservedLevel` 与 `activeAlarmLevel` 字段。

### 13.4 前端新增

```
views/thunder/dashboard/index.vue
views/thunder/dashboard/components/AirportSchematic.vue
views/thunder/realtime/index.vue
views/thunder/alarm/index.vue（重建三页签）
views/thunder/history/index.vue
views/thunder/device/index.vue（增强）
views/thunder/config/index.vue
utils/thunderUnit.js
api/thunder/dashboard.js, realtime.js, history.js, airport.js, config.js, simulator.js, realtimeSocket.js
```

### 13.5 前端修改

```
api/thunder/alarm.js, device.js, rule.js（扩展）
router/index.js（默认首页 /thunder/dashboard，仅阶段 9 改）
```

### 13.6 文档

- `docs/thunder-v1-implementation-plan.md`（本版）
- `docs/thunder-v1-requirements.md`（已同步基线清理）

---

## 14. 前后端 JSON 字段约定

- 告警等级：`thunder_alert.alarm_level` 和告警对象 `alarmLevel` 只使用 1=BLUE、2=YELLOW、3=ORANGE、4=RED；`UNKNOWN`、`NORMAL` 不属于持久化告警等级。
- dashboard summary：`currentObservedLevel, activeAlarmLevel, nearestDistance, nearestDirection, lightningCount10Min, secondsSinceLastEvent, systemStatus, airportName, stationName, deviceName`。`currentObservedLevel` 使用独立展示枚举；`activeAlarmLevel` 无活动告警时固定为 `NORMAL`，不得返回 `null` 或 `UNKNOWN`。
- 告警对象：`alertId, alertCode, alarmLevel, levelName, levelColor, triggerReason, latestDistance, latestDirection, triggerTime, confirmStatus, confirmUser, confirmTime, disposeStatus, disposeContent, disposeUser, disposeTime, releaseType, durationSeconds, levelHistory[]`。
- 雷电事件：`eventId, deviceId, eventTime, lightningType, distance, direction(中文), directionAngle, intensity, polarity, alarmLevel, rawData`。
- 设备：`deviceId, deviceCode, deviceName, deviceModel, deviceRole, protocolType, onlineStatus(ONLINE/OFFLINE), runningStatus, lastCommunicationTime, lastDataTime, uptimeSeconds, receiveCount, communicationErrorCount, ipAddress, port, longitude, latitude`。
- 规则：`ruleId, ruleName, levelName, alarmLevel, levelColor, minDistance(只读), maxDistance(可编辑), enabled`。
- 电场变化率：后端 `fieldChangeRate`（V/m/s），前端经 `thunderUnit.js` 显示 kV/m/min。

Dashboard 无活动告警示例：

```json
{
  "currentObservedLevel": "NORMAL",
  "activeAlarmLevel": "NORMAL"
}
```

Realtime 最新数据关键字段示例：

```json
{
  "currentObservedLevel": "UNKNOWN",
  "activeAlarmLevel": "NORMAL",
  "lastDataTime": null,
  "onlineStatus": "ONLINE",
  "runningStatus": "COMMUNICATION_LOST"
}
```

WebSocket `REALTIME` 消息关键字段示例：

```json
{
  "messageType": "REALTIME",
  "deviceId": 1,
  "data": {
    "currentObservedLevel": "UNKNOWN",
    "activeAlarmLevel": "NORMAL"
  }
}
```

---

## 15. 分阶段实施与验收

| 阶段 | 内容 | 验收 |
| --- | --- | --- |
| **1. 数据库 + 实体 + Mapper** | schema + seed + rollback SQL；实体加字段；新 Mapper/XML | 见 15.1 详细验收清单 |
| **2. 单条活动告警引擎 + 并发** | `ThunderAlertEvaluator` 改造（@Transactional + FOR UPDATE + 最高等级单条）；`thunder_alert_log`；并发集成测试 + 边界测试 | 集成测试通过；`mvn clean test` |
| **3. 基础 CRUD + 机场上下文** | airport/deviceLog/alertLog CRUD；`ThunderAirportContextService`；device status/logs | `mvn compile` + Postman |
| **4. 模拟器扩展 + sys_config** | 模式枚举；每秒调度 + intervalSeconds 动态生效；offline 只停生成；读 ISysConfigService；`ThunderConfigController` | `mvn compile`；命令可用；改配置无需重启 |
| **5. 告警中心接口 + 权限** | dispose/release/current/logs；release 权限（5.6）；规则 VO（9.4） | `mvn compile`；Postman 走状态机 |
| **6. dashboard/realtime + WebSocket** | Dashboard 双等级（含 UNKNOWN）；Realtime Service；`/websocket/thunder/realtime` | `mvn compile`；wscat 收到四类消息 |
| **7. 前端综合监控 + 实时监测** | dashboard（SVG）、realtime、API、realtimeSocket、thunderUnit | `npm run build:prod` 通过 |
| **8. 前端告警中心 + 历史 + 设备 + 配置** | alarm 三页签、history+导出、device 增强、config 页 | `npm run build:prod` 通过 |
| **9. 菜单 + 端到端联调** | `thunder_v1_menu.sql` 执行；默认首页改 /thunder/dashboard；基础管理子菜单 | 完整业务链走通 |

第一阶段范围固定为：数据库 Schema、种子数据、回滚脚本、Java 实体、Mapper 和 Mapper XML。第一阶段不得包含 Controller、Service CRUD、机场上下文服务、WebSocket、模拟器、告警引擎或 Vue 页面；基础 CRUD 和机场上下文统一保留在第三阶段。

### 15.1 第一阶段详细验收清单

> 阶段 1 不以 `mvn compile` 作为唯一验收；数据库变更必须真实执行验证。

1. **变更前数据库备份说明**：执行 schema/seed 前，先用 `mysqldump` 备份当前业务库（含 thunder_* 表与 sys_config），备份文件保存到项目 `sql/backup/` 下，文件名含时间戳；在验收记录中注明备份路径。
2. **thunder_v1_schema.sql 首次执行验证**：在备份库/测试库首次执行，确认无报错，3 张新表创建成功，现有表 ALTER 成功。
3. **thunder_v1_seed.sql 首次执行验证**：首次执行，确认站点/设备改名、停用标记、规则种子、sys_config 均正确写入。
4. **重复执行验证（真正幂等）**：schema.sql 与 seed.sql **各重复执行一次**，确认不报错、不产生重复数据（站点/设备不重复改名、规则不重复插入、sys_config 不重复插入）。
5. **MySQL 版本检查**：执行 `SELECT VERSION();` 确认版本，再选择兼容的幂等 ALTER 写法（如 `ADD COLUMN IF NOT EXISTS` 仅 MySQL 8.0.29+ 原生支持；低版本用 information_schema 判断后动态 ALTER 的存储过程写法）。验收记录中注明版本与所选写法。
6. **SHOW CREATE TABLE 检查**：对新增/修改的表执行 `SHOW CREATE TABLE`，核对字段、索引、默认值、约束（如 device_role 默认 PRIMARY、release_type 无默认、新增列可空性）。
7. **种子数据核对**：查询核对机场（示范机场 status='0'）、站点（ST001 启用/ST002/ST003 停用）、设备（TH001 PRIMARY 启用/其余停用）、规则（4 段距离）、sys_config（11 项）数据。
8. **新增 Mapper CRUD 测试**：为 ThunderAirportMapper / ThunderDeviceLogMapper / ThunderAlertLogMapper 编写单元测试（可用 H2 或嵌入式/测试库），验证 insert/select/update/delete。
9. **修改后 Mapper 字段映射测试**：为修改过的 ThunderStationMapper / ThunderDeviceMapper / ThunderObservationMapper / ThunderAlertMapper 编写测试，验证新列读写映射正确。
10. **执行**：`mvn -pl ruoyi-system,ruoyi-admin -am clean test` 全量通过。
11. **回滚脚本验证**：在测试库执行 `thunder_v1_rollback.sql`，确认新增表/新增列被删除、种子数据被还原，业务库结构回到基线。
12. **如实记录执行情况**：验收记录中明确列出"已实际执行"与"因环境原因无法执行"的项（如无真实 MySQL 时只能用 H2 验证 Mapper 映射、SHOW CREATE TABLE 需真实 MySQL）；**不得把编译成功描述为数据库验收成功**。

### 15.2 阶段验收测试清单

| # | 测试 | 验证点 |
| --- | --- | --- |
| 1 | `ThunderAlertLevelBoundaryTest` | 5/10/20/30km 边界等级（5→红、10→橙、20→黄、30→蓝） |
| 2 | `ThunderAlertEvaluatorConcurrencyIT`（真实库） | 同设备并发上报只一条活动告警 |
| 3 | 升级同 alertId | 蓝→黄→橙→红始终 update 同一 alertId |
| 4 | 不自动降级 | 观测等级下降活动告警等级不变 |
| 5 | 静默自动解除 | 满足等待后自动 CLEARED（ACTIVE/ACKNOWLEDGED 均可） |
| 6 | 危险状态禁普通解除 | currentObservedLevel != NORMAL 时非管理员 release 被拒 |
| 7 | 数据过期/缺失 → UNKNOWN | currentObservedLevel=UNKNOWN 不得视为 NORMAL，普通用户禁解除 |
| 8 | 强制解除后立即重建 | 管理员 release 后下一条满足条件数据立即新建告警，无抑制期 |
| 9 | 停用与离线不混淆 | status 仅启停；offline 不直接改 online_status，由健康检查按阈值转换 |
| 10 | offline/online 时序 | offline 停生成→commErrorSeconds→COMMUNICATION_LOST→offlineSeconds→OFFLINE；online 恢复生成→恢复在线 |
| 11 | 持久化等级约束 | `thunder_alert.alarm_level` 只接受 1～4，不写入 UNKNOWN/NORMAL |
| 12 | 数据有效性边界 | lastDataTime 为空及跨越 commErrorSeconds/offlineSeconds 时，等级和设备状态符合条件表 |
| 13 | UNKNOWN 行为 | UNKNOWN 不触发雷暴告警，且普通用户人工解除被后端拒绝 |
| 14 | activeAlarmLevel 默认值 | 无活动告警时 Dashboard、Realtime、WebSocket 均返回 NORMAL，不返回 null/UNKNOWN |
| 15 | 人工解除完整校验 | 普通用户七项条件逐项失败均由后端拒绝；管理员强制解除记录原因、操作人和 RELEASE 日志 |

---

## 16. 第一阶段回滚方案

- 提供 `sql/thunder_v1_rollback.sql`，与 schema/seed 同步交付。
- 回滚内容：
  1. 删除新增表：`thunder_airport`、`thunder_device_log`、`thunder_alert_log`（若为新增，直接 DROP；若担心误删，用注释标记可先备份）。
  2. 删除现有表新增列：`thunder_station.airport_id`、`thunder_device.device_role/protocol_type/receive_count/communication_error_count`、`thunder_observation.field_change_rate/nearest_direction`、`thunder_alert.latest_distance/latest_direction/dispose_*/release_type`。
  3. 还原种子：站点 ST001 名称还原为原值（如"昌平城区站"）、设备 TH001 名称还原；ST002/ST003 与 TH002/TH003 `status` 还原为 '0'；删除新增 sys_config 项；删除新增 4 段规则或还原为原规则。
  4. 回滚前要求：先用第 1 步备份恢复，或确认回滚脚本在测试库验证通过。
- 回滚验收：在测试库执行后，`SHOW CREATE TABLE` 确认结构回到基线；`mvn -pl ruoyi-system,ruoyi-admin -am clean test` 通过。

---

## 17. 红线约束

1. 不改数据库密码/Redis 密码/端口/登录鉴权/现有系统功能。
2. 不删不重构若依原模块；改动增量/加列/新增文件。
3. 不删现有 thunder 表与数据；不修改主键；编码 ST001/TH001 默认保留。
4. 告警阈值从数据库读取，不写死。
5. 数据库与接口保留 deviceId 扩展。
6. 动态配置只读写 sys_config（走 ISysConfigService 缓存），不改 application.yml 运行值。
7. status 只表示启停；运行状态不通过改 status 实现。
8. 每阶段可编译、可验收；数据库变更必须真实执行验证，不得以编译通过代替。
