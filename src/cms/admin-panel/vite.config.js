import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  server: {
    // Asculta pe toate interfetele, ca ngrok sa poata accesa dev server-ul.
    host: true,
    // Vite blocheaza request-urile cu Host necunoscut ("This host is not allowed").
    // Permitem domeniile ngrok ca tunelul sa functioneze.
    allowedHosts: ['.ngrok-free.dev', '.ngrok-free.app'],
    // Proxy: tot ce incepe cu /v1 e trimis spre backend-ul local (8080).
    // Astfel frontend-ul si API-ul sunt same-origin prin ngrok => fara CORS,
    // si e nevoie de un singur tunel (doar frontend-ul e expus public).
    proxy: {
      '/v1': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
})
