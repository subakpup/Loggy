import { useState, useEffect } from 'react';
import { X, UserPlus, Search, Check, Loader2 } from 'lucide-react';
import { searchUsers as searchTeamUsers, type UserSearchResponse } from '../../api/team';
import { searchAllUsers } from '../../api/user';
import { sendFriendRequest, getFriends, getSentRequests } from '../../api/friend';
import { useParams } from 'react-router-dom';
import { useAuth } from '../../contexts/AuthContext';

interface InviteMemberModalProps {
    isOpen: boolean;
    onClose: () => void;
    onInvite?: (user: UserSearchResponse) => void;
    mode?: 'team' | 'friend';
}

const InviteMemberModal = ({ isOpen, onClose, onInvite, mode = 'team' }: InviteMemberModalProps) => {
    const { teamId } = useParams();
    const { user: currentUser } = useAuth();
    const [searchTerm, setSearchTerm] = useState('');
    const [searchResults, setSearchResults] = useState<UserSearchResponse[]>([]);
    const [selectedUser, setSelectedUser] = useState<UserSearchResponse | null>(null);
    const [isSearching, setIsSearching] = useState(false);

    // Friend mode specific state
    const [friendIds, setFriendIds] = useState<Set<number>>(new Set());
    const [pendingIds, setPendingIds] = useState<Set<number>>(new Set());
    const [sendingTo, setSendingTo] = useState<number | null>(null);

    useEffect(() => {
        if (!isOpen) {
            setSearchTerm('');
            setSearchResults([]);
            setSelectedUser(null);
        }
    }, [isOpen]);

    // Load existing friends and pending requests for friend mode
    useEffect(() => {
        if (isOpen && mode === 'friend') {
            const loadExisting = async () => {
                try {
                    const [friends, sentRequests] = await Promise.all([
                        getFriends(),
                        getSentRequests()
                    ]);
                    setFriendIds(new Set(friends.map(f => f.userId)));
                    setPendingIds(new Set(sentRequests.map(r => r.receiverId)));
                } catch (error) {
                    console.error('Failed to load existing relationships:', error);
                }
            };
            loadExisting();
        }
    }, [isOpen, mode]);

    useEffect(() => {
        const handler = setTimeout(async () => {
            if (searchTerm.trim()) {
                setIsSearching(true);
                try {
                    if (mode === 'team' && teamId) {
                        const results = await searchTeamUsers(Number(teamId), searchTerm);
                        setSearchResults(results.filter(u => u.id !== currentUser?.id));
                    } else if (mode === 'friend') {
                        const response = await searchAllUsers(searchTerm);
                        // Map to same format as team search
                        const mapped: UserSearchResponse[] = response.content
                            .filter((u: { id: number }) => u.id !== currentUser?.id)
                            .map((u: { id: number; email: string; displayName: string }) => ({
                                id: u.id,
                                email: u.email,
                                displayName: u.displayName
                            }));
                        setSearchResults(mapped);
                    }
                } catch (error) {
                    console.error("Failed to search users:", error);
                } finally {
                    setIsSearching(false);
                }
            } else {
                setSearchResults([]);
            }
        }, 300);

        return () => clearTimeout(handler);
    }, [searchTerm, teamId, mode, currentUser?.id]);

    if (!isOpen) return null;

    const handleInvite = () => {
        if (selectedUser && onInvite) {
            onInvite(selectedUser);
            onClose();
        }
    };

    const handleSendFriendRequest = async (user: UserSearchResponse) => {
        setSendingTo(user.id);
        try {
            await sendFriendRequest(user.id);
            setPendingIds(prev => new Set([...prev, user.id]));
        } catch (error) {
            console.error('Failed to send request:', error);
        } finally {
            setSendingTo(null);
        }
    };

    const getButtonState = (userId: number) => {
        if (friendIds.has(userId)) return 'friend';
        if (pendingIds.has(userId)) return 'pending';
        return 'none';
    };

    const title = mode === 'friend' ? '친구 추가' : 'Invite Member';
    const placeholder = mode === 'friend' ? '이메일 또는 닉네임으로 검색...' : 'Search by name or email...';

    return (
        <div className="fixed inset-0 z-[100] flex items-center justify-center p-4">
            <div className="absolute inset-0 bg-black/60 backdrop-blur-sm" onClick={onClose} />
            <div className="relative w-full max-w-md bg-[#161b22] border border-[#30363d] rounded-xl shadow-[0_0_50px_rgba(0,0,0,0.5)] overflow-hidden animate-scale-in">
                {/* Header */}
                <div className="px-6 py-4 border-b border-[#30363d] flex justify-between items-center bg-[#0d1117]/50">
                    <h3 className="text-lg font-bold text-white flex items-center gap-2">
                        <UserPlus size={20} className="text-[#58a6ff]" />
                        {title}
                    </h3>
                    <button onClick={onClose} className="text-[#8b949e] hover:text-white transition-colors">
                        <X size={20} />
                    </button>
                </div>

                {/* Content */}
                <div className="p-6 space-y-4">
                    <div className="space-y-2">
                        <label className="block text-sm font-bold text-[#c9d1d9]">
                            {mode === 'friend' ? '사용자 검색' : 'Find User'}
                        </label>
                        <div className="relative">
                            <Search size={16} className="absolute left-3 top-1/2 -translate-y-1/2 text-[#8b949e]" />
                            <input
                                type="text"
                                value={searchTerm}
                                onChange={(e) => {
                                    setSearchTerm(e.target.value);
                                    setSelectedUser(null);
                                }}
                                placeholder={placeholder}
                                className="w-full bg-[#0d1117] border border-[#30363d] rounded-md py-2 pl-9 pr-3 text-white focus:border-[#58a6ff] focus:ring-1 focus:ring-[#58a6ff] outline-none transition-all placeholder:text-[#8b949e]"
                                autoFocus
                            />
                        </div>
                    </div>

                    {/* Search Results List */}
                    <div className="min-h-[200px] max-h-[300px] overflow-y-auto border border-[#30363d] rounded-md bg-[#0d1117]/50">
                        {isSearching ? (
                            <div className="h-full flex items-center justify-center text-[#8b949e]">
                                <div className="animate-spin rounded-full h-6 w-6 border-b-2 border-[#58a6ff]"></div>
                            </div>
                        ) : searchTerm.trim() === '' ? (
                            <div className="h-full flex flex-col items-center justify-center text-[#8b949e] p-8 text-center">
                                <Search size={32} className="mb-2 opacity-20" />
                                <span className="text-sm">{mode === 'friend' ? '사용자를 검색하세요' : 'Search for users to invite'}</span>
                            </div>
                        ) : searchResults.length === 0 ? (
                            <div className="h-full flex flex-col items-center justify-center text-[#8b949e] p-8 text-center">
                                <span className="text-sm">{mode === 'friend' ? '검색 결과가 없습니다' : 'No users found'}</span>
                            </div>
                        ) : (
                            <div className="divide-y divide-[#30363d]/50">
                                {searchResults.map(user => {
                                    const state = mode === 'friend' ? getButtonState(user.id) : null;

                                    return (
                                        <div
                                            key={user.id}
                                            onClick={() => mode === 'team' && setSelectedUser(user)}
                                            className={`p-3 flex items-center gap-3 transition-colors ${mode === 'team'
                                                ? `cursor-pointer ${selectedUser?.id === user.id ? 'bg-[#1f6feb]/20' : 'hover:bg-[#1f6feb]/10'}`
                                                : ''
                                                }`}
                                        >
                                            <div className="w-8 h-8 rounded-full bg-gradient-to-br from-[#1f6feb] to-[#58a6ff] flex items-center justify-center text-xs font-bold text-white">
                                                {user.displayName.substring(0, 1)}
                                            </div>
                                            <div className="flex-1 min-w-0">
                                                <div className="text-sm font-bold text-white truncate">{user.displayName}</div>
                                                <div className="text-xs text-[#8b949e] truncate">{user.email}</div>
                                            </div>

                                            {/* Team mode: selection indicator */}
                                            {mode === 'team' && selectedUser?.id === user.id && (
                                                <div className="w-2 h-2 rounded-full bg-[#58a6ff] shadow-[0_0_5px_#58a6ff]"></div>
                                            )}

                                            {/* Friend mode: action buttons */}
                                            {mode === 'friend' && (
                                                state === 'friend' ? (
                                                    <span className="text-xs text-[#3fb950] font-medium flex items-center gap-1">
                                                        <Check size={14} /> 친구
                                                    </span>
                                                ) : state === 'pending' ? (
                                                    <span className="text-xs text-[#d29922] font-medium">요청됨</span>
                                                ) : (
                                                    <button
                                                        onClick={(e) => {
                                                            e.stopPropagation();
                                                            handleSendFriendRequest(user);
                                                        }}
                                                        disabled={sendingTo === user.id}
                                                        className="flex items-center gap-1 px-3 py-1.5 bg-[#238636] hover:bg-[#2ea043] text-white text-xs font-bold rounded-md transition-colors disabled:opacity-50"
                                                    >
                                                        {sendingTo === user.id ? (
                                                            <Loader2 size={14} className="animate-spin" />
                                                        ) : (
                                                            <UserPlus size={14} />
                                                        )}
                                                        추가
                                                    </button>
                                                )
                                            )}
                                        </div>
                                    );
                                })}
                            </div>
                        )}
                    </div>

                    {/* Footer - Only for team mode */}
                    {mode === 'team' && (
                        <div className="flex justify-end gap-3 pt-4 border-t border-[#30363d]">
                            <button
                                type="button"
                                onClick={onClose}
                                className="px-4 py-2 text-sm font-bold text-[#c9d1d9] bg-[#21262d] border border-[#30363d] rounded-md hover:bg-[#30363d] transition-colors"
                            >
                                Cancel
                            </button>
                            <button
                                onClick={handleInvite}
                                disabled={!selectedUser}
                                className="px-4 py-2 text-sm font-bold text-white bg-[#238636] rounded-md hover:bg-[#2ea043] disabled:opacity-50 disabled:cursor-not-allowed shadow-[0_0_10px_rgba(35,134,54,0.4)] transition-all"
                            >
                                Send Invitation
                            </button>
                        </div>
                    )}
                </div>
            </div>
        </div>
    );
};

export default InviteMemberModal;
