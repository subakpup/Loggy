import React from 'react';
import { Bell, Check, CheckCheck, Trash2, X, GitPullRequest, UserPlus, Users, Calendar, Play, AtSign, RotateCcw } from 'lucide-react';
import type { Notification, NotiType } from '../../types';

interface NotificationDropdownProps {
    isOpen: boolean;
    onClose: () => void;
    notifications: Notification[];
    onMarkAllRead: () => void;
    onDeleteAll: () => void;
    onMarkAsRead: (id: number) => void;
    onDelete: (id: number) => void;
    onAcceptInvite?: (notificationId: number) => void;
    onRejectInvite?: (notificationId: number) => void;
}

const NotificationDropdown: React.FC<NotificationDropdownProps> = ({
    isOpen,
    notifications,
    onMarkAllRead,
    onDeleteAll,
    onMarkAsRead,
    onDelete,
    onAcceptInvite,
    onRejectInvite
}) => {
    const unreadCount = notifications.filter(n => !n.read).length;

    // 알림 아이콘 & 스타일 헬퍼
    const getNotiStyle = (type: NotiType) => {
        switch (type) {
            case 'PR': return { icon: <GitPullRequest size={14} />, color: "text-[#a371f7]", bg: "bg-[#a371f7]/10", border: "border-[#a371f7]/30" };
            case 'FRIEND_REQ': return { icon: <UserPlus size={14} />, color: "text-[#3fb950]", bg: "bg-[#3fb950]/10", border: "border-[#3fb950]/30" };
            case 'TEAM_INVITE': return { icon: <Users size={14} />, color: "text-[#58a6ff]", bg: "bg-[#58a6ff]/10", border: "border-[#58a6ff]/30" };
            case 'MEETING_INVITE': return { icon: <Calendar size={14} />, color: "text-[#d29922]", bg: "bg-[#d29922]/10", border: "border-[#d29922]/30" };
            case 'MEETING_START': return { icon: <Play size={14} fill="currentColor" />, color: "text-[#f78166]", bg: "bg-[#f78166]/10", border: "border-[#f78166]/30 animate-pulse" };
            case 'MENTION': return { icon: <AtSign size={14} />, color: "text-[#db6d28]", bg: "bg-[#db6d28]/10", border: "border-[#db6d28]/30" };
            case 'ISSUE_REOPEN': return { icon: <RotateCcw size={14} />, color: "text-[#f78166]", bg: "bg-[#f78166]/10", border: "border-[#f78166]/30" };
            default: return { icon: <Bell size={14} />, color: "text-gray-400", bg: "bg-gray-800", border: "border-gray-700" };
        }
    };

    if (!isOpen) return null;

    return (
        <div className="absolute right-0 top-12 w-80 bg-[#161b22]/95 backdrop-blur-xl border border-[#30363d] rounded-xl shadow-[0_0_50px_rgba(0,0,0,0.5)] overflow-hidden animate-fade-in-up origin-top-right z-50">
            {/* 헤더 */}
            <div className="p-3 border-b border-[#30363d] flex justify-between items-center bg-[#0d1117]/50">
                <span className="text-sm font-bold text-white flex items-center gap-2">
                    Notifications <span className="text-xs bg-[#21262d] px-1.5 py-0.5 rounded-full text-[#c9d1d9]">{unreadCount}</span>
                </span>
                <div className="flex gap-1">
                    <button onClick={onMarkAllRead} className="p-1.5 hover:bg-[#30363d] rounded text-[#8b949e] hover:text-[#3fb950]" title="Mark all read"><CheckCheck size={14} /></button>
                    <button onClick={onDeleteAll} className="p-1.5 hover:bg-[#30363d] rounded text-[#8b949e] hover:text-[#f78166]" title="Clear all"><Trash2 size={14} /></button>
                </div>
            </div>

            {/* 리스트 */}
            <div className="max-h-[320px] overflow-y-auto">
                {notifications.length === 0 ? (
                    <div className="p-8 text-center text-[#8b949e] text-xs">No notifications</div>
                ) : (
                    notifications.map((noti) => {
                        const style = getNotiStyle(noti.type);
                        const isTeamInvite = noti.type === 'TEAM_INVITE' && !noti.read;

                        return (
                            <div key={noti.id} className={`p-3 border-b border-[#30363d]/50 flex gap-3 hover:bg-[#21262d]/50 transition-colors group relative ${!noti.read ? 'bg-[#1f6feb]/5' : ''}`}>
                                <div className={`mt-0.5 w-8 h-8 rounded-lg flex-shrink-0 flex items-center justify-center ${style.bg} ${style.color} border ${style.border}`}>
                                    {style.icon}
                                </div>
                                <div className="flex-1 min-w-0">
                                    <p className={`text-sm leading-snug mb-1 ${!noti.read ? 'text-white font-medium' : 'text-[#8b949e]'}`}>
                                        {noti.content}
                                    </p>
                                    <span className="text-[10px] text-[#8b949e]">{noti.time}</span>

                                    {/* Team Invite Accept/Reject Buttons */}
                                    {isTeamInvite && onAcceptInvite && onRejectInvite && (
                                        <div className="flex gap-2 mt-2">
                                            <button
                                                onClick={() => onAcceptInvite(noti.id)}
                                                className="px-3 py-1 text-xs font-bold text-white bg-[#238636] rounded-md hover:bg-[#2ea043] transition-colors"
                                            >
                                                수락
                                            </button>
                                            <button
                                                onClick={() => onRejectInvite(noti.id)}
                                                className="px-3 py-1 text-xs font-bold text-[#f85149] bg-[#f85149]/10 border border-[#f85149]/30 rounded-md hover:bg-[#f85149]/20 transition-colors"
                                            >
                                                거절
                                            </button>
                                        </div>
                                    )}
                                </div>

                                {/* Hover Actions */}
                                <div className="absolute right-2 top-2 hidden group-hover:flex gap-1 bg-[#161b22] border border-[#30363d] rounded-md shadow-lg p-0.5">
                                    {!noti.read && (
                                        <button onClick={() => onMarkAsRead(noti.id)} className="p-1 hover:bg-[#30363d] rounded text-[#3fb950]"><Check size={12} /></button>
                                    )}
                                    <button onClick={() => onDelete(noti.id)} className="p-1 hover:bg-[#30363d] rounded text-[#f78166]"><X size={12} /></button>
                                </div>
                            </div>
                        );
                    })
                )}
            </div>
        </div>
    );
};

export default NotificationDropdown;
