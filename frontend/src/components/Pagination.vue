<template>
  <div v-if="total > 0" class="flex items-center justify-between pt-4 border-t border-slate-200 text-sm">
    <div class="text-slate-500">
      共 <span class="font-medium text-slate-800">{{ total }}</span> 条记录，第 {{ page }} / {{ totalPages }} 页
    </div>
    <div class="flex items-center gap-1.5">
      <button
        :disabled="page <= 1"
        @click="$emit('update:page', page - 1)"
        class="px-3 py-1.5 rounded border border-slate-300 bg-white text-slate-700 hover:bg-slate-50 disabled:opacity-40 disabled:cursor-not-allowed"
      >
        上一页
      </button>
      <button
        v-for="p in totalPages"
        :key="p"
        @click="$emit('update:page', p)"
        :class="[
          'px-3 py-1.5 rounded border text-sm font-medium',
          p === page
            ? 'bg-indigo-600 text-white border-indigo-600'
            : 'bg-white text-slate-700 border-slate-300 hover:bg-slate-50'
        ]"
      >
        {{ p }}
      </button>
      <button
        :disabled="page >= totalPages"
        @click="$emit('update:page', page + 1)"
        class="px-3 py-1.5 rounded border border-slate-300 bg-white text-slate-700 hover:bg-slate-50 disabled:opacity-40 disabled:cursor-not-allowed"
      >
        下一页
      </button>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  page: { type: Number, required: true },
  pageSize: { type: Number, default: 5 },
  total: { type: Number, required: true }
})

defineEmits(['update:page'])

const totalPages = computed(() => Math.max(1, Math.ceil(props.total / props.pageSize)))
</script>
