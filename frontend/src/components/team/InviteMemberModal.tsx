import { useState, useEffect } from 'react';
import { X, UserPlus, Search } from 'lucide-react';
import { searchUsers, type UserSearchResponse } from '../../api/team';
import { useParams } from 'react-router-dom';
import { useAuth } from '../../contexts/AuthContext';

interface InviteMemberModalProps {
    isOpen: boolean;
    onClose: () => void;
    onInvite: (user: UserSearchResponse) => void;
}

const InviteMemberModal = ({ isOpen, onClose, onInvite }: InviteMemberModalProps) => {
    const { teamId } = useParams();
    const { user: currentUser } = useAuth();
    const [searchTerm, setSearchTerm] = useState('');
    const [searchResults, setSearchResults] = useState<UserSearchResponse[]>([]);
    const [selectedUser, setSelectedUser] = useState<UserSearchResponse | null>(null);
    const [isSearching, setIsSearching] = useState(false);

    useEffect(() => {
        if (!isOpen) {
            setSearchTerm('');
            setSearchResults([]);
            setSelectedUser(null);
        }
    }, [isOpen]);

    useEffect(() => {
        const handler = setTimeout(async () => {
            if (searchTerm.trim() && teamId) {
                setIsSearching(true);
                try {
                    const results = await searchUsers(Number(teamId), searchTerm);
                    // Filter out the current user from results
                    setSearchResults(results.filter(u => u.id !== currentUser?.id));
                } catch (error) {
                    console.error("Failed to search users:", error);
                } finally {
                    setIsSearching(false);
                }
            } else {
                setSearchResults([]);
            }
        }, 300); // 300ms debounce

        return () => clearTimeout(handler);
    }, [searchTerm, teamId]);

    if (!isOpen) return null;

    const handleInvite = () => {
        if (selectedUser) {
            onInvite(selectedUser);
            onClose();
        }
    };

    return (
        <div className="fixed inset-0 z-[100] flex items-center justify-center p-4">
            <div className="absolute inset-0 bg-black/60 backdrop-blur-sm" onClick={onClose} />
            <div className="relative w-full max-w-md bg-[#161b22] border border-[#30363d] rounded-xl shadow-[0_0_50px_rgba(0,0,0,0.5)] overflow-hidden animate-scale-in">
                {/* Header */}
                <div className="px-6 py-4 border-b border-[#30363d] flex justify-between items-center bg-[#0d1117]/50">
                    <h3 className="text-lg font-bold text-white flex items-center gap-2">
                        <UserPlus size={20} className="text-[#58a6ff]" />
                        Invite Member
                    </h3>
                    <button onClick={onClose} className="text-[#8b949e] hover:text-white transition-colors">
                        <X size={20} />
                    </button>
                </div>

                {/* Content */}
                <div className="p-6 space-y-4">
                    <div className="space-y-2">
                        <label className="block text-sm font-bold text-[#c9d1d9]">Find User</label>
                        <div className="relative">
                            <Search size={16} className="absolute left-3 top-1/2 -translate-y-1/2 text-[#8b949e]" />
                            <input
                                type="text"
                                value={searchTerm}
                                onChange={(e) => {
                                    setSearchTerm(e.target.value);
                                    setSelectedUser(null);
                                }}
                                placeholder="Search by name or email..."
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
                                <span className="text-sm">Search for users to invite</span>
                            </div>
                        ) : searchResults.length === 0 ? (
                            <div className="h-full flex flex-col items-center justify-center text-[#8b949e] p-8 text-center">
                                <span className="text-sm">No users found</span>
                            </div>
                        ) : (
                            <div className="divide-y divide-[#30363d]/50">
                                {searchResults.map(user => (
                                    <div
                                        key={user.id}
                                        onClick={() => setSelectedUser(user)}
                                        className={`p-3 flex items-center gap-3 cursor-pointer transition-colors ${selectedUser?.id === user.id ? 'bg-[#1f6feb]/20' : 'hover:bg-[#1f6feb]/10'}`}
                                    >
                                        <div className={`w-8 h-8 rounded-full bg-gradient-to-br from-[#1f6feb] to-[#58a6ff] flex items-center justify-center text-xs font-bold text-white`}>
                                            {user.displayName.substring(0, 1)}
                                        </div>
                                        <div className="flex-1 min-w-0">
                                            <div className="text-sm font-bold text-white truncate">{user.displayName}</div>
                                            <div className="text-xs text-[#8b949e] truncate">{user.email}</div>
                                        </div>
                                        {selectedUser?.id === user.id && (
                                            <div className="w-2 h-2 rounded-full bg-[#58a6ff] shadow-[0_0_5px_#58a6ff]"></div>
                                        )}
                                    </div>
                                ))}
                            </div>
                        )}
                    </div>

                    {/* Footer */}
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
                </div>
            </div>
        </div>
    );
};

export default InviteMemberModal;
