import React from 'react';
import ReactMarkdown from 'react-markdown';
import { Prism as SyntaxHighlighter } from 'react-syntax-highlighter';
import { oneDark } from 'react-syntax-highlighter/dist/esm/styles/prism';

export interface ChatBubbleProps {
    content: string;
    isMe: boolean;
    timestamp: string;
    user?: {
        name: string;
        avatarColor?: string;
    };
    showAvatar?: boolean;
    showUserName?: boolean;
    showMarkdown?: boolean;
}

const ChatBubble: React.FC<ChatBubbleProps> = ({
    content,
    isMe,
    timestamp,
    user,
    showAvatar = false,
    showUserName = false,
    showMarkdown = false,
}) => {
    const avatarColor = user?.avatarColor || 'bg-gradient-to-br from-[#58a6ff] to-[#a371f7]';

    return (
        <div className={`flex gap-3 animate-in fade-in slide-in-from-bottom-2 duration-300 mb-1 ${isMe ? 'flex-row-reverse' : ''}`}>
            {/* Avatar */}
            {showAvatar && user ? (
                <div className={`w-8 h-8 rounded-full ${avatarColor} flex items-center justify-center text-white text-xs font-bold mt-1 shadow-md shrink-0`}>
                    {user.name.substring(0, 1).toUpperCase()}
                </div>
            ) : showAvatar ? (
                <div className="w-8 shrink-0" />
            ) : null}

            {/* Message Content */}
            <div className={`flex flex-col max-w-[70%] ${isMe ? 'items-end' : 'items-start'}`}>
                {/* User name & timestamp */}
                {showUserName && user && (
                    <div className="flex items-center gap-2 mb-1 px-1">
                        <span className="text-xs font-bold text-[#c9d1d9]">{user.name}</span>
                        <span className="text-[10px] text-[#8b949e]">{timestamp}</span>
                    </div>
                )}

                {/* Bubble */}
                <div className={`px-4 py-2.5 rounded-2xl text-base leading-relaxed shadow-md w-full
               ${isMe
                        ? 'bg-[#1f6feb] text-white rounded-tr-none'
                        : 'bg-[#161b22] border border-[#30363d] text-[#c9d1d9] rounded-tl-none'}`}
                >
                    {showMarkdown ? (
                        <ReactMarkdown
                            components={{
                                code({ inline, className, children, ...props }: any) {
                                    const match = /language-(\w+)/.exec(className || '');
                                    return !inline && match ? (
                                        <SyntaxHighlighter
                                            style={oneDark}
                                            language={match[1]}
                                            PreTag="div"
                                            {...props}
                                            customStyle={{ margin: 0, borderRadius: '0.375rem', background: '#0d1117' }}
                                        >
                                            {String(children).replace(/\n$/, '')}
                                        </SyntaxHighlighter>
                                    ) : (
                                        <code className={`${className} bg-black/20 rounded px-1 py-0.5`} {...props}>
                                            {children}
                                        </code>
                                    );
                                }
                            }}
                        >
                            {content}
                        </ReactMarkdown>
                    ) : (
                        content
                    )}

                    {/* Timestamp (inline, only if not showing in header) */}

                </div>
            </div>
        </div>
    );
};

export default ChatBubble;
