export default defineNuxtConfig({
  compatibilityDate: '2025-01-01',
  devtools: { enabled: false },
  telemetry: false,
  ssr: false,
  runtimeConfig: {
    public: {
      apiBase: process.env.NUXT_PUBLIC_API_BASE || 'http://localhost:8104/api',
    },
  },
  app: {
    head: {
      title: 'MedRecord — Interoperable Health Records',
    },
  },
});
