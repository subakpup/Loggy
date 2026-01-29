import React, { useState } from 'react';
import { Search, Filter, Calendar, User, Tag, ChevronDown, FileText, ArrowRight, Clock, CheckCircle2 } from 'lucide-react';

// --- 타입 정의 ---
interface SearchResult {
  id: number;
  type: 'DECISION' | 'ISSUE' | 'MEETING';
  title: string;
  preview: string;
  team: string;
  date: string;
  author: string;
  tags: string[];
  matchRate: number; // 검색 일치도 (%)
}

const SearchPage = () => {
  const [query, setQuery] = useState("");
  const [selectedFilter, setSelectedFilter] = useState("All");

  // 더미 데이터: 검색 결과
  const results: SearchResult[] = [
    {
      id: 1, type: 'DECISION', title: "v1.0 정기 배포 일정 확정",
      preview: "금주 배포는 목요일 23시에 진행하며, 장애 발생 시 10분 내 롤백을 원칙으로 한다...",
      team: "Loggy 개발팀", date: "2026-01-29", author: "Loggy AI", tags: ["Release", "Urgent"], matchRate: 98
    },
    {
      id: 2, type: 'ISSUE', title: "로그인 API 타임아웃 이슈",
      preview: "소셜 로그인 시 간헐적으로 504 Gateway Timeout이 발생하는 문제에 대한 논의...",
      team: "백엔드 파트", date: "2026-01-25", author: "박백엔", tags: ["Bug", "API"], matchRate: 85
    },
    {
      id: 3, type: 'MEETING', title: "1월 4주차 주간 회의",
      preview: "이번 주 스프린트 목표 설정 및 지난 주 회고 진행...",
      team: "Loggy 개발팀", date: "2026-01-22", author: "주인님", tags: ["Weekly"], matchRate: 60
    },
  ];

  return (
    <div className="flex h-screen bg-[#0d1117] text-[#c9d1d9] font-sans selection:bg-[#58a6ff] selection:text-white overflow-hidden relative">
      
      {/* 배경 효과 */}
      <div className="absolute top-0 left-1/2 -translate-x-1/2 w-[800px] h-[600px] bg-blue-500/5 rounded-full blur-[120px] pointer-events-none z-0"></div>

      {/* 1. 사이드바 (Nav Rail - Compact) */}
      <aside className="w-20 flex flex-col items-center py-6 border-r border-[#30363d] bg-[#161b22]/60 backdrop-blur-xl z-20">
         <div className="w-10 h-10 bg-white rounded-full flex items-center justify-center text-[#0d1117] font-bold text-xl mb-6 shadow-[0_0_15px_rgba(255,255,255,0.3)]">L</div>
         <div className="flex-1 w-full px-2 space-y-4">
            <div className="w-full aspect-square rounded-xl hover:bg-[#30363d]/50 flex items-center justify-center text-[#8b949e] cursor-pointer transition-colors">
               <ArrowRight size={20} className="rotate-180"/> {/* Back Icon Placeholder */}
            </div>
         </div>
      </aside>

      {/* 2. 메인 컨텐츠 */}
      <main className="flex-1 flex flex-col min-w-0 z-10 relative overflow-y-auto">
         
         <div className="max-w-4xl mx-auto w-full p-8 pt-12">
            
            {/* 검색 헤더 */}
            <div className="text-center mb-10">
               <h1 className="text-3xl font-bold text-white mb-2">Find your decisions</h1>
               <p className="text-[#8b949e]">Search across teams, meetings, and decision records.</p>
            </div>

            {/* 검색창 */}
            <div className="relative mb-8 group">
               <div className="absolute inset-0 bg-gradient-to-r from-[#58a6ff] to-[#a371f7] rounded-xl blur opacity-20 group-hover:opacity-40 transition-opacity"></div>
               <div className="relative bg-[#161b22] border border-[#30363d] rounded-xl flex items-center p-4 shadow-2xl">
                  <Search size={24} className="text-[#8b949e] mr-4" />
                  <input 
                     type="text" 
                     value={query}
                     onChange={(e) => setQuery(e.target.value)}
                     placeholder="Search for keywords like 'deploy', 'login bug', or 'api'..." 
                     className="flex-1 bg-transparent text-lg text-white placeholder-[#8b949e] focus:outline-none"
                     autoFocus
                  />
                  <div className="h-8 w-px bg-[#30363d] mx-4"></div>
                  <button className="flex items-center gap-2 text-[#8b949e] hover:text-white font-medium">
                     Filters <ChevronDown size={16} />
                  </button>
               </div>
            </div>

            {/* 필터 탭 */}
            <div className="flex gap-2 mb-6 overflow-x-auto pb-2">
               {['All', 'Decisions', 'Issues', 'Meetings', 'Files'].map(filter => (
                  <button 
                     key={filter}
                     onClick={() => setSelectedFilter(filter)}
                     className={`px-4 py-2 rounded-full text-sm font-bold border transition-all
                     ${selectedFilter === filter 
                        ? 'bg-[#58a6ff]/10 border-[#58a6ff] text-[#58a6ff]' 
                        : 'bg-[#0d1117] border-[#30363d] text-[#8b949e] hover:border-[#8b949e]'}`}
                  >
                     {filter}
                  </button>
               ))}
            </div>

            {/* 검색 결과 리스트 */}
            <div className="space-y-4">
               {results.map((item) => (
                  <div key={item.id} className="group bg-[#0d1117]/50 border border-[#30363d] rounded-xl p-5 hover:border-[#58a6ff]/50 hover:bg-[#161b22]/80 transition-all cursor-pointer relative overflow-hidden">
                     
                     {/* 왼쪽 컬러 바 (타입별 색상) */}
                     <div className={`absolute left-0 top-0 bottom-0 w-1 
                        ${item.type === 'DECISION' ? 'bg-[#3fb950]' : item.type === 'ISSUE' ? 'bg-[#f78166]' : 'bg-[#a371f7]'}`}>
                     </div>

                     <div className="flex justify-between items-start mb-2 pl-3">
                        <div className="flex items-center gap-2">
                           <span className={`text-[10px] font-bold px-2 py-0.5 rounded border 
                              ${item.type === 'DECISION' ? 'bg-[#3fb950]/10 text-[#3fb950] border-[#3fb950]/30' : 
                                item.type === 'ISSUE' ? 'bg-[#f78166]/10 text-[#f78166] border-[#f78166]/30' : 
                                'bg-[#a371f7]/10 text-[#a371f7] border-[#a371f7]/30'}`}>
                              {item.type}
                           </span>
                           <span className="text-xs text-[#8b949e] flex items-center gap-1">
                              in <span className="text-[#c9d1d9] font-medium">{item.team}</span>
                           </span>
                        </div>
                        <div className="flex items-center gap-2 text-xs text-[#8b949e]">
                           <span className="flex items-center gap-1"><User size={12}/> {item.author}</span>
                           <span>•</span>
                           <span className="flex items-center gap-1"><Calendar size={12}/> {item.date}</span>
                        </div>
                     </div>

                     <h3 className="text-lg font-bold text-[#58a6ff] group-hover:underline mb-2 pl-3">
                        {item.title}
                     </h3>
                     <p className="text-sm text-[#c9d1d9] mb-4 pl-3 line-clamp-2 leading-relaxed">
                        {item.preview}
                     </p>

                     <div className="flex items-center justify-between pl-3 border-t border-[#30363d]/50 pt-3 mt-3">
                        <div className="flex gap-2">
                           {item.tags.map(tag => (
                              <span key={tag} className="text-xs bg-[#21262d] text-[#8b949e] px-2 py-1 rounded border border-[#30363d]">
                                 #{tag}
                              </span>
                           ))}
                        </div>
                        <div className="text-xs text-[#8b949e] font-mono flex items-center gap-1">
                           Match: <span className="text-[#3fb950]">{item.matchRate}%</span>
                        </div>
                     </div>
                  </div>
               ))}
            </div>

            {/* Pagination / More */}
            <div className="mt-8 text-center">
               <button className="px-6 py-2 bg-[#21262d] border border-[#30363d] text-[#c9d1d9] rounded-md text-sm font-bold hover:bg-[#30363d] transition-colors">
                  Load more results
               </button>
            </div>

         </div>
      </main>

    </div>
  );
};

export default SearchPage;