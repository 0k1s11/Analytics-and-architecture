import { defineConfig } from 'vite';

export default defineConfig({
  server: {
    port: 5173,
    // Когда появится Spring Boot на :8080 — раскомментируй proxy и выключи mock.
    // proxy: {
    //   '/api': 'http://localhost:8080',
    // },
  },
});
