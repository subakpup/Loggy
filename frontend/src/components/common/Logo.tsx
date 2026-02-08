import React from 'react';
import loggyLogo from '../../assets/logo_256x256.png';

interface LogoProps {
  size?: 'sm' | 'md' | 'lg';
  className?: string;
  showText?: boolean;
  textClassName?: string;
  imgClassName?: string;
}

const sizeMap = {
  sm: 'w-6 h-6',
  md: 'w-8 h-8',
  lg: 'w-12 h-12',
};

const Logo: React.FC<LogoProps> = ({
  size = 'md',
  className = '',
  showText = false,
  textClassName = '',
  imgClassName = '',
}) => {
  return (
    <div className={`flex items-center gap-2 ${className}`}>
      <img
        src={loggyLogo}
        alt="Loggy logo"
        className={`${sizeMap[size]} object-contain ${imgClassName}`}
      />
      {showText && (
        <span className={`font-bold text-lg tracking-tight text-white ${textClassName}`}>
          Loggy
        </span>
      )}
    </div>
  );
};

export default Logo;


