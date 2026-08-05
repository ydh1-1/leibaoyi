import request from '@/utils/request'
export function listDevice(query) { return request({ url: '/thunder/device/list', method: 'get', params: query }) }
export function getDevice(id) { return request({ url: '/thunder/device/' + id, method: 'get' }) }
export function addDevice(data) { return request({ url: '/thunder/device', method: 'post', data }) }
export function updateDevice(data) { return request({ url: '/thunder/device', method: 'put', data }) }
