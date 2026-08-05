<template>
  <div class="app-container">
    <el-alert title="当前为模拟数据，不作为实际安全决策依据" type="warning" :closable="false" show-icon class="mb8" />
    <el-form :model="query" size="small" inline>
      <el-form-item label="站点"><el-select v-model="query.stationId" clearable><el-option v-for="s in stations" :key="s.stationId" :label="s.stationName" :value="s.stationId" /></el-select></el-form-item>
      <el-form-item label="雷击类型"><el-select v-model="query.lightningType" clearable><el-option label="云地闪" value="CLOUD_TO_GROUND" /><el-option label="云内闪" value="INTRA_CLOUD" /><el-option label="未知" value="UNKNOWN" /></el-select></el-form-item>
      <el-form-item label="时间"><el-date-picker v-model="dateRange" type="datetimerange" value-format="yyyy-MM-dd HH:mm:ss" range-separator="至" start-placeholder="开始" end-placeholder="结束" /></el-form-item>
      <el-form-item><el-button type="primary" @click="search">查询</el-button><el-button @click="reset">重置</el-button></el-form-item>
    </el-form>
    <el-table v-loading="loading" :data="rows">
      <el-table-column label="事件编码" prop="eventCode" min-width="190" />
      <el-table-column label="站点" prop="stationName" />
      <el-table-column label="设备" prop="deviceName" min-width="140" />
      <el-table-column label="发生时间" prop="eventTime" width="165" />
      <el-table-column label="距离(km)" prop="distanceKm" />
      <el-table-column label="距离区间" prop="distanceRange" min-width="135" />
      <el-table-column label="方向(°)" prop="direction" />
      <el-table-column label="类型" prop="lightningType" min-width="145" />
      <el-table-column label="极性" prop="polarity" />
      <el-table-column label="幅值(kA)" prop="amplitude" />
      <el-table-column label="质量" prop="qualityLevel" />
    </el-table>
    <pagination v-show="total>0" :total="total" :page.sync="query.pageNum" :limit.sync="query.pageSize" @pagination="load" />
  </div>
</template>
<script>
import { listEvent } from '@/api/thunder/event'
import { listStation } from '@/api/thunder/station'
export default {
  name: 'ThunderEvent',
  data: () => ({ loading: false, rows: [], stations: [], total: 0, dateRange: [], query: { pageNum: 1, pageSize: 10, stationId: undefined, lightningType: '' } }),
  created() { this.load(); listStation({ pageNum: 1, pageSize: 100 }).then(r => { this.stations = r.rows }) },
  methods: {
    async load() { this.loading = true; try { const params = { ...this.query, beginTime: this.dateRange && this.dateRange[0], endTime: this.dateRange && this.dateRange[1] }; const r = await listEvent(params); this.rows = r.rows; this.total = r.total } finally { this.loading = false } },
    search() { this.query.pageNum = 1; this.load() },
    reset() { this.dateRange = []; this.query = { pageNum: 1, pageSize: 10, stationId: undefined, lightningType: '' }; this.load() }
  }
}
</script>
