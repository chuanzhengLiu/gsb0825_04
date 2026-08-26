<template>
  <div>
    <div class="d-flex flex-wrap ga-2 align-center mb-4">
      <v-btn-toggle v-model="range" mandatory color="primary" variant="outlined" density="compact">
        <v-btn value="month">本月</v-btn>
        <v-btn value="30d">近30天</v-btn>
        <v-btn value="90d">近90天</v-btn>
      </v-btn-toggle>
      <v-spacer />
      <v-btn icon variant="tonal" @click="load"><v-icon>mdi-refresh</v-icon></v-btn>
    </div>

    <v-row dense>
      <v-col cols="6" md="3">
        <v-card rounded="lg" class="pa-4 stat-card" color="primary" variant="tonal">
          <div class="text-caption">区间收入</div>
          <div class="text-h5 font-weight-bold">¥{{ data.totalAmount || 0 }}</div>
        </v-card>
      </v-col>
      <v-col cols="6" md="3">
        <v-card rounded="lg" class="pa-4 stat-card" variant="tonal" color="info">
          <div class="text-caption">订单数</div>
          <div class="text-h5 font-weight-bold">{{ data.orderCount || 0 }}</div>
        </v-card>
      </v-col>
      <v-col cols="6" md="3">
        <v-card rounded="lg" class="pa-4 stat-card" variant="tonal" color="success">
          <div class="text-caption">售出房晚</div>
          <div class="text-h5 font-weight-bold">{{ data.soldNights || 0 }}</div>
        </v-card>
      </v-col>
      <v-col cols="6" md="3">
        <v-card rounded="lg" class="pa-4 stat-card" variant="tonal" color="warning">
          <div class="text-caption">平均入住率</div>
          <div class="text-h5 font-weight-bold">{{ data.occupancyRate || 0 }}%</div>
        </v-card>
      </v-col>
    </v-row>

    <v-row dense>
      <v-col cols="12" md="5">
        <v-card rounded="lg" class="pa-4">
          <div class="text-subtitle-1 font-weight-medium mb-2">渠道收入占比</div>
          <v-chart v-if="channelOption" class="chart" :option="channelOption" autoresize />
          <v-alert v-else type="info" variant="tonal" density="compact">暂无订单数据</v-alert>
        </v-card>
      </v-col>
      <v-col cols="12" md="7">
        <v-card rounded="lg" class="pa-4">
          <div class="text-subtitle-1 font-weight-medium mb-2">每日收入 / 入住房间数</div>
          <v-chart v-if="dailyOption" class="chart" :option="dailyOption" autoresize />
        </v-card>
      </v-col>
    </v-row>

    <v-card rounded="lg" class="pa-4 mt-2">
      <div class="text-subtitle-1 font-weight-medium mb-2">按房型统计</div>
      <v-table density="compact">
        <thead>
          <tr><th>房型</th><th class="text-right">收入</th><th class="text-right">售出房晚</th></tr>
        </thead>
        <tbody>
          <tr v-for="row in data.byRoomType || []" :key="row.roomType">
            <td>{{ row.roomType }}</td>
            <td class="text-right">¥{{ row.amount }}</td>
            <td class="text-right">{{ row.nights }}</td>
          </tr>
          <tr v-if="!(data.byRoomType || []).length">
            <td colspan="3" class="text-center text-medium-emphasis py-4">暂无数据</td>
          </tr>
        </tbody>
      </v-table>
    </v-card>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { PieChart, BarChart, LineChart } from 'echarts/charts'
import { GridComponent, TooltipComponent, LegendComponent } from 'echarts/components'
import VChart from 'vue-echarts'
import api from '../api'
import { todayStr, addDays } from '../constants'

use([CanvasRenderer, PieChart, BarChart, LineChart, GridComponent, TooltipComponent, LegendComponent])

const range = ref('month')
const data = ref({})
const CHANNEL_COLORS = { 美团: '#FFD100', 携程: '#2577E3', 途家: '#E8541C', 线下: '#7E57C2', 直客: '#607D8B' }

function rangeOf(key) {
  const today = todayStr()
  if (key === 'month') return { from: today.substring(0, 8) + '01', to: today }
  if (key === '30d') return { from: addDays(today, -29), to: today }
  return { from: addDays(today, -89), to: today }
}

async function load() {
  const { from, to } = rangeOf(range.value)
  data.value = await api.get(`/api/stats/revenue?from=${from}&to=${to}`)
}

const channelOption = computed(() => {
  const list = data.value.byChannel
  if (!list || !list.length) return null
  return {
    tooltip: { trigger: 'item', formatter: '{b}: ¥{c} ({d}%)' },
    legend: { bottom: 0, icon: 'circle' },
    series: [{
      type: 'pie',
      radius: ['42%', '68%'],
      center: ['50%', '42%'],
      label: { formatter: '{b}\n{d}%', fontSize: 11 },
      data: list.map((c) => ({
        name: c.channelName,
        value: Number(c.amount),
        itemStyle: { color: CHANNEL_COLORS[c.channelName] || '#999' }
      }))
    }]
  }
})

const dailyOption = computed(() => {
  const list = data.value.daily
  if (!list || !list.length) return null
  return {
    tooltip: { trigger: 'axis' },
    legend: { data: ['收入', '入住房间数'], bottom: 0 },
    grid: { left: 50, right: 40, top: 30, bottom: 40 },
    xAxis: {
      type: 'category',
      data: list.map((d) => d.date.substring(5)),
      axisLabel: { fontSize: 10, interval: Math.ceil(list.length / 10) }
    },
    yAxis: [
      { type: 'value', name: '收入¥' },
      { type: 'value', name: '间', max: 10 }
    ],
    series: [
      {
        name: '收入',
        type: 'bar',
        data: list.map((d) => Number(d.amount)),
        itemStyle: { color: '#2E7D5B' },
        barMaxWidth: 18
      },
      {
        name: '入住房间数',
        type: 'line',
        yAxisIndex: 1,
        smooth: true,
        data: list.map((d) => d.occupiedRooms),
        itemStyle: { color: '#FB8C00' }
      }
    ]
  }
})

watch(range, load)
onMounted(load)
</script>

<style scoped>
.chart {
  height: 320px;
}
.stat-card .v-card {
  min-height: 96px;
}
</style>
