/**
 * 昌平区地图数据验证脚本（Node.js 运行，无需浏览器）
 *
 * 用途：
 *   1. 校验 src/assets/map/changping.json 是否为合法 GeoJSON 且可被 echarts.registerMap 加载
 *   2. 校验模拟站点坐标是否落在昌平区行政区边界内
 *   3. 校验 ECharts geo 坐标系能正确将经纬度映射到画布视口
 *
 * 运行：node scripts/verify-changping-map.js
 */
const fs = require('fs')
const path = require('path')

// ---------- 最小化浏览器环境 mock，让 zrender/echarts 可在 Node 中运行 ----------
global.window = global
global.document = {
  documentElement: { style: {} },
  createElement: () => ({
    getContext: () => ({
      measureText: () => ({ width: 0 }),
      clearRect() {}, beginPath() {}, fill() {}, stroke() {}, arc() {},
      moveTo() {}, lineTo() {}, closePath() {}, translate() {}, scale() {},
      rect() {}, fillRect() {}, restore() {}, save() {}, setTransform() {},
      fillText() {}, strokeText() {}, clip() {}, quadraticCurveTo() {},
      bezierCurveTo() {}, setLineDash() {}, rotate() {},
      canvas: { width: 0, height: 0 }
    }),
    canvas: { width: 0, height: 0 }
  })
}
global.navigator = { userAgent: 'node', platform: 'linux', language: 'zh-CN' }
global.screen = { width: 1920, height: 1080 }
global.devicePixelRatio = 1
global.location = { protocol: 'http:' }
global.addEventListener = () => {}
global.removeEventListener = () => {}

const echarts = require('echarts/core')
const { SVGRenderer } = require('echarts/renderers')
const { GeoComponent, TooltipComponent } = require('echarts/components')
const { ScatterChart, EffectScatterChart, CustomChart, LineChart } = require('echarts/charts')
echarts.use([SVGRenderer, GeoComponent, TooltipComponent, ScatterChart, EffectScatterChart, CustomChart, LineChart])

let failures = 0
function check(name, ok, extra) {
  console.log(`${ok ? 'PASS' : 'FAIL'}  ${name}${extra ? '  -- ' + extra : ''}`)
  if (!ok) failures++
}

// ---------- 1. GeoJSON 加载 ----------
const geoPath = path.join(__dirname, '..', 'src', 'assets', 'map', 'changping.json')
const geo = JSON.parse(fs.readFileSync(geoPath, 'utf8'))
check('changping.json 存在且可解析', !!geo)
check('GeoJSON 为 FeatureCollection', geo.type === 'FeatureCollection' && Array.isArray(geo.features))
check('包含昌平区要素', geo.features.length >= 1 && geo.features[0].properties.name === '昌平区')
check('adcode 为 110114', String(geo.features[0].properties.adcode) === '110114')

// 坐标范围
const geom = geo.features[0].geometry
const polys = geom.type === 'MultiPolygon' ? geom.coordinates : [geom.coordinates]
let lons = [], lats = []
for (const poly of polys) for (const ring of poly) for (const [x, y] of ring) { lons.push(x); lats.push(y) }
const lonMin = Math.min(...lons), lonMax = Math.max(...lons)
const latMin = Math.min(...lats), latMax = Math.max(...lats)
check('经度范围合理 (115.5~116.7)', lonMin > 115.5 && lonMax < 116.7, `${lonMin.toFixed(4)}~${lonMax.toFixed(4)}`)
check('纬度范围合理 (39.9~40.5)', latMin > 39.9 && latMax < 40.5, `${latMin.toFixed(4)}~${latMax.toFixed(4)}`)

// ---------- 2. 点在多边形内判定 ----------
function inRing(x, y, ring) {
  let inside = false
  for (let i = 0, j = ring.length - 1; i < ring.length; j = i++) {
    const [xi, yi] = ring[i], [xj, yj] = ring[j]
    if ((yi > y) !== (yj > y) && x < (xj - xi) * (y - yi) / (yj - yi) + xi) inside = !inside
  }
  return inside
}
function inPoly(x, y, poly) {
  if (!inRing(x, y, poly[0])) return false
  for (let i = 1; i < poly.length; i++) if (inRing(x, y, poly[i])) return false
  return true
}
function inChangping(lon, lat) {
  return polys.some(poly => inPoly(lon, lat, poly))
}

// 站点坐标（与 sql/thunder_demo.sql 保持一致）
const stations = [
  ['昌平城区站', 116.231000, 40.221000],
  ['回龙观站', 116.337000, 40.071000],
  ['沙河高教园站', 116.292000, 40.122000]
]
for (const [name, lon, lat] of stations) {
  check(`站点 ${name} (${lon}, ${lat}) 在昌平区内`, inChangping(lon, lat))
}

// ---------- 3. ECharts geo 映射验证 ----------
echarts.registerMap('changping', geo)
const chart = echarts.init(null, null, { renderer: 'svg', ssr: true, width: 900, height: 650 })
chart.setOption({
  geo: { map: 'changping', center: [116.236, 40.218], zoom: 1.15, label: { show: false }, itemStyle: { areaColor: '#0b2a45' } },
  series: [{
    type: 'scatter', coordinateSystem: 'geo',
    data: stations.map(([, lon, lat]) => [lon, lat]), symbolSize: 20
  }]
})
const allInsideViewport = stations.every(([, lon, lat]) => {
  const p = chart.convertToPixel({ geoIndex: 0 }, [lon, lat])
  return p && p[0] > 0 && p[0] < 900 && p[1] > 0 && p[1] < 650
})
check('三个站点均映射到地图视口内', allInsideViewport)

const svg = chart.renderToSVGString()
check('SVG 渲染包含地图路径', svg.includes('<path'))
check('SVG 渲染包含散点元素', (svg.match(/fill="/g) || []).length >= 3)
chart.dispose()

console.log('')
if (failures > 0) {
  console.log(`验证失败项：${failures}`)
  process.exit(1)
} else {
  console.log('全部验证通过：昌平区地图数据与站点坐标正常')
}
