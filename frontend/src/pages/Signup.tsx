import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { CheckCircle2, AlertCircle } from 'lucide-react';
import { signup } from '../api/auth';

const SignupPage = () => {
  const navigate = useNavigate();
  const [email, setEmail] = useState("");
  const [displayName, setDisplayName] = useState("");
  const [password, setPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [agreeTerms, setAgreeTerms] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  const isPasswordMatch = password && confirmPassword && password === confirmPassword;
  const isFormValid = email && displayName && password && isPasswordMatch && agreeTerms;

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!isFormValid) return;

    setLoading(true);
    setError("");

    try {
      await signup({ email, password, displayName });
      navigate('/login');
    } catch (err: any) {
      setError(err.response?.data?.msg || "회원가입에 실패했습니다.");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-[#0d1117] flex flex-col items-center justify-center p-4 font-sans selection:bg-[#58a6ff] selection:text-white relative overflow-hidden">
      
      <div className="absolute top-0 right-1/2 translate-x-1/2 w-[800px] h-[800px] bg-purple-500/10 rounded-full blur-[120px] pointer-events-none" />

      {/* 헤더 */}
      <div className="mb-6 text-center z-10">
        <div className="w-10 h-10 bg-white rounded-full flex items-center justify-center text-[#0d1117] font-bold text-xl mx-auto mb-4 shadow-[0_0_20px_rgba(255,255,255,0.2)]">
          L
        </div>
        <h1 className="text-2xl font-light text-[#c9d1d9] tracking-tight">Create your account</h1>
        <p className="text-sm text-[#8b949e] mt-2">Join the Loggy developer community</p>
      </div>

      {/* 회원가입 카드 */}
      <div className="w-full max-w-[400px] z-10">
        <div className="bg-[#161b22] border border-[#30363d] rounded-xl p-6 shadow-xl">
          
          {/* 1. 입력 폼 (위로 이동) */}
          <form onSubmit={handleSubmit} className="space-y-4">
            
            {/* 이메일 */}
            <div>
              <label className="block text-sm font-medium text-[#c9d1d9] mb-1.5">Email address</label>
              <input 
                type="email" 
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                className="w-full bg-[#0d1117] border border-[#30363d] rounded-md py-2 pl-3 pr-3 text-sm text-[#c9d1d9] focus:outline-none focus:ring-2 focus:ring-[#58a6ff] focus:border-transparent transition-all"
              />
            </div>

            {/* 닉네임 */}
            <div>
              <label className="block text-sm font-medium text-[#c9d1d9] mb-1.5">Display Name</label>
              <input 
                type="text" 
                value={displayName}
                onChange={(e) => setDisplayName(e.target.value)}
                placeholder="e.g. GitMaster"
                className="w-full bg-[#0d1117] border border-[#30363d] rounded-md py-2 pl-3 pr-3 text-sm text-[#c9d1d9] focus:outline-none focus:ring-2 focus:ring-[#58a6ff] focus:border-transparent transition-all"
              />
            </div>

            {/* 비밀번호 */}
            <div>
              <label className="block text-sm font-medium text-[#c9d1d9] mb-1.5">Password</label>
              <input 
                type="password" 
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                className="w-full bg-[#0d1117] border border-[#30363d] rounded-md py-2 pl-3 pr-3 text-sm text-[#c9d1d9] focus:outline-none focus:ring-2 focus:ring-[#58a6ff] focus:border-transparent transition-all"
              />
              <p className="text-xs text-[#8b949e] mt-1.5">
                Make sure it's at least 8 characters including a number and a lowercase letter.
              </p>
            </div>

            {/* 비밀번호 확인 */}
            <div>
              <label className="block text-sm font-medium text-[#c9d1d9] mb-1.5">Confirm Password</label>
              <div className="relative">
                <input 
                  type="password" 
                  value={confirmPassword}
                  onChange={(e) => setConfirmPassword(e.target.value)}
                  className={`w-full bg-[#0d1117] border rounded-md py-2 pl-3 pr-10 text-sm text-[#c9d1d9] focus:outline-none focus:ring-2 focus:border-transparent transition-all
                    ${confirmPassword && !isPasswordMatch ? 'border-[#f78166] focus:ring-[#f78166]' : 'border-[#30363d] focus:ring-[#58a6ff]'}`}
                />
                {confirmPassword && (
                  <div className="absolute right-3 top-1/2 -translate-y-1/2">
                    {isPasswordMatch ? (
                      <CheckCircle2 size={16} className="text-[#3fb950]" />
                    ) : (
                      <AlertCircle size={16} className="text-[#f78166]" />
                    )}
                  </div>
                )}
              </div>
            </div>

            {/* 약관 동의 */}
            <div className="flex items-start gap-3 pt-2">
               <div className="relative flex items-center">
                  <input 
                    type="checkbox" 
                    id="terms"
                    checked={agreeTerms}
                    onChange={(e) => setAgreeTerms(e.target.checked)}
                    className="h-4 w-4 rounded border-[#30363d] bg-[#0d1117] text-[#238636] focus:ring-0 cursor-pointer accent-[#238636]" 
                  />
               </div>
               <label htmlFor="terms" className="text-xs text-[#8b949e] leading-snug cursor-pointer select-none">
                  By creating an account, you agree to the <a href="#" className="text-[#58a6ff] hover:underline">Terms of Service</a>.
               </label>
            </div>

            {error && (
              <div className="text-sm text-[#f78166] bg-[#f7816620] border border-[#f78166] rounded-md p-2 text-center">
                {error}
              </div>
            )}

            <button
              type="submit"
              disabled={!isFormValid || loading}
              className={`w-full font-bold py-2.5 px-4 rounded-md transition-all shadow-sm flex items-center justify-center gap-2
                ${isFormValid && !loading
                  ? 'bg-[#238636] hover:bg-[#2ea043] text-white cursor-pointer'
                  : 'bg-[#21262d] text-[#8b949e] border border-[#30363d] cursor-not-allowed'}`}
            >
              {loading ? 'Creating account...' : 'Create account'}
            </button>
          </form>

          {/* 2. 구분선 (중간) */}
          <div className="relative flex py-4 items-center">
            <div className="flex-grow border-t border-[#30363d]"></div>
            <span className="flex-shrink mx-4 text-xs text-[#8b949e] uppercase">or</span>
            <div className="flex-grow border-t border-[#30363d]"></div>
          </div>

          {/* 3. 구글로 시작하기 (아래로 이동) */}
          <button className="w-full bg-[#21262d] hover:bg-[#30363d] text-[#c9d1d9] font-medium py-2.5 px-4 rounded-md border border-[#30363d] transition-all flex items-center justify-center gap-3 group">
            <svg className="w-4 h-4" viewBox="0 0 24 24" xmlns="http://www.w3.org/2000/svg">
              <path d="M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z" fill="#4285F4" />
              <path d="M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z" fill="#34A853" />
              <path d="M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.07H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.93l2.85-2.22.81-.62z" fill="#FBBC05" />
              <path d="M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.07l3.66 2.84c.87-2.6 3.3-4.53 6.16-4.53z" fill="#EA4335" />
            </svg>
            <span className="group-hover:text-white transition-colors">Sign up with Google</span>
          </button>

        </div>

        {/* 하단 링크 */}
        <div className="mt-6 text-center text-sm text-[#c9d1d9]">
          Already have an account? 
          <a href="#" className="text-[#58a6ff] hover:text-[#79c0ff] hover:underline ml-1 font-medium">Sign in</a>
        </div>

      </div>
    </div>
  );
};

export default SignupPage;