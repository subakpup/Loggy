import React from 'react';
import StatusIndicator from './StatusIndicator';
import type { OnlineStatus } from '../../types';

interface AvatarProps {
  name: string;
  initials?: string;
  color?: string;
  size?: 'sm' | 'md' | 'lg';
  showStatus?: boolean;
  status?: OnlineStatus;
  gradient?: boolean;
  className?: string;
  onClick?: () => void;
}

const sizeMap = {
  sm: 'w-8 h-8 text-xs',
  md: 'w-10 h-10 text-sm',
  lg: 'w-12 h-12 text-base',
};

const Avatar: React.FC<AvatarProps> = ({
  name,
  initials: customInitials,
  color = 'bg-[#30363d]',
  size = 'md',
  showStatus = false,
  status = 'offline',
  gradient = false,
  className = '',
  onClick,
}) => {
  const initials = customInitials || name.substring(0, 1).toUpperCase();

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
            size={size}
            className="absolute bottom-0 right-0 border-2 border-[#161b22]"
          />
        )}
      </div>
    );
  }

  return (
    <div className={`relative ${className}`} onClick={onClick}>
      <div
        className={`${sizeMap[size]} rounded-full ${color} flex items-center justify-center text-white font-bold`}
      >
        {initials}
      </div>
      {showStatus && (
        <StatusIndicator
          status={status}
          size={size}
          className="absolute bottom-0 right-0 border-2 border-[#161b22]"
        />
      )}
    </div>
  );
};

export default Avatar;
