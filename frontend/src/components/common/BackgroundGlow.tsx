import React from 'react';

interface BackgroundGlowProps {
  variant?: 'default' | 'auth' | 'single';
  className?: string;
}

const BackgroundGlow: React.FC<BackgroundGlowProps> = ({ variant = 'default', className = '' }) => {
  if (variant === 'auth') {
    return (
      <div className={`absolute top-0 left-1/2 -translate-x-1/2 w-[600px] h-[600px] bg-blue-500/10 rounded-full blur-[100px] pointer-events-none ${className}`} />
    );
  }

  if (variant === 'single') {
    return (
      <div className={`absolute top-0 left-0 w-[500px] h-[500px] bg-blue-500/10 rounded-full blur-[120px] pointer-events-none z-0 ${className}`} />
    );
  }

  return (
    <>
      <div className={`absolute top-0 left-0 w-[500px] h-[500px] bg-blue-500/10 rounded-full blur-[120px] pointer-events-none z-0 ${className}`} />
      <div className={`absolute bottom-0 right-0 w-[500px] h-[500px] bg-purple-500/10 rounded-full blur-[120px] pointer-events-none z-0 ${className}`} />
    </>
  );
};

export default BackgroundGlow;
