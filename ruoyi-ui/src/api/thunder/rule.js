import request from '@/utils/request'
export function listRule(query) { return request({ url: '/thunder/rule/list', method: 'get', params: query }) }
export function getRule(id) { return request({ url: '/thunder/rule/' + id, method: 'get' }) }
export function addRule(data) { return request({ url: '/thunder/rule', method: 'post', data }) }
export function updateRule(data) { return request({ url: '/thunder/rule', method: 'put', data }) }
