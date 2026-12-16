import { defineConfig } from 'vitest/config'
import react from '@vitejs/plugin-react'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  server: {
    // In development, requests to /api are forwarded to the Spring Boot backend,
    // so the browser sees a single address and no CORS rules are involved.
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
  test: {
    // jsdom is a pretend browser that runs inside Node, so tests need no real browser.
    environment: 'jsdom',
    setupFiles: './src/test/setup.js',
    // Undo any fake (mocked) behavior after every test.
    restoreMocks: true,
  },
})