import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../contexts/AuthContext';

const LoginPage = () => {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const navigate = useNavigate();
  const { login } = useAuth();

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError("");
    try {
      await login({ email, password });
      navigate('/main');
    } catch (err: any) {
      console.error(err);
      setError("Invalid email or password.");
    }
  };

  const handleGoogleLogin = () => {
    // TODO: Implement Social Login
    alert("Social Login not yet implemented.");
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
        <h1 className="text-2xl font-light text-[#c9d1d9] tracking-tight">Sign in to Loggy</h1>
      </div>

      {/* 로그인 카드 */}
      <div className="w-full max-w-[340px] z-10">
        <div className="bg-[#161b22] border border-[#30363d] rounded-xl p-5 shadow-xl">

          {/* 1. 이메일 로그인 폼 (위로 이동) */}
          <form onSubmit={handleSubmit} className="space-y-4">
            {error && <div className="text-red-500 text-xs text-center">{error}</div>}
            <div>
              <label className="block text-sm font-medium text-[#c9d1d9] mb-1.5">Email address</label>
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
                <label className="block text-sm font-medium text-[#c9d1d9]">Password</label>
                <a href="#" className="text-xs text-[#58a6ff] hover:underline hover:text-[#79c0ff]">Forgot password?</a>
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
              Sign in
            </button>
          </form>

          {/* 2. 구분선 (중간) */}
          <div className="relative flex py-4 items-center">
            <div className="flex-grow border-t border-[#30363d]"></div>
            <span className="flex-shrink mx-4 text-xs text-[#8b949e] uppercase">or</span>
            <div className="flex-grow border-t border-[#30363d]"></div>
          </div>

          {/* 3. 구글 로그인 버튼 (아래로 이동) */}
          <button
            onClick={handleGoogleLogin}
            className="w-full bg-[#21262d] hover:bg-[#30363d] text-[#c9d1d9] font-medium py-2.5 px-4 rounded-md border border-[#30363d] transition-all flex items-center justify-center gap-3 group"
          >
            <svg className="w-4 h-4" viewBox="0 0 24 24" xmlns="http://www.w3.org/2000/svg">
              <path d="M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z" fill="#4285F4" />
              <path d="M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z" fill="#34A853" />
              <path d="M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.07H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.93l2.85-2.22.81-.62z" fill="#FBBC05" />
              <path d="M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.07l3.66 2.84c.87-2.6 3.3-4.53 6.16-4.53z" fill="#EA4335" />
            </svg>
            <span className="group-hover:text-white transition-colors">Sign in with Google</span>
          </button>

        </div>

        {/* 하단 링크 */}
        <div className="mt-6 border border-[#30363d] rounded-xl p-4 text-center text-sm text-[#c9d1d9] bg-[#0d1117]/50">
          New to Loggy?
          <span onClick={() => navigate('/signup')} className="text-[#58a6ff] hover:text-[#79c0ff] hover:underline ml-1 font-medium cursor-pointer">Create an account</span>
        </div>

        <div className="mt-8 flex justify-center gap-4 text-xs text-[#8b949e]">
          <a href="#" className="hover:text-[#58a6ff] hover:underline">Terms</a>
          <a href="#" className="hover:text-[#58a6ff] hover:underline">Privacy</a>
          <a href="#" className="hover:text-[#58a6ff] hover:underline">Security</a>
          <a href="#" className="hover:text-[#58a6ff] hover:underline">Contact</a>
        </div>

      </div>
    </div>
  );
};

export default LoginPage;