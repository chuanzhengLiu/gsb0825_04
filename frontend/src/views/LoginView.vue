<template>
  <v-main>
    <v-container fluid class="fill-height" style="background: linear-gradient(135deg, #2E7D5B 0%, #6D8B74 100%)">
      <v-row justify="center" align="center" no-gutters style="height: 100%">
        <v-col cols="11" sm="7" md="5" lg="4">
          <v-card rounded="xl" elevation="12" class="pa-4 pa-md-6">
            <div class="text-center mb-5">
              <v-icon size="52" color="primary">mdi-home-city</v-icon>
              <div class="text-h5 font-weight-bold mt-2">InnFlow</div>
              <div class="text-body-2 text-medium-emphasis">民宿房态与清洁排班管理系统</div>
            </div>
            <v-form @submit.prevent="onLogin">
              <v-text-field
                v-model="username"
                label="用户名"
                prepend-inner-icon="mdi-account"
                variant="outlined"
                density="comfortable"
                class="mb-3"
                hide-details="auto"
              />
              <v-text-field
                v-model="password"
                :type="showPwd ? 'text' : 'password'"
                label="密码"
                prepend-inner-icon="mdi-lock"
                :append-inner-icon="showPwd ? 'mdi-eye-off' : 'mdi-eye'"
                variant="outlined"
                density="comfortable"
                class="mb-4"
                @click:append="showPwd = !showPwd"
                @keyup.enter="onLogin"
              />
              <v-btn
                block
                size="large"
                color="primary"
                variant="flat"
                class="text-none font-weight-bold"
                :loading="loading"
                type="submit"
              >
                登 录
              </v-btn>
            </v-form>
            <v-alert type="error" density="compact" variant="tonal" class="mt-4" v-if="error">
              {{ error }}
            </v-alert>
            <v-divider class="my-4" />
            <div class="text-caption text-medium-emphasis text-center">
              <div>演示账号：manager / manager123（店长）</div>
              <div>cleaner1 / cleaner123（保洁员）</div>
            </div>
          </v-card>
        </v-col>
      </v-row>
    </v-container>
  </v-main>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../store/auth'

const router = useRouter()
const auth = useAuthStore()
const username = ref('manager')
const password = ref('manager123')
const showPwd = ref(false)
const loading = ref(false)
const error = ref('')

async function onLogin() {
  error.value = ''
  loading.value = true
  try {
    await auth.login(username.value.trim(), password.value)
    router.push(auth.isManager ? '/calendar' : '/my-tasks')
  } catch (e) {
    error.value = e.message || '登录失败'
  } finally {
    loading.value = false
  }
}
</script>
