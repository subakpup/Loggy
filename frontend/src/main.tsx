import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { GoogleOAuthProvider } from '@react-oauth/google'
import './index.css'
import App from './App.tsx'

/**
 * Google OAuth Client ID
 * .env 파일의 VITE_GOOGLE_CLIENT_ID 환경변수에서 로드
 * Google Cloud Console에서 발급받은 OAuth 2.0 클라이언트 ID
 */
const GOOGLE_CLIENT_ID = import.meta.env.VITE_GOOGLE_CLIENT_ID

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    {/* GoogleOAuthProvider: 앱 전체에서 Google OAuth 기능 사용 가능하게 함 */}
    <GoogleOAuthProvider clientId={GOOGLE_CLIENT_ID}>
      <App />
    </GoogleOAuthProvider>
  </StrictMode>,
)
