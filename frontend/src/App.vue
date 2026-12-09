<template>
  <div class="min-h-screen flex flex-col">
    <!-- 全局 RAG 降级提示条（不阻断正常浏览） -->
    <div
      v-if="authStore.ragDegraded"
      class="bg-amber-50 border-b border-amber-200 px-4 py-2 text-amber-800 text-sm flex items-center justify-between"
    >
      <div class="flex items-center gap-2">
        <AlertTriangle class="w-4 h-4 text-amber-600 shrink-0" />
        <span>{{ authStore.ragDegradedMsg }}</span>
      </div>
      <button
        @click="authStore.setRagDegraded(false)"
        class="text-amber-600 hover:text-amber-900 text-xs underline"
      >
        关闭提示
      </button>
    </div>

    <!-- 全局 Toast 通知 -->
    <Transition name="fade">
      <div
        v-if="authStore.toast.show"
        :class="[
          'fixed top-5 right-5 z-50 px-4 py-2.5 rounded-lg shadow-lg text-sm font-medium flex items-center gap-2 border',
          authStore.toast.type === 'error'
            ? 'bg-red-50 text-red-700 border-red-200'
            : authStore.toast.type === 'warning'
            ? 'bg-amber-50 text-amber-700 border-amber-200'
            : 'bg-slate-800 text-white border-slate-700'
        ]"
      >
        <span>{{ authStore.toast.message }}</span>
      </div>
    </Transition>

    <router-view />
  </div>
</template>

<script setup>
import { AlertTriangle } from 'lucide-vue-next'
import { useAuthStore } from '@/stores/auth'

const authStore = useAuthStore()
</script>

<style scoped>
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.25s ease, transform 0.25s ease;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
  transform: translateY(-8px);
}
</style>
