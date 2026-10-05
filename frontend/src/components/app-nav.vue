<script setup lang="ts">
const links = [
  { to: '/week', label: 'Settimana' },
  { to: '/day', label: 'Giorno' },
  { to: '/import', label: 'Importa' },
]
</script>

<template>
  <nav class="flex items-center gap-5 border-b border-line bg-surface px-6 py-3">
    <RouterLink to="/week" class="mr-auto font-bold text-ink">Task planner</RouterLink>
    <RouterLink
      v-for="link in links"
      :key="link.to"
      :to="link.to"
      active-class="font-semibold underline"
    >
      {{ link.label }}
    </RouterLink>
  </nav>
</template>
