import React, { useState } from 'react';
import { ChevronRight, Bell, User, Plus, Search, Circle, LogOut, Settings, LayoutGrid, Zap, Activity, GitPullRequest, Hash, MessageSquare, Monitor, X, Check, Trash2, CheckCheck, UserPlus, Users, Calendar, Play, AtSign, RotateCcw } from 'lucide-react';

// --- 타입 정의 ---
interface Team {
  id: number;
  name: string;
  desc: string;
  role: 'Leader' | 'Member';
  activeMeetings: number;
  members: number;
  tags: string[];
}

interface Friend {
  id: number;
  name: string;
  status: 'online' | 'away' | 'offline';
  msg: string;
}

// 알림 타입 정의
type NotiType = 'PR' | 'FRIEND_REQ' | 'TEAM_INVITE' | 'MEETING_INVITE' | 'MEETING_START' | 'MENTION' | 'ISSUE_REOPEN';

interface Notification {
  id: number;
  type: NotiType;
  content: string;
  time: string;
  read: boolean;
}

const MainPage = () => {
  const [isProfileOpen, setIsProfileOpen] = useState(false);
  const [isNotiOpen, setIsNotiOpen] = useState(false);

  // 더미 데이터: 팀
  const teams: Team[] = [
    { 
      id: 1, name: "Loggy 개발팀", desc: "졸업작품 프로젝트 메인 개발팀", role: "Leader", 
      activeMeetings: 1, members: 4, tags: ["Frontend", "Backend"] 
    },
    { 
      id: 2, name: "알고리즘 스터디", desc: "매주 수요일 코테 준비", role: "Member", 
      activeMeetings: 0, members: 6, tags: ["Java", "Python"] 
    },
    { 
      id: 3, name: "사이드 프로젝트 A", desc: "React Native 앱 개발", role: "Member", 
      activeMeetings: 0, members: 3, tags: ["React", "Mobile"] 
    },
  ];

  // 더미 데이터: 친구
  const friends: Friend[] = [
    { id: 1, name: "박백엔", status: "online", msg: "API 명세서 수정 중..." },
    { id: 2, name: "이프론트", status: "away", msg: "잠시 커피 타임" },
    { id: 3, name: "최QA", status: "offline", msg: "퇴근했습니다." },
    { id: 4, name: "정디자", status: "online", msg: "피그마 확인 부탁해요" },
  ];

  // 더미 데이터: 알림
  const [notifications, setNotifications] = useState<Notification[]>([
    { id: 1, type: 'MEETING_START', content: "'v1.0 배포 회의'가 시작되었습니다.", time: "Now", read: false },
    { id: 2, type: 'PR', content: "박백엔님이 PR #12를 요청했습니다.", time: "10m ago", read: false },
    { id: 3, type: 'MENTION', content: "@주인님 디자인 시안 확인 부탁드려요.", time: "1h ago", read: false },
    { id: 4, type: 'FRIEND_REQ', content: "김개발님이 친구 요청을 보냈습니다.", time: "2h ago", read: true },
    { id: 5, type: 'ISSUE_REOPEN', content: "이슈 #5 '로그인 버그'가 다시 열렸습니다.", time: "1d ago", read: true },
    { id: 6, type: 'TEAM_INVITE', content: "'해커톤 1팀' 초대가 도착했습니다.", time: "2d ago", read: true },
  ]);

  const unreadCount = notifications.filter(n => !n.read).length;

  // 알림 핸들러
  const handleMarkAsRead = (id: number) => {
    setNotifications(notifications.map(n => n.id === id ? { ...n, read: true } : n));
  };
  const handleDelete = (id: number) => {
    setNotifications(notifications.filter(n => n.id !== id));
  };
  const handleMarkAllRead = () => {
    setNotifications(notifications.map(n => ({ ...n, read: true })));
  };
  const handleDeleteAll = () => {
    setNotifications([]);
  };

  // 알림 아이콘 & 스타일 헬퍼
  const getNotiStyle = (type: NotiType) => {
    switch (type) {
      case 'PR': return { icon: <GitPullRequest size={14} />, color: "text-[#a371f7]", bg: "bg-[#a371f7]/10", border: "border-[#a371f7]/30" };
      case 'FRIEND_REQ': return { icon: <UserPlus size={14} />, color: "text-[#3fb950]", bg: "bg-[#3fb950]/10", border: "border-[#3fb950]/30" };
      case 'TEAM_INVITE': return { icon: <Users size={14} />, color: "text-[#58a6ff]", bg: "bg-[#58a6ff]/10", border: "border-[#58a6ff]/30" };
      case 'MEETING_INVITE': return { icon: <Calendar size={14} />, color: "text-[#d29922]", bg: "bg-[#d29922]/10", border: "border-[#d29922]/30" };
      case 'MEETING_START': return { icon: <Play size={14} fill="currentColor" />, color: "text-[#f78166]", bg: "bg-[#f78166]/10", border: "border-[#f78166]/30 animate-pulse" };
      case 'MENTION': return { icon: <AtSign size={14} />, color: "text-[#db6d28]", bg: "bg-[#db6d28]/10", border: "border-[#db6d28]/30" };
      case 'ISSUE_REOPEN': return { icon: <RotateCcw size={14} />, color: "text-[#f78166]", bg: "bg-[#f78166]/10", border: "border-[#f78166]/30" };
      default: return { icon: <Bell size={14} />, color: "text-gray-400", bg: "bg-gray-800", border: "border-gray-700" };
    }
  };

  return (
    <div className="flex h-screen bg-[#0d1117] text-[#c9d1d9] font-sans selection:bg-[#58a6ff] selection:text-white overflow-hidden relative">
      
      {/* --- 배경 효과 --- */}
      <div className="absolute top-0 left-0 w-[500px] h-[500px] bg-blue-500/10 rounded-full blur-[120px] pointer-events-none z-0"></div>
      <div className="absolute bottom-0 right-0 w-[500px] h-[500px] bg-purple-500/10 rounded-full blur-[120px] pointer-events-none z-0"></div>

      {/* --- 1. 왼쪽 사이드바 --- */}
      <aside className="w-72 flex flex-col border-r border-[#30363d] bg-[#161b22]/60 backdrop-blur-xl z-10 relative">
        <div className="h-16 flex items-center px-6 border-b border-[#30363d]/50">
           <div className="w-8 h-8 bg-white rounded-full flex items-center justify-center text-[#0d1117] font-bold text-lg shadow-[0_0_15px_rgba(255,255,255,0.3)]">L</div>
           <span className="ml-3 font-bold text-lg tracking-tight text-white">Loggy</span>
        </div>

        <div className="flex-1 flex flex-col py-4 px-3 gap-1 overflow-y-auto">
          <div className="px-3 py-2 text-xs font-bold text-[#8b949e] uppercase tracking-wider">Dashboard</div>
          <button className="flex items-center gap-3 px-3 py-2 rounded-md bg-[#238636]/10 text-white font-medium border border-[#238636]/20 shadow-[0_0_10px_rgba(35,134,54,0.1)]">
             <LayoutGrid size={18} className="text-[#3fb950]" /> Overview
          </button>
          <button className="flex items-center gap-3 px-3 py-2 rounded-md hover:bg-[#30363d]/50 text-[#8b949e] hover:text-[#c9d1d9] transition-colors"><MessageSquare size={18} /> Direct Messages</button>
          <button className="flex items-center gap-3 px-3 py-2 rounded-md hover:bg-[#30363d]/50 text-[#8b949e] hover:text-[#c9d1d9] transition-colors"><Activity size={18} /> My Activity</button>

          <div className="mt-6 px-3 py-2 flex justify-between items-center">
             <span className="text-xs font-bold text-[#8b949e] uppercase tracking-wider">Friends</span>
             <Search size={14} className="text-[#8b949e] cursor-pointer hover:text-white" />
          </div>
          <div className="space-y-1">
            {friends.map((friend) => (
              <div key={friend.id} className="flex items-center gap-3 px-3 py-2 rounded-md hover:bg-[#30363d]/50 cursor-pointer group transition-all">
                <div className="relative">
                  <div className="w-8 h-8 rounded-full bg-[#30363d] flex items-center justify-center border border-[#30363d] group-hover:border-[#8b949e]"><User size={14} /></div>
                  <span className={`absolute bottom-0 right-0 w-2.5 h-2.5 rounded-full border-2 border-[#161b22] ${friend.status === 'online' ? 'bg-[#3fb950] shadow-[0_0_8px_#3fb950]' : friend.status === 'away' ? 'bg-[#d29922]' : 'bg-[#8b949e]'}`} />
                </div>
                <div className="flex-1 min-w-0">
                  <div className="text-sm font-medium text-[#c9d1d9] group-hover:text-white truncate">{friend.name}</div>
                  <div className="text-xs text-[#8b949e] truncate">{friend.msg}</div>
                </div>
              </div>
            ))}
          </div>
        </div>

        <div className="p-4 border-t border-[#30363d]/50 bg-[#0d1117]/30">
          <button onClick={() => setIsProfileOpen(!isProfileOpen)} className="flex items-center gap-3 w-full hover:bg-[#30363d]/50 p-2 rounded-md transition-colors">
             <div className="w-9 h-9 rounded-full bg-gradient-to-br from-[#58a6ff] to-[#a371f7] p-[1px]">
                <div className="w-full h-full rounded-full bg-[#0d1117] flex items-center justify-center"><span className="font-bold text-white text-xs">JS</span></div>
             </div>
             <div className="flex-1 text-left"><div className="text-sm font-bold text-white">주인님</div><div className="text-xs text-[#8b949e]">Leader</div></div>
             <Settings size={16} className="text-[#8b949e]" />
          </button>
        </div>
      </aside>

      {/* --- 메인 영역 --- */}
      <main className="flex-1 flex flex-col min-w-0 z-10 relative" onClick={() => setIsNotiOpen(false)}>
        
        {/* 2. 헤더 (알림 기능 추가) */}
        <header className="h-16 px-8 flex items-center justify-between backdrop-blur-sm bg-transparent relative z-50">
          <div>
             <h1 className="text-xl font-bold text-white flex items-center gap-2">
                Hello, Master <span className="text-2xl">👋</span>
             </h1>
             <p className="text-xs text-[#8b949e]">Here's what's happening in your universe today.</p>
          </div>

          <div className="flex items-center gap-4">
            {/* 알림 버튼 */}
            <div className="relative" onClick={(e) => e.stopPropagation()}>
               <button 
                  onClick={() => setIsNotiOpen(!isNotiOpen)}
                  className={`relative p-2 transition-colors rounded-full hover:bg-[#30363d]/50 
                     ${isNotiOpen ? 'text-white bg-[#30363d]/50' : 'text-[#8b949e] hover:text-white'}`}
               >
                  <Bell size={20} />
                  {unreadCount > 0 && (
                     <span className="absolute top-1.5 right-2 w-2 h-2 bg-[#f78166] rounded-full shadow-[0_0_8px_#f78166] animate-pulse"></span>
                  )}
               </button>

               {/* 알림 드롭다운 */}
               {isNotiOpen && (
                  <div className="absolute right-0 top-12 w-80 bg-[#161b22]/95 backdrop-blur-xl border border-[#30363d] rounded-xl shadow-[0_0_50px_rgba(0,0,0,0.5)] overflow-hidden animate-fade-in-up origin-top-right">
                     {/* 헤더 */}
                     <div className="p-3 border-b border-[#30363d] flex justify-between items-center bg-[#0d1117]/50">
                        <span className="text-sm font-bold text-white flex items-center gap-2">
                           Notifications <span className="text-xs bg-[#21262d] px-1.5 py-0.5 rounded-full text-[#c9d1d9]">{unreadCount}</span>
                        </span>
                        <div className="flex gap-1">
                           <button onClick={handleMarkAllRead} className="p-1.5 hover:bg-[#30363d] rounded text-[#8b949e] hover:text-[#3fb950]" title="Mark all read"><CheckCheck size={14} /></button>
                           <button onClick={handleDeleteAll} className="p-1.5 hover:bg-[#30363d] rounded text-[#8b949e] hover:text-[#f78166]" title="Clear all"><Trash2 size={14} /></button>
                        </div>
                     </div>

                     {/* 리스트 */}
                     <div className="max-h-[320px] overflow-y-auto">
                        {notifications.length === 0 ? (
                           <div className="p-8 text-center text-[#8b949e] text-xs">No notifications</div>
                        ) : (
                           notifications.map((noti) => {
                              const style = getNotiStyle(noti.type);
                              return (
                                 <div key={noti.id} className={`p-3 border-b border-[#30363d]/50 flex gap-3 hover:bg-[#21262d]/50 transition-colors group relative ${!noti.read ? 'bg-[#1f6feb]/5' : ''}`}>
                                    <div className={`mt-0.5 w-8 h-8 rounded-lg flex-shrink-0 flex items-center justify-center ${style.bg} ${style.color} border ${style.border}`}>
                                       {style.icon}
                                    </div>
                                    <div className="flex-1 min-w-0">
                                       <p className={`text-sm leading-snug mb-1 ${!noti.read ? 'text-white font-medium' : 'text-[#8b949e]'}`}>
                                          {noti.content}
                                       </p>
                                       <span className="text-[10px] text-[#8b949e]">{noti.time}</span>
                                    </div>
                                    
                                    {/* Hover Actions */}
                                    <div className="absolute right-2 top-2 hidden group-hover:flex gap-1 bg-[#161b22] border border-[#30363d] rounded-md shadow-lg p-0.5">
                                       {!noti.read && (
                                          <button onClick={() => handleMarkAsRead(noti.id)} className="p-1 hover:bg-[#30363d] rounded text-[#3fb950]"><Check size={12} /></button>
                                       )}
                                       <button onClick={() => handleDelete(noti.id)} className="p-1 hover:bg-[#30363d] rounded text-[#f78166]"><X size={12} /></button>
                                    </div>
                                 </div>
                              );
                           })
                        )}
                     </div>
                  </div>
               )}
            </div>

            <button className="bg-[#238636] hover:bg-[#2ea043] text-white px-4 py-2 rounded-md text-sm font-bold shadow-[0_0_15px_rgba(35,134,54,0.4)] transition-all flex items-center gap-2">
               <Plus size={16} /> New Team
            </button>
          </div>
        </header>

        {/* 3. 콘텐츠 영역 */}
        <div className="flex-1 overflow-y-auto p-8 pt-4">
          
          {/* 상단 통계 카드 */}
          <div className="grid grid-cols-1 md:grid-cols-3 gap-6 mb-8">
             <div className="bg-[#161b22]/60 border border-[#30363d] p-5 rounded-xl backdrop-blur-md hover:border-[#58a6ff]/50 transition-colors group">
                <div className="flex items-center gap-4">
                   <div className="p-3 rounded-lg bg-[#1f6feb]/20 text-[#58a6ff] group-hover:scale-110 transition-transform"><LayoutGrid size={24} /></div>
                   <div><div className="text-2xl font-bold text-white">3</div><div className="text-xs text-[#8b949e] font-medium uppercase">Active Teams</div></div>
                </div>
             </div>
             <div className="bg-[#161b22]/60 border border-[#30363d] p-5 rounded-xl backdrop-blur-md hover:border-[#a371f7]/50 transition-colors group">
                <div className="flex items-center gap-4">
                   <div className="p-3 rounded-lg bg-[#a371f7]/20 text-[#a371f7] group-hover:scale-110 transition-transform"><Zap size={24} /></div>
                   <div><div className="text-2xl font-bold text-white">12</div><div className="text-xs text-[#8b949e] font-medium uppercase">Total Issues</div></div>
                </div>
             </div>
             <div className="bg-[#161b22]/60 border border-[#30363d] p-5 rounded-xl backdrop-blur-md hover:border-[#3fb950]/50 transition-colors group">
                <div className="flex items-center gap-4">
                   <div className="p-3 rounded-lg bg-[#238636]/20 text-[#3fb950] group-hover:scale-110 transition-transform"><GitPullRequest size={24} /></div>
                   <div><div className="text-2xl font-bold text-white">5</div><div className="text-xs text-[#8b949e] font-medium uppercase">Pending Reviews</div></div>
                </div>
             </div>
          </div>

          {/* 팀 리스트 섹션 */}
          <div className="mb-4 flex items-center justify-between">
             <h2 className="text-lg font-bold text-white flex items-center gap-2">
                <Monitor size={18} className="text-[#8b949e]"/> Your Teams
             </h2>
             <div className="relative">
                <Search size={14} className="absolute left-3 top-1/2 -translate-y-1/2 text-[#8b949e]" />
                <input type="text" placeholder="Search teams..." className="bg-[#161b22]/80 border border-[#30363d] rounded-full py-1.5 pl-9 pr-4 text-xs text-[#c9d1d9] focus:outline-none focus:border-[#58a6ff]" />
             </div>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
            
            <button className="flex flex-col items-center justify-center h-80 rounded-xl border border-dashed border-[#30363d] bg-[#161b22]/20 text-[#8b949e] hover:border-[#8b949e] hover:bg-[#161b22]/40 hover:text-white transition-all group backdrop-blur-sm">
              <div className="w-14 h-14 rounded-full bg-[#21262d] flex items-center justify-center mb-4 group-hover:scale-110 group-hover:bg-[#30363d] transition-all shadow-lg">
                <Plus size={28} />
              </div>
              <span className="font-bold text-sm">Create a new team</span>
            </button>

            {teams.map((team) => (
              <div key={team.id} className="group relative bg-[#161b22]/60 border border-[#30363d] rounded-xl p-6 hover:border-[#58a6ff]/50 transition-all cursor-pointer backdrop-blur-md overflow-hidden hover:shadow-[0_0_30px_rgba(0,0,0,0.3)] h-80 flex flex-col justify-between">
                
                {/* Hover Gradient Line */}
                <div className="absolute bottom-0 left-0 w-full h-1 bg-gradient-to-r from-[#58a6ff] to-[#a371f7] scale-x-0 group-hover:scale-x-100 transition-transform duration-300 origin-left"></div>

                <div>
                   <div className="flex justify-between items-start mb-4">
                     <div className="w-12 h-12 rounded-lg bg-gradient-to-br from-[#21262d] to-[#161b22] border border-[#30363d] flex items-center justify-center text-xl font-bold text-white shadow-inner group-hover:text-[#58a6ff] transition-colors">
                       {team.name.substring(0, 1)}
                     </div>
                     {team.activeMeetings > 0 ? (
                       <span className="bg-[#1f6feb]/20 text-[#58a6ff] text-[10px] font-bold px-2 py-1 rounded-full border border-[#1f6feb]/40 flex items-center gap-1.5 animate-pulse shadow-[0_0_10px_rgba(88,166,255,0.2)]">
                         <span className="w-1.5 h-1.5 rounded-full bg-[#58a6ff]"></span> LIVE
                       </span>
                     ) : (
                        <div className="flex gap-1"><div className="w-1 h-1 rounded-full bg-[#30363d]"/><div className="w-1 h-1 rounded-full bg-[#30363d]"/><div className="w-1 h-1 rounded-full bg-[#30363d]"/></div>
                     )}
                   </div>

                   <h3 className="text-lg font-bold text-white group-hover:text-[#58a6ff] transition-colors mb-2 truncate">
                     {team.name}
                   </h3>
                   <p className="text-sm text-[#8b949e] mb-4 line-clamp-2 h-10 leading-relaxed">
                     {team.desc}
                   </p>
                </div>

                <div className="space-y-4">
                   <div className="flex gap-2">
                      {team.tags.map((tag, i) => (
                         <span key={i} className="text-[10px] bg-[#21262d] text-[#8b949e] px-2 py-1 rounded border border-[#30363d]">{tag}</span>
                      ))}
                   </div>
                   <div className="flex items-center justify-between pt-4 border-t border-[#30363d]/50">
                     <div className="flex -space-x-2">
                        {[...Array(team.members > 3 ? 3 : team.members)].map((_, i) => (
                           <div key={i} className="w-6 h-6 rounded-full bg-[#30363d] border-2 border-[#161b22]"></div>
                        ))}
                        {team.members > 3 && <div className="w-6 h-6 rounded-full bg-[#21262d] border-2 border-[#161b22] flex items-center justify-center text-[8px] text-[#8b949e]">+{team.members - 3}</div>}
                     </div>
                     <span className={`text-[10px] font-bold px-2 py-1 rounded-md border ${team.role === 'Leader' ? 'border-[#f78166]/30 text-[#f78166] bg-[#f78166]/10' : 'border-[#30363d] text-[#8b949e]'}`}>
                       {team.role}
                     </span>
                   </div>
                </div>
              </div>
            ))}
          </div>
        </div>
      </main>
    </div>
  );
};

export default MainPage;