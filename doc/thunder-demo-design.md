# 雷暴监测预警 Demo：技术扫描与行为依据

## 项目扫描

- 项目：雷暴综合监控系统（基于 RuoYi-Vue 3.9.2 改造），前后端分离、多模块 Maven 工程。
- Java：17。
- Spring Boot：4.0.6。
- MyBatis：`mybatis-spring-boot-starter` 4.0.1，Mapper 接口位于 `ruoyi-system`，XML 通过
  `classpath*:mapper/**/*Mapper.xml` 加载，实体别名包为 `com.ruoyi.**.domain`。
- 后端分层：Controller 位于 `ruoyi-admin`；Domain、Mapper、Service、ServiceImpl 和 Mapper XML
  位于 `ruoyi-system`。
- 权限与响应：沿用 `@PreAuthorize("@ss.hasPermi(...)")`、`@Log`、`AjaxResult`、
  `TableDataInfo` 和 `BaseController.startPage()`。
- 前端：Vue 2.6.12、Element UI 2.15.14、ECharts 5.4.0。
- 地图能力：综合监控页使用 ECharts 加载北京昌平区行政区边界 GeoJSON（`ruoyi-ui/src/assets/map/changping.json`，
  随前端打包、离线可用），以真实地图为底图叠加站点、雷击点与距离圈。
- 数据源：MySQL，当前开发库为 `thunder`。

## 新增调用链

1. `ruoyi-ui/src/api/thunder/*` 调用 `/thunder/*`。
2. `ruoyi-admin` 中的 Thunder Controller 负责权限、参数、分页、操作日志和统一响应。
3. `ruoyi-system` 中的 Thunder Service/ServiceImpl 负责 CRUD、告警状态机和监控聚合。
4. ServiceImpl 调用 Mapper，Mapper XML 访问 `thunder_*` 业务表。
5. 模拟调度器按配置间隔调用模拟服务；模拟服务维护每台在线设备的有限状态并通过业务
   Service/Mapper 持久化观测、事件、心跳和告警。

## 模拟行为依据

本实现是演示数据生成器，不是气象预测模型，也不能用于安全决策。

- 状态按 `CLEAR → APPROACHING → ACTIVE → LEAVING → CLEAR` 演进，距离、电场绝对值与雷击
  频率使用带小幅噪声的连续变化，方向只做小步漂移，从而避免每个采样点完全独立。
- 地表电场仪能在首次雷击前反映云体电气化过程。Handel 等对肯尼迪航天中心/东部靶场的
  观测研究报告，地表电场仪网络对云体电气化的检出比首次闪电提前约 3.7–14.6 分钟。因此
  APPROACHING 阶段先提高电场绝对值、再提高雷击概率具有演示层面的物理合理性。
- 美国国家气象局说明，雷暴接近时雷击风险升高、雷暴离开时风险逐渐降低；其安全建议是在
  最后一次雷电/雷声后至少等待 30 分钟。本 Demo 将解除等待时间做成规则字段
  `all_clear_minutes`；初始化值为便于演示的短时间，界面始终声明不能用于实际安全决策。
- 用户指定的 30/20/10/5 km 分级仅作为可配置 Demo 默认值，不宣称为通用安全阈值。

## 资料来源

1. Handel, S. et al. (2022), *Surface Potential Gradients and NEXRAD Radar Reflectivities Before
   the Onset of Lightning at the KSC-ER*, Journal of Geophysical Research: Atmospheres.
   https://agupubs.onlinelibrary.wiley.com/doi/full/10.1029/2022JD036681
2. NOAA/National Weather Service, *Overview: Lightning Safety*.
   https://www.weather.gov/safety/lightning-safety-overview
3. NOAA/National Weather Service, *Lightning Safety and Outdoor Sports Activities*.
   https://www.weather.gov/safety/lightning-sports

## 适用边界

- 站点经纬度为北京昌平区内的真实位置（昌平城区/回龙观/沙河高教园），用于 ECharts 昌平区地图展示。
- 雷击幅值、电场强度、方向、极性和质量等级均为模拟值。
- 模拟器不接收真实硬件、雷达、卫星或网络气象数据。
- 页面必须显示“当前为模拟数据，不作为实际安全决策依据”。
