import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import farmerNews from './api/farmer-news.js'

// https://vitejs.dev/config/
export default defineConfig({
  plugins: [react(), {
    name: 'farmer-news-dev',
    configureServer(server) {
      server.middlewares.use('/api/farmer-news', (req, res) => { void farmerNews(req, res) })
    },
  }],
  server: {
    proxy: {
      '/gradio-api': {
        target: 'https://selva1909-crop-prediction.hf.space',
        changeOrigin: true,
        ws: true,
        secure: true,
        rewrite: (path) => path.replace(/^\/gradio-api/, ''),
      },
      // Proxy API requests to FastAPI backend during development
      '/api': {
        target: 'http://localhost:8000',
        changeOrigin: true,
      },
    },
  },
})
