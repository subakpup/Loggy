import React from 'react';

interface CardProps {
  children: React.ReactNode;
  variant?: 'default' | 'glass' | 'gradient';
  hover?: boolean;
  className?: string;
}

const Card: React.FC<CardProps> = ({
  children,
  variant = 'default',
  hover = false,
  className = '',
}) => {
  const baseStyles = 'rounded-xl border';

  const variantStyles = {
    default: 'bg-[#161b22] border-[#30363d]',
    glass: 'bg-[#161b22]/60 border-[#30363d] backdrop-blur-md',
    gradient: 'bg-gradient-to-br from-[#161b22]/80 to-[#0d1117]/80 border-[#30363d] backdrop-blur-md',
  };

  const hoverStyles = hover ? 'hover:border-[#58a6ff]/50 transition-all cursor-pointer' : '';

  return (
    <div className={`${baseStyles} ${variantStyles[variant]} ${hoverStyles} ${className}`}>
      {children}
    </div>
  );
};

export default Card;
