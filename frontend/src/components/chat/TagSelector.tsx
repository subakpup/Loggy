import React from 'react';
import type { CommitType } from '../../types';
import { getTagStyle } from '../../utils/styles';

interface TagSelectorProps {
  selected: CommitType;
  onSelect: (type: CommitType) => void;
  excludeNone?: boolean;
  size?: 'sm' | 'md';
  className?: string;
}

const TagSelector: React.FC<TagSelectorProps> = ({
  selected,
  onSelect,
  excludeNone = false,
  size = 'md',
  className = '',
}) => {
  const tags: CommitType[] = excludeNone
    ? ['INFO', 'OPINION', 'QUESTION', 'TODO']
    : ['NONE', 'INFO', 'OPINION', 'QUESTION', 'TODO'];

  const sizeStyles = size === 'sm'
    ? 'px-2 py-0.5 text-[10px]'
    : 'px-3 py-1 text-xs';

  const handleToggle = (type: CommitType) => {
    if (selected === type) {
      onSelect('NONE');
    } else {
      onSelect(type);
    }
  };

  return (
    <div className={`flex gap-2 ${className}`}>
      {tags.map((type) => {
        const style = getTagStyle(type);
        const isSelected = selected === type;

        if (type === 'NONE') {
          return (
            <button
              key={type}
              onClick={() => onSelect('NONE')}
              className={`${sizeStyles} rounded-md font-bold border transition-all flex items-center gap-1 ${
                isSelected
                  ? 'bg-[#c9d1d9] text-[#0d1117] border-[#c9d1d9]'
                  : 'bg-[#0d1117] text-[#8b949e] border-[#30363d] hover:border-[#8b949e]'
              }`}
            >
              Chat
            </button>
          );
        }

        return (
          <button
            key={type}
            onClick={() => handleToggle(type)}
            className={`${sizeStyles} rounded-md font-bold border transition-all flex items-center gap-1 ${
              isSelected
                ? `${style.bg} ${style.border} ${style.text} shadow-[0_0_10px_rgba(0,0,0,0.5)] ring-1`
                : 'bg-[#0d1117] text-[#8b949e] border-[#30363d] hover:border-[#8b949e]'
            }`}
          >
            {type}
          </button>
        );
      })}
    </div>
  );
};

export default TagSelector;
