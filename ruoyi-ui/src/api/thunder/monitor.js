import request from '@/utils/request'

export function getOverview() {
  return request({ url: '/thunder/monitor/overview', method: 'get' })
}
export function getMonitorSocketTicket() {
  return request({ url: '/thunder/monitor/socket-ticket', method: 'post' })
}
export function getMonitorSocketUrl(ticket) {
  const baseApi = (process.env.VUE_APP_BASE_API || '').replace(/\/$/, '')
  const url = new URL(baseApi + '/websocket/thunder/monitor', window.location.origin)
  url.protocol = url.protocol === 'https:' ? 'wss:' : 'ws:'
  url.searchParams.set('ticket', ticket)
  return url.toString()
}
export function getEvents(params) {
  return request({ url: '/thunder/monitor/events', method: 'get', params })
}
export function getTrend(params) {
  return request({ url: '/thunder/monitor/trend', method: 'get', params })
}
export function getAllClear(stationId) {
  return request({ url: '/thunder/monitor/all-clear/' + stationId, method: 'get' })
}
export function acknowledgeAlert(alertId, data) {
  return request({ url: '/thunder/alert/' + alertId + '/acknowledge', method: 'post', data })
}
export function simulationStatus() {
  return request({ url: '/thunder/simulation/status', method: 'get' })
}
export function simulationCommand(command) {
  return request({ url: '/thunder/simulation/' + command, method: 'post' })
}
