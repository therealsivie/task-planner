<script setup lang="ts">
import { ref } from 'vue'
import { errorMessage, importFile } from '@/api/client'
import type { ImportResult } from '@/api/types'
import { useNotifications } from '@/composables/use-notifications'

const { notify } = useNotifications()
const file = ref<File | null>(null)
const result = ref<ImportResult | null>(null)
const importing = ref(false)

function pick(event: Event): void {
  file.value = (event.target as HTMLInputElement).files?.[0] ?? null
}

async function submit(): Promise<void> {
  if (!file.value) {
    return
  }
  importing.value = true
  try {
    result.value = await importFile(file.value)
  } catch (e) {
    notify('error', errorMessage(e))
  } finally {
    importing.value = false
  }
}
</script>

<template>
  <div class="max-w-180">
    <h1 class="mb-2 text-2xl font-semibold">Importa task</h1>
    <p class="mb-4">
      Carica un file JSON (un array di task o un singolo task) oppure un CSV separato da
      <code>;</code> con le colonne <code>id;title;project;status;url</code>. I task già importati e
      quelli chiusi vengono saltati.
    </p>

    <form class="mb-6 flex flex-col gap-2" @submit.prevent="submit">
      <input
        type="file"
        accept=".json,.csv,application/json,text/csv"
        required
        aria-label="File JSON o CSV"
        @change="pick"
      />
      <button type="submit" class="self-start" :disabled="importing">Importa</button>
    </form>

    <section v-if="result">
      <h2 class="mb-2 text-lg font-semibold">Riepilogo</h2>
      <dl class="mb-3 grid grid-cols-[auto_1fr] gap-x-4 gap-y-1">
        <dt class="font-semibold">Importati</dt>
        <dd>{{ result.imported }}</dd>
        <dt class="font-semibold">Saltati (già presenti)</dt>
        <dd>{{ result.skipped }}</dd>
        <dt class="font-semibold">Esclusi (chiusi)</dt>
        <dd>{{ result.excluded }}</dd>
        <dt class="font-semibold">Errori</dt>
        <dd>{{ result.errors.length }}</dd>
      </dl>
      <ul
        v-if="result.errors.length > 0"
        class="mb-3 rounded-md bg-error-soft px-3 py-2 text-error"
      >
        <li v-for="(message, index) in result.errors" :key="index">{{ message }}</li>
      </ul>
      <RouterLink to="/week">Vai alla settimana</RouterLink>
    </section>
  </div>
</template>
