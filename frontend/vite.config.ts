import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import tailwindcss from '@tailwindcss/vite';

/**
 * The `/api` proxy is what keeps CORS out of this project entirely.
 *
 * In development the Vite dev server forwards `/api/*` to the Spring Boot app, so the browser only
 * ever talks to one origin. In production nginx does the same job inside the frontend container.
 * Because both environments are same-origin, the backend needs no CORS configuration at all — and
 * there is no `@CrossOrigin` scattered across controllers to get subtly wrong.
 */
export default defineConfig({
  plugins: [react(), tailwindcss()],
  server: {
    port: 5173,
    proxy: {
      '/api': { target: 'http://localhost:8080', changeOrigin: true },
      // Handy while developing: the API console is reachable from the dev server too.
      '/v3/api-docs': { target: 'http://localhost:8080', changeOrigin: true },
      '/swagger-ui': { target: 'http://localhost:8080', changeOrigin: true },
    },
  },
});
