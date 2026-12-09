import react from '@vitejs/plugin-react';
import { defineConfig } from 'vite';
import tailwindcss from '@tailwindcss/vite';

// https://vite.dev/config/
export default defineConfig({
    plugins: [react(), tailwindcss()],
    server: {
        proxy: {
            // Development only: the browser calls /api on the Vite server,
            // which forwards the request to the backend. One origin, so no CORS.
            '/api': 'http://localhost:8080',
        },
    },
});
