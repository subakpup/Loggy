import React, { useState } from 'react';
import { useNavigate, useLocation } from 'react-router-dom';
import { LayoutGrid, MessageSquare, Search, User, Settings } from 'lucide-react';
import { SidebarTeamList } from './SidebarTeamList';
import { UserSettingsMenu } from '../common';
import { friendsWithStatus } from '../../data/friends';
import { useAuth } from '../../contexts/AuthContext';

interface SidebarProps {
    children?: React.ReactNode;
}

export const Sidebar: React.FC<SidebarProps> = ({ children }) => {
    const navigate = useNavigate();
    const location = useLocation();
    const { user } = useAuth();
    const isOverviewActive = location.pathname === '/main';
    const [isUserMenuOpen, setIsUserMenuOpen] = useState(false);

    return (
        <aside className="w-72 flex flex-col border-r border-[#30363d] bg-[#161b22]/60 backdrop-blur-xl z-10 relative">
            <div onClick={() => navigate('/main')} className="h-16 flex items-center px-6 border-b border-[#30363d]/50 cursor-pointer hover:bg-[#30363d]/30 transition-colors">
                <div className="w-8 h-8 bg-white rounded-full flex items-center justify-center text-[#0d1117] font-bold text-lg shadow-[0_0_15px_rgba(255,255,255,0.3)]">L</div>
                <span className="ml-3 font-bold text-lg tracking-tight text-white">Loggy</span>
            </div>

            {/* Content Area */}
            <div className="flex-1 flex flex-col py-4 px-3 gap-1 overflow-y-auto">
                {children ? (
                    children
                ) : (
                    // Default Sidebar Content (Dashboard)
                    <>
                        <div className="px-3 py-2 text-xs font-bold text-[#8b949e] uppercase tracking-wider">Dashboard</div>
                        <button
                            onClick={() => navigate('/main')}
                            className={`flex items-center gap-3 px-3 py-2 rounded-md transition-all ${isOverviewActive
                                ? 'bg-[#1f6feb]/10 text-white font-medium border border-[#1f6feb]/20 shadow-[0_0_10px_rgba(31,111,235,0.2)] hover:bg-[#1f6feb]/20'
                                : 'text-[#8b949e] hover:bg-[#30363d]/50 hover:text-[#c9d1d9] border border-transparent'
                                }`}
                        >
                            <LayoutGrid size={18} className={isOverviewActive ? "text-[#58a6ff]" : ""} /> Overview
                        </button>
                        <button onClick={() => navigate('/dm')} className="flex items-center gap-3 px-3 py-2 rounded-md hover:bg-[#30363d]/50 text-[#8b949e] hover:text-[#c9d1d9] transition-colors">
                            <MessageSquare size={18} /> Direct Messages
                        </button>

                        <SidebarTeamList />

                        <div className="mt-6 px-3 py-2 flex justify-between items-center">
                            <span className="text-xs font-bold text-[#8b949e] uppercase tracking-wider">Friends</span>
                            <Search size={14} className="text-[#8b949e] cursor-pointer hover:text-white" />
                        </div>
                        <div className="space-y-1">
                            {friendsWithStatus.map((friend) => (
                                <div key={friend.id} onClick={() => navigate(`/dm/${friend.id}`)} className="flex items-center gap-3 px-3 py-2 rounded-md hover:bg-[#30363d]/50 cursor-pointer group transition-all">
                                    <div className="relative">
                                        <div className="w-8 h-8 rounded-full bg-[#30363d] flex items-center justify-center border border-[#30363d] group-hover:border-[#8b949e]">
                                            <User size={14} />
                                        </div>
                                        <span className={`absolute bottom-0 right-0 w-2.5 h-2.5 rounded-full border-2 border-[#161b22] ${friend.status === 'online' ? 'bg-[#3fb950] shadow-[0_0_8px_#3fb950]' : friend.status === 'away' ? 'bg-[#d29922]' : 'bg-[#8b949e]'}`} />
                                    </div>
                                    <div className="flex-1 min-w-0">
                                        <div className="text-sm font-medium text-[#c9d1d9] group-hover:text-white truncate">{friend.name}</div>
                                        <div className="text-xs text-[#8b949e] truncate">{friend.msg}</div>
                                    </div>
                                </div>
                            ))}
                        </div>
                    </>
                )}
            </div>

            {/* Profile Area */}
            <div className="p-4 border-t border-[#30363d]/50 bg-[#0d1117]/30 relative">
                <UserSettingsMenu isOpen={isUserMenuOpen} onClose={() => setIsUserMenuOpen(false)} />
                <button
                    onClick={() => setIsUserMenuOpen(!isUserMenuOpen)}
                    className={`flex items-center gap-3 w-full hover:bg-[#30363d]/50 p-2 rounded-md transition-colors ${isUserMenuOpen ? 'bg-[#30363d]/50' : ''}`}
                >
                    <div className="w-9 h-9 rounded-full bg-gradient-to-br from-[#58a6ff] to-[#a371f7] p-[1px]">
                        <div className="w-full h-full rounded-full bg-[#0d1117] flex items-center justify-center">
                            <span className="font-bold text-white text-xs">{user?.name?.substring(0, 2).toUpperCase() || 'U'}</span>
                        </div>
                    </div>
                    <div className="flex-1 text-left">
                        <div className="text-sm font-bold text-white">{user?.name || 'User'}</div>
                        <div className="text-xs text-[#8b949e]">{user?.email || ''}</div>
                    </div>
                    <Settings size={16} className={`text-[#8b949e] transition-transform ${isUserMenuOpen ? 'rotate-90 text-white' : ''}`} />
                </button>
            </div>
        </aside>
    );
};
