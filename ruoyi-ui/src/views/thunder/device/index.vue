<template>
  <div class="app-container">
    <el-alert title="当前为模拟数据，不作为实际安全决策依据" type="warning" :closable="false" show-icon class="mb8" />
    <el-form :model="query" size="small" inline>
      <el-form-item label="设备编码"><el-input v-model="query.deviceCode" clearable @keyup.enter.native="search" /></el-form-item>
      <el-form-item label="设备类型"><el-select v-model="query.deviceType" clearable><el-option v-for="x in types" :key="x.value" :label="x.label" :value="x.value" /></el-select></el-form-item>
      <el-form-item><el-button type="primary" @click="search">查询</el-button></el-form-item>
    </el-form>
    <el-button type="primary" plain size="mini" icon="el-icon-plus" class="mb8" v-hasPermi="['thunder:device:add']" @click="openAdd">新增</el-button>
    <el-table v-loading="loading" :data="rows">
      <el-table-column label="编码" prop="deviceCode" />
      <el-table-column label="名称" prop="deviceName" min-width="150" />
      <el-table-column label="站点" prop="stationName" />
      <el-table-column label="类型" prop="deviceType" min-width="170" />
      <el-table-column label="在线"><template slot-scope="{row}"><el-tag :type="row.onlineStatus==='1'?'success':'danger'">{{ row.onlineStatus==='1'?'在线':'离线' }}</el-tag></template></el-table-column>
      <el-table-column label="运行状态" prop="runningStatus" min-width="150" />
      <el-table-column label="最后心跳" prop="lastHeartbeatTime" width="165" />
      <el-table-column label="操作" width="90"><template slot-scope="{row}"><el-button type="text" v-hasPermi="['thunder:device:edit']" @click="openEdit(row)">修改</el-button></template></el-table-column>
    </el-table>
    <pagination v-show="total>0" :total="total" :page.sync="query.pageNum" :limit.sync="query.pageSize" @pagination="load" />
    <el-dialog :title="form.deviceId?'修改设备':'新增设备'" :visible.sync="dialog" width="620px">
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="设备编码" prop="deviceCode"><el-input v-model="form.deviceCode" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="设备名称" prop="deviceName"><el-input v-model="form.deviceName" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="监测站" prop="stationId"><el-select v-model="form.stationId"><el-option v-for="s in stations" :key="s.stationId" :label="s.stationName" :value="s.stationId" /></el-select></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="设备类型" prop="deviceType"><el-select v-model="form.deviceType"><el-option v-for="x in types" :key="x.value" :label="x.label" :value="x.value" /></el-select></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="设备型号"><el-input v-model="form.deviceModel" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="IP"><el-input v-model="form.deviceIp" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="在线状态"><el-radio-group v-model="form.onlineStatus"><el-radio label="1">在线</el-radio><el-radio label="0">离线</el-radio></el-radio-group></el-form-item></el-col>
        </el-row>
      </el-form>
      <div slot="footer"><el-button @click="dialog=false">取消</el-button><el-button type="primary" @click="submit">确定</el-button></div>
    </el-dialog>
  </div>
</template>
<script>
import { listDevice, getDevice, addDevice, updateDevice } from '@/api/thunder/device'
import { listStation } from '@/api/thunder/station'
export default {
  name: 'ThunderDevice',
  data: () => ({ loading: false, dialog: false, rows: [], stations: [], total: 0, types: [{ value: 'LIGHTNING_DETECTOR', label: '闪电探测仪' }, { value: 'ELECTRIC_FIELD_MILL', label: '大气电场仪' }, { value: 'COMPOSITE', label: '组合式雷暴仪' }], runningStates: ['NORMAL', 'FAULT', 'COMMUNICATION_LOST'], query: { pageNum: 1, pageSize: 10, deviceCode: '', deviceType: '' }, form: {}, rules: { deviceCode: [{ required: true, message: '请输入设备编码', trigger: 'blur' }], deviceName: [{ required: true, message: '请输入设备名称', trigger: 'blur' }], stationId: [{ required: true, message: '请选择站点', trigger: 'change' }], deviceType: [{ required: true, message: '请选择类型', trigger: 'change' }] } }),
  created() { this.load(); listStation({ pageNum: 1, pageSize: 100 }).then(r => { this.stations = r.rows }) },
  methods: {
    async load() { this.loading = true; try { const r = await listDevice(this.query); this.rows = r.rows; this.total = r.total } finally { this.loading = false } },
    search() { this.query.pageNum = 1; this.load() },
    openAdd() { this.form = { deviceCode: '', deviceName: '', stationId: undefined, deviceType: 'COMPOSITE', deviceModel: 'DEMO-C100', deviceIp: '127.0.0.1', devicePort: 9100, onlineStatus: '1', runningStatus: 'NORMAL', softwareVersion: '1.0.0-demo', status: '0' }; this.dialog = true },
    async openEdit(row) { const r = await getDevice(row.deviceId); this.form = r.data; this.dialog = true },
    submit() { this.$refs.form.validate(async valid => { if (!valid) return; this.form.deviceId ? await updateDevice(this.form) : await addDevice(this.form); this.$modal.msgSuccess('保存成功'); this.dialog = false; this.load() }) }
  }
}
</script>
