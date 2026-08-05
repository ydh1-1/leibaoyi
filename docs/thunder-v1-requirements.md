# 机场雷暴监测预警系统 V1.0 需求文档

> 版本：第一版（V1.0）
> 日期：2026-08-05
> 基于：RuoYi-Vue 若依前后端分离框架
> 基线修订：2026-08-05。数据库与字段命名统一以现有项目实际结构为准（thunder_observation / thunder_lightning_event / thunder_alert / thunder_alert_rule），本文不再使用 thunder_realtime / thunder_event / thunder_alarm / thunder_alarm_rule 等旧表名描述待建表。

---

## 核心原则

功能只实现一台设备，数据库和接口保留 deviceId，以后增加设备时不用推倒重做。

---

## 一、第一版项目定位

### 1. 项目名称

机场雷暴监测预警系统

### 2. 使用场景

用于一个机场或小范围重点区域，接入一台雷暴仪，实时展示：

- 雷暴仪运行状态；
- 当前雷电距离和方位；
- 大气电场变化；
- 雷电事件；
- 告警等级；
- 告警确认和处置；
- 历史数据和趋势。

### 3. 第一版设备配置

| 设备 | 数量 |
| --- | --- |
| 机场 | 1 个 |
| 雷暴仪 | 1 台 |
| 声光报警设备 | 模拟 1 套 |
| 监控服务器 | 1 台 |
| 值班终端 | 若干 |

### 4. 第一版数据来源

暂时不接真实雷暴仪，全部使用 Java 模拟数据：

- 设备状态
- 电场强度
- 电场变化率
- 最近雷电距离
- 雷电方位
- 雷电次数
- 雷电事件
- 设备故障
- 告警状态

以后接入真实设备时，只替换数据采集和协议解析部分。

---

## 二、技术架构

使用现有的若依前后端分离框架：

- 前端：Vue + Element UI + ECharts
- 后端：Spring Boot + MyBatis
- 数据库：MySQL
- 缓存：Redis
- 实时通信：WebSocket
- 权限管理：若依自带权限系统

整体流程：

```
模拟数据任务
    ↓
生成雷暴仪实时数据
    ↓
Java计算告警等级
    ↓
保存MySQL
    ↓
WebSocket推送前端
    ↓
监控展板实时刷新
```

---

## 三、第一版菜单

六个一级菜单：

```
雷暴监测预警
├─ 综合监控
├─ 实时监测
├─ 告警中心
├─ 历史数据
├─ 设备状态
└─ 系统配置
```

对应前端目录：

```
ruoyi-ui/src/views/thunder
├─ dashboard
├─ realtime
├─ alarm
├─ history
├─ device
└─ config
```

> 现有站点/设备/事件/规则等 CRUD 页面收拢到"系统配置 → 基础管理"管理员子菜单，不作为普通一级菜单，不删除文件。

---

## 四、综合监控页面

访问地址：`/thunder/dashboard`。系统登录后的默认首页（最终联调阶段切换），第一版最重要的页面。

### 1. 顶部指标卡

显示六个指标：

- 当前告警等级
- 最近雷电距离
- 最近雷电方位
- 近10分钟雷电次数
- 距上次雷电时间
- 系统运行状态

示例：

```
当前告警：橙色警告
最近距离：8.6 km
最近方位：西北
近10分钟：18次
上次雷电：32秒前
系统状态：运行正常
```

> 顶部"当前告警等级"取 `activeAlarmLevel`；态势图实时着色用 `currentObservedLevel`。数据缺失或过期时 `currentObservedLevel` 返回 `UNKNOWN`。

### 2. 左侧实时设备信息

显示唯一一台雷暴仪：

| 字段 | 示例 |
| --- | --- |
| 设备名称 | 机场雷暴仪01 |
| 设备编号 | TH001 |
| 运行状态 | 正常 |
| 通信状态 | 在线 |
| 当前电场值 | 12.6 kV/m |
| 电场变化率 | 2.4 kV/m/min |
| 当前雷电频次 | 3次/min |
| 最后通信时间 | 13:42:18 |
| 最后数据时间 | 13:42:17 |

### 3. 中间机场态势图

第一版不用真实地图，使用机场 SVG 平面示意图。

示意图需要包含：

- 跑道；
- 滑行道；
- 航站楼；
- 停机坪；
- 塔台；
- 雷暴仪位置；
- 机场核心保护区。

地图上叠加：

- 雷暴仪图标；
- 最新雷电点；
- 历史雷电点；
- 雷暴移动方向；
- 红、橙、黄、蓝四级预警圈；
- 当前受影响区域。

默认展示半径：

| 范围 | 颜色 |
| --- | --- |
| 0～5 km | 红色危险区 |
| 5～10 km | 橙色警告区 |
| 10～20 km | 黄色关注区 |
| 20～30 km | 蓝色监视区 |
| 30 km 外 | 正常 |

**这些参数必须从数据库（thunder_alert_rule）读取，不能写死在前端。**

### 4. 右侧当前告警

存在告警时显示：

- 告警等级：红色危险
- 触发原因：5 km范围内检测到雷电
- 最近距离：4.2 km
- 雷电方位：西北
- 影响区域：北侧跑道、停机坪
- 开始时间：13:21:32
- 持续时间：13分04秒
- 确认状态：未确认
- 操作按钮：确认告警 / 填写处置 / 查看详情

没有告警时显示：

```
当前无雷暴告警
机场区域处于安全状态
```

### 5. 底部趋势区域

分成三块：

**电场趋势**

展示最近60分钟：电场强度、电场变化率、告警阈值线。

**雷电距离趋势**

展示最近雷电距离如何变化，从而判断雷暴是在接近还是远离机场：

```
18 km → 14 km → 9 km → 6 km
```

**最新事件列表**

| 字段 | 说明 |
| --- | --- |
| 事件时间 | 雷电发生时间 |
| 雷电类型 | 云闪、地闪 |
| 距离 | 距机场或设备距离 |
| 方位 | 东、西、南、北等 |
| 强度 | 模拟强度 |
| 告警等级 | 蓝、黄、橙、红 |

---

## 五、实时监测页面

访问地址：`/thunder/realtime`，用于查看更详细的实时数据。

### 1. 当前数据

- 设备状态
- 当前电场值
- 电场变化率
- 雷电频次
- 最近雷电距离
- 最近雷电方位
- 最近事件时间

### 2. 实时电场曲线

每次收到 WebSocket 数据后追加一个点。要求：

- 默认显示最近60分钟；
- 支持切换10分钟、30分钟、60分钟；
- 显示黄色、橙色、红色阈值线；
- 鼠标悬停显示时间和值。

### 3. 实时雷电事件流

新事件到达后自动插入表格第一行。

字段：时间、距离、方位、雷电类型、信号强度、告警等级。

### 4. 连接状态

页面必须明显显示：

- WebSocket已连接
- WebSocket连接中
- WebSocket已断开

断开后自动尝试重连。

---

## 六、告警中心

访问地址：`/thunder/alarm`，分为三个页签：当前告警、历史告警、告警处置。

### 1. 当前告警

只显示尚未解除的告警。

字段：

- 告警编号（alertCode）
- 告警等级
- 触发时间
- 触发原因（映射 alarm_content）
- 最近雷电距离
- 最近雷电方位
- 持续时间
- 确认状态
- 处置状态

操作：查看、确认、填写处置。

### 2. 告警确认

点击"确认告警"后记录：确认人员、确认时间、确认备注。

状态变化：未确认（ACTIVE）→ 已确认（ACKNOWLEDGED）。

### 3. 告警处置

处置内容可以使用复选项：

- 通知机场值班人员
- 暂停室外作业
- 暂停停机坪作业
- 启动声光报警
- 通知相关负责人
- 持续观察
- 其他

同时允许填写补充说明。

状态变化：已确认 → 处置中 → 已完成。

### 4. 告警解除

第一版以自动解除为主：

```
危险范围内连续 N 分钟（sys_config.thunder.alert.releaseWaitMinutes，默认 15）没有新的雷电事件
    ↓
告警自动解除
```

解除等待时间必须可配置（唯一来源 `sys_config.thunder.alert.releaseWaitMinutes`，不存于规则表）。

保存：解除时间（复用 clear_time）、解除方式（release_type）、告警持续时间。

解除方式：

| 枚举 | 说明 |
| --- | --- |
| AUTO | 自动解除 |
| MANUAL | 人工解除 |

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

### 5. 历史告警

支持按照以下条件查询：

- 时间范围
- 告警等级
- 确认状态
- 处置状态
- 解除方式

---

## 七、历史数据页面

访问地址：`/thunder/history`

### 1. 雷电事件查询

查询条件：

- 开始时间
- 结束时间
- 雷电类型
- 告警等级
- 最小距离
- 最大距离
- 方位

功能：查询、重置、导出Excel、查看详情。

### 2. 历史趋势

选择时间范围后展示：

- 电场趋势；
- 雷电次数趋势；
- 最近距离趋势；
- 各告警等级数量。

### 3. 第一版暂不做地图回放

地图回放可以放到第二版。第一版只需要：事件列表 + 趋势曲线 + 数据导出。

---

## 八、设备状态页面

访问地址：`/thunder/device`

第一版只有一台设备，不需要做复杂设备列表。

### 设备基本信息

- 设备编号
- 设备名称
- 设备型号
- 安装位置
- 设备角色
- 通信协议
- IP地址
- 端口
- 经度
- 纬度
- 启用状态

设备角色第一版固定为 `PRIMARY`，但数据库字段要保留，未来可以使用：

| 枚举 | 说明 |
| --- | --- |
| PRIMARY | 主设备 |
| STANDBY | 备用设备 |
| AUXILIARY | 辅助设备 |

### 实时运行状态

- 在线状态
- 运行状态
- 最后通信时间
- 最后数据时间
- 连续运行时长
- 数据接收次数
- 通信异常次数

### 设备日志

记录：

- 设备上线
- 设备离线
- 通信中断
- 通信恢复
- 模拟器启动
- 模拟器停止
- 参数修改
- 设备故障
- 故障恢复

---

## 九、系统配置页面

访问地址：`/thunder/config`

### 1. 告警距离规则

默认值（存于 thunder_alert_rule，配置页只允许编辑 maxDistance，minDistance 只读推导）：

| 等级 | 最小距离 | 最大距离 |
| --- | --- | --- |
| 红色 | 0 km | 5 km |
| 橙色 | 5 km | 10 km |
| 黄色 | 10 km | 20 km |
| 蓝色 | 20 km | 30 km |

### 2. 告警解除规则

无新雷电等待时间：15分钟（`sys_config.thunder.alert.releaseWaitMinutes`，独立配置项）。

### 3. 设备离线规则

- 连续60秒未收到数据：通信异常（`sys_config.thunder.device.commErrorSeconds`）
- 连续120秒未收到数据：设备离线（`sys_config.thunder.device.offlineSeconds`）

### 4. 模拟器参数

方便开发测试：

- 模拟器是否开启
- 数据生成间隔
- 模拟器模式（NORMAL/APPROACHING/LEAVING/DEVICE_FAULT）
- 最小雷电距离
- 最大雷电距离
- 雷电事件概率
- 设备故障概率
- 是否自动制造告警

建议页面增加按钮：

- 启动模拟
- 停止模拟
- 生成一次雷电
- 生成红色告警
- 模拟设备离线
- 恢复设备在线

这几个按钮非常适合 Demo 演示和调试。

---

## 十、告警等级判断规则

第一版主要按照最近雷电距离判断（阈值从 thunder_alert_rule 读取）：

```java
if (distance <= 5) {
    level = RED;
} else if (distance <= 10) {
    level = ORANGE;
} else if (distance <= 20) {
    level = YELLOW;
} else if (distance <= 30) {
    level = BLUE;
} else {
    level = NORMAL;
}
```

### 1. 数据库存储等级与实时展示状态分离

`thunder_alert.alarm_level` 只允许保存实际雷暴告警等级：

| alarm_level | 等级 |
| --- | --- |
| 1 | BLUE |
| 2 | YELLOW |
| 3 | ORANGE |
| 4 | RED |

实时展示字段 `currentObservedLevel` 使用独立枚举：`UNKNOWN / NORMAL / BLUE / YELLOW / ORANGE / RED`。`UNKNOWN` 和 `NORMAL` 都不得写入 `thunder_alert.alarm_level`。

`activeAlarmLevel` 约定：无活动告警时固定返回 `NORMAL`；有活动告警时返回 `BLUE / YELLOW / ORANGE / RED`；不返回 `null`，也不返回 `UNKNOWN`。

### 2. 数据过期条件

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

注意：

- 距离参数从数据库读取；
- 不要直接在代码中写死；
- 活动告警等级只能升级到更严重等级，不自动降级；
- 雷电远离后不要马上解除；
- 必须满足无雷电等待时间后再解除；
- 无数据或数据过期时 `currentObservedLevel` 返回 `UNKNOWN`，不得视为 `NORMAL`，且不得触发雷暴告警。

---

## 十一、数据库表

第一版业务表以现有项目实际结构为基线，统一命名如下：

| 业务概念 | 实际表名 | 状态 |
| --- | --- | --- |
| 机场 | thunder_airport | 新增 |
| 监测站 | thunder_station | 现有，加列 |
| 设备 | thunder_device | 现有，加列 |
| 观测/实时数据 | thunder_observation | 现有，加列（原需求"thunder_realtime"统一到此表） |
| 雷电事件 | thunder_lightning_event | 现有，复用（原需求"thunder_event"统一到此表） |
| 告警 | thunder_alert | 现有，加列（原需求"thunder_alarm"统一到此表） |
| 告警规则 | thunder_alert_rule | 现有，复用（原需求"thunder_alarm_rule"统一到此表） |
| 设备日志 | thunder_device_log | 新增 |
| 告警状态变化日志 | thunder_alert_log | 新增 |

### 1. 机场信息表 `thunder_airport`（新增）

- airport_id（PK 自增）
- airport_code（UNIQUE）
- airport_name
- longitude / latitude
- address
- status
- remark / create_by / create_time / update_by / update_time

> 第一版不设 safe_radius；蓝/黄/橙/红告警距离统一由 thunder_alert_rule 管理。

### 2. 监测站表 `thunder_station`（现有，加列）

现有列复用：station_id、station_code、station_name、longitude、latitude、address、status 等。

新增列：

- airport_id（BIGINT NULL，所属机场）

### 3. 设备表 `thunder_device`（现有，加列）

现有列复用：device_id、device_code、device_name、station_id、device_type、device_model、device_ip、device_port、online_status、running_status、last_heartbeat_time、last_data_time、software_version、status 等。

新增列：

- device_role（VARCHAR(16) DEFAULT 'PRIMARY'，PRIMARY/STANDBY/AUXILIARY）
- protocol_type（VARCHAR(32) DEFAULT 'SIMULATED'）
- receive_count（BIGINT DEFAULT 0）
- communication_error_count（INT DEFAULT 0）

> 不新增 is_enabled：现有 status（'0'启用/'1'停用）已表达启停。status 只表示启用/停用；在线/离线/通信丢失/故障属于运行状态，由 online_status + running_status 表达。

### 4. 观测数据表 `thunder_observation`（现有，加列）

现有列复用：observation_id、station_id、device_id、electric_field、strike_count_1min、nearest_distance、thunder_level、simulation_state、collect_time 等。

新增列：

- field_change_rate（DECIMAL(10,2)，电场变化率，内部单位 V/m/s）
- nearest_direction（VARCHAR(16)，最近雷电方位）

> 观测数据不要无限增长。Redis 保存最新一条；MySQL 由数据治理定时保存采样趋势（沿用 ThunderDataGovernanceService）。

### 5. 雷电事件表 `thunder_lightning_event`（现有，复用）

现有列：event_id、event_code、station_id、device_id、event_time、distance_km、distance_range、direction、lightning_type、polarity、amplitude、strike_latitude、strike_longitude、quality_level 等。

> 前端字段 distance/directionAngle/intensity 由 VO 映射：distance←distance_km，directionAngle←direction，intensity←amplitude。

### 6. 告警表 `thunder_alert`（现有，加列）

现有列复用：

- alert_id（PK）
- alert_code（= 需求"告警编号"，不新增 alarm_no）
- station_id / device_id / rule_id
- alarm_level（物理表只保存 1=BLUE、2=YELLOW、3=ORANGE、4=RED）
- alarm_type / alarm_content（= 需求"触发原因"，通过 VO 映射 triggerReason，不新增 trigger_reason）
- alert_status（ACTIVE/ACKNOWLEDGED/CLEARED，= 需求"解除状态"，不新增 release_status）
- first_event_time / active_time / last_event_time
- acknowledge_time / acknowledge_user（确认人/时间）
- clear_time（= 需求"解除时间"，不新增 release_time）
- handle_remark（处置/解除备注）
- lock_version / rule_version / rule_snapshot_json / evidence_json

> `thunder_alert` 物理表不存在 `level_name`、`level_color`，不得新增这两个字段。接口中的 `levelName`、`levelColor` 通过查询时关联 `thunder_alert_rule` 返回，或由 Service / VO 根据 `alarm_level` 映射生成。

新增列：

- latest_distance（DECIMAL(8,2)，最近雷电距离）
- latest_direction（VARCHAR(16)，最近雷电方位）
- dispose_status（VARCHAR(24) DEFAULT 'PENDING'，PENDING/IN_PROGRESS/COMPLETED）
- dispose_content（VARCHAR(500)，处置内容）
- dispose_user_name（VARCHAR(64)）
- dispose_time（DATETIME）
- release_type（VARCHAR(16)，AUTO/MANUAL 解除方式）

**字段复用映射表：**

| 需求字段 | 实际字段 | 处理 |
| --- | --- | --- |
| alarmNo / alarmCode | alert_code | 复用 |
| triggerReason | alarm_content | VO 映射，不新增 |
| releaseStatus | alert_status | 复用 |
| releaseTime | clear_time | 复用 |
| releaseType | release_type | 新增 |
| confirmStatus | alert_status=ACKNOWLEDGED | 复用 |
| confirmUser / confirmTime | acknowledge_user / acknowledge_time | 复用 |

### 7. 告警规则表 `thunder_alert_rule`（现有，复用）

现有列：rule_id、rule_name、alarm_level、inner_distance、outer_distance、strike_count_threshold、statistics_window_seconds、electric_field_threshold、electric_field_rate_threshold、all_clear_minutes、enabled、level_name、level_color、sort_order 等。

> V1 该表只管理距离阈值。minDistance/maxDistance 由 inner_distance/outer_distance 转换（VO 层）；解除等待时间不存此表，统一读 sys_config。

### 8. 设备日志表 `thunder_device_log`（新增）

- log_id（PK）
- device_id（INDEX）
- log_type（ONLINE/OFFLINE/COMMUNICATION_LOST/COMMUNICATION_RECOVERED/SIM_START/SIM_STOP/PARAM_CHANGE/DEVICE_FAULT/FAULT_RECOVER）
- log_level（INFO/WARN/ERROR）
- log_content
- event_time
- create_time

### 9. 告警状态变化日志表 `thunder_alert_log`（新增）

- log_id（PK）
- alert_id（INDEX）
- device_id
- action（NEW/ESCALATE/ACKNOWLEDGE/DISPOSE/CLEAR/RELEASE；CLEAR=自动解除，RELEASE=人工解除）
- from_level / to_level / alarm_level
- content
- operator
- create_time

---

## 十二、后端接口

统一前缀：`/thunder`

### 综合监控

```
GET /thunder/dashboard/summary
```

返回：

```json
{
  "currentObservedLevel": "ORANGE",
  "activeAlarmLevel": "ORANGE",
  "nearestDistance": 8.6,
  "nearestDirection": "西北",
  "lightningCount10Min": 18,
  "secondsSinceLastEvent": 32,
  "systemStatus": "NORMAL",
  "airportName": "示范机场",
  "stationName": "机场雷暴监测站01",
  "deviceName": "机场雷暴仪01"
}
```

`currentObservedLevel` 使用独立展示枚举；`activeAlarmLevel` 无活动告警时必须返回 `NORMAL`，不得返回 `null` 或 `UNKNOWN`。

```
GET /thunder/dashboard/trend
```

参数：`minutes=60`

### 实时数据

```
GET /thunder/realtime/latest?deviceId=1
GET /thunder/realtime/trend?deviceId=1&minutes=60
```

`GET /thunder/realtime/latest` 关键等级字段示例：

```json
{
  "currentObservedLevel": "NORMAL",
  "activeAlarmLevel": "NORMAL",
  "lastDataTime": "2026-08-05 13:42:17",
  "onlineStatus": "ONLINE",
  "runningStatus": "NORMAL"
}
```

数据缺失或过期时 `currentObservedLevel` 返回 `UNKNOWN`；无活动告警时 `activeAlarmLevel` 仍固定返回 `NORMAL`。

### 雷电事件

```
GET  /thunder/event/list
GET  /thunder/event/{eventId}
POST /thunder/event/export
```

### 告警

```
GET  /thunder/alarm/current
GET  /thunder/alarm/list
GET  /thunder/alarm/{alertId}
POST /thunder/alarm/{alertId}/confirm
POST /thunder/alarm/{alertId}/dispose
POST /thunder/alarm/{alertId}/release
GET  /thunder/alarm/{alertId}/logs
```

告警接口可以返回 `levelName`、`levelColor`，但二者必须来自查询关联 `thunder_alert_rule`，或由 Service / VO 根据 `alarmLevel` 映射生成；不得把它们作为 `thunder_alert` 物理字段读写。

### 设备

```
GET  /thunder/device/list
GET  /thunder/device/{deviceId}
PUT  /thunder/device
GET  /thunder/device/{deviceId}/status
GET  /thunder/device/{deviceId}/logs
```

### 告警规则

```
GET /thunder/rule/list
PUT /thunder/rule
```

### 机场

```
GET    /thunder/airport/list
GET    /thunder/airport/{airportId}
POST   /thunder/airport
PUT    /thunder/airport
DELETE /thunder/airport/{airportId}
```

### 系统配置

```
GET /thunder/config/simulator
PUT /thunder/config/simulator
GET /thunder/config/device-offline
PUT /thunder/config/device-offline
GET /thunder/config/alert-release
PUT /thunder/config/alert-release
```

### 模拟器

```
POST /thunder/simulator/start
POST /thunder/simulator/stop
POST /thunder/simulator/lightning
POST /thunder/simulator/red-alarm
POST /thunder/simulator/offline
POST /thunder/simulator/online
GET  /thunder/simulator/status
```

---

## 十三、WebSocket 要求

连接地址：`/websocket/thunder/realtime`（前端、后端、文档、测试地址完全一致；保留旧端点 `/websocket/thunder/monitor` 不受影响）。

消息统一带 deviceId，即使第一版只有一台设备。

### 实时状态消息

```json
{
  "messageType": "REALTIME",
  "deviceId": 1,
  "deviceCode": "TH001",
  "timestamp": "2026-08-05 13:42:18",
  "data": {
    "electricField": 12.6,
    "fieldChangeRate": 2.4,
    "lightningFrequency": 3,
    "nearestDistance": 8.6,
    "nearestDirection": "西北",
    "currentObservedLevel": "ORANGE",
    "activeAlarmLevel": "ORANGE"
  }
}
```

`REALTIME` 消息中的 `currentObservedLevel` 允许 `UNKNOWN / NORMAL / BLUE / YELLOW / ORANGE / RED`；`activeAlarmLevel` 只允许 `NORMAL / BLUE / YELLOW / ORANGE / RED`，无活动告警时固定为 `NORMAL`。

### 雷电事件消息

```json
{
  "messageType": "LIGHTNING_EVENT",
  "deviceId": 1,
  "timestamp": "2026-08-05 13:42:21",
  "data": {
    "eventId": 10001,
    "distance": 4.2,
    "direction": "西北",
    "directionAngle": 315,
    "lightningType": "GROUND",
    "intensity": 78,
    "alarmLevel": "RED"
  }
}
```

### 告警消息

```json
{
  "messageType": "ALARM",
  "deviceId": 1,
  "timestamp": "2026-08-05 13:42:22",
  "data": {
    "alertId": 5001,
    "alertCode": "ALT...",
    "alarmLevel": "RED",
    "alarmStatus": "ACTIVE",
    "triggerReason": "5公里危险区域内检测到雷电"
  }
}
```

> triggerReason 由后端从 thunder_alert.alarm_content 映射。

### 设备状态消息

```json
{
  "messageType": "DEVICE_STATUS",
  "deviceId": 1,
  "timestamp": "2026-08-05 13:42:30",
  "data": {
    "onlineStatus": "OFFLINE",
    "runningStatus": "COMMUNICATION_LOST",
    "message": "连续120秒未接收到设备数据"
  }
}
```

---

## 十四、后端代码结构

雷暴业务放在现有模块：实体/Mapper/Service 在 ruoyi-system；Controller/WebSocket 在 ruoyi-admin。不新建独立 Maven 模块。

```
ruoyi-system/src/main/java/com/ruoyi/system
├─ domain
│  ├─ ThunderAirport（新增）
│  ├─ ThunderStation（现有，加 airportId）
│  ├─ ThunderDevice（现有，加 deviceRole 等）
│  ├─ ThunderObservation（现有，加 fieldChangeRate/nearestDirection）
│  ├─ ThunderLightningEvent（现有）
│  ├─ ThunderAlert（现有，加 latestDistance/latestDirection/dispose*/releaseType）
│  ├─ ThunderAlertRule（现有）
│  ├─ ThunderDeviceLog（新增）
│  ├─ ThunderAlertLog（新增）
│  ├─ vo（ThunderDashboardSummaryVO / ThunderRealtimeLatestVO / ThunderAlertRuleVO）
│  └─ dto（ThunderAlertDisposeRequest / ThunderAlertReleaseRequest / ThunderRealtimeWsMessage）
├─ mapper（ThunderAirportMapper / ThunderDeviceLogMapper / ThunderAlertLogMapper 新增；其余复用）
├─ service / service.impl
├─ service.evaluation（ThunderRuleEngine 等复用）
└─ service.validation

ruoyi-admin/src/main/java/com/ruoyi/web
├─ controller.thunder（ThunderDashboardController / ThunderRealtimeController / ThunderAirportController / ThunderConfigController 新增；其余复用）
└─ websocket.thunder（ThunderRealtimeWebSocketConfig / ThunderRealtimeWebSocketHandler 新增；旧监控端点复用）
```

`ThunderAlert` 实体只把 `alarmLevel` 映射到 `thunder_alert.alarm_level`。`levelName`、`levelColor` 若保留在查询对象中，只能作为关联查询或非持久化返回字段；不得映射为 `thunder_alert.level_name` 或 `thunder_alert.level_color`。Dashboard、Realtime DTO/VO 使用独立的 `currentObservedLevel` 与 `activeAlarmLevel` 字段。

职责：

| 目录 | 职责 |
| --- | --- |
| controller | 接收前端请求 |
| service | 处理业务逻辑 |
| mapper | 访问数据库 |
| websocket | 推送实时数据 |
| simulator | 生成模拟雷暴数据 |
| task | 设备离线检测、告警解除检测 |
| enums | 告警等级、设备状态等枚举 |
| dto | 前端专用返回对象 |

### 前端类型与字段约定

- `CurrentObservedLevel = UNKNOWN | NORMAL | BLUE | YELLOW | ORANGE | RED`；
- `ActiveAlarmLevel = NORMAL | BLUE | YELLOW | ORANGE | RED`，不得为 `null` 或 `UNKNOWN`；
- 告警对象的 `alarmLevel` 只表示 1～4 级实际告警；
- 告警对象的 `levelName`、`levelColor` 是后端关联 `thunder_alert_rule` 或 Service / VO 映射后的返回值，不是 `thunder_alert` 物理字段；
- 前端不得把 `UNKNOWN` 或 `NORMAL` 作为告警等级提交或写入告警对象。

---

## 十五、模拟数据逻辑

第一版模拟器每 `thunder.simulator.intervalSeconds`（默认 2 秒，动态可配）生成一次实时状态。雷电事件按概率（默认 0.2）生成。

模拟过程应有连续性，不要完全随机跳动。

例如雷暴接近过程：

```
25 km → 22 km → 18 km → 14 km → 9 km → 6 km → 4 km
```

然后逐渐远离：

```
5 km → 8 km → 12 km → 18 km → 24 km
```

这样监控展板和告警升级过程更真实。

模拟器模式枚举统一：**NORMAL / APPROACHING / LEAVING / DEVICE_FAULT**（Java、sys_config、前端、WebSocket 全一致）。

---

## 十六、第一版不做的功能

明确排除以下内容，避免开发范围失控：

- 不接真实设备协议
- 不做多个机场
- 不做多设备融合
- 不做主备自动切换
- 不做雷电事件去重
- 不做短信和电话
- 不做雷达回波
- 不做卫星云图
- 不做真实机场GIS
- 不做复杂雷暴轨迹预测
- 不做移动App
- 不做告警抑制期（强制解除后满足条件立即重建新告警）

这些全部放到第二版以后。

---

## 十七、推荐开发顺序

### 第一阶段：数据库 Schema、种子数据、回滚脚本、Java 实体、Mapper 和 Mapper XML

完成：`thunder_v1_schema.sql`、`thunder_v1_seed.sql`、`thunder_v1_rollback.sql`；`thunder_airport`、`thunder_device_log`、`thunder_alert_log` 建表；现有表幂等加列；Java 实体、Mapper 和 Mapper XML 新增或字段映射调整。

第一阶段不得包含：Controller、Service CRUD、机场上下文服务、WebSocket、模拟器、告警引擎、Vue 页面。

### 第二阶段：单条活动告警引擎

完成：

- 根据距离计算告警等级（取最高）
- 生成当前告警（单条，升级更新同一条）
- 并发保证（FOR UPDATE）
- 告警确认 / 处置 / 自动解除

### 第三阶段：基础 CRUD 和机场上下文

完成：airport/deviceLog/alertLog 基础 CRUD、`ThunderAirportContextService`、device status/logs。

### 第四阶段：模拟器扩展和 sys_config

完成：

- 模拟实时状态（含电场变化率、方位）
- 模拟雷电事件
- 模拟器模式（NORMAL/APPROACHING/LEAVING/DEVICE_FAULT）
- 模拟设备在线和离线（offline 只停生成，由健康检查转换状态）

### 第五阶段：告警中心接口和权限

完成：dispose/release/current/logs、人工解除后端校验、规则 VO。

### 第六阶段：Dashboard、Realtime 和 WebSocket

完成：

- 实时状态推送
- 雷电事件推送
- 告警推送
- 设备状态推送
- 断线重连

### 第七阶段：前端综合监控和实时监测

完成：

- 顶部指标
- 机场 SVG 示意图
- 雷电点
- 预警圈
- 当前告警
- 趋势图
- 实时事件表

### 第八阶段：前端告警、历史、设备和配置页面

完成：

- 历史事件查询
- 历史告警查询
- Excel导出
- 设备状态
- 设备日志
- 告警规则配置

### 第九阶段：菜单和端到端联调

完成：执行 `thunder_v1_menu.sql`、切换默认首页、完整业务链联调。菜单 SQL 仅在页面全部就绪后执行。

---

## 十八、第一版验收标准

做到下面这些，就可以认为第一版完成。

### 基础运行

- 若依前后端可以正常启动；
- MySQL和Redis连接正常；
- 登录后可以进入雷暴监控菜单；
- 页面没有明显报错。

### 实时监测

- 模拟器可以启动和停止；
- 页面按配置间隔刷新实时数据；
- 新雷电事件能通过 WebSocket 出现在页面；
- 电场曲线可以连续更新；
- 设备断线后页面能显示离线。

### 告警功能

- 雷电进入30 km范围产生蓝色状态；
- 进入20 km升级黄色；
- 进入10 km升级橙色；
- 进入5 km升级红色；
- 同一设备同一时刻只有一条活动雷暴告警；
- 升级始终作用于同一条告警；
- 活动告警只升不降；
- 值班员可以确认告警；
- 可以填写处置记录；
- 满足等待时间后能够自动解除；
- 普通用户人工解除七项条件任一不满足时，后端必须拒绝；
- 管理员强制解除必须记录原因、操作人和 RELEASE 日志；
- 管理员强制解除后，下一条危险数据仍满足规则时重新创建告警；
- 告警全过程能够在历史记录中查询。

### 等级与数据有效性

- `thunder_alert.alarm_level` 只接受 1～4，不接受 `UNKNOWN` 或 `NORMAL`；
- `lastDataTime` 为空时 `currentObservedLevel=UNKNOWN`；
- 数据年龄跨越 `commErrorSeconds`、`offlineSeconds` 边界时，等级和设备状态符合数据过期条件表；
- `UNKNOWN` 不触发雷暴告警，也不允许普通用户人工解除；
- 无活动告警时 `activeAlarmLevel=NORMAL`，不得返回 `null` 或 `UNKNOWN`；
- Dashboard、Realtime 接口和 WebSocket REALTIME 消息的两个等级字段语义一致。

### 历史数据

- 能查询雷电事件；
- 能查询历史告警；
- 能查看趋势图；
- 能导出Excel。

### 展板效果

- 机场平面图能正常显示；
- 雷暴仪位置固定显示；
- 雷电点能够动态出现；
- 预警圈颜色清晰；
- 当前告警醒目；
- 1920×1080全屏下布局正常。

### 第一版完整业务链

```
启动模拟器
    ↓
产生雷电事件
    ↓
计算距离告警（单条，只升不降）
    ↓
保存事件和告警
    ↓
WebSocket推送
    ↓
展板变色并弹出告警
    ↓
值班员确认和处置
    ↓
雷暴远离
    ↓
等待期结束（sys_config 配置）
    ↓
告警自动解除
    ↓
历史记录可查询
```
