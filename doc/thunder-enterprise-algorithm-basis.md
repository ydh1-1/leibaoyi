# 企业级雷暴告警算法依据与采用决策

更新日期：2026-08-04

## 目标与边界

本文记录雷暴后端告警算法企业化改造前的资料来源、关键结论和采用决策。系统用于固定式雷暴监测预警，不把模拟数据或单一未经校准的传感器值当作安全决策真值。具体阈值必须通过目标场所、传感器型号、历史数据和风险要求标定。

## 标准与论文来源

1. GB/T 38121-2023《雷电防护 雷暴预警系统》，等同采用 IEC 62793:2020。标准覆盖探测仪/探测网、报警方法、安装维护和性能评估：
   https://std.samr.gov.cn/gb/search/gbDetailed?id=FC816D05006862EBE05397BE0A0AD5FA
2. IEC 62793:2020, *Thunderstorm warning systems - Protection against lightning*。标准强调告警时间线、预防措施和性能评估：
   https://webstore.iec.ch/en/publication/64935
3. Handel, S. C., Cummins, K. L., & Krider, E. P. (2022), *Surface Potential Gradients and NEXRAD Radar Reflectivities Before the Onset of Lightning at the KSC-ER*, JGR Atmospheres, DOI 10.1029/2022JD036681：
   https://agupubs.onlinelibrary.wiley.com/doi/full/10.1029/2022JD036681
4. Abreu, D. et al. (2010), *A performance assessment of the World Wide Lightning Location Network (WWLLN) via comparison with the Canadian Lightning Detection Network (CLDN)*, Atmospheric Measurement Techniques, DOI 10.5194/amt-3-1143-2010：
   https://amt.copernicus.org/articles/3/1143/2010/index.html
5. Schultz, C. J. et al. (2011), *Lightning and Severe Weather: A Comparison between Total and Cloud-to-Ground Lightning Trends*, Weather and Forecasting, DOI 10.1175/WAF-D-10-05026.1：
   https://doi.org/10.1175/WAF-D-10-05026.1
6. NOAA/National Weather Service, *Lightning Safety and Outdoor Sports Activities*。最后雷声后至少等待 30 分钟再恢复活动：
   https://www.weather.gov/safety/lightning-sports

## 关键结论

- Handel 等对 13 个孤立雷暴个例的研究显示，大范围地表电场仪网络对首次闪电的电气化检出可提前约 3.7–14.6 分钟；论文同时指出单个电场仪站点不能提供充分警告。
- 雷电定位网络的检测效率和定位精度随峰值电流、网络几何、时段和位置变化。Abreu 等的对比研究说明，不能把“未探测到事件”直接解释为“没有雷电活动”。
- 雷电频次变化可用于预警，但必须使用时间窗口、基线和性能数据验证，不能仅依据单点瞬时变化率。
- 告警解除与进入应使用不同条件。最后事件后的独立等待期可避免雷暴短暂静默造成过早解除。
- 企业级验收不能只验证示例是否触发，必须统计探测概率（POD）、漏警率、虚警率/有效告警率、提前时间和系统可用率。

## 采用的方法

1. **多判据并行保留**：距离、统计窗口雷击频次、电场绝对值和电场变化率分别形成证据，不把任一判据伪装成通用真值。
2. **先校验再判定**：过期、未来、重复、越界或低质量数据不得直接改变安全状态。
3. **时间窗口而非单点微分**：变化率使用上一有效样本或窗口首尾样本计算；先判定、后更新状态，修复当前把本次样本当作上次样本的问题。
4. **迟滞与连续确认**：触发和解除采用不同条件；生产阈值和连续样本数由场所回放数据标定。当前版本先实现可配置的最小连续触发/安全样本数，不硬编码论文个例阈值。
5. **独立安全解除等待**：保留 `all_clear_minutes`，生产默认值不得沿用演示的一分钟；最终值由用户安全方案和现场规范确定。
6. **证据快照与版本化**：告警保存完整规则 JSON、规则版本、触发类型、距离、频次、电场、变化率、质量等级和样本时间，确保事后可复算。
7. **性能回放**：使用带真值标签的历史数据集统计 POD、漏警、虚警、有效告警率、提前时间分布，并按设备、站点、季节和质量等级分层。

## 暂不采用的方法

- **不直接引入机器学习预测模型**：当前项目没有足够的现场标注数据、漂移监控和模型验证体系，机器学习会增加不可解释性，不能证明优于可配置规则。
- **不照搬 NASA/KSC 的具体电场阈值**：论文阈值依赖其传感器网络、地形、任务和运行规则，只用于证明电场网络具有提前量，不适合作为本项目通用生产阈值。
- **不把固定 30/20/10/5 km 当作标准强制等级**：这些值继续作为演示默认值；生产配置必须由目标区域、撤离时间、传感器误差和可接受风险确定。
- **不因短时无雷击立即解除**：定位网络存在漏探，解除还需等待期、电场恢复、数据质量和连续安全样本共同满足。

## 实现与验收要求

- 算法核心必须可在不连接数据库的条件下执行单元测试。
- 相同输入、规则版本和历史窗口必须产生相同判定结果。
- 服务重启或多实例切换不得改变尚未完成的告警状态。
- 任何阈值变更都必须产生新规则版本，并保留历史告警使用的版本。
- 未取得真实设备、采样频率、校准误差和场所安全要求前，只能完成机制实现，不能声明达到 GB/T 38121-2023 的性能符合性。
