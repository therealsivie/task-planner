<script setup lang="ts">
import { computed } from 'vue'
import type { OverdueView } from '@/api/types'
import { formatWeekdayDayMonth } from '@/utils/dates'

const props = defineProps<{ overdue: OverdueView }>()
const emit = defineEmits<{ move: [id: number | null] }>()

const moveLabel = computed(() =>
  props.overdue.target === props.overdue.today ? 'Sposta a oggi' : 'Sposta a lunedì',
)
</script>

<template>
  <section
    v-if="overdue.tasks.length > 0"
    class="mb-4 rounded-lg border border-overdue-line bg-overdue px-4 py-3"
  >
    <h2 class="mb-2 font-semibold">Task scaduti</h2>
    <ul class="mb-2">
      <li v-for="task in overdue.tasks" :key="task.id" class="flex items-center gap-3 py-1">
        <RouterLink :to="`/tasks/${task.id}`">{{ task.title }}</RouterLink>
        <span v-if="task.day" class="text-muted">{{ formatWeekdayDayMonth(task.day) }}</span>
        <button type="button" @click="emit('move', task.id)">{{ moveLabel }}</button>
      </li>
    </ul>
    <button type="button" @click="emit('move', null)">Sposta tutti</button>
  </section>
</template>
