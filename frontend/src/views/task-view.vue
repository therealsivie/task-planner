<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { addNote, deleteTask, errorMessage, getProjects, getTask, renameTask } from '@/api/client'
import type { TaskDetail } from '@/api/types'
import { useApiResource } from '@/composables/use-api-resource'
import { useNotifications } from '@/composables/use-notifications'
import { formatDateTime, formatLongDate } from '@/utils/dates'
import { isWebUrl, statusLabel } from '@/utils/status'

const props = defineProps<{ id: number }>()

const router = useRouter()
const { notify } = useNotifications()
const { data: task, loading, error } = useApiResource(
  () => getTask(props.id),
  () => props.id,
)
const { data: projects } = useApiResource(getProjects)

const title = ref('')
const project = ref('')
const note = ref('')

watch(task, (value) => {
  if (value) {
    title.value = value.title
    project.value = value.project ?? ''
  }
})

const externalUrl = computed(() =>
  task.value && isWebUrl(task.value.externalUrl) ? task.value.externalUrl : null,
)
const weekLink = computed(() =>
  task.value?.day ? { path: '/week', query: { date: task.value.day } } : '/week',
)

/** Le risposte di dettaglio contengono già il task aggiornato: niente seconda GET. */
async function update(action: () => Promise<TaskDetail>, message: string): Promise<boolean> {
  try {
    task.value = await action()
    notify('ok', message)
    return true
  } catch (e) {
    notify('error', errorMessage(e))
    return false
  }
}

async function save(): Promise<void> {
  await update(() => renameTask(props.id, title.value, project.value || null), 'Task salvato')
}

async function submitNote(): Promise<void> {
  if (await update(() => addNote(props.id, note.value), 'Nota aggiunta')) {
    note.value = ''
  }
}

async function remove(): Promise<void> {
  if (!confirm('Eliminare il task e tutte le sue note?')) {
    return
  }
  try {
    await deleteTask(props.id)
    notify('ok', 'Task eliminato')
    await router.push('/week')
  } catch (e) {
    notify('error', errorMessage(e))
  }
}
</script>

<template>
  <div class="max-w-180">
    <p v-if="error" class="mb-3 rounded-md bg-error-soft px-3 py-2 text-error">{{ error }}</p>

    <template v-if="task">
      <p class="flex gap-4">
        <RouterLink :to="weekLink">← Settimana</RouterLink>
        <a v-if="externalUrl" :href="externalUrl" target="_blank" rel="noopener noreferrer"
          >Apri nel gestionale ↗</a
        >
      </p>
      <h1 class="mt-3 text-2xl font-semibold wrap-anywhere">{{ task.title }}</h1>
      <p class="mb-4 text-muted">
        {{ statusLabel(task.status) }} ·
        {{ task.day ? formatLongDate(task.day) : 'Senza giorno' }}
      </p>

      <form class="mb-4 flex flex-col gap-2" @submit.prevent="save">
        <label class="flex flex-col gap-1">
          Titolo
          <input v-model="title" required maxlength="200" />
        </label>
        <label class="flex flex-col gap-1">
          Progetto
          <input v-model="project" list="task-projects" maxlength="200" />
        </label>
        <datalist id="task-projects">
          <option v-for="name in projects ?? []" :key="name" :value="name"></option>
        </datalist>
        <button type="submit" class="self-start">Salva</button>
      </form>

      <h2 class="mb-2 text-lg font-semibold">Note di avanzamento</h2>
      <form class="mb-4 flex flex-col gap-2" @submit.prevent="submitNote">
        <textarea
          v-model="note"
          required
          maxlength="4000"
          rows="3"
          placeholder="Dove sono arrivato…"
          aria-label="Nota"
        ></textarea>
        <button type="submit" class="self-start">Aggiungi nota</button>
      </form>
      <ul class="mb-6">
        <li
          v-for="(item, index) in task.notes"
          :key="index"
          class="border-b border-line py-2 whitespace-pre-wrap"
        >
          <time :datetime="item.createdAt" class="block text-xs text-muted">
            {{ formatDateTime(item.createdAt) }}
          </time>
          {{ item.text }}
        </li>
        <li v-if="task.notes.length === 0" class="text-muted">Nessuna nota</li>
      </ul>

      <button type="button" class="border-error text-error" @click="remove">Elimina task</button>
    </template>
    <p v-else-if="loading" class="text-muted">Caricamento…</p>
  </div>
</template>
