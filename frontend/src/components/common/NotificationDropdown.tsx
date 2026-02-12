import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { Bell, Check, CheckCheck, Trash2, X, GitPullRequest, UserPlus, Users, Calendar, Play, AtSign, RotateCcw, Loader2 } from 'lucide-react';
import type { Notification, NotiType } from '../../types';
import Avatar from './Avatar';
import {
    getReceivedRequests,
    getSentRequests,
    respondFriendRequest,
    cancelFriendRequest,
    type FriendRequestDto
} from '../../api/friend';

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
    getNotificationLink?: (noti: Notification) => string | null;
}

const NotificationDropdown: React.FC<NotificationDropdownProps> = ({
    isOpen,
    notifications,
    onMarkAllRead,
    onDeleteAll,
    onMarkAsRead,
    onDelete,
    onAcceptInvite,
    onRejectInvite,
    getNotificationLink
}) => {
    const navigate = useNavigate();
    const [activeTab, setActiveTab] = useState<'notifications' | 'friends'>('notifications');
    const unreadCount = notifications.filter(n => !n.read).length;

    // Friend requests state
    const [receivedRequests, setReceivedRequests] = useState<FriendRequestDto[]>([]);
    const [sentRequests, setSentRequests] = useState<FriendRequestDto[]>([]);
    const [loadingRequests, setLoadingRequests] = useState(false);
    const [processingId, setProcessingId] = useState<number | null>(null);
    const [friendSubTab, setFriendSubTab] = useState<'received' | 'sent'>('received');

    // Load friend requests when tab is active
    useEffect(() => {
        if (isOpen && activeTab === 'friends') {
            const loadRequests = async () => {
                setLoadingRequests(true);
                try {
                    const [received, sent] = await Promise.all([
                        getReceivedRequests(),
                        getSentRequests()
                    ]);
                    setReceivedRequests(received);
                    setSentRequests(sent);
                } catch (error) {
                    console.error('Failed to load requests:', error);
                } finally {
                    setLoadingRequests(false);
                }
            };
            loadRequests();
        }
    }, [isOpen, activeTab]);

    // Friend request handlers
    const handleAcceptFriend = async (senderId: number) => {
        setProcessingId(senderId);
        try {
            await respondFriendRequest(senderId, true);
            setReceivedRequests(prev => prev.filter(r => r.senderId !== senderId));
        } catch (error) {
            console.error('Failed to accept:', error);
        } finally {
            setProcessingId(null);
        }
    };

    const handleRejectFriend = async (senderId: number) => {
        setProcessingId(senderId);
        try {
            await respondFriendRequest(senderId, false);
            setReceivedRequests(prev => prev.filter(r => r.senderId !== senderId));
        } catch (error) {
            console.error('Failed to reject:', error);
        } finally {
            setProcessingId(null);
        }
    };

    const handleCancelRequest = async (receiverId: number) => {
        setProcessingId(receiverId);
        try {
            await cancelFriendRequest(receiverId);
            setSentRequests(prev => prev.filter(r => r.receiverId !== receiverId));
        } catch (error) {
            console.error('Failed to cancel:', error);
        } finally {
            setProcessingId(null);
        }
    };

    const formatTime = (dateStr: string) => {
        const date = new Date(dateStr);
        const now = new Date();
        const diffMs = now.getTime() - date.getTime();
        const diffMins = Math.floor(diffMs / 60000);
        const diffHours = Math.floor(diffMins / 60);
        const diffDays = Math.floor(diffHours / 24);

        if (diffMins < 1) return '방금 전';
        if (diffMins < 60) return `${diffMins}분 전`;
        if (diffHours < 24) return `${diffHours}시간 전`;
        return `${diffDays}일 전`;
    };

    // 알림 클릭 시 딥링크 이동
    const handleNotificationClick = (noti: Notification) => {
        const link = getNotificationLink?.(noti);
        if (link) {
            if (!noti.read) onMarkAsRead(noti.id);
            navigate(link);
        }
    };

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

    const pendingRequestCount = receivedRequests.length;

    return (
        <div className="absolute right-0 top-12 w-80 bg-[#161b22]/95 backdrop-blur-xl border border-[#30363d] rounded-xl shadow-[0_0_50px_rgba(0,0,0,0.5)] overflow-hidden animate-fade-in-up origin-top-right z-50">
            {/* Tabs */}
            <div className="flex border-b border-[#30363d]">
                <button
                    onClick={() => setActiveTab('notifications')}
                    className={`flex-1 py-2.5 text-sm font-bold transition-colors relative ${activeTab === 'notifications' ? 'text-white' : 'text-[#8b949e] hover:text-[#c9d1d9]'
                        }`}
                >
                    <Bell size={14} className="inline mr-1.5" />
                    알림
                    {unreadCount > 0 && (
                        <span className="ml-1 text-xs bg-[#1f6feb] text-white px-1.5 py-0.5 rounded-full">{unreadCount}</span>
                    )}
                    {activeTab === 'notifications' && <div className="absolute bottom-0 left-0 right-0 h-0.5 bg-[#58a6ff]" />}
                </button>
                <button
                    onClick={() => setActiveTab('friends')}
                    className={`flex-1 py-2.5 text-sm font-bold transition-colors relative ${activeTab === 'friends' ? 'text-white' : 'text-[#8b949e] hover:text-[#c9d1d9]'
                        }`}
                >
                    <UserPlus size={14} className="inline mr-1.5" />
                    친구 요청
                    {pendingRequestCount > 0 && (
                        <span className="ml-1 text-xs bg-[#3fb950] text-white px-1.5 py-0.5 rounded-full">{pendingRequestCount}</span>
                    )}
                    {activeTab === 'friends' && <div className="absolute bottom-0 left-0 right-0 h-0.5 bg-[#58a6ff]" />}
                </button>
            </div>

            {activeTab === 'notifications' ? (
                <>
                    {/* 헤더 - Notifications */}
                    <div className="p-2 border-b border-[#30363d] flex justify-end items-center bg-[#0d1117]/30">
                        <div className="flex gap-1">
                            <button onClick={onMarkAllRead} className="p-1.5 hover:bg-[#30363d] rounded text-[#8b949e] hover:text-[#3fb950] text-xs" title="Mark all read">
                                <CheckCheck size={14} />
                            </button>
                            <button onClick={onDeleteAll} className="p-1.5 hover:bg-[#30363d] rounded text-[#8b949e] hover:text-[#f78166] text-xs" title="Clear all">
                                <Trash2 size={14} />
                            </button>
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

                                const hasLink = !!getNotificationLink?.(noti);

                                return (
                                    <div
                                        key={noti.id}
                                        onClick={() => handleNotificationClick(noti)}
                                        className={`p-3 border-b border-[#30363d]/50 flex gap-3 hover:bg-[#21262d]/50 transition-colors group relative ${!noti.read ? 'bg-[#1f6feb]/5' : ''} ${hasLink ? 'cursor-pointer' : ''}`}
                                    >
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
                                                        onClick={(e) => { e.stopPropagation(); onAcceptInvite(noti.id); }}
                                                        className="px-3 py-1 text-xs font-bold text-white bg-[#238636] rounded-md hover:bg-[#2ea043] transition-colors"
                                                    >
                                                        수락
                                                    </button>
                                                    <button
                                                        onClick={(e) => { e.stopPropagation(); onRejectInvite(noti.id); }}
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
                                                <button onClick={(e) => { e.stopPropagation(); onMarkAsRead(noti.id); }} className="p-1 hover:bg-[#30363d] rounded text-[#3fb950]"><Check size={12} /></button>
                                            )}
                                            <button onClick={(e) => { e.stopPropagation(); onDelete(noti.id); }} className="p-1 hover:bg-[#30363d] rounded text-[#f78166]"><X size={12} /></button>
                                        </div>
                                    </div>
                                );
                            })
                        )}
                    </div>
                </>
            ) : (
                <>
                    {/* Friend Requests Sub-tabs */}
                    <div className="flex border-b border-[#30363d]/50 bg-[#0d1117]/30">
                        <button
                            onClick={() => setFriendSubTab('received')}
                            className={`flex-1 py-2 text-xs font-medium transition-colors ${friendSubTab === 'received' ? 'text-white bg-[#30363d]/50' : 'text-[#8b949e] hover:text-[#c9d1d9]'
                                }`}
                        >
                            받은 요청 ({receivedRequests.length})
                        </button>
                        <button
                            onClick={() => setFriendSubTab('sent')}
                            className={`flex-1 py-2 text-xs font-medium transition-colors ${friendSubTab === 'sent' ? 'text-white bg-[#30363d]/50' : 'text-[#8b949e] hover:text-[#c9d1d9]'
                                }`}
                        >
                            보낸 요청 ({sentRequests.length})
                        </button>
                    </div>

                    {/* Friend Requests List */}
                    <div className="max-h-[280px] overflow-y-auto">
                        {loadingRequests ? (
                            <div className="flex items-center justify-center py-8">
                                <Loader2 className="animate-spin text-[#58a6ff]" size={24} />
                            </div>
                        ) : friendSubTab === 'received' ? (
                            receivedRequests.length === 0 ? (
                                <div className="p-8 text-center text-[#8b949e] text-xs">받은 요청이 없습니다</div>
                            ) : (
                                receivedRequests.map((req) => (
                                    <div key={req.id} className="p-3 border-b border-[#30363d]/50 flex items-center gap-3 hover:bg-[#21262d]/50">
                                        <Avatar name={req.senderDisplayName} size="notify" gradient />
                                        <div className="flex-1 min-w-0">
                                            <div className="font-medium text-white text-sm truncate">{req.senderDisplayName}</div>
                                            <div className="text-[10px] text-[#8b949e]">{formatTime(req.createdAt)}</div>
                                        </div>
                                        <div className="flex gap-1">
                                            <button
                                                onClick={() => handleAcceptFriend(req.senderId)}
                                                disabled={processingId === req.senderId}
                                                className="p-1.5 bg-[#238636] hover:bg-[#2ea043] text-white rounded transition-colors disabled:opacity-50"
                                                title="수락"
                                            >
                                                {processingId === req.senderId ? <Loader2 size={14} className="animate-spin" /> : <Check size={14} />}
                                            </button>
                                            <button
                                                onClick={() => handleRejectFriend(req.senderId)}
                                                disabled={processingId === req.senderId}
                                                className="p-1.5 bg-[#30363d] hover:bg-[#484f58] text-[#8b949e] rounded transition-colors disabled:opacity-50"
                                                title="거절"
                                            >
                                                <X size={14} />
                                            </button>
                                        </div>
                                    </div>
                                ))
                            )
                        ) : (
                            sentRequests.length === 0 ? (
                                <div className="p-8 text-center text-[#8b949e] text-xs">보낸 요청이 없습니다</div>
                            ) : (
                                sentRequests.map((req) => (
                                    <div key={req.id} className="p-3 border-b border-[#30363d]/50 flex items-center gap-3 hover:bg-[#21262d]/50">
                                        <Avatar name={req.receiverDisplayName} size="notify" gradient />
                                        <div className="flex-1 min-w-0">
                                            <div className="font-medium text-white text-sm truncate">{req.receiverDisplayName}</div>
                                            <div className="text-[10px] text-[#8b949e]">{formatTime(req.createdAt)}</div>
                                        </div>
                                        <button
                                            onClick={() => handleCancelRequest(req.receiverId)}
                                            disabled={processingId === req.receiverId}
                                            className="px-2 py-1 text-xs text-[#f85149] hover:bg-[#f85149]/10 rounded transition-colors disabled:opacity-50"
                                        >
                                            {processingId === req.receiverId ? <Loader2 size={12} className="animate-spin" /> : '취소'}
                                        </button>
                                    </div>
                                ))
                            )
                        )}
                    </div>
                </>
            )}
        </div>
    );
};

export default NotificationDropdown;
