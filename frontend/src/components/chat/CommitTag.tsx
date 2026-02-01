import React from 'react';
import { Info, MessageSquare, HelpCircle, CheckSquare } from 'lucide-react';
import type { CommitType } from '../../types';

interface CommitTagProps {
  type: CommitType;
  size?: 'sm' | 'md';
  showIcon?: boolean;
  className?: string;
}

const getTagConfig = (type: CommitType) => {
  switch (type) {
    case 'INFO':
      return {
        bg: 'bg-[#1f6feb]/20',
        border: 'border-[#58a6ff]',
        text: 'text-[#58a6ff]',
        icon: Info,
      };
    case 'OPINION':
      return {
        bg: 'bg-[#238636]/20',
        border: 'border-[#3fb950]',
        text: 'text-[#3fb950]',
        icon: MessageSquare,
      };
    case 'QUESTION':
      return {
        bg: 'bg-[#d29922]/20',
        border: 'border-[#d29922]',
        text: 'text-[#d29922]',
        icon: HelpCircle,
      };
    case 'TODO':
      return {
        bg: 'bg-[#bd561d]/20',
        border: 'border-[#f78166]',
        text: 'text-[#f78166]',
        icon: CheckSquare,
      };
    default:
      return null;
  }
};

const CommitTag: React.FC<CommitTagProps> = ({
  type,
  size = 'md',
  showIcon = true,
  className = '',
}) => {
  const config = getTagConfig(type);

  if (!config) return null;

  const IconComponent = config.icon;
  const iconSize = size === 'sm' ? 10 : 14;
  const sizeStyles = size === 'sm'
    ? 'px-1.5 py-0.5 text-[10px]'
    : 'px-2 py-1 text-xs';

  return (
    <span
      className={`inline-flex items-center gap-1 rounded border font-bold ${config.bg} ${config.border} ${config.text} ${sizeStyles} ${className}`}
    >
      {showIcon && <IconComponent size={iconSize} />}
      {type}
    </span>
  );
};

export default CommitTag;
