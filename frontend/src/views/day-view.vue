<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { getDay, getOverdue, getProjects } from '@/api/client'
import CreateTaskForm from '@/components/create-task-form.vue'
import OverduePanel from '@/components/overdue-panel.vue'
import TaskCard from '@/components/task-card.vue'
import { useApiResource } from '@/composables/use-api-resource'
import { useBoardActions } from '@/composables/use-board-actions'
import { addDays, formatLongDate } from '@/utils/dates'
import { statusLabel } from '@/utils/status'

const route = useRoute()
const date = computed(() => (typeof route.query.date === 'string' ? route.query.date : undefined))

const { data: view, loading, error, reload: reloadDay } = useApiResource(
  () => getDay(date.value),
  date,
)
const { data: overdue, reload: reloadOverdue } = useApiResource(getOverdue)
const { data: projects, reload: reloadProjects } = useApiResource(getProjects)
const { advance, create, moveOverdue } = useBoardActions(reloadDay, reloadOverdue, reloadProjects)
</script>

<template>
  <OverduePanel v-if="overdue" :overdue="overdue" @move="moveOverdue" />
  <p v-if="error" class="mb-3 rounded-md bg-error-soft px-3 py-2 text-error">{{ error }}</p>

  <template v-if="view">
    <header class="mt-2 mb-4 flex items-center gap-4">
      <RouterLink
        :to="{ path: '/day', query: { date: addDays(view.date, -1) } }"
        title="Giorno precedente"
        >◀</RouterLink
      >
      <h1 class="text-2xl font-semibold">{{ formatLongDate(view.date) }}</h1>
      <RouterLink
        :to="{ path: '/day', query: { date: addDays(view.date, 1) } }"
        title="Giorno successivo"
        >▶</RouterLink
      >
      <RouterLink to="/day" class="ml-auto">Oggi</RouterLink>
      <RouterLink :to="{ path: '/week', query: { date: view.date } }">Settimana</RouterLink>
    </header>

    <CreateTaskForm :day="view.createDay" :projects="projects ?? []" :save="create" />

    <div class="grid grid-cols-3 gap-3">
      <section
        v-for="group in view.groups"
        :key="group.status"
        class="min-h-50 rounded-lg border border-line bg-surface p-2.5"
      >
        <h2 class="mb-2.5 text-sm font-semibold">
          {{ statusLabel(group.status) }} ({{ group.tasks.length }})
        </h2>
        <TaskCard v-for="card in group.tasks" :key="card.id" :card="card" @advance="advance" />
        <p v-if="group.tasks.length === 0" class="text-muted">Nessun task</p>
      </section>
    </div>
  </template>
  <p v-else-if="loading" class="text-muted">Caricamento…</p>
</template>
