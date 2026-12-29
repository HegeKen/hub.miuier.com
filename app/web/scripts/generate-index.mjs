#!/usr/bin/env node

/**
 * Generate v3/index.json + v3/stats.json from individual device JSON files.
 * Reads from ../../data/api/v3/devices/ and outputs to ../../data/api/v3/
 *
 * Also generates v3/roms/index.json + v3/roms/{os}.json, a flat list of all
 * ROM packages grouped by OS major version (OS3 / V14 / ...), so the frontend
 * can list every recovery/package of a given OS version via a single file.
 */

import { readdir, readFile, writeFile, mkdir, unlink } from 'fs/promises'
import { join, dirname } from 'path'
import { fileURLToPath } from 'url'

const __dirname = dirname(fileURLToPath(import.meta.url))
const DEVICES_DIR = join(__dirname, '../../../data/api/v3/devices')
const INDEX_FILE = join(__dirname, '../../../data/api/v3/index.json')
const STATS_FILE = join(__dirname, '../../../data/api/v3/stats.json')
const ROMS_DIR = join(__dirname, '../../../data/api/v3/roms')
const ROMS_INDEX_FILE = join(ROMS_DIR, 'index.json')
const SERIES_FILE = join(__dirname, '../../../data/api/v3/series.json')
const RELEASES_DIR = join(__dirname, '../../../data/api/v3/releases')
const RELEASES_INDEX_FILE = join(RELEASES_DIR, 'index.json')

// 近 N 天窗口（ROM 版本按 release 日期统计）
const RECENT_DAYS = 7

// 导出时间统一用北京时间（Asia/Shanghai，UTC+8，无夏令时）
const BEIJING_OFFSET_MS = 8 * 60 * 60 * 1000
const pad2 = (n) => String(n).padStart(2, '0')

/** 当前北京时间，ISO 8601 带 +08:00 偏移（如 2026-10-18T21:30:00.123+08:00） */
function beijingNowIso(date = new Date()) {
  const bj = new Date(date.getTime() + BEIJING_OFFSET_MS)
  return `${bj.getUTCFullYear()}-${pad2(bj.getUTCMonth() + 1)}-${pad2(bj.getUTCDate())}`
    + `T${pad2(bj.getUTCHours())}:${pad2(bj.getUTCMinutes())}:${pad2(bj.getUTCSeconds())}`
    + `.${String(bj.getUTCMilliseconds()).padStart(3, '0')}+08:00`
}

/** 写 JSON；除 generatedAt 外内容未变化时跳过写入，保留旧时间戳避免无意义改动 */
async function writeJsonStable(file, data) {
  let existing = null
  try {
    existing = JSON.parse(await readFile(file, 'utf-8'))
  } catch {
    existing = null
  }
  if (existing && typeof existing === 'object' && !Array.isArray(existing)
      && data && typeof data === 'object' && !Array.isArray(data)) {
    if ('generatedAt' in existing && 'generatedAt' in data) {
      const normalized = { ...data, generatedAt: existing.generatedAt }
      if (JSON.stringify(normalized) === JSON.stringify(existing)) return false
    } else if (JSON.stringify(data) === JSON.stringify(existing)) {
      return false
    }
  }
  await writeFile(file, JSON.stringify(data, null, 2), 'utf-8')
  return true
}

// 品牌优先排序：Xiaomi > REDMI > POCO
const brandOrder = { xiaomi: 0, redmi: 1, poco: 2 }
const primaryBrand = (b) => {
  const brands = b || []
  for (const name of brands) {
    const key = name.toLowerCase()
    if (key in brandOrder) return brandOrder[key]
  }
  return 99
}

// 从版本号前缀提取 OS 大版本标识（OS3 / V14 / V816 ...），非现代大版本前缀返回空串
function extractOsVersion(version) {
  const m = String(version || '').match(/^(OS\d+|V\d+)/)
  return m ? m[0] : ''
}

// 版本号排序 key：提取 V/OS 前缀后的数字段，如 "V10.1.1.0.MXDCNFI" -> [10, 1, 1, 0]
function romVersionParts(version) {
  const m = String(version || '').match(/^[A-Za-z]*(\d+(?:\.\d+)*)/)
  return m ? m[1].split('.').map((n) => parseInt(n, 10) || 0) : []
}

// ROM 排序：版本号为主（降序），release_date 为辅（降序、空值置后）
function compareRoms(a, b) {
  const va = romVersionParts(a.version)
  const vb = romVersionParts(b.version)
  const len = Math.max(va.length, vb.length)
  for (let i = 0; i < len; i++) {
    const x = va[i] || 0
    const y = vb[i] || 0
    if (x !== y) return y - x
  }
  const ra = a.release || ''
  const rb = b.release || ''
  if (ra !== rb) {
    if (!ra) return 1
    if (!rb) return -1
    return ra < rb ? 1 : -1
  }
  const ba = primaryBrand(a.brand)
  const bb = primaryBrand(b.brand)
  if (ba !== bb) return ba - bb
  const dev = a.device.localeCompare(b.device)
  if (dev !== 0) return dev
  return a.region.localeCompare(b.region)
}

// 优先使用设备 JSON 中显式写入的 os 字段（更准确），否则回退到版本号前缀推断
function resolveOs(rom, version) {
  const explicit = String(rom.os || '').trim()
  if (explicit) return explicit
  return extractOsVersion(version)
}

// 大版本排序 key：提取字母前缀后的数字段，如 "OS4" -> ['OS', [4]]，"V12.5" -> ['V', [12, 5]]
const osSortKey = (os) => {
  const m = String(os).match(/^(OS|V)?(\d+(?:\.\d+)*)$/)
  if (!m) return { prefix: '', parts: [] }
  return { prefix: m[1] || '', parts: m[2].split('.').map((n) => parseInt(n, 10) || 0) }
}
// OS 大版本排序：OS 系在前，然后按版本数字段降序（V12.5 排在 V12 与 V13 之间）；
// 无数字前缀类别（Stock / STAN）排最末并按字母序
const osSort = (a, b) => {
  const ka = osSortKey(a)
  const kb = osSortKey(b)
  // 无数字前缀（Stock / STAN）排最末
  if (!ka.parts.length || !kb.parts.length) {
    if (!ka.parts.length && !kb.parts.length) return a.localeCompare(b)
    return ka.parts.length ? -1 : 1
  }
  // OS 系（HyperOS）优先于其它数字系（MIUI V 系）
  if (ka.prefix !== kb.prefix) return ka.prefix === 'OS' ? -1 : 1
  const len = Math.max(ka.parts.length, kb.parts.length)
  for (let i = 0; i < len; i++) {
    const x = ka.parts[i] || 0
    const y = kb.parts[i] || 0
    if (x !== y) return y - x
  }
  return a.localeCompare(b)
}

async function generateIndex() {
  try {
    const files = await readdir(DEVICES_DIR)
    const jsonFiles = files.filter((f) => f.endsWith('.json'))

    // 近 7 日窗口起点：按北京时间自然日计算（今天 - 6 天，含今天共 7 天）
    const now = new Date()
    const beijingNow = new Date(now.getTime() + BEIJING_OFFSET_MS)
    const beijingToday = Date.UTC(
      beijingNow.getUTCFullYear(), beijingNow.getUTCMonth(), beijingNow.getUTCDate()
    )
    const since = new Date(beijingToday - (RECENT_DAYS - 1) * 24 * 60 * 60 * 1000)
    const sinceStr = since.toISOString().slice(0, 10)

    const devices = []
    const recent = []

    // 读取设备系列排序索引（series.json），用于控制设备列表顺序（品牌 → 系列 → 系列内序号）
    let seriesRank = new Map()
    try {
      const raw = await readFile(SERIES_FILE, 'utf-8')
      const seriesData = JSON.parse(raw)
      if (Array.isArray(seriesData.order)) {
        seriesRank = new Map(seriesData.order.map((d, i) => [d, i]))
      }
    } catch (e) {
      console.warn(`Skipping series.json: ${e.message}`)
    }

    // 按 OS 大版本分组的扁平 ROM 列表
    const romsByOs = new Map()             // os -> rom array
    const osDeviceCount = new Map()        // os -> Set<device>

    // 按年份拆分的发布日期索引：year -> Map<release, rom[]>
    // 供首页「按日期查询」按需拉取某一年，避免一次加载全部 5 万+ ROM
    const releasesByYear = new Map()

    for (const file of jsonFiles) {
      try {
        const content = await readFile(join(DEVICES_DIR, file), 'utf-8')
        const data = JSON.parse(content)

        // 该机型支持的区域与运营商：可见分支（show=1）的 region / carrier 去重，供机型列表筛选
        // carrier 排除空值（空值表示无运营商定制，几乎所有分支都有）
        // regionCarriers 保留分支级对应关系（区域 -> 该区域下真实存在的运营商），
        // 供列表页联动筛选：选中区域只显示该区域的运营商，选中运营商只显示其覆盖的区域
        const regions = []
        const carriers = []
        const regionCarriers = {}
        for (const branch of data.branches || []) {
          if (branch.show !== '1') continue
          if (branch.region && !regions.includes(branch.region)) {
            regions.push(branch.region)
          }
          for (const c of branch.carrier || []) {
            if (!c) continue
            if (!carriers.includes(c)) {
              carriers.push(c)
            }
            if (branch.region) {
              if (!regionCarriers[branch.region]) regionCarriers[branch.region] = []
              if (!regionCarriers[branch.region].includes(c)) {
                regionCarriers[branch.region].push(c)
              }
            }
          }
        }

        // Extract only the fields needed for the index
        devices.push({
          device: data.device,
          codename: data.codename || data.device,
          name: data.name,
          brand: data.brand,
          series: data.series || [],
          code: data.code,
          android: data.android,
          supports: data.supports,
          regions,
          carriers,
          regionCarriers,
          branchCount: data.branches?.length || 0,
          romCount: data.branches?.reduce((sum, b) => sum + (b.roms?.length || 0), 0) || 0,
        })

        // Collect ROM versions released within the recent window
        for (const branch of data.branches || []) {
          const region = branch.region || ''
          const zone = branch.zone || ''
          const branchName = branch.name || {}
          for (const rom of branch.roms || []) {
            const version = rom.miui || ''
            const release = rom.release || ''

            // 按 OS 大版本分组（优先使用显式 os 字段，回退到版本号推断）
            const os = resolveOs(rom, version)
            if (os) {
              if (!romsByOs.has(os)) romsByOs.set(os, [])
              romsByOs.get(os).push({
                os,
                bigver: rom.bigver || '',
                device: data.device,
                name: data.name,
                brand: data.brand,
                version,
                android: rom.android || '',
                region,
                zone,
                branchName,
                release,
                aspatch: rom.aspatch || '',
                recovery: rom.recovery || '',
                fastboot: rom.fastboot || '',
              })
              if (!osDeviceCount.has(os)) osDeviceCount.set(os, new Set())
              osDeviceCount.get(os).add(data.device)
            }

            if (release && release >= sinceStr) {
              recent.push({
                device: data.device,
                name: data.name,
                brand: data.brand,
                version,
                android: rom.android || '',
                release,
                region,
                branchName,
              })
            }

            // 发布日期索引：只保留 YYYY-MM-DD 形式的合法日期（少量脏数据会带 0000-00-00）
            if (/^\d{4}-\d{2}-\d{2}$/.test(release) && release >= '2000') {
              const year = release.slice(0, 4)
              if (!releasesByYear.has(year)) releasesByYear.set(year, new Map())
              const byDate = releasesByYear.get(year)
              if (!byDate.has(release)) byDate.set(release, [])
              byDate.get(release).push({ device: data.device, version, region })
            }
          }
        }
      } catch (e) {
        console.warn(`Skipping ${file}: ${e.message}`)
      }
    }

    // 设备列表排序：优先按系列排序索引（品牌 → 系列 → 系列内序号），未入系列则按代号排末尾
    devices.sort((a, b) => {
      const ra = seriesRank.has(a.device) ? seriesRank.get(a.device) : Number.MAX_SAFE_INTEGER
      const rb = seriesRank.has(b.device) ? seriesRank.get(b.device) : Number.MAX_SAFE_INTEGER
      if (ra !== rb) return ra - rb
      return a.device.localeCompare(b.device)
    })

    // Sort recent ROMs by release date (newest first), then brand order (Xiaomi > REDMI > POCO), then device + version
    recent.sort((a, b) => {
      if (a.release !== b.release) return a.release < b.release ? 1 : -1
      const ba = primaryBrand(a.brand)
      const bb = primaryBrand(b.brand)
      if (ba !== bb) return ba - bb
      const dev = a.device.localeCompare(b.device)
      return dev !== 0 ? dev : a.version.localeCompare(b.version)
    })

    await writeFile(INDEX_FILE, JSON.stringify(devices, null, 2), 'utf-8')
    console.log(`Generated index with ${devices.length} devices -> ${INDEX_FILE}`)

    const stats = {
      generatedAt: beijingNowIso(now),
      recentDays: RECENT_DAYS,
      since: sinceStr,
      recentRoms: recent.length,
      recent,
    }
    await writeJsonStable(STATS_FILE, stats)
    console.log(`Generated stats (${recent.length} ROMs updated since ${sinceStr}) -> ${STATS_FILE}`)

    // ---- 生成按 OS 大版本拆分的 ROM 列表 ----
    await mkdir(ROMS_DIR, { recursive: true })

    for (const [os, roms] of romsByOs) {
      // 排序：版本号为主（新→旧）→ 发布日期（新→旧、空值置后）→ 品牌 → 设备代号 → 区域
      roms.sort((a, b) => compareRoms(a, b))
      await writeFile(join(ROMS_DIR, `${os}.json`), JSON.stringify(roms, null, 2), 'utf-8')
    }

    const osIndex = Array.from(romsByOs.keys())
      .sort(osSort)
      .map((os) => ({ os, count: romsByOs.get(os).length, deviceCount: osDeviceCount.get(os).size }))
    await writeFile(ROMS_INDEX_FILE, JSON.stringify(osIndex, null, 2), 'utf-8')
    console.log(`Generated ROM index (${osIndex.length} OS versions, ${osIndex.reduce((s, o) => s + o.count, 0)} ROMs) -> ${ROMS_INDEX_FILE}`)

    // ---- 生成按年份拆分的发布日期索引（首页「按日期查询」按年按需加载）----
    await mkdir(RELEASES_DIR, { recursive: true })

    const years = []
    let releaseRoms = 0
    let minDate = ''
    let maxDate = ''
    for (const year of [...releasesByYear.keys()].sort()) {
      const byDate = releasesByYear.get(year)
      const dates = {}
      let yearRoms = 0
      for (const date of [...byDate.keys()].sort()) {
        const list = byDate.get(date)
        // 同一版本在多个机型/分支下重复出现时保持稳定顺序：机型代号 → 版本号
        list.sort((a, b) =>
          a.device !== b.device ? a.device.localeCompare(b.device) : a.version.localeCompare(b.version)
        )
        dates[date] = list
        yearRoms += list.length
        if (!minDate || date < minDate) minDate = date
        if (!maxDate || date > maxDate) maxDate = date
      }
      // 单年文件不做缩进，避免为 5 万条记录引入大量空白
      await writeFile(join(RELEASES_DIR, `${year}.json`), JSON.stringify({ year, dates }), 'utf-8')
      years.push({ year, roms: yearRoms, dates: Object.keys(dates).length })
      releaseRoms += yearRoms
    }

    // 清理已不存在的年份文件（例如数据回滚），避免残留旧分片
    const keep = new Set(['index.json', ...years.map((y) => `${y.year}.json`)])
    for (const file of await readdir(RELEASES_DIR)) {
      if (file.endsWith('.json') && !keep.has(file)) {
        await unlink(join(RELEASES_DIR, file))
      }
    }

    await writeJsonStable(RELEASES_INDEX_FILE, {
      generatedAt: beijingNowIso(now),
      minDate,
      maxDate,
      totalRoms: releaseRoms,
      years,
    })
    console.log(`Generated release index (${years.length} years, ${releaseRoms} ROMs, ${minDate} ~ ${maxDate}) -> ${RELEASES_INDEX_FILE}`)
  } catch (e) {
    console.error('Failed to generate index:', e.message)
    process.exit(1)
  }
}

generateIndex()
