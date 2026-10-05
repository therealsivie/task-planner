<script setup lang="ts">
import AppNav from '@/components/app-nav.vue'
import NotificationToast from '@/components/notification-toast.vue'
</script>

<template>
  <AppNav />
  <main class="px-6 pt-4 pb-12">
    <RouterView />
  </main>
  <NotificationToast />
</template>
