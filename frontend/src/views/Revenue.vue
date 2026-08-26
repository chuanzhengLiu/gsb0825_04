<template>
  <div class="page-container">
    <div class="page-title">收入统计</div>
    <div class="page-subtitle">按渠道/房型/月份统计入住率与收入</div>

    <v-card rounded="lg" class="mb-4">
      <v-card-text class="d-flex align-center flex-wrap ga-3 py-3">
        <v-text-field v-model="start" type="date" label="开始日期" variant="outlined" density="comfortable"
          hide-details style="max-width:180px" />
        <v-text-field v-model="end" type="date" label="结束日期" variant="outlined" density="comfortable"
          hide-details style="max-width:180px" />
        <v-btn color="primary" prepend-icon="mdi-magnify" @click="load">查询</v-btn>
        <v-spacer />
        <v-chip variant="tonal" color="primary" prepend-icon="mdi-calendar-range" class="mr-2">
          入住率 {{ stats.occupancyRate }}%
        </v-chip>
        <v-chip variant="tonal" color="success" prepend-icon="mdi-bed">
          {{ stats.totalRoomNights }} 间夜
        </v-chip>
      </v-card-text>
    </v-card>

    <v-row>
      <v-col cols="12" md="4">
        <v-card rounded="lg" color="primary" variant="tonal" class="pa-5 text-center">
          <div class="text-caption">总收入</div>
          <div class="text-h4 font-weight-bold">¥{{ Number(stats.totalRevenue || 0).toFixed(2) }}</div>
        </v-card>
      </v-col>
      <v-col cols="6" md="4">
        <v-card rounded="lg" class="pa-5 text-center">
          <div class="text-caption">订单总数</div>
          <div class="text-h4 font-weight-bold">{{ stats.totalBookings || 0 }}</div>
        </v-card>
      </v-col>
      <v-col cols="6" md="4">
        <v-card rounded="lg" class="pa-5 text-center">
          <div class="text-caption">间夜数</div>
          <div class="text-h4 font-weight-bold">{{ stats.totalRoomNights || 0 }}</div>
        </v-card>
      </v-col>
    </v-row>

    <v-row>
      <v-col cols="12" md="6">
        <v-card rounded="lg">
          <v-card-title class="text-subtitle-2">按渠道收入</v-card-title>
          <v-card-text>
            <div v-for="c in stats.byChannel" :key="c.channel" class="mb-3">
              <div class="d-flex justify-space-between text-body-2 mb-1">
                <span>{{ CHANNEL_LABELS[c.channel] }}</span>
                <span class="font-weight-medium">¥{{ Number(c.revenue || 0).toFixed(2) }} ({{ c.bookings }}单)</span>
              </div>
              <v-progress-linear :model-value="channelPercent(c)" :color="channelColor(c.channel)" height="10" rounded />
            </div>
          </v-card-text>
        </v-card>
      </v-col>
      <v-col cols="12" md="6">
        <v-card rounded="lg">
          <v-card-title class="text-subtitle-2">按房型收入</v-card-title>
          <v-table density="compact">
            <thead>
              <tr><th>房型</th><th class="text-right">收入</th><th class="text-right">订单</th><th class="text-right">间夜</th></tr>
            </thead>
            <tbody>
              <tr v-for="t in stats.byRoomType" :key="t.roomTypeId">
                <td>{{ t.roomTypeName }}</td>
                <td class="text-right">¥{{ Number(t.revenue || 0).toFixed(2) }}</td>
                <td class="text-right">{{ t.bookings }}</td>
                <td class="text-right">{{ t.roomNights }}</td>
              </tr>
              <tr v-if="!stats.byRoomType?.length"><td colspan="4" class="text-center text-medium-emphasis">暂无数据</td></tr>
            </tbody>
          </v-table>
        </v-card>
      </v-col>
    </v-row>

    <v-card rounded="lg" class="mt-4">
      <v-card-title class="text-subtitle-2">按月收入趋势</v-card-title>
      <v-card-text>
        <div v-if="stats.byMonth?.length" class="d-flex align-end ga-2" style="height:220px">
          <div v-for="m in stats.byMonth" :key="m.month" class="flex-grow-1 d-flex flex-column align-center">
            <div class="text-caption mb-1">¥{{ Number(m.revenue).toFixed(0) }}</div>
            <div class="bar" :style="{ height: barHeight(m) + 'px', background: '#2E7D32' }"></div>
            <div class="text-caption mt-1">{{ m.month }}</div>
          </div>
        </div>
        <v-empty-state v-else icon="mdi-chart-bar" text="所选日期范围内无数据" />
      </v-card-text>
    </v-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import dayjs from 'dayjs'
import { api, CHANNEL_LABELS, CHANNEL_COLORS } from '../api'

const start = ref(dayjs().startOf('month').format('YYYY-MM-DD'))
const end = ref(dayjs().endOf('month').format('YYYY-MM-DD'))
const stats = ref({})

async function load() {
  try {
    stats.value = await api.revenue.stats({ start: start.value, end: end.value })
  } catch (e) {
    console.error(e)
  }
}

function channelPercent(c) {
  const total = stats.value.byChannel?.reduce((s, x) => s + Number(x.revenue), 0) || 1
  return Math.round(Number(c.revenue) / total * 100)
}
function channelColor(ch) { return CHANNEL_COLORS[ch] || '#9E9E9E' }
function barHeight(m) {
  const max = Math.max(...(stats.value.byMonth?.map(x => Number(x.revenue)) || [1]), 1)
  return Math.max(10, Number(m.revenue) / max * 180)
}

onMounted(load)
</script>

<style scoped>
.ga-2 { gap: 8px; }
.bar {
  width: 100%;
  max-width: 50px;
  border-radius: 4px 4px 0 0;
  transition: height 0.3s;
}
</style>
