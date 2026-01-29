import React, { useState } from 'react';
import { ChevronRight, Bell, User, Plus, Search, Circle, Settings, MessageSquare, Calendar, Clock, MoreHorizontal, LayoutGrid, Activity, Monitor } from 'lucide-react';

// --- 타입 정의 ---
interface Meeting {
  id: number;
  title: string;
  desc: string;
  status: 'live' | 'closed' | 'planned';
  participants: number;
  lastActive: string;
  tags: string[];
}

const TeamPage = () => {
  const [activeTab, setActiveTab] = useState<'meetings' | 'members' | 'settings'>('meetings');
  const [isProfileOpen, setIsProfileOpen] = useState(false);

  // 더미 데이터
  const meetings: Meeting[] = [
    { 
      id: 1, title: "v1.0 최종 배포 전략 회의", desc: "메인 서버 배포 시점 및 롤백 시나리오 점검", 
      status: 'live', participants: 5, lastActive: "Now", tags: ["Release", "Urgent"]
    },
    { 
      id: 2, title: "기능 명세서 2차 리뷰", desc: "회원가입/로그인 및 소셜 연동 파트 상세 정의", 
      status: 'closed', participants: 4, lastActive: "2 days ago", tags: ["Planning", "Docs"]
    },
    { 
      id: 3, title: "DB 스키마 설계 회의", desc: "User 테이블과 Team 테이블 관계 설정 논의", 
      status: 'closed', participants: 3, lastActive: "5 days ago", tags: ["Backend", "Database"]
    },
  ];

  return (
    <div className="flex h-screen bg-[#0d1117] text-[#c9d1d9] font-sans selection:bg-[#58a6ff] selection:text-white overflow-hidden relative">
      
      {/* --- 배경 효과 --- */}
      <div className="absolute top-0 left-0 w-[500px] h-[500px] bg-blue-500/10 rounded-full blur-[120px] pointer-events-none z-0"></div>
      <div className="absolute bottom-0 right-0 w-[500px] h-[500px] bg-purple-500/10 rounded-full blur-[120px] pointer-events-none z-0"></div>

      {/* --- 1. 왼쪽 사이드바 (MainPage와 동일한 Glass 스타일) --- */}
      <aside className="w-72 flex flex-col border-r border-[#30363d] bg-[#161b22]/60 backdrop-blur-xl z-10 relative">
        <div className="h-16 flex items-center px-6 border-b border-[#30363d]/50">
           <div className="w-8 h-8 bg-white rounded-full flex items-center justify-center text-[#0d1117] font-bold text-lg shadow-[0_0_15px_rgba(255,255,255,0.3)]">L</div>
           <span className="ml-3 font-bold text-lg tracking-tight text-white">Loggy</span>
        </div>
        
        {/* 사이드바 메뉴 생략 (MainPage와 동일하다고 가정) */}
        <div className="flex-1 p-4">
           <div className="px-3 py-2 text-xs font-bold text-[#8b949e] uppercase tracking-wider mb-2">My Teams</div>
           <div className="flex items-center gap-3 px-3 py-2 rounded-md bg-[#58a6ff]/10 border border-[#58a6ff]/30 text-white cursor-pointer">
              <div className="w-6 h-6 rounded bg-[#58a6ff] flex items-center justify-center text-xs font-bold text-[#0d1117]">L</div>
              <span className="text-sm font-bold">Loggy 개발팀</span>
           </div>
           {/* ... 기타 팀 목록 ... */}
        </div>

        <div className="p-4 border-t border-[#30363d]/50 bg-[#0d1117]/30">
          <button className="flex items-center gap-3 w-full p-2 rounded-md">
             <div className="w-9 h-9 rounded-full bg-gradient-to-br from-[#58a6ff] to-[#a371f7] p-[1px]">
                <div className="w-full h-full rounded-full bg-[#0d1117] flex items-center justify-center"><span className="font-bold text-white text-xs">JS</span></div>
             </div>
             <div className="flex-1 text-left"><div className="text-sm font-bold text-white">주인님</div><div className="text-xs text-[#8b949e]">Leader</div></div>
             <Settings size={16} className="text-[#8b949e]" />
          </button>
        </div>
      </aside>

      {/* --- 메인 영역 --- */}
      <main className="flex-1 flex flex-col min-w-0 z-10 relative">
        
        {/* 헤더 */}
        <header className="h-16 px-8 flex items-center justify-between backdrop-blur-sm bg-transparent border-b border-[#30363d]/30">
           <nav className="flex items-center text-sm text-[#8b949e]">
            <span className="hover:text-white cursor-pointer flex items-center gap-2">Teams</span>
            <ChevronRight size={16} className="mx-2" />
            <span className="font-bold text-white text-lg">Loggy 개발팀</span>
            <span className="ml-3 px-2 py-0.5 rounded-full border border-[#30363d] bg-[#161b22]/50 text-xs text-[#8b949e]">Public</span>
          </nav>
          <div className="flex items-center gap-4">
            <button className="text-[#8b949e] hover:text-white"><Search size={20} /></button>
            <button className="text-[#8b949e] hover:text-white"><Bell size={20} /></button>
            <button className="bg-[#238636] hover:bg-[#2ea043] text-white px-4 py-2 rounded-md text-sm font-bold shadow-[0_0_15px_rgba(35,134,54,0.4)] transition-all flex items-center gap-2">
               <Plus size={16} /> New Meeting
            </button>
          </div>
        </header>

        {/* 탭 네비게이션 */}
        <div className="px-8 border-b border-[#30363d]/30 backdrop-blur-md sticky top-0 z-20">
           <div className="flex gap-8">
              <button onClick={() => setActiveTab('meetings')} className={`py-4 text-sm font-bold border-b-2 transition-colors flex items-center gap-2 ${activeTab === 'meetings' ? 'border-[#f78166] text-white' : 'border-transparent text-[#8b949e] hover:text-[#c9d1d9]'}`}>
                <MessageSquare size={16} /> Meetings
              </button>
              <button onClick={() => setActiveTab('members')} className={`py-4 text-sm font-bold border-b-2 transition-colors flex items-center gap-2 ${activeTab === 'members' ? 'border-[#f78166] text-white' : 'border-transparent text-[#8b949e] hover:text-[#c9d1d9]'}`}>
                <User size={16} /> Members
              </button>
              <button onClick={() => setActiveTab('settings')} className={`py-4 text-sm font-bold border-b-2 transition-colors flex items-center gap-2 ${activeTab === 'settings' ? 'border-[#f78166] text-white' : 'border-transparent text-[#8b949e] hover:text-[#c9d1d9]'}`}>
                <Settings size={16} /> Settings
              </button>
           </div>
        </div>

        {/* 콘텐츠 영역 */}
        <div className="flex-1 overflow-y-auto p-8">
           {activeTab === 'meetings' && (
              <div className="max-w-5xl mx-auto space-y-4">
                 
                 {meetings.map((meeting) => (
                    <div key={meeting.id} className="group relative bg-[#161b22]/60 border border-[#30363d] rounded-xl p-6 hover:border-[#58a6ff]/50 transition-all cursor-pointer backdrop-blur-md hover:shadow-[0_0_20px_rgba(0,0,0,0.3)] flex items-start justify-between">
                       
                       {/* Hover Line */}
                       <div className="absolute left-0 top-0 bottom-0 w-1 bg-gradient-to-b from-[#58a6ff] to-[#a371f7] scale-y-0 group-hover:scale-y-100 transition-transform duration-300 origin-top"></div>

                       <div className="flex-1">
                          <div className="flex items-center gap-3 mb-2">
                             <h3 className="text-xl font-bold text-white group-hover:text-[#58a6ff] transition-colors">
                                {meeting.title}
                             </h3>
                             {meeting.status === 'live' && (
                                <span className="bg-[#1f6feb]/20 text-[#58a6ff] text-[10px] font-bold px-2 py-0.5 rounded-full border border-[#1f6feb]/40 flex items-center gap-1 animate-pulse shadow-[0_0_10px_rgba(88,166,255,0.2)]">
                                   <span className="w-1.5 h-1.5 rounded-full bg-[#58a6ff]"></span> LIVE
                                </span>
                             )}
                             {meeting.status === 'closed' && (
                                <span className="text-[#8b949e] text-xs px-2 py-0.5 rounded-full border border-[#30363d] bg-[#161b22]">Closed</span>
                             )}
                          </div>
                          <p className="text-[#8b949e] text-sm mb-4 max-w-2xl">{meeting.desc}</p>
                          
                          <div className="flex items-center gap-4 text-xs text-[#8b949e]">
                             <div className="flex gap-2">
                                {meeting.tags.map((tag, i) => (
                                   <span key={i} className="bg-[#21262d] px-2 py-0.5 rounded border border-[#30363d] text-[#c9d1d9]">{tag}</span>
                                ))}
                             </div>
                             <div className="flex items-center gap-1"><Clock size={14}/> {meeting.lastActive}</div>
                             <div className="flex items-center gap-1"><User size={14}/> {meeting.participants}</div>
                          </div>
                       </div>

                       <div className="flex flex-col items-end gap-3 opacity-0 group-hover:opacity-100 transition-opacity">
                          <button className="p-2 hover:bg-[#30363d] rounded text-[#8b949e] hover:text-white"><MoreHorizontal size={20} /></button>
                          {meeting.status === 'live' && (
                             <button className="bg-[#1f6feb] hover:bg-[#388bfd] text-white px-4 py-1.5 rounded-md text-sm font-bold shadow-lg">Join</button>
                          )}
                       </div>
                    </div>
                 ))}
              </div>
           )}
        </div>
      </main>
    </div>
  );
};

export default TeamPage;