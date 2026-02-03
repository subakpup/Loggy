import React from 'react';
import Logo from '../common/Logo';
import BackgroundGlow from '../common/BackgroundGlow';

interface AuthLayoutProps {
  children: React.ReactNode;
  title?: string;
  className?: string;
}

const AuthLayout: React.FC<AuthLayoutProps> = ({
  children,
  title,
  className = '',
}) => {
  return (
    <div className={`min-h-screen bg-[#0d1117] flex flex-col items-center justify-center p-4 font-sans selection:bg-[#58a6ff] selection:text-white relative overflow-hidden ${className}`}>
      {/* Background Effect */}
      <BackgroundGlow variant="auth" />

      {/* Logo */}
      <div className="mb-8 text-center z-10">
        <Logo size="lg" className="mx-auto mb-4" />
        {title && (
          <h1 className="text-2xl font-light text-[#c9d1d9] tracking-tight">{title}</h1>
        )}
      </div>

      {/* Content */}
      <div className="w-full max-w-[340px] z-10">
        {children}
      </div>

      {/* Footer Links */}
      <div className="mt-8 flex justify-center gap-4 text-xs text-[#8b949e] z-10">
        <a href="#" className="hover:text-[#58a6ff] hover:underline">Terms</a>
        <a href="#" className="hover:text-[#58a6ff] hover:underline">Privacy</a>
        <a href="#" className="hover:text-[#58a6ff] hover:underline">Security</a>
        <a href="#" className="hover:text-[#58a6ff] hover:underline">Contact</a>
      </div>
    </div>
  );
};

export default AuthLayout;
