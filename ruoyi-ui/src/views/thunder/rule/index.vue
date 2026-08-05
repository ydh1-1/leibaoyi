<template>
  <div class="app-container">
    <el-alert title="当前为模拟数据，不作为实际安全决策依据；规则阈值仅为 Demo 默认值" type="warning" :closable="false" show-icon class="mb8" />
    <el-form :model="query" size="small" inline>
      <el-form-item label="规则名称"><el-input v-model="query.ruleName" clearable /></el-form-item>
      <el-form-item label="启用"><el-select v-model="query.enabled" clearable><el-option label="启用" value="1" /><el-option label="停用" value="0" /></el-select></el-form-item>
      <el-form-item><el-button type="primary" @click="search">查询</el-button></el-form-item>
    </el-form>
    <el-button type="primary" plain size="mini" icon="el-icon-plus" class="mb8" v-hasPermi="['thunder:rule:add']" @click="openAdd">新增</el-button>
    <el-table v-loading="loading" :data="rows">
      <el-table-column label="名称" prop="ruleName" />
      <el-table-column label="等级"><template slot-scope="{row}"><el-tag :color="row.levelColor" effect="dark">{{ row.levelName }} / {{ row.alarmLevel }}</el-tag></template></el-table-column>
      <el-table-column label="距离范围(km)" min-width="130"><template slot-scope="{row}">{{ row.innerDistance }} - {{ row.outerDistance }}</template></el-table-column>
      <el-table-column label="雷击次数阈值" prop="strikeCountThreshold" />
      <el-table-column label="统计窗口(秒)" prop="statisticsWindowSeconds" />
      <el-table-column label="电场阈值" prop="electricFieldThreshold" />
      <el-table-column label="解除等待(分)" prop="allClearMinutes" />
      <el-table-column label="启用"><template slot-scope="{row}"><el-tag :type="row.enabled==='1'?'success':'info'">{{ row.enabled==='1'?'是':'否' }}</el-tag></template></el-table-column>
      <el-table-column label="操作" width="90"><template slot-scope="{row}"><el-button type="text" v-hasPermi="['thunder:rule:edit']" @click="openEdit(row)">修改</el-button></template></el-table-column>
    </el-table>
    <pagination v-show="total>0" :total="total" :page.sync="query.pageNum" :limit.sync="query.pageSize" @pagination="load" />
    <el-dialog :title="form.ruleId?'修改规则':'新增规则'" :visible.sync="dialog" width="680px">
      <el-form ref="form" :model="form" :rules="rules" label-width="125px">
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="规则名称" prop="ruleName"><el-input v-model="form.ruleName" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="告警等级" prop="alarmLevel"><el-input-number v-model="form.alarmLevel" :min="1" :max="99" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="等级名称" prop="levelName"><el-input v-model="form.levelName" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="等级颜色"><el-color-picker v-model="form.levelColor" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="内圈距离"><el-input-number v-model="form.innerDistance" :min="0" :precision="2" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="外圈距离"><el-input-number v-model="form.outerDistance" :min="0" :precision="2" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="雷击次数阈值"><el-input-number v-model="form.strikeCountThreshold" :min="1" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="统计窗口秒数"><el-input-number v-model="form.statisticsWindowSeconds" :min="1" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="电场绝对值阈值"><el-input-number v-model="form.electricFieldThreshold" :min="0" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="解除等待分钟"><el-input-number v-model="form.allClearMinutes" :min="1" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="包含云闪"><el-switch v-model="form.includeCloudLightning" active-value="1" inactive-value="0" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="启用"><el-switch v-model="form.enabled" active-value="1" inactive-value="0" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" /></el-form-item>
      </el-form>
      <div slot="footer"><el-button @click="dialog=false">取消</el-button><el-button type="primary" @click="submit">确定</el-button></div>
    </el-dialog>
  </div>
</template>
<script>
import { listRule, getRule, addRule, updateRule } from '@/api/thunder/rule'
export default {
  name: 'ThunderRule',
  data: () => ({ loading: false, dialog: false, rows: [], total: 0, query: { pageNum: 1, pageSize: 10, ruleName: '', enabled: '' }, form: {}, rules: { ruleName: [{ required: true, message: '请输入规则名称', trigger: 'blur' }], alarmLevel: [{ required: true, message: '请输入等级', trigger: 'change' }], levelName: [{ required: true, message: '请输入等级名称', trigger: 'blur' }] } }),
  created() { this.load() },
  methods: {
    async load() { this.loading = true; try { const r = await listRule(this.query); this.rows = r.rows; this.total = r.total } finally { this.loading = false } },
    search() { this.query.pageNum = 1; this.load() },
    openAdd() { this.form = { ruleName: '', alarmLevel: 1, innerDistance: 0, outerDistance: 30, strikeCountThreshold: 1, statisticsWindowSeconds: 60, electricFieldThreshold: 2000, allClearMinutes: 1, includeCloudLightning: '1', enabled: '1', levelName: '提示', levelColor: '#409EFF', sortOrder: 1, remark: 'Demo可配置规则' }; this.dialog = true },
    async openEdit(row) { const r = await getRule(row.ruleId); this.form = r.data; this.dialog = true },
    submit() { this.$refs.form.validate(async valid => { if (!valid) return; this.form.ruleId ? await updateRule(this.form) : await addRule(this.form); this.$modal.msgSuccess('保存成功'); this.dialog = false; this.load() }) }
  }
}
</script>
