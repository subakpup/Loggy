import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { CheckCircle2, AlertCircle, Mail, KeyRound, User, ArrowLeft } from 'lucide-react';
import { GoogleLogin } from '@react-oauth/google';
import type { CredentialResponse } from '@react-oauth/google';
import { signup, checkEmail, sendVerificationCode, verifyVerificationCode } from '../api/auth';
import { useAuth } from '../contexts/AuthContext';

const SignupPage = () => {
  const navigate = useNavigate();
  const { socialLogin } = useAuth();

  // Step 관리 (1: 이메일, 2: 인증코드, 3: 회원정보)
  const [step, setStep] = useState<1 | 2 | 3>(1);

  // Step 1: 이메일
  const [email, setEmail] = useState("");

  // Step 2: 인증 코드
  const [verificationCode, setVerificationCode] = useState("");

  // Step 3: 회원 정보
  const [displayName, setDisplayName] = useState("");
  const [password, setPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [agreeTerms, setAgreeTerms] = useState(false);

  // 공통 상태
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [successMessage, setSuccessMessage] = useState("");

  // 유효성 검사
  const isPasswordMatch = password && confirmPassword && password === confirmPassword;
  const isStep3Valid = displayName && password && password.length >= 8 && isPasswordMatch && agreeTerms;

  // Step 1: 이메일 중복 확인 및 인증 코드 발송
  const handleCheckEmail = async () => {
    if (!email) {
      setError("이메일을 입력해주세요.");
      return;
    }

    setLoading(true);
    setError("");
    setSuccessMessage("");

    try {
      // 이메일 중복 확인
      const emailResult = await checkEmail(email);

      if (!emailResult.available) {
        setError("이미 사용 중인 이메일입니다.");
        return;
      }

      // 인증 코드 발송
      await sendVerificationCode(email);
      setSuccessMessage("인증 코드가 이메일로 발송되었습니다.");
      setStep(2);
    } catch (err: unknown) {
      const error = err as { response?: { data?: { msg?: string } } };
      setError(error.response?.data?.msg || "이메일 확인에 실패했습니다.");
    } finally {
      setLoading(false);
    }
  };

  // Step 2: 인증 코드 확인
  const handleVerifyCode = async () => {
    if (!verificationCode) {
      setError("인증 코드를 입력해주세요.");
      return;
    }

    setLoading(true);
    setError("");
    setSuccessMessage("");

    try {
      const result = await verifyVerificationCode({ email, code: verificationCode });

      if (result.verified) {
        setSuccessMessage("이메일 인증이 완료되었습니다.");
        setStep(3);
      } else {
        setError("인증 코드가 올바르지 않습니다.");
      }
    } catch (err: unknown) {
      const error = err as { response?: { data?: { msg?: string } } };
      setError(error.response?.data?.msg || "인증에 실패했습니다.");
    } finally {
      setLoading(false);
    }
  };

  // 인증 코드 재발송
  const handleResendCode = async () => {
    setLoading(true);
    setError("");
    setSuccessMessage("");

    try {
      await sendVerificationCode(email);
      setSuccessMessage("인증 코드가 재발송되었습니다.");
    } catch (err: unknown) {
      const error = err as { response?: { data?: { msg?: string } } };
      setError(error.response?.data?.msg || "코드 발송에 실패했습니다.");
    } finally {
      setLoading(false);
    }
  };

  // Step 3: 회원가입
  const handleSignup = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!isStep3Valid) return;

    setLoading(true);
    setError("");

    try {
      await signup({ email, password, displayName });
      navigate('/login');
    } catch (err: unknown) {
      const error = err as { response?: { data?: { msg?: string } } };
      setError(error.response?.data?.msg || "회원가입에 실패했습니다.");
    } finally {
      setLoading(false);
    }
  };

  // 이전 단계로 이동
  const handleBack = () => {
    setError("");
    setSuccessMessage("");
    if (step === 2) {
      setStep(1);
      setVerificationCode("");
    } else if (step === 3) {
      setStep(2);
    }
  };

  /**
   * Google 회원가입/로그인 성공 핸들러
   * Google OAuth 인증 완료 시 호출됨
   * credential (ID Token)을 받아 백엔드 인증 수행
   *
   * @param response - Google OAuth 응답 (credential: ID Token 포함)
   */
  const handleGoogleSuccess = async (response: CredentialResponse) => {
    if (!response.credential) {
      setError("Google 인증 정보를 받지 못했습니다.");
      return;
    }

    setLoading(true);
    setError("");

    try {
      // ID Token을 백엔드로 전송하여 인증 (신규 사용자면 자동 회원가입)
      await socialLogin(response.credential);
      navigate('/');
    } catch (err) {
      console.error('Google signup failed:', err);
      setError("Google 회원가입에 실패했습니다.");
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

      {/* Progress Indicator */}
      <div className="flex items-center gap-2 mb-6 z-10">
        {[1, 2, 3].map((s) => (
          <div key={s} className="flex items-center">
            <div className={`w-8 h-8 rounded-full flex items-center justify-center text-sm font-bold transition-all
              ${step >= s
              ? 'bg-[#238636] text-white'
              : 'bg-[#21262d] text-[#8b949e] border border-[#30363d]'}`}
            >
              {step > s ? <CheckCircle2 size={16} /> : s}
            </div>
            {s < 3 && (
              <div className={`w-8 h-0.5 mx-1 transition-all
                ${step > s ? 'bg-[#238636]' : 'bg-[#30363d]'}`}
              />
            )}
          </div>
        ))}
      </div>

      {/* 회원가입 카드 */}
      <div className="w-full max-w-[400px] z-10">
        <div className="bg-[#161b22] border border-[#30363d] rounded-xl p-6 shadow-xl">

          {/* 뒤로가기 버튼 (Step 2, 3에서만) */}
          {step > 1 && (
            <button
              onClick={handleBack}
              className="flex items-center gap-1 text-sm text-[#8b949e] hover:text-white mb-4 transition-colors"
            >
              <ArrowLeft size={16} /> 이전 단계
            </button>
          )}

          {/* Step 1: 이메일 입력 */}
          {step === 1 && (
            <div className="space-y-4">
              <div className="flex items-center gap-2 text-[#58a6ff] mb-2">
                <Mail size={20} />
                <span className="font-medium">이메일 인증</span>
              </div>

              <div>
                <label className="block text-sm font-medium text-[#c9d1d9] mb-1.5">Email address</label>
                <input
                  type="email"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder="you@example.com"
                  className="w-full bg-[#0d1117] border border-[#30363d] rounded-md py-2.5 px-3 text-sm text-[#c9d1d9] focus:outline-none focus:ring-2 focus:ring-[#58a6ff] focus:border-transparent transition-all"
                  onKeyDown={(e) => e.key === 'Enter' && handleCheckEmail()}
                />
              </div>

              {error && (
                <div className="text-sm text-[#f78166] bg-[#f7816620] border border-[#f78166] rounded-md p-2 text-center">
                  {error}
                </div>
              )}

              <button
                onClick={handleCheckEmail}
                disabled={!email || loading}
                className={`w-full font-bold py-2.5 px-4 rounded-md transition-all shadow-sm
                  ${email && !loading
                  ? 'bg-[#238636] hover:bg-[#2ea043] text-white cursor-pointer'
                  : 'bg-[#21262d] text-[#8b949e] border border-[#30363d] cursor-not-allowed'}`}
              >
                {loading ? '확인 중...' : '이메일 확인 및 인증코드 발송'}
              </button>
            </div>
          )}

          {/* Step 2: 인증 코드 확인 */}
          {step === 2 && (
            <div className="space-y-4">
              <div className="flex items-center gap-2 text-[#a371f7] mb-2">
                <KeyRound size={20} />
                <span className="font-medium">인증 코드 확인</span>
              </div>

              <p className="text-sm text-[#8b949e]">
                <span className="text-[#58a6ff] font-medium">{email}</span> 로 발송된 인증 코드를 입력해주세요.
              </p>

              <div>
                <label className="block text-sm font-medium text-[#c9d1d9] mb-1.5">Verification Code</label>
                <input
                  type="text"
                  value={verificationCode}
                  onChange={(e) => setVerificationCode(e.target.value)}
                  placeholder="인증 코드 6자리"
                  maxLength={6}
                  className="w-full bg-[#0d1117] border border-[#30363d] rounded-md py-2.5 px-3 text-sm text-[#c9d1d9] focus:outline-none focus:ring-2 focus:ring-[#a371f7] focus:border-transparent transition-all text-center tracking-widest font-mono text-lg"
                  onKeyDown={(e) => e.key === 'Enter' && handleVerifyCode()}
                />
              </div>

              {error && (
                <div className="text-sm text-[#f78166] bg-[#f7816620] border border-[#f78166] rounded-md p-2 text-center">
                  {error}
                </div>
              )}

              {successMessage && (
                <div className="text-sm text-[#3fb950] bg-[#3fb95020] border border-[#3fb950] rounded-md p-2 text-center">
                  {successMessage}
                </div>
              )}

              <button
                onClick={handleVerifyCode}
                disabled={!verificationCode || loading}
                className={`w-full font-bold py-2.5 px-4 rounded-md transition-all shadow-sm
                  ${verificationCode && !loading
                  ? 'bg-[#238636] hover:bg-[#2ea043] text-white cursor-pointer'
                  : 'bg-[#21262d] text-[#8b949e] border border-[#30363d] cursor-not-allowed'}`}
              >
                {loading ? '확인 중...' : '인증 코드 확인'}
              </button>

              <button
                onClick={handleResendCode}
                disabled={loading}
                className="w-full text-sm text-[#58a6ff] hover:text-[#79c0ff] hover:underline transition-colors"
              >
                인증 코드 재발송
              </button>
            </div>
          )}

          {/* Step 3: 회원 정보 입력 */}
          {step === 3 && (
            <form onSubmit={handleSignup} className="space-y-4">
              <div className="flex items-center gap-2 text-[#3fb950] mb-2">
                <User size={20} />
                <span className="font-medium">회원 정보 입력</span>
              </div>

              <p className="text-sm text-[#8b949e]">
                <CheckCircle2 size={14} className="inline text-[#3fb950] mr-1" />
                이메일 인증 완료: <span className="text-[#58a6ff]">{email}</span>
              </p>

              {/* 닉네임 */}
              <div>
                <label className="block text-sm font-medium text-[#c9d1d9] mb-1.5">Display Name</label>
                <input
                  type="text"
                  value={displayName}
                  onChange={(e) => setDisplayName(e.target.value)}
                  placeholder="e.g. GitMaster"
                  className="w-full bg-[#0d1117] border border-[#30363d] rounded-md py-2 px-3 text-sm text-[#c9d1d9] focus:outline-none focus:ring-2 focus:ring-[#58a6ff] focus:border-transparent transition-all"
                />
              </div>

              {/* 비밀번호 */}
              <div>
                <label className="block text-sm font-medium text-[#c9d1d9] mb-1.5">Password</label>
                <input
                  type="password"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  className="w-full bg-[#0d1117] border border-[#30363d] rounded-md py-2 px-3 text-sm text-[#c9d1d9] focus:outline-none focus:ring-2 focus:ring-[#58a6ff] focus:border-transparent transition-all"
                />
                <p className="text-xs text-[#8b949e] mt-1.5">
                  최소 8자 이상이어야 합니다.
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
                    className={`w-full bg-[#0d1117] border rounded-md py-2 px-3 pr-10 text-sm text-[#c9d1d9] focus:outline-none focus:ring-2 focus:border-transparent transition-all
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
                disabled={!isStep3Valid || loading}
                className={`w-full font-bold py-2.5 px-4 rounded-md transition-all shadow-sm flex items-center justify-center gap-2
                  ${isStep3Valid && !loading
                  ? 'bg-[#238636] hover:bg-[#2ea043] text-white cursor-pointer'
                  : 'bg-[#21262d] text-[#8b949e] border border-[#30363d] cursor-not-allowed'}`}
              >
                {loading ? 'Creating account...' : 'Create account'}
              </button>
            </form>
          )}

          {/* 구분선 (Step 1에서만) */}
          {step === 1 && (
            <>
              <div className="relative flex py-4 items-center">
                <div className="flex-grow border-t border-[#30363d]"></div>
                <span className="flex-shrink mx-4 text-xs text-[#8b949e] uppercase">or</span>
                <div className="flex-grow border-t border-[#30363d]"></div>
              </div>

              {/* Google 회원가입 버튼 - @react-oauth/google 컴포넌트 사용 */}
              {/* 클릭 시 Google 팝업이 열리고, 인증 성공 시 자동 회원가입/로그인 */}
              <div className="flex justify-center">
                <GoogleLogin
                  onSuccess={handleGoogleSuccess}
                  onError={() => setError("Google 회원가입에 실패했습니다.")}
                  theme="filled_black"
                  size="large"
                  width="352"
                  text="signup_with"
                />
              </div>
            </>
          )}

        </div>

        {/* 하단 링크 */}
        <div className="mt-6 text-center text-sm text-[#c9d1d9]">
          Already have an account?
          <span onClick={() => navigate('/login')} className="text-[#58a6ff] hover:text-[#79c0ff] hover:underline ml-1 font-medium cursor-pointer">Sign in</span>
        </div>

      </div>
    </div>
  );
};

export default SignupPage;
