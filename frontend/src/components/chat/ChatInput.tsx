import React from 'react';
import { Send } from 'lucide-react';
import TagSelector from './TagSelector';
import type { CommitType } from '../../types';
import { getTagStyle } from '../../utils/styles';

interface ChatInputProps {
  value: string;
  onChange: (value: string) => void;
  onSend: (e: React.FormEvent) => void;
  selectedTag: CommitType;
  onTagSelect: (tag: CommitType) => void;
  placeholder?: string;
  showTagSelector?: boolean;
  excludeNoneTag?: boolean;
  className?: string;
}

const ChatInput: React.FC<ChatInputProps> = ({
  value,
  onChange,
  onSend,
  selectedTag,
  onTagSelect,
  placeholder = 'Type a message...',
  showTagSelector = true,
  excludeNoneTag = true,
  className = '',
}) => {
  const style = getTagStyle(selectedTag);
  const borderColor = selectedTag !== 'NONE' ? style.border : 'border-[#30363d]';

  return (
    <div className={`p-5 border-t border-[#30363d]/50 bg-[#161b22]/40 backdrop-blur-md ${className}`}>
      {showTagSelector && (
        <TagSelector
          selected={selectedTag}
          onSelect={onTagSelect}
          excludeNone={excludeNoneTag}
          className="mb-3"
        />
      )}

      <form onSubmit={onSend} className="relative group">
        <input
          type="text"
          value={value}
          onChange={(e) => onChange(e.target.value)}
          placeholder={placeholder}
          className={`w-full bg-[#0d1117]/80 border ${borderColor} rounded-xl py-4 pl-5 pr-14 text-sm text-[#c9d1d9] focus:outline-none transition-all placeholder-[#8b949e] shadow-inner ${
            selectedTag !== 'NONE'
              ? 'focus:ring-1 focus:ring-offset-0'
              : 'focus:border-[#58a6ff] focus:shadow-[0_0_15px_rgba(88,166,255,0.1)]'
          }`}
        />
        <button
          type="submit"
          className="absolute right-3 top-1/2 transform -translate-y-1/2 text-[#8b949e] hover:text-white p-2 rounded-lg hover:bg-[#30363d] transition-colors"
        >
          <Send size={18} />
        </button>
      </form>
    </div>
  );
};

export default ChatInput;
