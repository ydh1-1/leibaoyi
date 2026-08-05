<template>
  <div class="app-container">
    <el-alert title="当前为模拟数据，不作为实际安全决策依据" type="warning" :closable="false" show-icon class="mb8" />
    <el-form ref="queryForm" :model="query" size="small" inline>
      <el-form-item label="站点编码"><el-input v-model="query.stationCode" clearable @keyup.enter.native="search" /></el-form-item>
      <el-form-item label="站点名称"><el-input v-model="query.stationName" clearable @keyup.enter.native="search" /></el-form-item>
      <el-form-item><el-button type="primary" icon="el-icon-search" @click="search">查询</el-button></el-form-item>
    </el-form>
    <el-row class="mb8">
      <el-button type="primary" plain size="mini" icon="el-icon-plus" v-hasPermi="['thunder:station:add']" @click="openAdd">新增</el-button>
    </el-row>
    <el-table v-loading="loading" :data="rows">
      <el-table-column label="编码" prop="stationCode" />
      <el-table-column label="站点名称" prop="stationName" />
      <el-table-column label="经度" prop="longitude" />
      <el-table-column label="纬度" prop="latitude" />
      <el-table-column label="地址" prop="address" show-overflow-tooltip />
      <el-table-column label="状态" width="90"><template slot-scope="{row}"><el-tag :type="row.status === '0' ? 'success' : 'info'">{{ row.status === '0' ? '正常' : '停用' }}</el-tag></template></el-table-column>
      <el-table-column label="操作" width="140">
        <template slot-scope="{row}">
          <el-button type="text" v-hasPermi="['thunder:station:edit']" @click="openEdit(row)">修改</el-button>
          <el-button type="text" class="delete-button" v-hasPermi="['thunder:station:remove']" @click="removeStation(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <pagination v-show="total>0" :total="total" :page.sync="query.pageNum" :limit.sync="query.pageSize" @pagination="load" />
    <el-dialog :title="form.stationId ? '修改监测站' : '新增监测站'" :visible.sync="dialog" width="560px">
      <el-form ref="form" :model="form" :rules="rules" label-width="95px">
        <el-form-item label="站点编码" prop="stationCode"><el-input v-model="form.stationCode" /></el-form-item>
        <el-form-item label="站点名称" prop="stationName"><el-input v-model="form.stationName" /></el-form-item>
        <el-form-item label="经纬度" required>
          <el-input-number v-model="form.longitude" :precision="6" :controls="false" placeholder="经度" />
          <el-input-number v-model="form.latitude" :precision="6" :controls="false" placeholder="纬度" />
        </el-form-item>
        <el-form-item label="地址"><el-input v-model="form.address" /></el-form-item>
        <el-form-item label="状态"><el-radio-group v-model="form.status"><el-radio label="0">正常</el-radio><el-radio label="1">停用</el-radio></el-radio-group></el-form-item>
        <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" /></el-form-item>
      </el-form>
      <div slot="footer"><el-button @click="dialog=false">取消</el-button><el-button type="primary" @click="submit">确定</el-button></div>
    </el-dialog>
  </div>
</template>
<script>
import { listStation, getStation, addStation, updateStation, deleteStation } from '@/api/thunder/station'
export default {
  name: 'ThunderStation',
  data: () => ({ loading: false, dialog: false, rows: [], total: 0, query: { pageNum: 1, pageSize: 10, stationCode: '', stationName: '' }, form: {}, rules: { stationCode: [{ required: true, message: '请输入站点编码', trigger: 'blur' }], stationName: [{ required: true, message: '请输入站点名称', trigger: 'blur' }] } }),
  created() { this.load() },
  methods: {
    async load() { this.loading = true; try { const r = await listStation(this.query); this.rows = r.rows; this.total = r.total } finally { this.loading = false } },
    search() { this.query.pageNum = 1; this.load() },
    openAdd() { this.form = { stationCode: '', stationName: '', longitude: 116.236, latitude: 40.218, address: '北京市昌平区', status: '0', remark: '' }; this.dialog = true },
    async openEdit(row) { const r = await getStation(row.stationId); this.form = r.data; this.dialog = true },
    async removeStation(row) {
      await this.$modal.confirm(`确认删除监测站“${row.stationName}”吗？有关联设备或历史数据时系统会拒绝删除。`)
      await deleteStation(row.stationId)
      this.$modal.msgSuccess('删除成功')
      if (this.rows.length === 1 && this.query.pageNum > 1) this.query.pageNum--
      this.load()
    },
    submit() { this.$refs.form.validate(async valid => { if (!valid) return; this.form.stationId ? await updateStation(this.form) : await addStation(this.form); this.$modal.msgSuccess('保存成功'); this.dialog = false; this.load() }) }
  }
}
</script>
<style scoped>
.delete-button { color: #f56c6c; }
</style>
