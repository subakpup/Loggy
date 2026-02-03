import React from 'react';
import { Search } from 'lucide-react';

interface InputProps extends Omit<React.InputHTMLAttributes<HTMLInputElement>, 'size'> {
  variant?: 'default' | 'search' | 'chat';
  inputSize?: 'sm' | 'md' | 'lg';
  icon?: React.ReactNode;
}

const sizeStyles = {
  sm: 'py-1.5 text-xs',
  md: 'py-2 text-sm',
  lg: 'py-3 text-base',
};

const Input: React.FC<InputProps> = ({
  variant = 'default',
  inputSize = 'md',
  icon,
  className = '',
  ...props
}) => {
  const baseStyles = 'w-full bg-[#0d1117] border border-[#30363d] text-[#c9d1d9] focus:outline-none focus:border-[#58a6ff] transition-all placeholder-[#8b949e]';

  if (variant === 'search') {
    return (
      <div className="relative">
        <Search size={14} className="absolute left-3 top-1/2 -translate-y-1/2 text-[#8b949e]" />
        <input
          className={`${baseStyles} ${sizeStyles[inputSize]} pl-9 pr-4 rounded-lg ${className}`}
          {...props}
        />
      </div>
    );
  }

  if (variant === 'chat') {
    return (
      <input
        className={`${baseStyles} ${sizeStyles[inputSize]} px-4 rounded-xl shadow-inner ${className}`}
        {...props}
      />
    );
  }

  return (
    <div className={icon ? 'relative' : ''}>
      {icon && (
        <span className="absolute left-3 top-1/2 -translate-y-1/2 text-[#8b949e]">
          {icon}
        </span>
      )}
      <input
        className={`${baseStyles} ${sizeStyles[inputSize]} ${icon ? 'pl-10' : 'px-3'} pr-3 rounded-md ${className}`}
        {...props}
      />
    </div>
  );
};

export default Input;
