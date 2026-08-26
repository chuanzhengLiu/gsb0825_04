<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'
import dayjs from 'dayjs'
import * as echarts from 'echarts'
import api from '../api'
import { useAppStore } from '../stores/app'
import { channelText, fmtMoney, fmtPct } from '../utils/dicts'

const app = useAppStore()

// 月度汇总
const month = ref(dayjs().format('YYYY-MM'))
const summary = ref(null)
const loadingSummary = ref(false)

// 渠道 / 房型统计范围：默认近 6 个月
const range = ref([
  dayjs().subtract(6, 'month').startOf('month').format('YYYY-MM-DD'),
  dayjs().format('YYYY-MM-DD'),
])

// 按年柱状图
const year = ref(dayjs().year())
const yearOptions = [dayjs().year(), dayjs().year() - 1, dayjs().year() - 2]

const roomTypes = ref([])

const pieRef = ref(null)
const barRef = ref(null)
let pieChart = null
let barChart = null

async function loadSummary() {
  if (!month.value) return
  loadingSummary.value = true
  try {
    summary.value = await api.get('/stats/summary', { params: { month: month.value } })
  } catch (e) {
    app.toastError(e)
  } finally {
    loadingSummary.value = false
  }
}

async function loadChannel() {
  try {
    const data = await api.get('/stats/by-channel', {
      params: { start: range.value[0], end: range.value[1] },
    })
    pieChart?.setOption({
      tooltip: { trigger: 'item', valueFormatter: (v) => `¥${Number(v).toLocaleString('zh-CN')}` },
      legend: { bottom: 0 },
      series: [
        {
          type: 'pie',
          radius: ['35%', '65%'],
          center: ['50%', '45%'],
          label: { formatter: '{b}\n¥{c}' },
          data: (data || []).map((d) => ({ name: channelText(d.channel), value: d.revenue ?? 0 })),
        },
      ],
    })
  } catch (e) {
    app.toastError(e)
  }
}

async function loadRoomTypes() {
  try {
    roomTypes.value = await api.get('/stats/by-room-type', {
      params: { start: range.value[0], end: range.value[1] },
    })
  } catch (e) {
    app.toastError(e)
  }
}

async function loadYear() {
  try {
    const data = await api.get('/stats/by-month', { params: { year: year.value } })
    const months = Array.from({ length: 12 }, (_, i) => `${year.value}-${String(i + 1).padStart(2, '0')}`)
    const map = {}
    for (const d of data || []) map[d.month] = d
    barChart?.setOption({
      tooltip: { trigger: 'axis', valueFormatter: (v) => `¥${Number(v ?? 0).toLocaleString('zh-CN')}` },
      grid: { left: 70, right: 20, top: 30, bottom: 30 },
      xAxis: { type: 'category', data: months.map((m) => m.slice(5) + '月') },
      yAxis: { type: 'value' },
      series: [
        {
          name: '收入',
          type: 'bar',
          itemStyle: { color: '#1565c0', borderRadius: [4, 4, 0, 0] },
          data: months.map((m) => map[m]?.revenue ?? 0),
        },
      ],
    })
  } catch (e) {
    app.toastError(e)
  }
}

function onRangeChange() {
  if (!range.value[0] || !range.value[1]) return
  loadChannel()
  loadRoomTypes()
}

function resize() {
  pieChart?.resize()
  barChart?.resize()
}

onMounted(() => {
  pieChart = echarts.init(pieRef.value)
  barChart = echarts.init(barRef.value)
  window.addEventListener('resize', resize)
  loadSummary()
  loadChannel()
  loadRoomTypes()
  loadYear()
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', resize)
  pieChart?.dispose()
  barChart?.dispose()
})
</script>

<template>
  <div>
    <!-- 月度汇总 -->
    <div class="d-flex flex-wrap align-center ga-2 mb-3">
      <v-text-field
        v-model="month"
        type="month"
        label="统计月份"
        density="compact"
        hide-details
        style="max-width: 170px"
        @change="loadSummary"
      />
    </div>
    <v-progress-linear v-if="loadingSummary" indeterminate class="mb-2" />
    <v-row dense class="mb-4">
      <v-col cols="6" md="3">
        <v-card color="primary" variant="elevated" class="pa-4 text-white">
          <div class="text-caption">当月收入</div>
          <div class="text-h5 font-weight-bold">{{ summary ? fmtMoney(summary.revenue) : '-' }}</div>
        </v-card>
      </v-col>
      <v-col cols="6" md="3">
        <v-card color="teal" variant="elevated" class="pa-4 text-white">
          <div class="text-caption">间夜数</div>
          <div class="text-h5 font-weight-bold">{{ summary?.roomNightsSold ?? '-' }}</div>
        </v-card>
      </v-col>
      <v-col cols="6" md="3">
        <v-card color="orange" variant="elevated" class="pa-4 text-white">
          <div class="text-caption">入住率</div>
          <div class="text-h5 font-weight-bold">{{ summary ? fmtPct(summary.occupancyRate) : '-' }}</div>
        </v-card>
      </v-col>
      <v-col cols="6" md="3">
        <v-card color="purple" variant="elevated" class="pa-4 text-white">
          <div class="text-caption">订单数</div>
          <div class="text-h5 font-weight-bold">{{ summary?.orderCount ?? '-' }}</div>
        </v-card>
      </v-col>
    </v-row>

    <!-- 统计范围 -->
    <v-card variant="outlined" class="pa-3 mb-4">
      <div class="d-flex flex-wrap align-center ga-2 mb-2">
        <span class="text-subtitle-2">统计范围（默认近 6 个月）</span>
        <v-text-field v-model="range[0]" type="date" label="开始" density="compact" hide-details style="max-width: 165px" @change="onRangeChange" />
        <v-text-field v-model="range[1]" type="date" label="结束" density="compact" hide-details style="max-width: 165px" @change="onRangeChange" />
      </div>
      <v-row dense>
        <v-col cols="12" md="6">
          <div class="text-subtitle-2 mb-1">按渠道收入</div>
          <div ref="pieRef" style="width: 100%; height: 320px" />
        </v-col>
        <v-col cols="12" md="6">
          <div class="text-subtitle-2 mb-1">按房型统计</div>
          <v-table density="compact">
            <thead>
              <tr>
                <th>房型</th>
                <th class="text-center">订单数</th>
                <th class="text-end">收入</th>
                <th class="text-center">间夜</th>
                <th class="text-center">入住率</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="r in roomTypes" :key="r.roomType">
                <td>{{ r.roomType }}</td>
                <td class="text-center">{{ r.orderCount }}</td>
                <td class="text-end">{{ fmtMoney(r.revenue) }}</td>
                <td class="text-center">{{ r.roomNights }}</td>
                <td class="text-center">{{ fmtPct(r.occupancyRate) }}</td>
              </tr>
              <tr v-if="!roomTypes.length">
                <td colspan="5" class="text-center text-medium-emphasis py-4">暂无数据</td>
              </tr>
            </tbody>
          </v-table>
        </v-col>
      </v-row>
    </v-card>

    <!-- 年度柱状图 -->
    <v-card variant="outlined" class="pa-3">
      <div class="d-flex align-center ga-2 mb-2">
        <span class="text-subtitle-2">按月收入</span>
        <v-select
          v-model="year"
          :items="yearOptions"
          label="年份"
          density="compact"
          hide-details
          style="max-width: 120px"
          @update:model-value="loadYear"
        />
      </div>
      <div ref="barRef" style="width: 100%; height: 320px" />
    </v-card>
  </div>
</template>
