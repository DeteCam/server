import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

export default defineConfig({
  plugins: [react()],
  // 화면을 고칠 때(npm run dev)는 docker compose로 켠 서버에 요청을 넘긴다
  server: { proxy: { '/api': 'http://localhost:8080' } },
})
