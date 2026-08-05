import request from '@/utils/request'
export function listEvent(query) { return request({ url: '/thunder/event/list', method: 'get', params: query }) }
export function getEvent(id) { return request({ url: '/thunder/event/' + id, method: 'get' }) }
