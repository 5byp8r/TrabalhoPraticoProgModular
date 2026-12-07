import react from '@vitejs/plugin-react'
import { defineConfig, loadEnv } from 'vite'

export default defineConfig(({ mode }) => {
  const { HOSPITAL_API_TARGET } = loadEnv(mode, process.cwd(), '')
  const proxy = {
    '/api': {
      target: HOSPITAL_API_TARGET || 'http://localhost:8080',
      changeOrigin: true,
      rewrite: (path) => path.replace(/^\/api(?=\/|$)/, ''),
    },
  }

  return { plugins: [react()], server: { proxy }, preview: { proxy } }
})
