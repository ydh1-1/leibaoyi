import request from '@/utils/request'
export function listAlert(query) { return request({ url: '/thunder/alert/list', method: 'get', params: query }) }
export function getAlert(id) { return request({ url: '/thunder/alert/' + id, method: 'get' }) }
export function acknowledgeAlert(id, data) { return request({ url: '/thunder/alert/' + id + '/acknowledge', method: 'post', data }) }
