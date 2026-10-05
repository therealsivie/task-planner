<script setup lang="ts">
import { useNotifications } from '@/composables/use-notifications'

const { notification, dismiss } = useNotifications()
</script>

<template>
  <div
    v-if="notification"
    :role="notification.kind === 'error' ? 'alert' : 'status'"
    class="fixed right-6 bottom-6 flex max-w-md items-start gap-3 rounded-md px-4 py-3 shadow-lg"
    :class="notification.kind === 'error' ? 'bg-error-soft text-error' : 'bg-ok-soft text-ok'"
  >
    <p class="flex-1">{{ notification.message }}</p>
    <button
      type="button"
      class="border-0 bg-transparent p-0 leading-none"
      aria-label="Chiudi"
      @click="dismiss"
    >
      ×
    </button>
  </div>
</template>
