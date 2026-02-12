import React, { useState, useRef, useEffect } from 'react';
import { LogOut, Check, Edit2, Lock } from 'lucide-react';
import ChangePasswordModal from './ChangePasswordModal';
import { useAuth } from '../../contexts/AuthContext';
import { useNavigate } from 'react-router-dom';

interface UserSettingsMenuProps {
    isOpen: boolean;
    onClose: () => void;
}

type UserStatus = 'online' | 'away' | 'busy' | 'offline';

export const UserSettingsMenu: React.FC<UserSettingsMenuProps> = ({ isOpen, onClose }) => {
    const { user, logout, updateUser } = useAuth();
    const navigate = useNavigate();
    const menuRef = useRef<HTMLDivElement>(null);
    const [isEditingName, setIsEditingName] = useState(false);
    const [name, setName] = useState(user?.name || '');
    const [status, setStatus] = useState<UserStatus>('online');
    const [isPasswordModalOpen, setIsPasswordModalOpen] = useState(false);

    useEffect(() => {
        if (user?.name) {
            setName(user.name);
        }
    }, [user]);

    // Close menu when clicking outside
    useEffect(() => {
        const handleClickOutside = (event: MouseEvent) => {
            if (menuRef.current && !menuRef.current.contains(event.target as Node)) {
                onClose();
            }
        };

        if (isOpen) {
            document.addEventListener('mousedown', handleClickOutside);
        }
        return () => {
            document.removeEventListener('mousedown', handleClickOutside);
        };
    }, [isOpen, onClose]);

    const handleLogout = () => {
        logout();
        navigate('/');
    };

    const handleNameSave = () => {
        if (name.trim() !== '') {
            updateUser({ name: name });
        }
        setIsEditingName(false);
    };

    const handleStatusChange = (newStatus: UserStatus) => {
        setStatus(newStatus);

        // Map frontend status to backend status
        let backendStatus = 'ONLINE';
        if (newStatus === 'away') backendStatus = 'EMPTY';
        else if (newStatus === 'busy') backendStatus = 'MEETING';
        else if (newStatus === 'offline') backendStatus = 'OFFLINE';

        updateUser({ status: backendStatus });
    };

    if (!isOpen) return null;

    return (
        <div
            ref={menuRef}
            className="absolute bottom-16 left-4 w-72 bg-[#161b22] border border-[#30363d] rounded-xl shadow-2xl overflow-hidden z-50 animate-fade-in-up origin-bottom-left"
        >
            {/* Header / Profile */}
            <div className="p-4 border-b border-[#30363d] bg-[#0d1117]/50">
                <div className="flex items-center gap-3 mb-3">
                    <div className="w-10 h-10 rounded-full bg-gradient-to-br from-[#58a6ff] to-[#a371f7] p-[1px]">
                        <div className="w-full h-full rounded-full bg-[#0d1117] flex items-center justify-center">
                            <span className="font-bold text-white">{user?.name?.substring(0, 2).toUpperCase() || 'U'}</span>
                        </div>
                    </div>
                    <div className="flex-1 min-w-0">
                        {isEditingName ? (
                            <div className="flex items-center gap-2">
                                <input
                                    type="text"
                                    value={name}
                                    onChange={(e) => setName(e.target.value)}
                                    className="w-full bg-[#0d1117] border border-[#30363d] rounded px-2 py-1 text-sm text-white focus:border-[#58a6ff] outline-none"
                                    autoFocus
                                    onKeyDown={(e) => e.key === 'Enter' && handleNameSave()}
                                />
                                <button onClick={handleNameSave} className="text-[#3fb950] hover:text-[#2ea043]">
                                    <Check size={16} />
                                </button>
                            </div>
                        ) : (
                            <div className="group flex items-center gap-2">
                                <div className="font-bold text-white truncate">{name}</div>
                                <button onClick={() => setIsEditingName(true)} className="opacity-0 group-hover:opacity-100 text-[#8b949e] hover:text-white transition-opacity">
                                    <Edit2 size={12} />
                                </button>
                            </div>
                        )}
                        <div className="text-xs text-[#8b949e] truncate">{user?.email}</div>
                    </div>
                </div>

                {/* Status Selector */}
                <div className="flex items-center gap-1 p-1 bg-[#21262d] rounded-md">
                    <button
                        onClick={() => handleStatusChange('online')}
                        className={`flex-1 flex items-center justify-center gap-1.5 py-1 rounded text-xs font-bold transition-all ${status === 'online' ? 'bg-[#30363d] text-white shadow-sm' : 'text-[#8b949e] hover:text-[#c9d1d9]'}`}
                    >
                        <div className="w-2 h-2 rounded-full bg-[#3fb950]"></div> 온라인
                    </button>
                    <button
                        onClick={() => handleStatusChange('away')}
                        className={`flex-1 flex items-center justify-center gap-1.5 py-1 rounded text-xs font-bold transition-all ${status === 'away' ? 'bg-[#30363d] text-white shadow-sm' : 'text-[#8b949e] hover:text-[#c9d1d9]'}`}
                    >
                        <div className="w-2 h-2 rounded-full bg-[#d29922]"></div> 자리비움
                    </button>
                    <button
                        onClick={() => handleStatusChange('busy')}
                        className={`flex-1 flex items-center justify-center gap-1.5 py-1 rounded text-xs font-bold transition-all ${status === 'busy' ? 'bg-[#30363d] text-white shadow-sm' : 'text-[#8b949e] hover:text-[#c9d1d9]'}`}
                    >
                        <div className="w-2 h-2 rounded-full bg-[#f85149]"></div> 회의중
                    </button>
                </div>
            </div>

            {/* Menu Items */}
            <div className="p-2 space-y-1">
                <button
                    onClick={() => setIsPasswordModalOpen(true)}
                    className="w-full flex items-center gap-3 px-3 py-2 rounded-md text-[#c9d1d9] hover:bg-[#30363d]/50 transition-colors text-sm font-bold"
                >
                    <Lock size={16} /> 비밀번호 변경
                </button>
                <button
                    onClick={handleLogout}
                    className="w-full flex items-center gap-3 px-3 py-2 rounded-md text-[#f85149] hover:bg-[#30363d]/50 transition-colors text-sm font-bold"
                >
                    <LogOut size={16} /> 로그아웃
                </button>
            </div>

            {/* Change Password Modal */}
            <ChangePasswordModal
                isOpen={isPasswordModalOpen}
                onClose={() => setIsPasswordModalOpen(false)}
            />
        </div>
    );
};
