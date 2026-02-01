import React from 'react';
import NavRail from './NavRail';
import BackgroundGlow from '../common/BackgroundGlow';

interface AppLayoutProps {
  children: React.ReactNode;
  sidebar?: React.ReactNode;
  rightPanel?: React.ReactNode;
  showNavRail?: boolean;
  className?: string;
}

const AppLayout: React.FC<AppLayoutProps> = ({
  children,
  sidebar,
  rightPanel,
  showNavRail = true,
  className = '',
}) => {
  return (
    <div className={`flex h-screen bg-[#0d1117] text-[#c9d1d9] font-sans selection:bg-[#58a6ff] selection:text-white overflow-hidden relative ${className}`}>
      {/* Background Effects */}
      <BackgroundGlow />

      {/* Nav Rail */}
      {showNavRail && (
        <NavRail />
      )}

      {/* Left Sidebar */}
      {sidebar && (
        <aside className="w-72 flex flex-col border-r border-[#30363d] bg-[#161b22]/60 backdrop-blur-xl z-10">
          {sidebar}
        </aside>
      )}

      {/* Main Content */}
      <main className="flex-1 flex flex-col min-w-0 z-10 relative">
        {children}
      </main>

      {/* Right Panel */}
      {rightPanel && (
        <aside className="w-[400px] bg-[#161b22]/60 backdrop-blur-xl border-l border-[#30363d]/50 flex flex-col z-20 transition-all duration-300 shadow-[-10px_0_30px_rgba(0,0,0,0.3)]">
          {rightPanel}
        </aside>
      )}
    </div>
  );
};

export default AppLayout;
