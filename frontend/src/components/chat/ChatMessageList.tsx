import React from 'react';
import ChatBubble from './ChatBubble';

export interface ChatMessage {
    id: number | string;
    content: string;
    senderId: number;
    sendAt: Date | string;
    user?: {
        name: string;
        avatarColor?: string;
    };
    chatType?: 'USER' | 'SYSTEM';
}

export interface ChatMessageListProps {
    messages: ChatMessage[];
    currentUserId: number;
    showAvatars?: boolean;
    showMarkdown?: boolean;
    showUserNames?: boolean;
    showDateSeparators?: boolean;
    showSystemMessages?: boolean;
    emptyState?: React.ReactNode;
    isLoading?: boolean;
    formatTime?: (date: Date | string) => string;
    getUserInfo?: (senderId: number) => { name: string; avatarColor?: string } | undefined;
}

const defaultFormatTime = (date: Date | string): string => {
    const d = typeof date === 'string' ? new Date(date) : date;
    return d.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
};

const formatDateSeparator = (date: Date | string): string => {
    const d = typeof date === 'string' ? new Date(date) : date;
    return d.toLocaleDateString(undefined, { month: 'short', day: 'numeric', weekday: 'short' });
};

const ChatMessageList: React.FC<ChatMessageListProps> = ({
    messages,
    currentUserId,
    showAvatars = true,
    showMarkdown = false,
    showUserNames = true,
    showDateSeparators = true,
    showSystemMessages = true,
    emptyState,
    isLoading = false,
    formatTime = defaultFormatTime,
    getUserInfo,
}) => {
    if (isLoading) {
        return (
            <div className="flex justify-center py-12">
                <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-[#58a6ff]"></div>
            </div>
        );
    }

    if (messages.length === 0 && emptyState) {
        return <>{emptyState}</>;
    }

    return (
        <>
            {messages.map((msg, index) => {
                const isMe = msg.senderId === currentUserId;
                const sendAtDate = typeof msg.sendAt === 'string' ? new Date(msg.sendAt) : msg.sendAt;

                // Find previous non-system message for grouping
                let prevMsg: ChatMessage | undefined = messages[index - 1];
                if (prevMsg?.chatType === 'SYSTEM') {
                    prevMsg = index >= 2 ? messages[index - 2] : undefined;
                }

                const prevSendAt = prevMsg?.sendAt
                    ? (typeof prevMsg.sendAt === 'string' ? new Date(prevMsg.sendAt) : prevMsg.sendAt)
                    : null;
                const isNewDay = !prevSendAt || prevSendAt.toDateString() !== sendAtDate.toDateString();
                const isSameSender = prevMsg && prevMsg.senderId === msg.senderId && !isNewDay;

                // Get user info
                const userInfo = msg.user || (getUserInfo ? getUserInfo(msg.senderId) : undefined);

                return (
                    <div key={msg.id} className="flex flex-col">
                        {/* Date Separator */}
                        {showDateSeparators && isNewDay && msg.chatType !== 'SYSTEM' && (
                            <div className="flex items-center gap-4 py-4">
                                <div className="h-px bg-[#30363d] flex-1"></div>
                                <span className="text-xs text-[#8b949e] font-medium">
                                    {formatDateSeparator(sendAtDate)}
                                </span>
                                <div className="h-px bg-[#30363d] flex-1"></div>
                            </div>
                        )}

                        {/* System Message */}
                        {showSystemMessages && msg.chatType === 'SYSTEM' ? (
                            <div className="flex justify-center my-4">
                                <span className="bg-[#30363d]/50 text-[#8b949e] text-xs px-4 py-1.5 rounded-full border border-[#30363d] font-medium">
                                    {msg.content}
                                </span>
                            </div>
                        ) : msg.chatType !== 'SYSTEM' && (
                            <ChatBubble
                                content={msg.content}
                                isMe={isMe}
                                timestamp={formatTime(sendAtDate)}
                                user={!isSameSender ? userInfo : undefined}
                                showAvatar={showAvatars}
                                showUserName={showUserNames && !isSameSender}
                                showMarkdown={showMarkdown}
                            />
                        )}
                    </div>
                );
            })}
        </>
    );
};

export default ChatMessageList;
