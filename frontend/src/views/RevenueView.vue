<template>
  <div>
    <div class="d-flex align-center flex-wrap ga-3 mb-4">
      <h2 class="text-h6">收入统计</h2>
      <v-spacer />
      <v-text-field v-model="from" type="date" label="起" density="compact" hide-details style="max-width:160px" @update:modelValue="load" />
      <v-text-field v-model="to" type="date" label="止" density="compact" hide-details style="max-width:160px" @update:modelValue="load" />
    </div>

    <v-alert v-if="error" type="error" class="mb-4" closable @click:close="error = ''">{{ error }}</v-alert>

    <v-row class="mb-2">
      <v-col cols="12" sm="4">
        <v-card color="primary" theme="dark"><v-card-text>
          <div class="text-caption">总收入</div>
          <div class="text-h5">¥ {{ fmtMoney(data.totalRevenue) }}</div>
        </v-card-text></v-card>
      </v-col>
      <v-col cols="12" sm="4">
        <v-card color="secondary" theme="dark"><v-card-text>
          <div class="text-caption">总间夜数</div>
          <div class="text-h5">{{ data.totalRoomNights || 0 }}</div>
        </v-card-text></v-card>
      </v-col>
      <v-col cols="12" sm="4">
        <v-card color="teal" theme="dark"><v-card-text>
          <div class="text-caption">入住率</div>
          <div class="text-h5">{{ data.occupancyRate || 0 }}%</div>
        </v-card-text></v-card>
      </v-col>
    </v-row>

    <v-row>
      <v-col cols="12" md="4">
        <StatTable title="按渠道" :rows="data.byChannel" />
      </v-col>
      <v-col cols="12" md="4">
        <StatTable title="按房型" :rows="data.byRoomType" />
      </v-col>
      <v-col cols="12" md="4">
        <StatTable title="按月份" :rows="data.byMonth" />
      </v-col>
    </v-row>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, h } from 'vue'
import api from '../api'

const StatTable = {
  props: ['title', 'rows'],
  setup(props) {
    return () => h('div', { class: 'v-card v-card--variant-elevated', style: 'padding:0' }, [
      h('div', { class: 'v-card-title text-subtitle-1' }, props.title),
      h('table', { class: 'stat-table' }, [
        h('thead', h('tr', [h('th', '维度'), h('th', '订单'), h('th', '间夜'), h('th', '收入')])),
        h('tbody', (props.rows || []).length
          ? props.rows.map(r => h('tr', [
              h('td', r.dimension),
              h('td', r.orderCount),
              h('td', r.roomNights),
              h('td', '¥' + Number(r.revenue).toFixed(2))
            ]))
          : [h('tr', h('td', { colspan: 4, class: 'text-center text-grey pa-3' }, '暂无数据'))])
      ])
    ])
  }
}

const today = new Date()
const from = ref(new Date(today.getFullYear(), today.getMonth(), 1).toISOString().substring(0, 10))
const to = ref(today.toISOString().substring(0, 10))
const data = reactive({})
const error = ref('')

function fmtMoney(v) { return Number(v || 0).toFixed(2) }

async function load() {
  error.value = ''
  try {
    const { data: res } = await api.get('/revenue/summary', { params: { from: from.value, to: to.value } })
    Object.assign(data, res)
  } catch (e) {
    error.value = e.response?.data?.message || '加载失败'
  }
}

onMounted(load)
</script>

<style scoped>
.stat-table { width: 100%; border-collapse: collapse; }
.stat-table th, .stat-table td { border-bottom: 1px solid #eee; padding: 6px 12px; text-align: left; font-size: 13px; }
</style>
