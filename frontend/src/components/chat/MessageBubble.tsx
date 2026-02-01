import React from 'react';
import type { Message } from '../../types';
import { getTagStyle } from '../../utils/styles';

interface MessageBubbleProps {
  message: Message;
  variant?: 'default' | 'compact';
  showAvatar?: boolean;
  className?: string;
}

const MessageBubble: React.FC<MessageBubbleProps> = ({
  message,
  variant = 'default',
  showAvatar = true,
  className = '',
}) => {
  const { user, avatarColor, content, timestamp, type } = message;
  const isSystem = user === 'System';
  const isCommit = type !== 'NONE';
  const style = getTagStyle(type);

  // System message
  if (isSystem) {
    return (
      <div className={`flex justify-center ${className}`}>
        <div className="bg-[#161b22]/80 text-[#8b949e] text-xs px-4 py-1.5 rounded-full border border-[#30363d]">
          {content}
        </div>
      </div>
    );
  }

  const avatarSizeClass = variant === 'compact' ? 'w-8 h-8' : 'w-10 h-10';

  return (
    <div className={`flex gap-4 ${className}`}>
      {showAvatar && (
        <div className={`${avatarSizeClass} rounded-xl ${avatarColor} flex-shrink-0 flex items-center justify-center text-white text-xs font-bold shadow-md`}>
          {user.substring(0, 1)}
        </div>
      )}

      <div className="flex flex-col max-w-[85%]">
        {/* User info */}
        <div className="flex items-baseline gap-2 mb-1 pl-1">
          <span className={`${variant === 'compact' ? 'text-xs' : 'text-sm'} font-bold text-[#c9d1d9]`}>
            {user}
          </span>
          <span className={`${variant === 'compact' ? 'text-[10px]' : 'text-xs'} text-[#8b949e]`}>
            {timestamp}
          </span>
        </div>

        {/* Message content */}
        {isCommit ? (
          <div className={`rounded-xl border ${style.border} bg-[#0d1117]/80 overflow-hidden shadow-[0_0_15px_rgba(0,0,0,0.5)]`}>
            <div className={`flex items-center gap-2 px-4 py-2 text-xs font-bold ${style.bg} ${style.text} border-b ${style.border} backdrop-blur-sm`}>
              {style.icon} {type}
            </div>
            <div className={`px-4 py-3 ${variant === 'compact' ? 'text-xs' : 'text-sm'} text-[#c9d1d9]`}>
              {content}
            </div>
          </div>
        ) : (
          <div className={`${variant === 'compact' ? 'text-xs' : 'text-sm'} text-[#c9d1d9] leading-relaxed bg-[#161b22]/60 p-3 rounded-r-xl rounded-bl-xl border border-[#30363d]/50 backdrop-blur-sm`}>
            {content}
          </div>
        )}
      </div>
    </div>
  );
};

export default MessageBubble;
