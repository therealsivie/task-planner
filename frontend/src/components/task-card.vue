<script setup lang="ts">
import { computed } from 'vue'
import type { TaskCard, TaskStatus } from '@/api/types'
import { isWebUrl, statusLabel } from '@/utils/status'

const props = defineProps<{ card: TaskCard }>()
const emit = defineEmits<{ advance: [id: number] }>()

const NOTE_LIMIT = 120

const STATUS_CLASSES: Record<TaskStatus, string> = {
  NON_SCHEDULATO: 'cursor-not-allowed border-dashed border-todo',
  DA_FARE: 'border-todo',
  IN_LAVORAZIONE: 'border-doing bg-linear-to-r from-doing from-50% to-transparent to-50%',
  FATTO: 'border-done bg-done',
}

const done = computed(() => props.card.status === 'FATTO')
const label = computed(() => statusLabel(props.card.status))
const externalUrl = computed(() => (isWebUrl(props.card.externalUrl) ? props.card.externalUrl : null))
/** Come #strings.abbreviate dei vecchi template: 117 caratteri più "...", 120 in tutto. */
const note = computed(() => {
  const text = props.card.latestNote
  if (text === null || text.length <= NOTE_LIMIT) {
    return text
  }
  return `${text.slice(0, NOTE_LIMIT - 3)}...`
})
</script>

<template>
  <article
    class="mb-2 flex gap-2 rounded-md border border-line bg-surface p-2"
    :class="{ 'opacity-50': done, 'border-l-4 border-l-error': card.overdue }"
  >
    <button
      type="button"
      class="size-4.5 shrink-0 rounded-full border-2 p-0"
      :class="STATUS_CLASSES[card.status]"
      :disabled="card.status === 'NON_SCHEDULATO'"
      :title="label"
      :aria-label="`Stato: ${label}`"
      @click="emit('advance', card.id)"
    ></button>
    <div class="min-w-0 flex-1">
      <RouterLink
        :to="`/tasks/${card.id}`"
        class="font-semibold wrap-anywhere text-ink"
        :class="{ 'line-through': done }"
      >
        {{ card.title }}
      </RouterLink>
      <a
        v-if="externalUrl"
        :href="externalUrl"
        target="_blank"
        rel="noopener noreferrer"
        title="Apri nel gestionale"
        class="ml-1"
        >↗</a
      >
      <span
        v-if="card.project"
        class="mt-1 block w-fit rounded-full bg-badge px-2 text-xs text-badge-ink"
      >
        {{ card.project }}
      </span>
      <p v-if="note" class="mt-1 text-sm wrap-anywhere text-muted">{{ note }}</p>
    </div>
  </article>
</template>
