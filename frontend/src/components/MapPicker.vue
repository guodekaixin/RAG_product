<template>
  <div class="space-y-2">
    <div v-if="error" class="text-xs text-rose-600 bg-rose-50 border border-rose-200 rounded-lg px-3 py-2">{{ error }}</div>
    <div ref="mapEl" class="w-full h-64 rounded-xl bg-slate-100 border border-slate-200"></div>
    <div class="flex items-center gap-2 text-xs text-slate-500">
      <span>点击地图选择位置</span>
      <span v-if="picked" class="text-slate-700">已选：{{ picked.lng.toFixed(6) }}, {{ picked.lat.toFixed(6) }}</span>
      <button
        @click="confirmPick"
        :disabled="!picked || loading"
        class="ml-auto px-3 py-1.5 rounded-lg bg-indigo-600 text-white disabled:opacity-40"
      >
        {{ loading ? '解析地址中...' : '使用该位置' }}
      </button>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { apiService } from '@/api/realService'

const props = defineProps({
  lng: { type: Number, default: null },
  lat: { type: Number, default: null }
})
const emit = defineEmits(['pick'])

const mapEl = ref(null)
const error = ref('')
const picked = ref(null)
const loading = ref(false)
let map = null
let marker = null

const KEY = import.meta.env.VITE_AMAP_KEY
const SECURITY = import.meta.env.VITE_AMAP_SECURITY_JS_CODE

function loadScript() {
  return new Promise((resolve, reject) => {
    if (window.AMap) return resolve()
    window._AMapSecurityConfig = { securityJsCode: SECURITY }
    const s = document.createElement('script')
    s.src = `https://webapi.amap.com/maps?v=2.0&key=${encodeURIComponent(KEY)}&plugin=AMap.Geocoder`
    s.onload = () => resolve()
    s.onerror = () => reject(new Error('高德地图脚本加载失败（检查 Key 与域名白名单）'))
    document.head.appendChild(s)
  })
}

onMounted(async () => {
  if (!KEY || !SECURITY) {
    error.value = '缺少 VITE_AMAP_KEY 或安全密钥，地图不可用'
    return
  }
  try {
    await loadScript()
    map = new window.AMap.Map(mapEl.value, {
      zoom: 12,
      center: [props.lng || 120.155, props.lat || 30.274]
    })
    if (props.lng && props.lat) {
      picked.value = { lng: props.lng, lat: props.lat }
      marker = new window.AMap.Marker({ position: [props.lng, props.lat] })
      map.add(marker)
    }
    map.on('click', (e) => {
      const lng = e.lnglat.getLng()
      const lat = e.lnglat.getLat()
      picked.value = { lng, lat }
      if (marker) map.remove(marker)
      marker = new window.AMap.Marker({ position: [lng, lat] })
      map.add(marker)
    })
  } catch (e) {
    error.value = e.message
  }
})

onUnmounted(() => {
  if (map) map.destroy()
})

async function confirmPick() {
  if (!picked.value) return
  loading.value = true
  try {
    const res = await apiService.regeo(picked.value.lng, picked.value.lat)
    emit('pick', {
      lng: picked.value.lng,
      lat: picked.value.lat,
      address: res.formattedAddress
    })
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}
</script>
