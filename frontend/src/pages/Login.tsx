import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { GoogleLogin } from '@react-oauth/google';
import type { CredentialResponse } from '@react-oauth/google';
import { useAuth } from '../contexts/AuthContext';

const LoginPage = () => {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const navigate = useNavigate();
  const { login, socialLogin } = useAuth();

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError("");
    try {
      await login({ email, password });
      navigate('/');
    } catch (err) {
      console.error(err);
      setError("Invalid email or password.");
    }
  };

  /**
   * Google 로그인 성공 핸들러
   * GoogleLogin 컴포넌트에서 로그인 성공 시 호출됨
   * credential (ID Token)을 받아 백엔드 인증 수행
   *
   * @param response - Google OAuth 응답 (credential: ID Token 포함)
   */
  const handleGoogleSuccess = async (response: CredentialResponse) => {
    // credential이 없으면 에러 처리
    if (!response.credential) {
      setError("Google 인증 정보를 받지 못했습니다.");
      return;
    }

    setError("");
    try {
      // ID Token을 백엔드로 전송하여 인증
      await socialLogin(response.credential);
      navigate('/');
    } catch (err) {
      console.error('Google login failed:', err);
      setError("Google 로그인에 실패했습니다.");
    }
  };

  return (
    <div className="min-h-screen bg-[#0d1117] flex flex-col items-center justify-center p-4 font-sans selection:bg-[#58a6ff] selection:text-white relative overflow-hidden">

      {/* 배경 효과 */}
      <div className="absolute top-0 left-1/2 -translate-x-1/2 w-[600px] h-[600px] bg-blue-500/10 rounded-full blur-[100px] pointer-events-none" />

      {/* 로고 영역 */}
      <div className="mb-8 text-center z-10">
        <div className="w-12 h-12 bg-white rounded-full flex items-center justify-center text-[#0d1117] font-bold text-2xl mx-auto mb-4 shadow-[0_0_20px_rgba(255,255,255,0.2)]">
          L
        </div>
        <h1 className="text-2xl font-light text-[#c9d1d9] tracking-tight">Loggy에 로그인</h1>
      </div>

      {/* 로그인 카드 */}
      <div className="w-full max-w-[340px] z-10">
        <div className="bg-[#161b22] border border-[#30363d] rounded-xl p-5 shadow-xl">

          {/* 1. 이메일 로그인 폼 (위로 이동) */}
          <form onSubmit={handleSubmit} className="space-y-4">
            {error && <div className="text-red-500 text-xs text-center">{error}</div>}
            <div>
              <label className="block text-sm font-medium text-[#c9d1d9] mb-1.5">이메일 주소</label>
              <input
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                className="w-full bg-[#0d1117] border border-[#30363d] rounded-md py-2 px-3 text-sm text-[#c9d1d9] focus:outline-none focus:ring-2 focus:ring-[#58a6ff] focus:border-transparent transition-all"
                autoFocus
              />
            </div>

            <div>
              <div className="flex justify-between items-center mb-1.5">
                <label className="block text-sm font-medium text-[#c9d1d9]">비밀번호</label>
                <a href="#" className="text-xs text-[#58a6ff] hover:underline hover:text-[#79c0ff]">비밀번호를 잊으셨나요?</a>
              </div>
              <input
                type="password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                className="w-full bg-[#0d1117] border border-[#30363d] rounded-md py-2 px-3 text-sm text-[#c9d1d9] focus:outline-none focus:ring-2 focus:ring-[#58a6ff] focus:border-transparent transition-all"
              />
            </div>

            <button
              type="submit"
              className="w-full bg-[#238636] hover:bg-[#2ea043] text-white font-bold py-2 px-4 rounded-md transition-colors shadow-sm"
            >
              로그인
            </button>
          </form>

          {/* 2. 구분선 (중간) */}
          <div className="relative flex py-4 items-center">
            <div className="flex-grow border-t border-[#30363d]"></div>
            <span className="flex-shrink mx-4 text-xs text-[#8b949e] uppercase">또는</span>
            <div className="flex-grow border-t border-[#30363d]"></div>
          </div>

          {/* Google 로그인 버튼 - @react-oauth/google 컴포넌트 사용 */}
          {/* 클릭 시 Google 팝업이 열리고, 로그인 성공 시 handleGoogleSuccess 호출 */}
          <div className="flex justify-center">
            <GoogleLogin
              onSuccess={handleGoogleSuccess}
              onError={() => setError("Google 로그인에 실패했습니다.")}
              theme="filled_black"
              size="large"
              width="300"
              text="signin_with"
            />
          </div>

        </div>

        {/* 하단 링크 */}
        <div className="mt-6 border border-[#30363d] rounded-xl p-4 text-center text-sm text-[#c9d1d9] bg-[#0d1117]/50">
          Loggy가 처음이신가요?
          <span onClick={() => navigate('/signup')} className="text-[#58a6ff] hover:text-[#79c0ff] hover:underline ml-1 font-medium cursor-pointer">계정 만들기</span>
        </div>

        <div className="mt-8 flex justify-center gap-4 text-xs text-[#8b949e]">
          <a href="#" className="hover:text-[#58a6ff] hover:underline">이용약관</a>
          <a href="#" className="hover:text-[#58a6ff] hover:underline">개인정보처리방침</a>
          <a href="#" className="hover:text-[#58a6ff] hover:underline">보안</a>
          <a href="#" className="hover:text-[#58a6ff] hover:underline">문의</a>
        </div>

      </div>
    </div>
  );
};

export default LoginPage;
