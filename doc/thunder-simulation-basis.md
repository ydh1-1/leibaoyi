# 雷暴模拟器数据与行为依据

更新日期：2026-08-01

## 用途与边界

本模拟器只用于界面、告警流程和设备联调演示，不是气象预报模型，也不得用于实际安全决策。雷暴生命周期在演示环境中经过时间压缩；闪电频率和空间分布仅用于获得接近监测系统的视觉观感。

## 数据来源

1. Montanyà et al. (2007), *A study of the total lightning activity in two hailstorms*：文献汇总的强雷暴云地闪峰值约为 1–22 次/分钟，个例峰值为 14 和 17 次/分钟。DOI: https://doi.org/10.1029/2006JD007203
2. Abreu et al. (2010), *A performance assessment of the World Wide Lightning Location Network*：不同定位网络的检测效率会受峰值电流、网络结构和时间影响，并非所有真实闪电都会形成定位事件。DOI: https://doi.org/10.5194/amt-3-1143-2010
3. NASA LIS/OTD High Resolution Full Climatology：长期闪电活动具有明显的空间、季节和昼夜差异，不能用持续固定高频率表示。数据集：https://data.nasa.gov/dataset/lis-otd-0-5-degree-high-resolution-full-climatology-hrfc-v2-3-2015-15cdf
4. Albrecht et al. (2011), *Electrification of precipitating systems over the Amazon*：雷暴活动应按生命周期观察，持续时间可超过 30 分钟，并具有发展、活跃和衰减阶段。DOI: https://doi.org/10.1029/2010JD014756

## 演示参数与采用理由

模拟轮询间隔为 2 秒，每分钟约 30 次采样。每分钟期望事件数约等于 `30 × 单轮概率`。

| 阶段 | 单轮概率 | 期望检测事件 | 行为 |
|---|---:|---:|---|
| 晴空/静默 | 0 | 0 次/分钟 | 不生成雷击，仅保留低幅电场变化 |
| 雷暴接近 | 0.02–0.12 | 0.6–3.6 次/分钟 | 随雷暴靠近逐渐增多 |
| 雷暴活跃 | 0.22 | 约 6.6 次/分钟 | 低于多数严重雷暴峰值上限，适合持续演示 |
| 雷暴离开 | 0.10–0.01 | 3–0.3 次/分钟 | 随雷暴远离逐步减少 |

空间位置不再沿一条直线密集排列。模拟器维护一个移动的雷暴单体中心，每次事件在中心周围 3–4.5 km 范围内随机成簇分布，多数事件靠近单体中心，少量落在外围。

前端态势图只显示最近 10 分钟、最多 45 个事件；最新事件使用黄色闪电标记，历史事件使用逐渐淡出的橙色点。此限制只影响显示，不删除数据库历史事件。
