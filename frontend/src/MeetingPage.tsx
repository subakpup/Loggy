import React, { useState } from 'react';
import { ChevronRight, CircleDot, CheckCircle2, Search, Plus, User, Calendar, Clock, GitPullRequest, Play, MoreHorizontal, Layout, FileText, Settings, ArrowLeft, GitBranch, MessageSquare } from 'lucide-react';

// --- 타입 정의 ---
interface Issue {
  id: number;
  title: string;
  author: string;
  status: 'open' | 'closed' | 'merged';
  comments: number;
  branches: number;
  labels: string[];
  timestamp: string;
}

const MeetingPage = () => {
  const [activeTab, setActiveTab] = useState<'issues' | 'graph' | 'settings'>('issues');

  // 더미 데이터: 회의 정보
  const meetingInfo = {
    title: "v1.0 최종 배포 전략 회의",
    team: "Loggy 개발팀",
    status: "LIVE", // or PLANNED, CLOSED
    desc: "메인 서버 배포 시점 확정 및 롤백 시나리오 점검을 위한 긴급 회의입니다.",
    participants: 5,
    duration: "45m",
  };

  // 더미 데이터: 안건(Issue) 목록
  const issues: Issue[] = [
    { 
      id: 12, title: "배포 일정 논의 및 확정", author: "주인님", status: 'open', 
      comments: 15, branches: 3, labels: ["Urgent", "Release"], timestamp: "Updated 5m ago" 
    },
    { 
      id: 11, title: "로그인 API 명세 수정 건", author: "박백엔", status: 'merged', 
      comments: 8, branches: 1, labels: ["Backend", "API"], timestamp: "Merged yesterday" 
    },
    { 
      id: 10, title: "랜딩 페이지 디자인 시안 컨펌", author: "정디자", status: 'closed', 
      comments: 24, branches: 0, labels: ["Design"], timestamp: "Closed 2 days ago" 
    },
    { 
      id: 9, title: "회원가입 약관 문구 검토", author: "최QA", status: 'open', 
      comments: 2, branches: 0, labels: ["Docs"], timestamp: "Opened 3 days ago" 
    },
  ];

  return (
    <div className="flex h-screen bg-[#0d1117] text-[#c9d1d9] font-sans selection:bg-[#58a6ff] selection:text-white overflow-hidden relative">
      
      {/* --- 배경 효과 --- */}
      <div className="absolute top-0 left-0 w-[500px] h-[500px] bg-blue-500/10 rounded-full blur-[120px] pointer-events-none z-0"></div>
      <div className="absolute bottom-0 right-0 w-[500px] h-[500px] bg-purple-500/10 rounded-full blur-[120px] pointer-events-none z-0"></div>

      {/* --- 1. 왼쪽 사이드바 (Nav Rail) --- */}
      <aside className="w-20 flex flex-col items-center py-6 border-r border-[#30363d] bg-[#161b22]/60 backdrop-blur-xl z-20">
         <div className="w-10 h-10 bg-white rounded-full flex items-center justify-center text-[#0d1117] font-bold text-xl mb-6 shadow-[0_0_15px_rgba(255,255,255,0.3)]">L</div>
         <div className="flex-1 space-y-4 w-full px-2">
            <div className="w-full aspect-square rounded-xl bg-[#58a6ff]/20 border border-[#58a6ff]/50 flex items-center justify-center text-[#58a6ff] cursor-pointer shadow-[0_0_10px_rgba(88,166,255,0.3)]">
               <span className="font-bold">L</span>
            </div>
            {/* 다른 팀 아이콘들 */}
            <div className="w-full aspect-square rounded-xl hover:bg-[#30363d]/50 flex items-center justify-center text-[#8b949e] cursor-pointer transition-colors">A</div>
         </div>
      </aside>

      {/* --- 메인 영역 --- */}
      <main className="flex-1 flex flex-col min-w-0 z-10 relative">
        
        {/* 2. 헤더 (Repository Header) */}
        <header className="px-8 py-6 border-b border-[#30363d]/50 bg-[#161b22]/30 backdrop-blur-md">
           <nav className="flex items-center text-sm text-[#8b949e] mb-4">
              <span className="hover:text-white cursor-pointer">{meetingInfo.team}</span>
              <ChevronRight size={16} className="mx-2" />
              <span className="font-bold text-white text-lg flex items-center gap-2">
                 {meetingInfo.title}
                 {meetingInfo.status === 'LIVE' && (
                    <span className="bg-[#1f6feb]/20 text-[#58a6ff] text-[10px] px-2 py-0.5 rounded-full border border-[#1f6feb]/40 flex items-center gap-1 animate-pulse shadow-[0_0_10px_rgba(88,166,255,0.2)]">
                       <span className="w-1.5 h-1.5 rounded-full bg-[#58a6ff]"></span> LIVE
                    </span>
                 )}
              </span>
           </nav>

           {/* 탭 네비게이션 */}
           <div className="flex items-center justify-between">
              <div className="flex gap-1">
                 <button 
                    onClick={() => setActiveTab('issues')}
                    className={`px-4 py-2 rounded-t-lg border-x border-t text-sm font-bold flex items-center gap-2 transition-all
                    ${activeTab === 'issues' ? 'bg-[#0d1117] border-[#30363d] text-white border-b-transparent translate-y-[1px] z-10' : 'border-transparent text-[#8b949e] hover:text-[#c9d1d9] hover:bg-[#30363d]/30'}`}
                 >
                    <CircleDot size={16} /> Issues <span className="bg-[#30363d] text-white text-[10px] px-1.5 rounded-full ml-1">4</span>
                 </button>
                 <button 
                    onClick={() => setActiveTab('graph')}
                    className={`px-4 py-2 rounded-t-lg border-x border-t text-sm font-bold flex items-center gap-2 transition-all
                    ${activeTab === 'graph' ? 'bg-[#0d1117] border-[#30363d] text-white border-b-transparent translate-y-[1px] z-10' : 'border-transparent text-[#8b949e] hover:text-[#c9d1d9] hover:bg-[#30363d]/30'}`}
                 >
                    <GitBranch size={16} /> Git Graph
                 </button>
                 <button 
                    onClick={() => setActiveTab('settings')}
                    className={`px-4 py-2 rounded-t-lg border-x border-t text-sm font-bold flex items-center gap-2 transition-all
                    ${activeTab === 'settings' ? 'bg-[#0d1117] border-[#30363d] text-white border-b-transparent translate-y-[1px] z-10' : 'border-transparent text-[#8b949e] hover:text-[#c9d1d9] hover:bg-[#30363d]/30'}`}
                 >
                    <Settings size={16} /> Settings
                 </button>
              </div>
              
              {/* 액션 버튼 */}
              <div className="flex gap-2">
                 <button className="px-3 py-1.5 bg-[#21262d] border border-[#30363d] text-[#c9d1d9] rounded-md text-sm font-bold hover:bg-[#30363d] transition-colors flex items-center gap-2">
                    <Layout size={16} /> Board View
                 </button>
                 <button className="px-3 py-1.5 bg-[#238636] border border-[#238636] text-white rounded-md text-sm font-bold hover:bg-[#2ea043] transition-colors flex items-center gap-2 shadow-[0_0_15px_rgba(35,134,54,0.4)]">
                    <Plus size={16} /> New Issue
                 </button>
              </div>
           </div>
        </header>

        {/* 3. 콘텐츠 영역 (Repository View) */}
        <div className="flex-1 overflow-y-auto p-8 pt-6">
           <div className="flex flex-col lg:flex-row gap-8">
              
              {/* --- 메인: 이슈 리스트 (Left) --- */}
              <div className="flex-1">
                 {/* 필터 바 */}
                 <div className="bg-[#161b22] border border-[#30363d] rounded-t-md p-3 flex justify-between items-center">
                    <div className="flex items-center gap-4 text-sm">
                       <button className="font-bold text-white flex items-center gap-1"><CircleDot size={16}/> 3 Open</button>
                       <button className="text-[#8b949e] hover:text-[#c9d1d9] flex items-center gap-1"><CheckCircle2 size={16}/> 2 Closed</button>
                    </div>
                    <div className="flex items-center gap-4 text-sm text-[#8b949e]">
                       <span className="cursor-pointer hover:text-[#c9d1d9]">Author</span>
                       <span className="cursor-pointer hover:text-[#c9d1d9]">Label</span>
                       <span className="cursor-pointer hover:text-[#c9d1d9]">Sort</span>
                    </div>
                 </div>

                 {/* 리스트 아이템 */}
                 <div className="border-x border-b border-[#30363d] rounded-b-md bg-[#0d1117] divide-y divide-[#30363d]">
                    {issues.map((issue) => (
                       <div key={issue.id} className="p-4 hover:bg-[#161b22]/50 transition-colors group cursor-pointer flex gap-3">
                          <div className="pt-1">
                             {issue.status === 'open' ? (
                                <CircleDot size={16} className="text-[#3fb950]" />
                             ) : issue.status === 'merged' ? (
                                <GitPullRequest size={16} className="text-[#a371f7]" />
                             ) : (
                                <CheckCircle2 size={16} className="text-[#8b949e]" />
                             )}
                          </div>
                          <div className="flex-1 min-w-0">
                             <div className="flex items-center gap-2 mb-1">
                                <h3 className="text-base font-bold text-[#c9d1d9] group-hover:text-[#58a6ff] transition-colors truncate">
                                   {issue.title}
                                </h3>
                                {issue.labels.map(label => (
                                   <span key={label} className="px-2 py-0.5 rounded-full bg-[#1f6feb]/10 text-[#58a6ff] text-xs border border-[#1f6feb]/30 font-medium">
                                      {label}
                                   </span>
                                ))}
                             </div>
                             <div className="text-xs text-[#8b949e] flex items-center gap-1">
                                <span>#{issue.id} opened {issue.timestamp} by {issue.author}</span>
                                {issue.comments > 0 && (
                                   <span className="flex items-center gap-1 ml-3 hover:text-[#58a6ff]">
                                      <MessageSquare size={12} /> {issue.comments}
                                   </span>
                                )}
                                {issue.branches > 0 && (
                                   <span className="flex items-center gap-1 ml-2 hover:text-[#58a6ff]">
                                      <GitBranch size={12} /> {issue.branches}
                                   </span>
                                )}
                             </div>
                          </div>
                       </div>
                    ))}
                 </div>
              </div>

              {/* --- 사이드: 회의 정보 (Right) --- */}
              <aside className="w-full lg:w-80 space-y-6">
                 
                 {/* About 섹션 */}
                 <div className="space-y-4">
                    <h3 className="font-bold text-[#c9d1d9]">About</h3>
                    <p className="text-sm text-[#8b949e] leading-relaxed">
                       {meetingInfo.desc}
                    </p>
                    <div className="flex flex-wrap gap-2 text-xs font-bold">
                       <span className="bg-[#21262d] px-2 py-1 rounded-full text-[#c9d1d9] border border-[#30363d]">release</span>
                       <span className="bg-[#21262d] px-2 py-1 rounded-full text-[#c9d1d9] border border-[#30363d]">planning</span>
                    </div>
                 </div>

                 <div className="border-t border-[#30363d] my-4"></div>

                 {/* 참여자 섹션 */}
                 <div>
                    <h3 className="font-bold text-[#c9d1d9] mb-3 flex items-center justify-between">
                       Participants <span className="bg-[#30363d] text-[#8b949e] text-xs px-2 py-0.5 rounded-full">{meetingInfo.participants}</span>
                    </h3>
                    <div className="flex flex-wrap gap-2">
                       {[1,2,3,4,5].map(i => (
                          <div key={i} className="w-8 h-8 rounded-full bg-[#21262d] border border-[#30363d] hover:border-[#58a6ff] cursor-pointer transition-colors" title={`User ${i}`}></div>
                       ))}
                       <button className="w-8 h-8 rounded-full border border-dashed border-[#8b949e] flex items-center justify-center text-[#8b949e] hover:text-white hover:border-white">
                          <Plus size={14} />
                       </button>
                    </div>
                 </div>

                 <div className="border-t border-[#30363d] my-4"></div>

                 {/* Join Button */}
                 {meetingInfo.status === 'LIVE' && (
                    <button className="w-full py-3 bg-[#1f6feb] text-white rounded-md font-bold shadow-[0_0_15px_rgba(31,111,235,0.4)] hover:bg-[#388bfd] transition-colors flex items-center justify-center gap-2 animate-pulse">
                       <Play size={18} fill="currentColor" /> Enter Meeting Room
                    </button>
                 )}

              </aside>

           </div>
        </div>
      </main>
    </div>
  );
};

export default MeetingPage;