import React, { useState, useEffect } from 'react';
import { X, Check, Search } from 'lucide-react';
import type { TeamMember } from '../../types';
import Avatar from '../common/Avatar';
import { useAuth } from '../../contexts/AuthContext';

interface CreateMeetingModalProps {
    isOpen: boolean;
    onClose: () => void;
    onCreate: (name: string, participantIds: number[]) => void;
    members: TeamMember[];
}

const CreateMeetingModal: React.FC<CreateMeetingModalProps> = ({ isOpen, onClose, onCreate, members }) => {
    const { user } = useAuth();
    const [name, setName] = useState('');
    const [selectedMemberIds, setSelectedMemberIds] = useState<number[]>([]);
    const [searchQuery, setSearchQuery] = useState('');

    // Reset state when modal opens
    useEffect(() => {
        if (isOpen) {
            setName('');
            setSelectedMemberIds([]);
            setSearchQuery('');
        }
    }, [isOpen]);

    if (!isOpen) return null;

    const filteredMembers = members.filter(member =>
        member.userId !== user?.id && // Exclude current user
        (member.displayName.toLowerCase().includes(searchQuery.toLowerCase()) ||
            member.email.toLowerCase().includes(searchQuery.toLowerCase()))
    );

    const toggleMember = (id: number) => {
        setSelectedMemberIds(prev =>
            prev.includes(id)
                ? prev.filter(memberId => memberId !== id)
                : [...prev, id]
        );
    };

    const handleSubmit = (e: React.FormEvent) => {
        e.preventDefault();
        if (name.trim() && selectedMemberIds.length > 0) {
            onCreate(name, selectedMemberIds);
            onClose();
        }
    };

    return (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4">
            {/* Backdrop */}
            <div className="absolute inset-0 bg-black/60 backdrop-blur-sm" onClick={onClose} />

            {/* Modal Content */}
            <div className="relative w-full max-w-lg bg-[#0d1117] border border-[#30363d] rounded-xl shadow-[0_0_50px_rgba(0,0,0,0.5)] overflow-hidden animate-scale-in">
                {/* Header */}
                <div className="px-6 py-4 border-b border-[#30363d] flex items-center justify-between bg-[#161b22]/50">
                    <h3 className="font-bold text-white text-lg">Create New Meeting</h3>
                    <button onClick={onClose} className="text-[#8b949e] hover:text-white transition-colors">
                        <X size={20} />
                    </button>
                </div>

                <form onSubmit={handleSubmit}>
                    <div className="p-6 space-y-6">
                        {/* Meeting Name Input */}
                        <div className="space-y-2">
                            <label className="block text-sm font-bold text-[#c9d1d9]">Meeting Name</label>
                            <input
                                type="text"
                                value={name}
                                onChange={(e) => setName(e.target.value)}
                                placeholder="e.g. Weekly Sync, Project Kickoff"
                                className="w-full bg-[#0d1117] border border-[#30363d] rounded-md px-3 py-2 text-white focus:border-[#58a6ff] focus:ring-1 focus:ring-[#58a6ff] outline-none transition-all placeholder-[#484f58]"
                                autoFocus
                            />
                        </div>

                        {/* Participants Selection */}
                        <div className="space-y-3">
                            <div className="flex items-center justify-between">
                                <label className="block text-sm font-bold text-[#c9d1d9]">Participants <span className="text-[#8b949e] font-normal">({selectedMemberIds.length} selected)</span></label>
                                {selectedMemberIds.length > 0 && (
                                    <button
                                        type="button"
                                        onClick={() => setSelectedMemberIds([])}
                                        className="text-xs text-[#58a6ff] hover:underline"
                                    >
                                        Clear all
                                    </button>
                                )}
                            </div>

                            <div className="bg-[#161b22] border border-[#30363d] rounded-lg overflow-hidden flex flex-col h-64">
                                {/* Local Search */}
                                <div className="p-2 border-b border-[#30363d]">
                                    <div className="relative">
                                        <Search size={14} className="absolute left-3 top-1/2 -translate-y-1/2 text-[#8b949e]" />
                                        <input
                                            type="text"
                                            placeholder="Search members..."
                                            value={searchQuery}
                                            onChange={(e) => setSearchQuery(e.target.value)}
                                            className="w-full bg-[#0d1117] border border-[#30363d] rounded-md py-1.5 pl-9 pr-3 text-xs text-[#c9d1d9] focus:outline-none focus:border-[#58a6ff]"
                                        />
                                    </div>
                                </div>

                                <div className="flex-1 overflow-y-auto p-2 space-y-1">
                                    {filteredMembers.map((member) => {
                                        const isSelected = selectedMemberIds.includes(member.userId);
                                        return (
                                            <div
                                                key={member.userId}
                                                onClick={() => toggleMember(member.userId)}
                                                className={`flex items-center justify-between p-2 rounded-md cursor-pointer transition-colors ${isSelected ? 'bg-[#1f6feb]/20' : 'hover:bg-[#30363d]/50'
                                                    }`}
                                            >
                                                <div className="flex items-center gap-3">
                                                    <div className="relative">
                                                        <Avatar name={member.displayName} size="sm" />
                                                        {isSelected && (
                                                            <div className="absolute -bottom-1 -right-1 w-4 h-4 bg-[#58a6ff] rounded-full border-2 border-[#161b22] flex items-center justify-center text-white">
                                                                <Check size={10} strokeWidth={4} />
                                                            </div>
                                                        )}
                                                    </div>
                                                    <div>
                                                        <div className={`text-sm font-bold ${isSelected ? 'text-white' : 'text-[#c9d1d9]'}`}>{member.displayName}</div>
                                                        <div className="text-xs text-[#8b949e]">{member.email}</div>
                                                    </div>
                                                </div>
                                                {member.role === 'LEADER' && (
                                                    <span className="text-[10px] bg-[#30363d] text-[#8b949e] px-1.5 py-0.5 rounded border border-[#30363d]">Title</span>
                                                )}
                                            </div>
                                        );
                                    })}
                                    {filteredMembers.length === 0 && (
                                        <div className="p-4 text-center text-[#8b949e] text-xs">No members found</div>
                                    )}
                                </div>
                            </div>
                        </div>
                    </div>

                    {/* Footer */}
                    <div className="px-6 py-4 border-t border-[#30363d] bg-[#161b22]/50 flex justify-end gap-3">
                        <button
                            type="button"
                            onClick={onClose}
                            className="px-4 py-2 border border-[#30363d] rounded-md text-[#c9d1d9] font-bold text-sm hover:bg-[#30363d] hover:text-white transition-colors"
                        >
                            Cancel
                        </button>
                        <button
                            type="submit"
                            disabled={!name.trim() || selectedMemberIds.length === 0}
                            className="px-4 py-2 bg-[#238636] hover:bg-[#2ea043] disabled:opacity-50 disabled:cursor-not-allowed text-white rounded-md font-bold text-sm shadow-[0_0_10px_rgba(35,134,54,0.4)] transition-all flex items-center gap-2"
                        >
                            Create Meeting
                        </button>
                    </div>
                </form>
            </div>
        </div>
    );
};

export default CreateMeetingModal;
