import { defineConfig } from 'vite';
import { viteSingleFile } from 'vite-plugin-singlefile';
import { copyFileSync, existsSync, unlinkSync } from 'node:fs';
import { resolve } from 'node:path';

function copyOfflineHtml() {
  return {
    name: 'copy-offline-html',
    closeBundle() {
      const from = resolve('dist/index.html');
      const to = resolve('open.html');
      if (!existsSync(from)) return;
      copyFileSync(from, to);
      const legacy = resolve('открыть.html');
      if (existsSync(legacy)) {
        try {
          unlinkSync(legacy);
        } catch {
          // ignore
        }
      }
      console.log('\n✓ Offline-сборка: open.html (без живого backend)\n');
    },
  };
}

export default defineConfig({
  base: './',
  plugins: [viteSingleFile(), copyOfflineHtml()],
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
  build: {
    assetsInlineLimit: 100000000,
    cssCodeSplit: false,
  },
});
