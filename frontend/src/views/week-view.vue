<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRoute } from 'vue-router'
import { getOverdue, getProjects, getWeek } from '@/api/client'
import type { IsoDate, TaskCard as Card } from '@/api/types'
import CreateTaskForm from '@/components/create-task-form.vue'
import OverduePanel from '@/components/overdue-panel.vue'
import TaskCard from '@/components/task-card.vue'
import { useApiResource } from '@/composables/use-api-resource'
import { useBoardActions } from '@/composables/use-board-actions'
import { addWeeks, formatDate, formatWeekdayDay } from '@/utils/dates'

interface BoardColumn {
  key: string
  day: IsoDate | null
  today: boolean
  tasks: Card[]
}

const route = useRoute()
const date = computed(() => (typeof route.query.date === 'string' ? route.query.date : undefined))

const { data: week, loading, error, reload: reloadWeek } = useApiResource(
  () => getWeek(date.value),
  date,
)
const { data: overdue, reload: reloadOverdue } = useApiResource(getOverdue)
const { data: projects, reload: reloadProjects } = useApiResource(getProjects)
const { advance, schedule, create, moveOverdue } = useBoardActions(
  reloadWeek,
  reloadOverdue,
  reloadProjects,
)

/** I cinque giorni più la colonna dei non schedulati, che ha day null. */
const columns = computed<BoardColumn[]>(() => {
  if (!week.value) {
    return []
  }
  return [
    ...week.value.days.map((column) => ({
      key: column.date,
      day: column.date,
      today: column.today,
      tasks: column.tasks,
    })),
    { key: 'unscheduled', day: null, today: false, tasks: week.value.unscheduled },
  ]
})

/** Il giorno di partenza viaggia con il drag: un drop sulla stessa colonna non chiama l'API. */
let dragged: { id: number; from: IsoDate | null } | null = null
const over = ref<string | null>(null)

function dragStart(event: DragEvent, card: Card): void {
  dragged = { id: card.id, from: card.day }
  if (event.dataTransfer) {
    // Firefox avvia il drag solo se c'è un dato.
    event.dataTransfer.setData('text/plain', String(card.id))
    event.dataTransfer.effectAllowed = 'move'
  }
}

function drop(column: BoardColumn): void {
  over.value = null
  const task = dragged
  dragged = null
  if (task && task.from !== column.day) {
    void schedule(task.id, column.day)
  }
}

function columnClass(column: BoardColumn): string {
  if (column.day === null) {
    return 'border-dashed border-line bg-page'
  }
  return column.today ? 'border-accent bg-today' : 'border-line bg-surface'
}
</script>

<template>
  <OverduePanel v-if="overdue" :overdue="overdue" @move="moveOverdue" />
  <p v-if="error" class="mb-3 rounded-md bg-error-soft px-3 py-2 text-error">{{ error }}</p>

  <template v-if="week">
    <header class="mt-2 mb-4 flex items-center gap-4">
      <RouterLink
        :to="{ path: '/week', query: { date: addWeeks(week.monday, -1) } }"
        title="Settimana precedente"
        >◀</RouterLink
      >
      <h1 class="text-2xl font-semibold">Settimana del {{ formatDate(week.monday) }}</h1>
      <RouterLink
        :to="{ path: '/week', query: { date: addWeeks(week.monday, 1) } }"
        title="Settimana successiva"
        >▶</RouterLink
      >
      <RouterLink to="/week" class="ml-auto">Oggi</RouterLink>
    </header>

    <CreateTaskForm :day="null" :projects="projects ?? []" :save="create" />

    <div class="overflow-x-auto">
      <div class="grid grid-cols-[repeat(6,minmax(180px,1fr))] items-start gap-3">
        <section
          v-for="column in columns"
          :key="column.key"
          class="min-h-50 rounded-lg border p-2.5"
          :class="[columnClass(column), { 'outline-2 outline-accent outline-dashed': over === column.key }]"
          @dragover.prevent="over = column.key"
          @dragleave="over = null"
          @drop.prevent="drop(column)"
        >
          <h2 class="mb-2.5 text-sm font-semibold capitalize">
            <RouterLink v-if="column.day" :to="{ path: '/day', query: { date: column.day } }">
              {{ formatWeekdayDay(column.day) }}
            </RouterLink>
            <template v-else>Non schedulati</template>
          </h2>
          <div
            v-for="card in column.tasks"
            :key="card.id"
            draggable="true"
            class="cursor-grab"
            @dragstart="dragStart($event, card)"
          >
            <TaskCard :card="card" @advance="advance" />
          </div>
        </section>
      </div>
    </div>
  </template>
  <p v-else-if="loading" class="text-muted">Caricamento…</p>
</template>
