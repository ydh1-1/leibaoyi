<template>
  <div class="thunder-monitor">
    <el-alert
      class="disclaimer"
      title="当前为模拟数据，不作为实际安全决策依据"
      type="warning"
      :closable="false"
      show-icon
    />
    <section class="status-bar">
      <div>
        <h2>雷暴监测预警系统 Demo</h2>
        <span class="clock">{{ currentTime }}</span>
        <span class="connection-status" :class="{ connected: socketConnected }">
          {{ socketConnected ? 'WebSocket 实时推送' : 'HTTP 轮询兜底' }}
        </span>
      </div>
      <div class="metrics">
        <div><b>{{ overview.onlineCount || 0 }}</b><span>在线设备</span></div>
        <div><b>{{ overview.activeAlertCount || 0 }}</b><span>活动告警</span></div>
        <div><b :style="{ color: levelColor(overview.highestAlarmLevel) }">{{ levelName(overview.highestAlarmLevel) }}</b><span>最高等级</span></div>
      </div>
      <div class="simulation-actions" v-hasRole="['admin']">
        <el-button size="mini" @click="control('start')">启动</el-button>
        <el-button size="mini" @click="control('pause')">暂停</el-button>
        <el-button size="mini" @click="control('reset')">重置状态</el-button>
        <el-button size="mini" type="danger" @click="control('force-danger')">快速危险态</el-button>
      </div>
    </section>

    <section class="main-grid">
      <div class="panel situation-panel">
        <div class="panel-title situation-title">
          <span>最近 10 分钟雷暴态势</span>
          <el-select v-model="selectedStationId" size="mini" @change="handleStationChange">
            <el-option
              v-for="item in stationStates"
              :key="item.station.stationId"
              :label="stationOptionLabel(item)"
              :value="item.station.stationId"
            />
          </el-select>
        </div>
        <div v-if="selectedStation" class="station-summary" :style="{ borderLeftColor: levelColor(currentAlarmLevel) }">
          <div class="station-status">
            <span class="status-light" :style="{ backgroundColor: levelColor(currentAlarmLevel) }" />
            <div>
              <strong>{{ selectedStation.stationName }}</strong>
              <span :style="{ color: levelColor(currentAlarmLevel) }">{{ levelName(currentAlarmLevel) }}</span>
            </div>
          </div>
          <div class="summary-item"><span>当前阶段</span><b>{{ simulationStateName(selectedObservation.simulationState) }}</b></div>
          <div class="summary-item"><span>最近雷击</span><b>{{ currentEvent ? currentEvent.distanceKm + ' km' : '暂无' }}</b></div>
          <div class="summary-item"><span>一分钟雷击</span><b>{{ selectedObservation.strikeCount1min || 0 }} 次</b></div>
          <div class="summary-item"><span>电场强度</span><b>{{ selectedObservation.electricField == null ? '--' : selectedObservation.electricField }}</b></div>
        </div>
        <div class="chart-wrap" v-loading="situationLoading">
          <div class="chart-legend">
            <span>北京昌平区</span>
            <span><i class="dot station-dot" />监测站</span>
            <span><i class="dot current-dot" />最近雷击</span>
            <span><i class="dot event-dot" />历史雷击</span>
            <span><i class="ring danger-ring" />5 km 危险圈</span>
            <span><i class="ring warning-ring" />10 km 预警圈</span>
            <span><i class="ring attention-ring" />20 km 注意圈</span>
            <span><i class="ring notice-ring" />30 km 提示圈</span>
          </div>
          <div ref="situationChart" class="situation-chart" />
          <div v-if="situationMessage" class="chart-empty" :class="{ 'is-error': requestFailed && !stationStates.length }">
            <i :class="requestFailed && !stationStates.length ? 'el-icon-warning-outline' : 'el-icon-info'" />
            <span>{{ situationMessage }}</span>
          </div>
        </div>
      </div>
      <div class="panel alerts-panel">
        <div class="panel-title">{{ selectedStation ? selectedStation.stationName : '' }}活动告警（{{ selectedAlerts.length }}）</div>
        <div v-if="!selectedAlerts.length" class="empty">当前站点无活动告警</div>
        <div v-for="alert in selectedAlerts" :key="alert.alertId" class="alert-card" :style="{ borderColor: alert.levelColor }">
          <div class="alert-head">
            <el-tag size="mini" :color="alert.levelColor" effect="dark">{{ alert.levelName }}</el-tag>
            <span>{{ alert.stationName }}</span>
            <span>{{ alert.alertStatus === 'ACKNOWLEDGED' ? '已确认' : '待确认' }}</span>
          </div>
          <p>{{ alert.alarmContent }}</p>
          <small>首次：{{ alert.firstEventTime }}<br>最近：{{ alert.lastEventTime }}</small>
          <div class="alert-foot">
            <span>持续 {{ formatDuration(alert.durationSeconds) }}</span>
            <span>安全解除 {{ formatCountdown(alert.allClearRemainingSeconds) }}</span>
          </div>
          <el-button
            v-if="alert.alertStatus === 'ACTIVE'"
            size="mini"
            type="warning"
            plain
            v-hasPermi="['thunder:alert:acknowledge']"
            @click="acknowledge(alert)"
          >确认告警</el-button>
        </div>
      </div>
    </section>

    <section class="panel trend-panel">
      <div class="panel-title">
        {{ selectedStation ? selectedStation.stationName : '' }}设备趋势
        <el-select v-model="selectedDeviceId" size="mini" @change="handleDeviceChange">
          <el-option v-for="item in stationDevices" :key="item.device.deviceId" :label="item.device.deviceName" :value="item.device.deviceId" />
        </el-select>
      </div>
      <div ref="trendChart" class="trend-chart" />
    </section>
  </div>
</template>

<script>
import * as echarts from 'echarts'
import changpingGeoJson from '@/assets/map/changping.json'
import {
  getOverview,
  getEvents,
  getTrend,
  getMonitorSocketTicket,
  getMonitorSocketUrl,
  acknowledgeAlert,
  simulationCommand
} from '@/api/thunder/monitor'

// 注册北京昌平区真实行政区边界地图（GeoJSON 随前端打包，离线可用）
echarts.registerMap('changping', changpingGeoJson)

export default {
  name: 'ThunderMonitor',
  data() {
    return {
      overview: {},
      events: [],
      trend: {},
      selectedStationId: undefined,
      selectedDeviceId: undefined,
      clockTimer: null,
      currentTime: '',
      situationChart: null,
      trendChart: null,
      requestFailed: false,
      situationLoading: true,
      socket: null,
      socketConnected: false,
      socketConnecting: false,
      socketReconnectTimer: null,
      socketReconnectAttempts: 0,
      fallbackTimer: null,
      destroying: false
    }
  },
  computed: {
    activeAlerts() { return this.overview.activeAlerts || [] },
    devices() { return this.overview.deviceValues || [] },
    stationStates() { return this.overview.stationStates || [] },
    selectedStationState() {
      return this.stationStates.find(item => item.station.stationId === this.selectedStationId) || null
    },
    selectedStation() {
      return this.selectedStationState ? this.selectedStationState.station : null
    },
    selectedObservation() {
      return (this.selectedStationState && this.selectedStationState.latestObservation) || {}
    },
    currentAlarmLevel() {
      return (this.selectedStationState && this.selectedStationState.highestAlarmLevel) || 0
    },
    selectedAlerts() {
      return this.activeAlerts.filter(item => item.stationId === this.selectedStationId)
    },
    stationDevices() {
      return this.devices.filter(item => item.device.stationId === this.selectedStationId)
    },
    currentEvent() {
      return this.events.length ? this.events[0] : null
    },
    situationMessage() {
      if (this.requestFailed && !this.stationStates.length) return '实时数据加载失败'
      if (!this.stationStates.length) return '暂无监测站数据'
      if (!this.events.length) return '最近 10 分钟暂无雷击事件'
      return ''
    }
  },
  mounted() {
    this.situationChart = echarts.init(this.$refs.situationChart)
    this.trendChart = echarts.init(this.$refs.trendChart)
    this.updateClock()
    this.loadData()
    this.connectMonitorSocket()
    this.clockTimer = setInterval(this.updateClock, 1000)
    window.addEventListener('resize', this.resizeCharts)
  },
  beforeDestroy() {
    this.destroying = true
    this.closeMonitorSocket()
    this.stopFallbackPolling()
    clearInterval(this.clockTimer)
    window.removeEventListener('resize', this.resizeCharts)
    if (this.situationChart) this.situationChart.dispose()
    if (this.trendChart) this.trendChart.dispose()
    this.situationChart = null
    this.trendChart = null
  },
  methods: {
    async connectMonitorSocket() {
      if (this.destroying || this.socketConnecting ||
        (this.socket && (this.socket.readyState === WebSocket.OPEN || this.socket.readyState === WebSocket.CONNECTING))) return
      this.socketConnecting = true
      try {
        const response = await getMonitorSocketTicket()
        if (this.destroying) return
        const ticket = response.data && response.data.ticket
        if (!ticket) throw new Error('未取得 WebSocket 连接票据')
        const socket = new WebSocket(getMonitorSocketUrl(ticket))
        this.socket = socket
        socket.onopen = () => {
          if (this.socket !== socket) return
          this.socketConnected = true
          this.socketReconnectAttempts = 0
          this.stopFallbackPolling()
          this.sendSocketSubscription()
        }
        socket.onmessage = event => {
          if (this.socket === socket) this.handleSocketMessage(event)
        }
        socket.onerror = () => {
          if (socket.readyState === WebSocket.OPEN || socket.readyState === WebSocket.CONNECTING) socket.close()
        }
        socket.onclose = () => {
          if (this.socket === socket) this.socket = null
          this.socketConnected = false
          if (!this.destroying) {
            this.startFallbackPolling()
            this.scheduleSocketReconnect()
          }
        }
      } catch (e) {
        this.socketConnected = false
        this.startFallbackPolling()
        this.scheduleSocketReconnect()
      } finally {
        this.socketConnecting = false
      }
    },
    handleSocketMessage(event) {
      let snapshot
      try {
        snapshot = JSON.parse(event.data)
      } catch (e) {
        return
      }
      if (!snapshot || snapshot.type !== 'snapshot') return
      this.overview = snapshot.overview || {}
      if (!this.selectedStationId || !this.stationStates.some(item => item.station.stationId === this.selectedStationId)) {
        this.selectedStationId = this.selectDefaultStationId()
      }
      this.ensureSelectedDevice()
      const selectedStationId = this.selectedStationId || null
      const selectedDeviceId = this.selectedDeviceId || null
      const subscriptionChanged = snapshot.stationId !== selectedStationId || snapshot.deviceId !== selectedDeviceId
      if (snapshot.stationId === this.selectedStationId && snapshot.events) {
        this.events = (snapshot.events.events || []).slice(0, 45)
      }
      if (snapshot.deviceId === this.selectedDeviceId && snapshot.trend) {
        this.trend = snapshot.trend
        this.renderTrend()
      }
      this.renderSituation()
      this.requestFailed = false
      if (subscriptionChanged) this.sendSocketSubscription()
    },
    sendSocketSubscription() {
      if (!this.socket || this.socket.readyState !== WebSocket.OPEN) return
      this.socket.send(JSON.stringify({
        stationId: this.selectedStationId || null,
        deviceId: this.selectedDeviceId || null
      }))
    },
    scheduleSocketReconnect() {
      if (this.destroying || this.socketReconnectTimer) return
      const delay = Math.min(30000, 1000 * Math.pow(2, this.socketReconnectAttempts))
      this.socketReconnectAttempts += 1
      this.socketReconnectTimer = setTimeout(() => {
        this.socketReconnectTimer = null
        this.connectMonitorSocket()
      }, delay)
    },
    closeMonitorSocket() {
      clearTimeout(this.socketReconnectTimer)
      this.socketReconnectTimer = null
      if (this.socket) {
        this.socket.onclose = null
        this.socket.close()
        this.socket = null
      }
      this.socketConnected = false
    },
    startFallbackPolling() {
      if (this.destroying || this.fallbackTimer) return
      this.loadData()
      this.fallbackTimer = setInterval(this.loadData, 5000)
    },
    stopFallbackPolling() {
      clearInterval(this.fallbackTimer)
      this.fallbackTimer = null
    },
    refreshRealtimeData() {
      if (this.socketConnected) this.sendSocketSubscription()
      else this.loadData()
    },
    async loadData() {
      try {
        const overviewResponse = await getOverview()
        const nextOverview = overviewResponse.data || {}
        this.overview = nextOverview
        if (!this.selectedStationId || !this.stationStates.some(item => item.station.stationId === this.selectedStationId)) {
          this.selectedStationId = this.selectDefaultStationId()
        }
        this.ensureSelectedDevice()
        await this.loadStationData()
        this.requestFailed = false
      } catch (e) {
        let hint
        if (e instanceof Error) {
          const status = (e.response && e.response.status) || 0
          const code = (e.response && e.response.data && e.response.data.code) || 0
          const msg = e.message || ''
          if (status === 502 || code === 502 || /Network|timeout|超时|连接异常/.test(msg)) {
            hint = '后端服务不可用，请稍后重试'
          } else {
            hint = '实时数据加载失败'
          }
        } else {
          // request.js 已对非200业务码（如403无权限）弹出精确 Notification，这里只做次级提示
          hint = '当前账号无权限访问雷暴数据'
        }
        if (this.stationStates.length || this.events.length) hint += '，已保留上次成功数据'
        if (!this.requestFailed) this.$message.warning(hint)
        this.requestFailed = true
      } finally {
        this.situationLoading = false
      }
    },
    async loadStationData() {
      if (!this.selectedStationId) return
      const eventResponse = await getEvents({ stationId: this.selectedStationId, minutes: 10 })
      const nextEvents = (eventResponse.data && eventResponse.data.events) || []
      this.events = nextEvents.slice(0, 45)
      await this.loadTrend()
      this.renderSituation()
    },
    ensureSelectedDevice() {
      if (!this.stationDevices.length) {
        this.selectedDeviceId = undefined
        return
      }
      if (!this.stationDevices.some(item => item.device.deviceId === this.selectedDeviceId)) {
        this.selectedDeviceId = this.stationDevices[0].device.deviceId
      }
    },
    selectDefaultStationId() {
      const recentEvents = this.overview.recentEvents || []
      const recentStation = recentEvents.find(event =>
        this.stationStates.some(item => item.station.stationId === event.stationId)
      )
      if (recentStation) return recentStation.stationId
      const observedStation = this.stationStates.find(item => item.latestObservation)
      if (observedStation) return observedStation.station.stationId
      const deviceStation = this.stationStates.find(item =>
        this.devices.some(deviceItem => deviceItem.device.stationId === item.station.stationId)
      )
      return deviceStation
        ? deviceStation.station.stationId
        : (this.stationStates.length ? this.stationStates[0].station.stationId : undefined)
    },
    stationOptionLabel(item) {
      const stationId = item.station.stationId
      const hasDevice = this.devices.some(deviceItem => deviceItem.device.stationId === stationId)
      return item.station.stationName + (hasDevice ? '' : '（无设备）')
    },
    async handleStationChange() {
      this.ensureSelectedDevice()
      if (this.socketConnected) {
        this.sendSocketSubscription()
        return
      }
      try {
        await this.loadStationData()
      } catch (e) {
        this.$message.warning('站点数据加载失败，已保留原有数据')
      }
    },
    handleDeviceChange() {
      if (this.socketConnected) this.sendSocketSubscription()
      else this.loadTrend()
    },
    async loadTrend() {
      if (!this.selectedDeviceId) return
      try {
        const response = await getTrend({ deviceId: this.selectedDeviceId, minutes: 30 })
        this.trend = response.data || {}
        this.renderTrend()
      } catch (e) {
        if (!this.requestFailed) this.$message.warning('趋势接口暂时不可用，已保留上次成功数据')
        this.requestFailed = true
      }
    },
    renderSituation() {
      if (!this.situationChart) return
      if (!this.selectedStationState) {
        this.situationChart.clear()
        return
      }
      const station = this.selectedStation
      const centerLon = Number(station.longitude)
      const centerLat = Number(station.latitude)
      const cosLatitude = Math.max(0.2, Math.cos(centerLat * Math.PI / 180))
      const points = this.events
        .filter(item => item.strikeLongitude != null && item.strikeLatitude != null)
        .slice(0, 45)
      const historyEvents = points.slice(1).map(event => ({
        value: [Number(event.strikeLongitude), Number(event.strikeLatitude), Number(event.distanceKm)],
        ...event,
        symbolSize: 7,
        itemStyle: { color: '#ff7043', opacity: Math.max(0.16, 0.88 - Number(event.eventAgeSeconds || 0) / 720) }
      }))
      const currentEventData = points.length ? [{
        value: [Number(points[0].strikeLongitude), Number(points[0].strikeLatitude), Number(points[0].distanceKm)],
        ...points[0]
      }] : []
      const stationData = [{
        value: [centerLon, centerLat],
        name: station.stationName,
        alarmLevel: this.currentAlarmLevel,
        itemStyle: { color: '#67c23a', borderColor: '#e8ffd9', borderWidth: 2 }
      }]
      const stationAlarmData = this.currentAlarmLevel > 0 ? [{
        value: [centerLon, centerLat],
        itemStyle: { color: this.levelColor(this.currentAlarmLevel) }
      }] : []
      // 距离圈：以站点为圆心，按真实经纬度换算千米半径（5/10/20/30 km）
      const ringDefs = [
        { km: 5, color: '#B71C1C', label: '5 km' },
        { km: 10, color: '#F56C6C', label: '10 km' },
        { km: 20, color: '#E6A23C', label: '20 km' },
        { km: 30, color: '#409EFF', label: '30 km' }
      ]
      const ringData = ringDefs.map(item => ({
        value: [centerLon, centerLat, item.km],
        color: item.color,
        label: item.label
      }))
      const movement = points.slice(0, 2).reverse().map(e => [Number(e.strikeLongitude), Number(e.strikeLatitude)])
      const levelText = this.levelName(this.currentAlarmLevel)
      this.situationChart.setOption({
        animationDuration: 400,
        backgroundColor: 'transparent',
        tooltip: {
          trigger: 'item',
          formatter: params => {
            const d = params.data || {}
            if (d.eventTime) return `${d.eventTime}<br/>距离：${d.distanceKm} km<br/>方向：${d.direction}°<br/>类型：${d.lightningType}<br/>极性：${d.polarity}<br/>幅值：${d.amplitude} kA`
            return d.name ? `${d.name}<br/>当前状态：${levelText}` : ''
          }
        },
        geo: {
          map: 'changping',
          roam: true,
          center: [116.236, 40.218],
          zoom: 1.15,
          scaleLimit: { min: 0.8, max: 8 },
          layoutCenter: ['50%', '50%'],
          layoutSize: '100%',
          label: { show: false },
          itemStyle: {
            areaColor: '#0b2a45',
            borderColor: '#4fc3f7',
            borderWidth: 1.2
          },
          emphasis: {
            label: { show: false },
            itemStyle: { areaColor: '#0f3557' }
          }
        },
        series: [
          {
            type: 'custom', silent: true, data: ringData, coordinateSystem: 'geo',
            renderItem(params, api) {
              const point = api.coord([api.value(0), api.value(1)])
              const lonRadius = api.value(2) / (111 * cosLatitude)
              const latRadius = api.value(2) / 111
              const lonPx = Math.abs(api.size([lonRadius, 0])[0])
              const latPx = Math.abs(api.size([0, latRadius])[1])
              const radiusPx = Math.max(lonPx, latPx)
              const item = ringData[params.dataIndex]
              return {
                type: 'group',
                children: [
                  { type: 'circle', shape: { cx: point[0], cy: point[1], r: radiusPx }, style: { fill: 'transparent', stroke: item.color, lineWidth: 2, opacity: 0.72 } },
                  { type: 'text', style: { x: point[0] + radiusPx + 4, y: point[1] - 4, text: item.label, fill: item.color, font: '12px sans-serif' } }
                ]
              }
            }
          },
          { name: '雷击移动轨迹', type: 'line', coordinateSystem: 'geo', data: movement, showSymbol: false, lineStyle: { color: '#80deea', width: 2.5, type: 'dashed' } },
          {
            name: '站点告警状态',
            type: 'effectScatter',
            coordinateSystem: 'geo',
            data: stationAlarmData,
            symbol: 'circle',
            symbolSize: 34,
            rippleEffect: { scale: this.currentAlarmLevel >= 3 ? 4 : 3, brushType: 'stroke' },
            itemStyle: { opacity: 0.7 },
            silent: true
          },
          {
            name: '监测站',
            type: 'scatter',
            coordinateSystem: 'geo',
            data: stationData,
            symbol: 'diamond',
            symbolSize: 24,
            z: 10,
            label: { show: true, position: 'top', formatter: params => params.name + '\n' + levelText, color: '#fff', fontWeight: 'bold', lineHeight: 18, distance: 10 }
          },
          { name: '历史雷击', type: 'scatter', coordinateSystem: 'geo', data: historyEvents },
          {
            name: '最近雷击',
            type: 'effectScatter',
            coordinateSystem: 'geo',
            data: currentEventData,
            symbol: 'path://M13,0 L2,13 L9,13 L7,24 L22,9 L14,9 Z',
            symbolSize: 25,
            rippleEffect: { scale: 3, brushType: 'stroke' },
            itemStyle: { color: '#ffeb3b', borderColor: '#fffde7', borderWidth: 1, shadowBlur: 14, shadowColor: '#ffeb3b' }
          }
        ]
      }, true)
    },
    renderTrend() {
      if (!this.trendChart) return
      this.trendChart.setOption({
        tooltip: { trigger: 'axis' },
        legend: { data: ['电场强度', '一分钟雷击数', '最近距离'] },
        grid: { left: 60, right: 65, top: 45, bottom: 40 },
        xAxis: { type: 'category', data: this.trend.timeList || [], axisLabel: { formatter: value => String(value).slice(11, 19) } },
        yAxis: [{ type: 'value', name: '电场 / 次数' }, { type: 'value', name: '距离 km', min: 0 }],
        series: [
          { name: '电场强度', type: 'line', showSymbol: false, data: this.trend.electricFieldList || [], smooth: true },
          { name: '一分钟雷击数', type: 'line', showSymbol: false, data: this.trend.strikeCountList || [], step: 'end' },
          { name: '最近距离', type: 'line', showSymbol: false, yAxisIndex: 1, data: this.trend.nearestDistanceList || [], smooth: true }
        ]
      }, true)
    },
    async acknowledge(alert) {
      await acknowledgeAlert(alert.alertId, { handleRemark: '综合监控页面人工确认' })
      this.$modal.msgSuccess('告警已确认；系统将按安全条件自动解除')
      this.refreshRealtimeData()
    },
    async control(command) {
      await simulationCommand(command)
      this.$modal.msgSuccess('模拟控制命令已执行')
      this.refreshRealtimeData()
    },
    updateClock() { this.currentTime = this.parseTime(new Date()) },
    simulationStateName(state) {
      return ({ CLEAR: '晴空/静默', APPROACHING: '雷暴接近', ACTIVE: '雷暴活跃', LEAVING: '雷暴离开' })[state] || '--'
    },
    resizeCharts() {
      if (this.situationChart) this.situationChart.resize()
      if (this.trendChart) this.trendChart.resize()
    },
    levelName(level) { return ({ 1: '提示', 2: '注意', 3: '预警', 4: '危险' })[level] || '正常' },
    levelColor(level) { return ({ 1: '#409EFF', 2: '#E6A23C', 3: '#F56C6C', 4: '#B71C1C' })[level] || '#67C23A' },
    formatDuration(seconds) {
      const value = Number(seconds || 0)
      return `${Math.floor(value / 60)}分${value % 60}秒`
    },
    formatCountdown(seconds) {
      const value = Number(seconds || 0)
      return value > 0 ? `${Math.floor(value / 60)}分${value % 60}秒` : '条件校验中'
    }
  }
}
</script>

<style scoped lang="scss">
.thunder-monitor { min-height: calc(100vh - 84px); padding: 14px; background: #eef2f7; }
.disclaimer { margin-bottom: 12px; }
.status-bar { display: flex; align-items: center; gap: 24px; padding: 14px 18px; color: #fff; background: linear-gradient(120deg, #09203f, #1b4f72); border-radius: 8px; }
.status-bar h2 { margin: 0 0 4px; font-size: 20px; }
.clock { color: #b3e5fc; }
.connection-status { display: inline-block; margin-left: 10px; color: #ffe082; font-size: 12px; }
.connection-status.connected { color: #a5d6a7; }
.metrics { display: flex; flex: 1; justify-content: center; gap: 50px; }
.metrics div { display: flex; flex-direction: column; text-align: center; }
.metrics b { font-size: 25px; }
.metrics span { color: #b0bec5; font-size: 12px; }
.simulation-actions { white-space: nowrap; }
.main-grid { display: grid; grid-template-columns: minmax(0, 3fr) minmax(310px, 1fr); gap: 12px; margin-top: 12px; }
.panel { background: #fff; border-radius: 8px; box-shadow: 0 2px 8px rgba(20, 45, 70, .08); }
.panel-title { height: 46px; padding: 10px 14px; border-bottom: 1px solid #edf0f5; font-weight: 600; }
.panel-title .el-select { float: right; width: 230px; }
.situation-title { display: flex; align-items: center; justify-content: space-between; }
.situation-title .el-select { float: none; width: 220px; }
.station-summary { display: grid; grid-template-columns: minmax(185px, 1.5fr) repeat(4, minmax(95px, 1fr)); gap: 8px; align-items: center; min-height: 76px; padding: 10px 14px; border-left: 6px solid; border-bottom: 1px solid #e9eef5; background: #f8fafc; }
.station-status { display: flex; align-items: center; gap: 10px; }
.station-status > div { display: flex; flex-direction: column; gap: 4px; }
.station-status strong { color: #263238; }
.station-status span { font-weight: 700; }
.status-light { width: 18px; height: 18px; border-radius: 50%; box-shadow: 0 0 0 6px rgba(103, 194, 58, .12); }
.summary-item { display: flex; flex-direction: column; gap: 5px; padding-left: 12px; border-left: 1px solid #dfe6ee; }
.summary-item span { color: #7b8794; font-size: 12px; }
.summary-item b { color: #263238; font-size: 15px; }
.chart-wrap { position: relative; }
.chart-legend { position: absolute; z-index: 5; top: 12px; left: 14px; display: flex; flex-wrap: wrap; gap: 8px 14px; max-width: calc(100% - 28px); padding: 7px 10px; color: #dbe9f4; background: rgba(3, 18, 31, .78); border: 1px solid rgba(128, 222, 234, .2); border-radius: 5px; font-size: 12px; pointer-events: none; }
.chart-legend span { display: inline-flex; align-items: center; gap: 5px; white-space: nowrap; }
.dot { display: inline-block; width: 9px; height: 9px; border-radius: 50%; }
.station-dot { background: #67c23a; box-shadow: 0 0 5px #67c23a; }
.current-dot { background: #fff176; box-shadow: 0 0 5px #fff176; }
.event-dot { background: #ff7043; }
.ring { display: inline-block; width: 16px; height: 0; border-top: 2px solid; }
.danger-ring { border-color: #b71c1c; }
.warning-ring { border-color: #f56c6c; }
.attention-ring { border-color: #e6a23c; }
.notice-ring { border-color: #409eff; }
.situation-chart { height: 434px; background: linear-gradient(180deg, #071a2b, #0b2742); }
.chart-empty {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  z-index: 4;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
  color: #9fb8ce;
  font-size: 14px;
  text-align: center;
  pointer-events: none;
}
.chart-empty i { font-size: 30px; opacity: .85; }
.chart-empty.is-error { color: #f56c6c; }
.alerts-panel { height: 556px; overflow: auto; }
.alert-card { margin: 10px; padding: 10px; border-left: 4px solid; background: #fafafa; }
.alert-head, .alert-foot { display: flex; align-items: center; justify-content: space-between; gap: 6px; }
.alert-card p { margin: 9px 0; line-height: 1.5; }
.alert-card small { color: #7b8794; line-height: 1.6; }
.alert-foot { margin: 8px 0; color: #546e7a; font-size: 12px; }
.empty { padding: 70px 0; color: #909399; text-align: center; }
.trend-panel { margin-top: 12px; }
.trend-chart { height: 300px; }
@media (max-width: 1100px) {
  .status-bar { align-items: flex-start; flex-wrap: wrap; }
  .metrics { justify-content: flex-start; }
  .main-grid { grid-template-columns: 1fr; }
  .alerts-panel { height: auto; max-height: 450px; }
  .station-summary { grid-template-columns: repeat(2, 1fr); }
  .station-status { grid-column: 1 / -1; }
}
@media (max-width: 680px) {
  .station-summary { grid-template-columns: 1fr; }
  .station-status { grid-column: auto; }
  .summary-item { padding-left: 0; border-left: 0; }
  .chart-legend { right: 10px; max-width: none; }
}
</style>
