import React from 'react';
import type { OnlineStatus } from '../../types';
import { getStatusStyle } from '../../utils/styles';

interface StatusIndicatorProps {
  status: OnlineStatus;
  size?: 'sm' | 'md' | 'lg';
  className?: string;
}

const sizeMap = {
  sm: 'w-2.5 h-2.5',
  md: 'w-3 h-3',
  lg: 'w-3.5 h-3.5',
};

const StatusIndicator: React.FC<StatusIndicatorProps> = ({
  status,
  size = 'md',
  className = '',
}) => {
  return (
    <span
      className={`${sizeMap[size]} rounded-full ${getStatusStyle(status)} ${className}`}
    />
  );
};

export default StatusIndicator;
