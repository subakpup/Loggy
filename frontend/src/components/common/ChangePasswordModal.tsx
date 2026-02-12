import React, { useState } from 'react';
import { X, Lock, Eye, EyeOff, CheckCircle2, AlertCircle } from 'lucide-react';
import { changePassword } from '../../api/auth';
import { useAuth } from '../../contexts/AuthContext';
import { useNavigate } from 'react-router-dom';
import Button from './Button';

interface ChangePasswordModalProps {
    isOpen: boolean;
    onClose: () => void;
}

const ChangePasswordModal = ({ isOpen, onClose }: ChangePasswordModalProps) => {
    const { logout } = useAuth();
    const navigate = useNavigate();

    const [currentPassword, setCurrentPassword] = useState('');
    const [newPassword, setNewPassword] = useState('');
    const [confirmPassword, setConfirmPassword] = useState('');
    const [error, setError] = useState('');
    const [loading, setLoading] = useState(false);
    const [success, setSuccess] = useState(false);

    // Password visibility toggles
    const [showCurrent, setShowCurrent] = useState(false);
    const [showNew, setShowNew] = useState(false);
    const [showConfirm, setShowConfirm] = useState(false);

    // Validation
    const isPasswordLongEnough = newPassword.length >= 8;
    const isPasswordMatch = newPassword && confirmPassword && newPassword === confirmPassword;
    const isFormValid = currentPassword && isPasswordLongEnough && isPasswordMatch;

    const handleSubmit = async (e: React.FormEvent) => {
        e.preventDefault();

        if (!isFormValid) return;

        setLoading(true);
        setError('');

        try {
            await changePassword({ currentPassword, newPassword });
            setSuccess(true);

            // 성공 후 1.5초 뒤 로그아웃
            setTimeout(async () => {
                await logout();
                navigate('/login');
            }, 1500);
        } catch (err: unknown) {
            const error = err as { errorCode?: string; msg?: string };
            if (error.errorCode === 'AUTH-400-4') {
                setError('소셜 로그인 계정은 비밀번호를 변경할 수 없습니다.');
            } else if (error.errorCode === 'AUTH-400-7') {
                setError('현재 비밀번호가 올바르지 않습니다.');
            } else {
                setError('비밀번호 변경에 실패했습니다. 다시 시도해 주세요.');
            }
        } finally {
            setLoading(false);
        }
    };

    const handleClose = () => {
        if (loading || success) return;
        setCurrentPassword('');
        setNewPassword('');
        setConfirmPassword('');
        setError('');
        setSuccess(false);
        setShowCurrent(false);
        setShowNew(false);
        setShowConfirm(false);
        onClose();
    };

    if (!isOpen) return null;

    return (
        <div className="fixed inset-0 z-[100] flex items-center justify-center p-4">
            {/* Backdrop */}
            <div
                className="absolute inset-0 bg-black/60 backdrop-blur-sm transition-opacity"
                onClick={handleClose}
            />

            {/* Modal Content */}
            <div className="relative w-full max-w-md bg-[#161b22] border border-[#30363d] rounded-2xl shadow-[0_0_50px_rgba(0,0,0,0.5)] overflow-hidden animate-fade-in-up">

                {/* Header */}
                <div className="px-6 py-4 border-b border-[#30363d] flex items-center justify-between bg-[#0d1117]/50">
                    <h3 className="text-lg font-bold text-white flex items-center gap-2">
                        <div className="p-1.5 rounded-lg bg-[#58a6ff]/20 text-[#58a6ff]">
                            <Lock size={18} />
                        </div>
                        비밀번호 변경
                    </h3>
                    <button
                        onClick={handleClose}
                        className="p-1 text-[#8b949e] hover:text-[#f78166] hover:bg-[#30363d]/50 rounded-md transition-colors"
                    >
                        <X size={18} />
                    </button>
                </div>

                {/* Body */}
                {success ? (
                    <div className="p-8 flex flex-col items-center gap-4">
                        <div className="w-16 h-16 rounded-full bg-[#238636]/20 flex items-center justify-center">
                            <CheckCircle2 size={32} className="text-[#3fb950]" />
                        </div>
                        <div className="text-center">
                            <p className="text-white font-bold text-lg">비밀번호가 변경되었습니다</p>
                            <p className="text-[#8b949e] text-sm mt-1">보안을 위해 다시 로그인해 주세요.</p>
                        </div>
                    </div>
                ) : (
                    <form onSubmit={handleSubmit} className="p-6 space-y-5">
                        {/* 현재 비밀번호 */}
                        <div className="space-y-2">
                            <label className="text-sm font-bold text-[#c9d1d9]">현재 비밀번호</label>
                            <div className="relative">
                                <input
                                    type={showCurrent ? 'text' : 'password'}
                                    value={currentPassword}
                                    onChange={(e) => {
                                        setCurrentPassword(e.target.value);
                                        if (error) setError('');
                                    }}
                                    placeholder="현재 비밀번호를 입력하세요"
                                    className="w-full bg-[#0d1117] border border-[#30363d] rounded-md py-2 px-3 pl-10 pr-10 text-sm text-[#c9d1d9] focus:outline-none focus:ring-2 focus:ring-[#58a6ff] focus:border-transparent transition-all"
                                    autoFocus
                                />
                                <Lock className="absolute left-3 top-1/2 -translate-y-1/2 text-[#8b949e]" size={16} />
                                <button
                                    type="button"
                                    onClick={() => setShowCurrent(!showCurrent)}
                                    className="absolute right-3 top-1/2 -translate-y-1/2 text-[#8b949e] hover:text-[#c9d1d9] transition-colors"
                                >
                                    {showCurrent ? <EyeOff size={16} /> : <Eye size={16} />}
                                </button>
                            </div>
                        </div>

                        {/* 새 비밀번호 */}
                        <div className="space-y-2">
                            <label className="text-sm font-bold text-[#c9d1d9]">새 비밀번호</label>
                            <div className="relative">
                                <input
                                    type={showNew ? 'text' : 'password'}
                                    value={newPassword}
                                    onChange={(e) => setNewPassword(e.target.value)}
                                    placeholder="최소 8자 이상"
                                    className={`w-full bg-[#0d1117] border rounded-md py-2 px-3 pl-10 pr-10 text-sm text-[#c9d1d9] focus:outline-none focus:ring-2 focus:border-transparent transition-all ${
                                        newPassword && !isPasswordLongEnough
                                            ? 'border-[#f78166] focus:ring-[#f78166]'
                                            : 'border-[#30363d] focus:ring-[#58a6ff]'
                                    }`}
                                />
                                <Lock className="absolute left-3 top-1/2 -translate-y-1/2 text-[#8b949e]" size={16} />
                                <button
                                    type="button"
                                    onClick={() => setShowNew(!showNew)}
                                    className="absolute right-3 top-1/2 -translate-y-1/2 text-[#8b949e] hover:text-[#c9d1d9] transition-colors"
                                >
                                    {showNew ? <EyeOff size={16} /> : <Eye size={16} />}
                                </button>
                            </div>
                            {newPassword && !isPasswordLongEnough && (
                                <p className="text-xs text-[#f78166] flex items-center gap-1">
                                    <AlertCircle size={12} /> 비밀번호는 8자 이상이어야 합니다.
                                </p>
                            )}
                        </div>

                        {/* 새 비밀번호 확인 */}
                        <div className="space-y-2">
                            <label className="text-sm font-bold text-[#c9d1d9]">새 비밀번호 확인</label>
                            <div className="relative">
                                <input
                                    type={showConfirm ? 'text' : 'password'}
                                    value={confirmPassword}
                                    onChange={(e) => setConfirmPassword(e.target.value)}
                                    placeholder="새 비밀번호를 다시 입력하세요"
                                    className={`w-full bg-[#0d1117] border rounded-md py-2 px-3 pl-10 pr-10 text-sm text-[#c9d1d9] focus:outline-none focus:ring-2 focus:border-transparent transition-all ${
                                        confirmPassword && !isPasswordMatch
                                            ? 'border-[#f78166] focus:ring-[#f78166]'
                                            : 'border-[#30363d] focus:ring-[#58a6ff]'
                                    }`}
                                />
                                <Lock className="absolute left-3 top-1/2 -translate-y-1/2 text-[#8b949e]" size={16} />
                                {confirmPassword && (
                                    <div className="absolute right-10 top-1/2 -translate-y-1/2">
                                        {isPasswordMatch ? (
                                            <CheckCircle2 size={16} className="text-[#3fb950]" />
                                        ) : (
                                            <AlertCircle size={16} className="text-[#f78166]" />
                                        )}
                                    </div>
                                )}
                                <button
                                    type="button"
                                    onClick={() => setShowConfirm(!showConfirm)}
                                    className="absolute right-3 top-1/2 -translate-y-1/2 text-[#8b949e] hover:text-[#c9d1d9] transition-colors"
                                >
                                    {showConfirm ? <EyeOff size={16} /> : <Eye size={16} />}
                                </button>
                            </div>
                            {confirmPassword && !isPasswordMatch && (
                                <p className="text-xs text-[#f78166] flex items-center gap-1">
                                    <AlertCircle size={12} /> 비밀번호가 일치하지 않습니다.
                                </p>
                            )}
                        </div>

                        {/* 에러 메시지 */}
                        {error && (
                            <div className="text-sm text-[#f78166] bg-[#f78166]/10 border border-[#f78166]/30 rounded-md p-3 flex items-center gap-2">
                                <AlertCircle size={16} className="shrink-0" />
                                {error}
                            </div>
                        )}

                        {/* 버튼 */}
                        <div className="flex justify-end gap-3 pt-4 border-t border-[#30363d]/50">
                            <Button
                                variant="secondary"
                                onClick={handleClose}
                                type="button"
                            >
                                취소
                            </Button>
                            <Button
                                variant="primary"
                                type="submit"
                                disabled={!isFormValid || loading}
                                className="bg-[#238636] hover:bg-[#2ea043] border-[#238636] text-white"
                            >
                                {loading ? '변경 중...' : '비밀번호 변경'}
                            </Button>
                        </div>
                    </form>
                )}
            </div>
        </div>
    );
};

export default ChangePasswordModal;
