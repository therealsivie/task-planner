<script setup lang="ts">
import { ref, useId, watch } from 'vue'
import type { IsoDate, NewTask } from '@/api/types'

/** `save` è una prop e non un emit: il form deve sapere se svuotarsi, e un emit non restituisce niente. */
const props = defineProps<{
  day: IsoDate | null
  projects: string[]
  save: (task: NewTask) => Promise<boolean>
}>()

const title = ref('')
const project = ref('')
const day = ref(props.day ?? '')
const saving = ref(false)
const listId = useId()

watch(
  () => props.day,
  (value) => {
    day.value = value ?? ''
  },
)

async function submit(): Promise<void> {
  saving.value = true
  const saved = await props.save({
    title: title.value,
    project: project.value || null,
    day: day.value || null,
  })
  saving.value = false
  if (saved) {
    title.value = ''
    project.value = ''
  }
}
</script>

<template>
  <form class="mb-4 flex gap-2" @submit.prevent="submit">
    <input
      v-model="title"
      required
      maxlength="200"
      placeholder="Nuovo task"
      aria-label="Titolo"
      class="flex-1"
    />
    <input
      v-model="project"
      :list="listId"
      maxlength="200"
      placeholder="Progetto"
      aria-label="Progetto"
    />
    <input v-model="day" type="date" aria-label="Giorno" />
    <button type="submit" :disabled="saving">Aggiungi</button>
    <datalist :id="listId">
      <option v-for="name in projects" :key="name" :value="name"></option>
    </datalist>
  </form>
</template>
