import React from 'react';
import { useNavigate, useLocation } from 'react-router-dom';
import { LayoutGrid, MessageSquare } from 'lucide-react';
import Logo from '../common/Logo';
import Avatar from '../common/Avatar';
import { currentUser } from '../../data/user';

const NavRail: React.FC = () => {
  const navigate = useNavigate();
  const location = useLocation();

  const isDmActive = location.pathname.startsWith('/dm');
  const isMyPageActive = location.pathname === '/mypage';

  const navItems = [
    { id: 'home', icon: <LayoutGrid size={20} />, label: 'Home', path: '/main', isActive: !isDmActive && !isMyPageActive },
    { id: 'dm', icon: <MessageSquare size={20} />, label: 'Messages', path: '/dm', isActive: isDmActive },
  ];

  const getItemClass = (isActive: boolean) => {
    return `w-full aspect-square rounded-xl flex items-center justify-center cursor-pointer transition-colors ${isActive
      ? 'bg-[#58a6ff]/20 border border-[#58a6ff]/50 text-[#58a6ff] shadow-[0_0_10px_rgba(88,166,255,0.3)]'
      : 'hover:bg-[#30363d]/50 text-[#8b949e] hover:text-white'
      }`;
  };

  return (
    <aside className="w-20 flex flex-col items-center py-6 border-r border-[#30363d] bg-[#161b22]/60 backdrop-blur-xl z-20">
      {/* Logo */}
      <div onClick={() => navigate('/main')} className="cursor-pointer">
        <Logo size="md" className="mb-6" />
      </div>

      {/* Navigation Items */}
      <div className="flex-1 space-y-4 w-full px-2">
        {navItems.map((item) => (
          <div
            key={item.id}
            className={getItemClass(item.isActive)}
            onClick={() => navigate(item.path)}
            title={item.label}
          >
            {item.icon}
          </div>
        ))}
      </div>

      {/* User Avatar */}
      <Avatar
        name={currentUser.name}
        initials={currentUser.initials}
        gradient
        size="md"
        className={`mt-auto cursor-pointer ${isMyPageActive ? 'shadow-[0_0_15px_rgba(88,166,255,0.6)]' : ''}`}
        onClick={() => navigate('/mypage')}
      />
    </aside>
  );
};

export default NavRail;
