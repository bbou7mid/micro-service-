
import process from 'node:process'
import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
    plugins: [react()],

    server: {
        port: 5173,

        proxy: {
            '/api': {
                target: process.env.GATEWAY_URL || 'http://localhost:8080',
                changeOrigin: true,
            },
            // chat en direct (MS7)
            '/ws': {
                target: process.env.GATEWAY_URL || 'http://localhost:8080',
                changeOrigin: true,
                ws: true,
            },
        },
    },
})
