import React from 'react';

interface LogoProps {
  size?: 'sm' | 'md' | 'lg';
  className?: string;
  showText?: boolean;
}

const sizeMap = {
  sm: 'w-6 h-6 text-xs',
  md: 'w-8 h-8 text-lg',
  lg: 'w-12 h-12 text-2xl',
};

const Logo: React.FC<LogoProps> = ({ size = 'md', className = '', showText = false }) => {
  return (
    <div className={`flex items-center gap-2 ${className}`}>
      <div
        className={`${sizeMap[size]} bg-white rounded-full flex items-center justify-center text-[#0d1117] font-bold shadow-[0_0_15px_rgba(255,255,255,0.3)]`}
      >
        L
      </div>
      {showText && <span className="font-bold text-lg tracking-tight text-white">Loggy</span>}
    </div>
  );
};

export default Logo;
