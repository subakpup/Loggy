import React, { useState, useEffect, useCallback } from 'react';
import { useNavigate, useLocation } from 'react-router-dom';
import { LayoutGrid, MessageSquare, UserPlus, User, Settings, Loader2, Search } from 'lucide-react';
import { SidebarTeamList } from './SidebarTeamList';
import { UserSettingsMenu } from '../common';
import { InviteMemberModal } from '../team';
import { useAuth } from '../../contexts/AuthContext';
import { useDmSessionContext } from '../../contexts/DmSessionContext';
import { getFriends, type FriendDto } from '../../api/friend';
import { useFriendEvents, type FriendEvent } from '../../hooks/useFriendEvents';
import { useUserStatus } from '../../hooks/useUserStatus';

interface SidebarProps {
    children?: React.ReactNode;
}

export const Sidebar: React.FC<SidebarProps> = ({ children }) => {
    const navigate = useNavigate();
    const location = useLocation();
    const { user } = useAuth();
    const isOverviewActive = location.pathname === '/main';
    const [isUserMenuOpen, setIsUserMenuOpen] = useState(false);
    const [isSearchModalOpen, setIsSearchModalOpen] = useState(false);

    // Friends state
    const [friends, setFriends] = useState<FriendDto[]>([]);
    const [loadingFriends, setLoadingFriends] = useState(true);
    const [searchTerm, setSearchTerm] = useState("");

    // DM Session State from shared context
    const { sessions, markSessionAsRead } = useDmSessionContext();

    // Derive unread counts from sessions (mapped by otherUserId)
    const unreadCounts: Record<number, number> = {};
    sessions.forEach(session => {
        // Skip current chat room (already read)
        const currentPath = location.pathname;
        if (currentPath === `/dm/${session.otherUserId}`) return;
        if (session.unreadCount > 0) {
            unreadCounts[session.otherUserId] = session.unreadCount;
        }
    });

    // Load friends only (DM sessions handled by context)
    const loadFriends = useCallback(async () => {
        try {
            const friendsData = await getFriends();
            setFriends(friendsData);
        } catch (error) {
            console.error('Failed to load friends:', error);
        } finally {
            setLoadingFriends(false);
        }
    }, []);

    useEffect(() => {
        if (user) {
            loadFriends();
        }
    }, [loadFriends, user]);

    // Handle real-time friend events
    const handleFriendEvent = useCallback((event: FriendEvent) => {
        if (event.type === 'FRIEND_ADDED' || event.type === 'FRIEND_REQUEST_ACCEPTED') {
            if (event.friendId && event.friendDisplayName) {
                setFriends(prev => {
                    if (prev.some(f => f.userId === event.friendId)) return prev;
                    return [...prev, {
                        userId: event.friendId,
                        displayName: event.friendDisplayName || '',
                        email: event.friendEmail || '',
                        status: event.friendStatus || 'OFFLINE'
                    }];
                });
            } else {
                loadFriends();
            }
        } else if (event.type === 'FRIEND_REMOVED') {
            setFriends(prev => prev.filter(f => f.userId !== event.friendId));
        }
    }, [loadFriends]);

    useFriendEvents(user?.id, handleFriendEvent);

    // Handle real-time user status changes
    useUserStatus((event) => {
        setFriends(prev => prev.map(f =>
            f.userId === event.userId ? { ...f, status: event.status } : f
        ));
    });

    // Clear badge when entering DM room via context
    useEffect(() => {
        if (location.pathname.startsWith('/dm/')) {
            const friendId = Number(location.pathname.split('/').pop());
            if (!isNaN(friendId)) {
                // Find the session for this friend and mark as read
                const session = sessions.find(s => s.otherUserId === friendId);
                if (session && session.unreadCount > 0) {
                    markSessionAsRead(session.sessionId);
                }
            }
        }
    }, [location.pathname, sessions, markSessionAsRead]);

    // Create sorted friend list (Online first, then by name)
    // Also prioritize friends with unread messages? User request said "real-time check", badge is enough.
    const sortedFriends = [...friends]
        .filter(friend => friend.displayName.toLowerCase().includes(searchTerm.toLowerCase()))
        .sort((a, b) => {
            // 1. Unread count descending
            const unreadA = unreadCounts[a.userId] || 0;
            const unreadB = unreadCounts[b.userId] || 0;
            if (unreadA !== unreadB) return unreadB - unreadA;

            // 2. Online status
            const isOnlineA = a.status === 'ONLINE' || a.status === 'MEETING';
            const isOnlineB = b.status === 'ONLINE' || b.status === 'MEETING';
            if (isOnlineA !== isOnlineB) return isOnlineA ? -1 : 1;

            return 0;
        });

    const handleSearchModalClose = () => {
        setIsSearchModalOpen(false);
        loadFriends();
    };

    const getStatusColor = (status: string) => {
        switch (status) {
            case 'ONLINE': return 'bg-[#3fb950] shadow-[0_0_8px_#3fb950]';
            case 'MEETING': return 'bg-[#f85149]';
            case 'EMPTY': return 'bg-[#d29922]';
            default: return 'bg-[#8b949e]';
        }
    };

    return (
        <>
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
                            <div className="px-3 py-2 text-xs font-bold text-[#8b949e] uppercase tracking-wider">대시보드</div>
                            <button
                                onClick={() => navigate('/main')}
                                className={`flex items-center gap-3 px-3 py-2 rounded-md transition-all ${isOverviewActive
                                    ? 'bg-[#1f6feb]/10 text-white font-medium border border-[#1f6feb]/20 shadow-[0_0_10px_rgba(31,111,235,0.2)] hover:bg-[#1f6feb]/20'
                                    : 'text-[#8b949e] hover:bg-[#30363d]/50 hover:text-[#c9d1d9] border border-transparent'
                                    }`}
                            >
                                <LayoutGrid size={18} className={isOverviewActive ? "text-[#58a6ff]" : ""} /> 개요
                            </button>
                            <button onClick={() => navigate('/dm')} className="flex items-center gap-3 px-3 py-2 rounded-md hover:bg-[#30363d]/50 text-[#8b949e] hover:text-[#c9d1d9] transition-colors justify-between group">
                                <div className="flex items-center gap-3">
                                    <MessageSquare size={18} /> 다이렉트 메시지
                                </div>
                                {/* Total Unread Badge */}
                                {Object.values(unreadCounts).reduce((a, b) => a + b, 0) > 0 && (
                                    <span className="bg-[#f85149] text-white text-[10px] font-bold px-1.5 py-0.5 rounded-full min-w-[18px] text-center shadow-sm">
                                        {Object.values(unreadCounts).reduce((a, b) => a + b, 0)}
                                    </span>
                                )}
                            </button>

                            <SidebarTeamList />

                            <div className="mt-6 px-3 py-2 flex justify-between items-center">
                                <span className="text-xs font-bold text-[#8b949e] uppercase tracking-wider">친구</span>
                                <button
                                    onClick={() => setIsSearchModalOpen(true)}
                                    className="text-[#8b949e] cursor-pointer hover:text-white hover:bg-[#30363d] p-1 rounded transition-colors"
                                    title="친구 추가"
                                >
                                    <UserPlus size={14} />
                                </button>
                            </div>

                            {/* Friend Search Input */}
                            <div className="px-3 mb-2">
                                <div className="relative group">
                                    <Search className="absolute left-2 top-1/2 -translate-y-1/2 text-[#8b949e] group-focus-within:text-[#58a6ff] transition-colors" size={13} />
                                    <input
                                        type="text"
                                        value={searchTerm}
                                        onChange={(e) => setSearchTerm(e.target.value)}
                                        placeholder="친구 검색..."
                                        className="w-full bg-[#0d1117] border border-[#30363d] rounded pr-2 pl-7 py-1 text-xs text-[#c9d1d9] placeholder-[#8b949e] focus:outline-none focus:border-[#58a6ff] transition-colors"
                                    />
                                </div>
                            </div>
                            <div className="space-y-1">
                                {loadingFriends ? (
                                    <div className="flex items-center justify-center py-4">
                                        <Loader2 className="animate-spin text-[#8b949e]" size={18} />
                                    </div>
                                ) : sortedFriends.length === 0 ? (
                                    <div className="px-3 py-4 text-center text-[#8b949e] text-xs">
                                        친구가 없습니다.
                                        <br />
                                        <button
                                            onClick={() => setIsSearchModalOpen(true)}
                                            className="text-[#58a6ff] hover:underline mt-1"
                                        >
                                            친구 추가하기
                                        </button>
                                    </div>
                                ) : (
                                    sortedFriends.map((friend) => (
                                        <div
                                            key={friend.userId}
                                            onClick={() => navigate(`/dm/${friend.userId}`)}
                                            className="flex items-center gap-3 px-3 py-2 rounded-md hover:bg-[#30363d]/50 cursor-pointer group transition-all"
                                        >
                                            <div className="relative">
                                                <div className="w-8 h-8 rounded-full bg-[#30363d] flex items-center justify-center border border-[#30363d] group-hover:border-[#8b949e]">
                                                    <User size={14} />
                                                </div>
                                                <span className={`absolute bottom-0 right-0 w-2.5 h-2.5 rounded-full border-2 border-[#161b22] ${getStatusColor(friend.status)}`} />
                                            </div>
                                            <div className="flex-1 min-w-0 flex justify-between items-center">
                                                <div className="min-w-0">
                                                    <div className="text-sm font-medium text-[#c9d1d9] group-hover:text-white truncate">{friend.displayName}</div>
                                                    <div className="text-xs text-[#8b949e] truncate">{friend.email}</div>
                                                </div>
                                                {/* Unread Badge */}
                                                {(unreadCounts[friend.userId] || 0) > 0 && (
                                                    <span className="bg-[#1f6feb] text-white text-[10px] font-bold px-1.5 py-0.5 rounded-full min-w-[18px] text-center shadow-lg animate-in zoom-in duration-200">
                                                        {unreadCounts[friend.userId]}
                                                    </span>
                                                )}
                                            </div>
                                        </div>
                                    ))
                                )}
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
                            <div className="text-sm font-bold text-white">{user?.name || '사용자'}</div>
                            <div className="text-xs text-[#8b949e]">{user?.email || ''}</div>
                        </div>
                        <Settings size={16} className={`text-[#8b949e] transition-transform ${isUserMenuOpen ? 'rotate-90 text-white' : ''}`} />
                    </button>
                </div>
            </aside>

            {/* Friend Search Modal - Reusing InviteMemberModal */}
            <InviteMemberModal
                isOpen={isSearchModalOpen}
                onClose={handleSearchModalClose}
                mode="friend"
            />
        </>
    );
};
