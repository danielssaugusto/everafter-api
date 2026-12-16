import react from '@vitejs/plugin-react';
import { defineConfig } from 'vitest/config';

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    strictPort: true,
    // Mesma origem no navegador: a API não precisa liberar CORS.
    proxy: { '/api': 'http://localhost:8080' },
  },
  build: { assetsInlineLimit: 0 },
  test: { environment: 'jsdom' },
});
