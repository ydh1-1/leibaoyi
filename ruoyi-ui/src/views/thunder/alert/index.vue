<template>
  <div class="app-container">
    <el-alert title="当前为模拟数据，不作为实际安全决策依据；人工确认不会直接解除危险" type="warning" :closable="false" show-icon class="mb8" />
    <el-form :model="query" size="small" inline>
      <el-form-item label="站点"><el-select v-model="query.stationId" clearable><el-option v-for="s in stations" :key="s.stationId" :label="s.stationName" :value="s.stationId" /></el-select></el-form-item>
      <el-form-item label="状态"><el-select v-model="query.alertStatus" clearable><el-option label="活动" value="ACTIVE" /><el-option label="已确认" value="ACKNOWLEDGED" /><el-option label="已解除" value="CLEARED" /></el-select></el-form-item>
      <el-form-item label="类型"><el-select v-model="query.alarmType" clearable><el-option v-for="x in types" :key="x" :label="x" :value="x" /></el-select></el-form-item>
      <el-form-item><el-button type="primary" @click="search">查询</el-button></el-form-item>
    </el-form>
    <el-table v-loading="loading" :data="rows">
      <el-table-column label="告警编码" prop="alertCode" min-width="190" />
      <el-table-column label="等级" width="80"><template slot-scope="{row}"><el-tag :color="row.levelColor" effect="dark">{{ row.levelName }}</el-tag></template></el-table-column>
      <el-table-column label="站点" prop="stationName" />
      <el-table-column label="告警类型" prop="alarmType" min-width="165" />
      <el-table-column label="告警内容" prop="alarmContent" min-width="260" show-overflow-tooltip />
      <el-table-column label="状态" prop="alertStatus" min-width="125" />
      <el-table-column label="首次事件" prop="firstEventTime" width="165" />
      <el-table-column label="最后事件" prop="lastEventTime" width="165" />
      <el-table-column label="持续(秒)" prop="durationSeconds" />
      <el-table-column label="确认人" prop="acknowledgeUser" />
      <el-table-column label="操作" width="90"><template slot-scope="{row}"><el-button v-if="row.alertStatus==='ACTIVE'" type="text" v-hasPermi="['thunder:alert:acknowledge']" @click="ack(row)">确认</el-button></template></el-table-column>
    </el-table>
    <pagination v-show="total>0" :total="total" :page.sync="query.pageNum" :limit.sync="query.pageSize" @pagination="load" />
  </div>
</template>
<script>
import { listAlert, acknowledgeAlert } from '@/api/thunder/alert'
import { listStation } from '@/api/thunder/station'
export default {
  name: 'ThunderAlert',
  data: () => ({ loading: false, rows: [], stations: [], total: 0, types: ['LIGHTNING_DISTANCE', 'LIGHTNING_FREQUENCY', 'HIGH_ELECTRIC_FIELD', 'DEVICE_OFFLINE', 'DEVICE_FAULT'], query: { pageNum: 1, pageSize: 10, stationId: undefined, alertStatus: '', alarmType: '' } }),
  created() { this.load(); listStation({ pageNum: 1, pageSize: 100 }).then(r => { this.stations = r.rows }) },
  methods: {
    async load() { this.loading = true; try { const r = await listAlert(this.query); this.rows = r.rows; this.total = r.total } finally { this.loading = false } },
    search() { this.query.pageNum = 1; this.load() },
    async ack(row) { const { value } = await this.$prompt('请输入确认备注', '确认告警', { inputValue: '已确认并持续关注' }); await acknowledgeAlert(row.alertId, { handleRemark: value }); this.$modal.msgSuccess('告警已确认，等待系统自动解除'); this.load() }
  }
}
</script>
