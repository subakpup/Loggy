import React from 'react';
import StatusIndicator from './StatusIndicator';
import type { OnlineStatus } from '../../types';

export type AvatarSize = 'xs' | '2xs' | 'chat' | 'sm' | 'notify' | 'md' | 'lg';

interface AvatarProps {
  name: string;
  initials?: string;
  color?: string;
  /** Dynamic avatar color class from getAvatarColor(). Takes priority over `color`. */
  avatarColor?: string;
  size?: AvatarSize;
  showStatus?: boolean;
  status?: OnlineStatus;
  gradient?: boolean;
  className?: string;
  onClick?: () => void;
}

const sizeMap: Record<AvatarSize, string> = {
  xs: 'w-5 h-5 text-[10px]',
  '2xs': 'w-6 h-6 text-[10px]',
  chat: 'w-8 h-8 text-xs',
  sm: 'w-8 h-8 text-xs',
  notify: 'w-9 h-9 text-sm',
  md: 'w-10 h-10 text-sm',
  lg: 'w-12 h-12 text-base',
};

const Avatar: React.FC<AvatarProps> = ({
  name,
  initials: customInitials,
  color = 'bg-[#30363d]',
  avatarColor,
  size = 'md',
  showStatus = false,
  status = 'offline',
  gradient = false,
  className = '',
  onClick,
}) => {
  const initials = customInitials || name.substring(0, 1).toUpperCase();
  const bgColor = avatarColor || color;

  if (gradient) {
    return (
      <div className={`relative rounded-full ${className}`} onClick={onClick}>
        <div className={`${sizeMap[size]} rounded-full bg-gradient-to-br from-[#58a6ff] to-[#a371f7] p-[1px]`}>
          <div className={`w-full h-full rounded-full bg-[#0d1117] flex items-center justify-center text-white font-bold`}>
            {initials}
          </div>
        </div>
        {showStatus && (
          <StatusIndicator
            status={status}
            size={size === 'xs' || size === '2xs' || size === 'chat' || size === 'notify' ? 'sm' : size}
            className="absolute bottom-0 right-0 border-2 border-[#161b22]"
          />
        )}
      </div>
    );
  }

  return (
    <div className={`relative ${className}`} onClick={onClick}>
      <div
        className={`${sizeMap[size]} rounded-full ${bgColor} flex items-center justify-center text-white font-bold shadow-md`}
      >
        {initials}
      </div>
      {showStatus && (
        <StatusIndicator
          status={status}
          size={size === 'xs' || size === '2xs' || size === 'chat' || size === 'notify' ? 'sm' : size}
          className="absolute bottom-0 right-0 border-2 border-[#161b22]"
        />
      )}
    </div>
  );
};

export default Avatar;
