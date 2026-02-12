import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Logo } from '../components/common';
import { requestPasswordReset, resetPassword } from '../api/auth';
import { ArrowLeft, Mail, CheckCircle2, KeyRound, Lock, AlertCircle } from 'lucide-react';

const FindPasswordPage = () => {
    // Step 1: Email, Step 2: Code, Step 3: New Password, Step 4: Success
    const [step, setStep] = useState<1 | 2 | 3 | 4>(1);

    // Step 1 State
    const [email, setEmail] = useState("");

    // Step 2 State
    const [code, setCode] = useState("");

    // Step 3 State
    const [newPassword, setNewPassword] = useState("");
    const [confirmPassword, setConfirmPassword] = useState("");

    // Shared State
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState("");

    const navigate = useNavigate();

    const isPasswordMatch = newPassword && confirmPassword && newPassword === confirmPassword;
    const isStep3Valid = newPassword.length >= 8 && isPasswordMatch;

    // Step 1: Request Password Reset Code
    const handleRequestCode = async (e: React.FormEvent) => {
        e.preventDefault();
        if (!email) {
            setError("이메일을 입력해주세요.");
            return;
        }

        setLoading(true);
        setError("");

        try {
            await requestPasswordReset(email);
            setStep(2);
        } catch (err: unknown) {
            const error = err as { response?: { data?: { msg?: string } } };
            setError(error.response?.data?.msg || "인증 코드 전송에 실패했습니다.");
        } finally {
            setLoading(false);
        }
    };

    // Step 2: Submit Code
    const handleSubmitCode = (e: React.FormEvent) => {
        e.preventDefault();
        if (code.length < 6) return;
        setError("");
        setStep(3);
    };

    // Step 3: Reset Password
    const handleResetPassword = async (e: React.FormEvent) => {
        e.preventDefault();
        if (!isStep3Valid) return;

        setLoading(true);
        setError("");

        try {
            await resetPassword({ email, token: code, newPassword });
            setStep(4);
        } catch (err: unknown) {
            const error = err as { response?: { data?: { msg?: string } } };
            setError(error.response?.data?.msg || "비밀번호 재설정에 실패했습니다. 인증 코드를 확인해주세요.");
        } finally {
            setLoading(false);
        }
    };

    const handleGoToLogin = () => {
        navigate('/login');
    };

    const handleBack = () => {
        setError("");
        if (step === 2) setStep(1);
        else if (step === 3) setStep(2);
        else navigate('/login');
    };

    return (
        <div className="min-h-screen bg-[#0d1117] flex flex-col items-center justify-center p-4 font-sans selection:bg-[#58a6ff] selection:text-white relative overflow-hidden">

            {/* 배경 효과 */}
            <div className="absolute top-0 left-1/2 -translate-x-1/2 w-[600px] h-[600px] bg-blue-500/10 rounded-full blur-[100px] pointer-events-none" />

            {/* 로고 영역 */}
            <div className="mb-8 text-center z-10 flex flex-col items-center">
                <Logo size="lg" className="mx-auto mb-4" />
                <h1 className="text-2xl font-light text-[#c9d1d9] tracking-tight">비밀번호 찾기</h1>
                {step === 1 && <p className="text-sm text-[#8b949e] mt-2">이메일 주소를 입력하시면 인증 코드를 보내드립니다.</p>}
                {step === 2 && <p className="text-sm text-[#8b949e] mt-2">이메일로 전송된 6자리 인증 코드를 입력해주세요.</p>}
                {step === 3 && <p className="text-sm text-[#8b949e] mt-2">새로운 비밀번호를 입력해주세요.</p>}
            </div>

            {/* 카드 영역 */}
            <div className="w-full max-w-[340px] z-10">
                <div className="bg-[#161b22] border border-[#30363d] rounded-xl p-5 shadow-xl">

                    {/* Step 1: Email Input */}
                    {step === 1 && (
                        <form onSubmit={handleRequestCode} className="space-y-4">
                            {error && (
                                <div className="text-sm text-[#f78166] bg-[#f7816620] border border-[#f78166] rounded-md p-2 text-center">
                                    {error}
                                </div>
                            )}

                            <div>
                                <label className="block text-sm font-medium text-[#c9d1d9] mb-1.5">이메일 주소</label>
                                <div className="relative">
                                    <input
                                        type="email"
                                        value={email}
                                        onChange={(e) => setEmail(e.target.value)}
                                        placeholder="you@example.com"
                                        className="w-full bg-[#0d1117] border border-[#30363d] rounded-md py-2 px-3 pl-10 text-sm text-[#c9d1d9] focus:outline-none focus:ring-2 focus:ring-[#58a6ff] focus:border-transparent transition-all"
                                        autoFocus
                                    />
                                    <Mail className="absolute left-3 top-1/2 -translate-y-1/2 text-[#8b949e]" size={16} />
                                </div>
                            </div>

                            <button
                                type="submit"
                                disabled={loading || !email}
                                className={`w-full font-bold py-2 px-4 rounded-md transition-colors shadow-sm flex items-center justify-center
                                    ${loading || !email
                                        ? 'bg-[#21262d] text-[#8b949e] border border-[#30363d] cursor-not-allowed'
                                        : 'bg-[#238636] hover:bg-[#2ea043] text-white'}`}
                            >
                                {loading ? '전송 중...' : '인증 코드 보내기'}
                            </button>
                        </form>
                    )}

                    {/* Step 2: Verify Code */}
                    {step === 2 && (
                        <form onSubmit={handleSubmitCode} className="space-y-4">
                            <div className="text-center mb-4">
                                <span className="text-xs text-[#8b949e] bg-[#21262d] py-1 px-2 rounded-full border border-[#30363d]">
                                    전송된 이메일: <span className="text-[#58a6ff]">{email}</span>
                                </span>
                            </div>

                            {error && (
                                <div className="text-sm text-[#f78166] bg-[#f7816620] border border-[#f78166] rounded-md p-2 text-center">
                                    {error}
                                </div>
                            )}

                            <div>
                                <label className="block text-sm font-medium text-[#c9d1d9] mb-1.5">인증 코드</label>
                                <div className="relative">
                                    <input
                                        type="text"
                                        value={code}
                                        onChange={(e) => setCode(e.target.value)}
                                        placeholder="6자리 코드"
                                        maxLength={6}
                                        className="w-full bg-[#0d1117] border border-[#30363d] rounded-md py-2 px-3 pl-10 text-sm text-[#c9d1d9] focus:outline-none focus:ring-2 focus:ring-[#a371f7] focus:border-transparent transition-all tracking-widest font-mono"
                                        autoFocus
                                    />
                                    <KeyRound className="absolute left-3 top-1/2 -translate-y-1/2 text-[#8b949e]" size={16} />
                                </div>
                            </div>

                            <button
                                type="submit"
                                disabled={code.length < 6}
                                className={`w-full font-bold py-2 px-4 rounded-md transition-colors shadow-sm flex items-center justify-center
                                    ${code.length < 6
                                        ? 'bg-[#21262d] text-[#8b949e] border border-[#30363d] cursor-not-allowed'
                                        : 'bg-[#238636] hover:bg-[#2ea043] text-white'}`}
                            >
                                확인
                            </button>
                        </form>
                    )}

                    {/* Step 3: New Password */}
                    {step === 3 && (
                        <form onSubmit={handleResetPassword} className="space-y-4">
                            {error && (
                                <div className="text-sm text-[#f78166] bg-[#f7816620] border border-[#f78166] rounded-md p-2 text-center">
                                    {error}
                                </div>
                            )}

                            <div>
                                <label className="block text-sm font-medium text-[#c9d1d9] mb-1.5">새 비밀번호</label>
                                <div className="relative">
                                    <input
                                        type="password"
                                        value={newPassword}
                                        onChange={(e) => setNewPassword(e.target.value)}
                                        placeholder="최소 8자 이상"
                                        className="w-full bg-[#0d1117] border border-[#30363d] rounded-md py-2 px-3 pl-10 text-sm text-[#c9d1d9] focus:outline-none focus:ring-2 focus:ring-[#58a6ff] focus:border-transparent transition-all"
                                        autoFocus
                                    />
                                    <Lock className="absolute left-3 top-1/2 -translate-y-1/2 text-[#8b949e]" size={16} />
                                </div>
                            </div>

                            <div>
                                <label className="block text-sm font-medium text-[#c9d1d9] mb-1.5">새 비밀번호 확인</label>
                                <div className="relative">
                                    <input
                                        type="password"
                                        value={confirmPassword}
                                        onChange={(e) => setConfirmPassword(e.target.value)}
                                        className={`w-full bg-[#0d1117] border rounded-md py-2 px-3 pl-10 pr-10 text-sm text-[#c9d1d9] focus:outline-none focus:ring-2 focus:border-transparent transition-all
                                            ${confirmPassword && !isPasswordMatch ? 'border-[#f78166] focus:ring-[#f78166]' : 'border-[#30363d] focus:ring-[#58a6ff]'}`}
                                    />
                                    <Lock className="absolute left-3 top-1/2 -translate-y-1/2 text-[#8b949e]" size={16} />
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

                            <button
                                type="submit"
                                disabled={loading || !isStep3Valid}
                                className={`w-full font-bold py-2 px-4 rounded-md transition-colors shadow-sm flex items-center justify-center
                                    ${loading || !isStep3Valid
                                        ? 'bg-[#21262d] text-[#8b949e] border border-[#30363d] cursor-not-allowed'
                                        : 'bg-[#238636] hover:bg-[#2ea043] text-white'}`}
                            >
                                {loading ? '처리 중...' : '비밀번호 변경하기'}
                            </button>
                        </form>
                    )}

                    {/* Step 4: Success */}
                    {step === 4 && (
                        <div className="text-center py-4">
                            <div className="flex justify-center mb-4">
                                <div className="w-12 h-12 bg-[#238636]/20 rounded-full flex items-center justify-center">
                                    <CheckCircle2 className="text-[#3fb950]" size={32} />
                                </div>
                            </div>
                            <h3 className="text-[#c9d1d9] font-medium text-lg mb-2">비밀번호 변경 완료!</h3>
                            <p className="text-[#8b949e] text-sm mb-6">
                                비밀번호가 성공적으로 변경되었습니다.<br />
                                새로운 비밀번호로 로그인해주세요.
                            </p>
                            <button
                                onClick={handleGoToLogin}
                                className="w-full bg-[#238636] hover:bg-[#2ea043] text-white font-bold py-2 px-4 rounded-md transition-colors shadow-sm"
                            >
                                로그인 페이지로 이동
                            </button>
                        </div>
                    )}

                </div>

                {/* Back Link (Step 1, 2, 3) */}
                {step !== 4 && (
                    <div className="mt-6 text-center">
                        <button
                            onClick={handleBack}
                            className="text-sm text-[#58a6ff] hover:text-[#79c0ff] hover:underline flex items-center justify-center gap-1 mx-auto"
                        >
                            <ArrowLeft size={14} />
                            {step === 1 ? '로그인으로 돌아가기' : step === 2 ? '이메일 다시 입력하기' : '인증 코드 다시 입력하기'}
                        </button>
                    </div>
                )}

            </div>
        </div>
    );
};

export default FindPasswordPage;
