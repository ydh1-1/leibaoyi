import request from '@/utils/request'
export function listStation(query) { return request({ url: '/thunder/station/list', method: 'get', params: query }) }
export function getStation(id) { return request({ url: '/thunder/station/' + id, method: 'get' }) }
export function addStation(data) { return request({ url: '/thunder/station', method: 'post', data }) }
export function updateStation(data) { return request({ url: '/thunder/station', method: 'put', data }) }
export function deleteStation(id) { return request({ url: '/thunder/station/' + id, method: 'delete' }) }
