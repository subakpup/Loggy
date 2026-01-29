import React, { useState, useRef, useEffect } from 'react';
import { ChevronRight, Plus, Search, Send, Settings, Circle, User, GitBranch, ArrowLeft, MoreHorizontal, Tag, CheckSquare, HelpCircle, Info, MessageSquare, History, PenTool, Hash, Monitor } from 'lucide-react';

// 타입 정의
type CommitType = 'NONE' | 'INFO' | 'OPINION' | 'QUESTION' | 'TODO';

interface Message {
  id: number;
  user: string;
  avatarColor: string;
  content: string;
  timestamp: string;
  type: CommitType;
}

interface CommitLog {
  id: number;
  type: CommitType;
  message: string;
  author: string;
  hash: string; // Git 커밋 해시 느낌 (a1b2c3d)
  timestamp: string;
}

interface Team {
  id: number;
  name: string;
  role: 'Leader' | 'Member';
  isActive: boolean;
}

const BranchPage = () => {
  const [messageInput, setMessageInput] = useState("");
  const [selectedTag, setSelectedTag] = useState<CommitType>('NONE');
  const messagesEndRef = useRef<HTMLDivElement>(null);

  // 왼쪽 사이드바 데이터
  const teams: Team[] = [
    { id: 1, name: "Loggy 개발팀", role: "Leader", isActive: true },
    { id: 2, name: "알고리즘 스터디", role: "Member", isActive: false },
  ];

  // 더미 데이터: 브랜치 내 채팅 메시지
  const [messages, setMessages] = useState<Message[]>([
    { id: 1, user: "System", avatarColor: "bg-[#30363d]", content: "Branch 'deploy_thursday' created by 최QA", timestamp: "14:15", type: 'NONE' },
    { id: 2, user: "최QA", avatarColor: "bg-[#8b949e]", content: "목요일 배포가 안전한 이유는 금요일 하루종일 대응이 가능하기 때문입니다.", timestamp: "14:16", type: 'OPINION' },
    { id: 3, user: "박백엔", avatarColor: "bg-[#d29922]", content: "동의합니다. 하지만 목요일 트래픽이 가장 높은 날이라 리스크가 있습니다.", timestamp: "14:18", type: 'INFO' },
    { id: 4, user: "주인님", avatarColor: "bg-[#58a6ff]", content: "그럼 트래픽이 빠지는 밤 11시에 배포하는 건 어때요?", timestamp: "14:20", type: 'QUESTION' },
    { id: 5, user: "최QA", avatarColor: "bg-[#8b949e]", content: "좋습니다. 밤 11시 배포 후 1시간 모니터링 진행하죠.", timestamp: "14:21", type: 'OPINION' },
    { id: 6, user: "주인님", avatarColor: "bg-[#58a6ff]", content: "배포 시나리오 문서 업데이트해두겠습니다.", timestamp: "14:22", type: 'TODO' },
  ]);

  // 더미 데이터: 커밋 로그 (오른쪽 사이드바용) -> 메시지 중 타입이 있는 것들만 추출된 형태
  const commitLogs: CommitLog[] = [
    { id: 2, type: 'OPINION', message: "목요일 배포: 금요일 대응 가능 확보", author: "최QA", hash: "7f1a2b", timestamp: "14:16" },
    { id: 3, type: 'INFO', message: "목요일 트래픽 최고조 리스크 존재", author: "박백엔", hash: "8c2d3e", timestamp: "14:18" },
    { id: 4, type: 'QUESTION', message: "심야(23시) 배포 가능 여부?", author: "주인님", hash: "9d3e4f", timestamp: "14:20" },
    { id: 5, type: 'OPINION', message: "23시 배포 및 1시간 모니터링 확정", author: "최QA", hash: "0e4f5a", timestamp: "14:21" },
    { id: 6, type: 'TODO', message: "배포 시나리오 문서 현행화", author: "주인님", hash: "1f5a6b", timestamp: "14:22" },
  ];

  const scrollToBottom = () => {
    messagesEndRef.current?.scrollIntoView({ behavior: "smooth" });
  };

  useEffect(() => {
    scrollToBottom();
  }, [messages]);

  const handleSendMessage = (e: React.FormEvent) => {
    e.preventDefault();
    if (!messageInput.trim()) return;
    
    const newMessage: Message = {
      id: Date.now(),
      user: "주인님",
      avatarColor: "bg-[#58a6ff]",
      content: messageInput,
      timestamp: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
      type: selectedTag
    };
    
    setMessages([...messages, newMessage]);
    setMessageInput("");
    setSelectedTag('NONE');
  };

  const getTagStyle = (type: CommitType) => {
    switch (type) {
      case 'INFO': return { bg: 'bg-[rgba(56,139,253,0.15)]', border: 'border-[#58a6ff]', text: 'text-[#58a6ff]', icon: <Info size={14} /> };
      case 'OPINION': return { bg: 'bg-[rgba(63,185,80,0.15)]', border: 'border-[#3fb950]', text: 'text-[#3fb950]', icon: <MessageSquare size={14} /> };
      case 'QUESTION': return { bg: 'bg-[rgba(210,153,34,0.15)]', border: 'border-[#d29922]', text: 'text-[#d29922]', icon: <HelpCircle size={14} /> };
      case 'TODO': return { bg: 'bg-[rgba(247,129,102,0.15)]', border: 'border-[#f78166]', text: 'text-[#f78166]', icon: <CheckSquare size={14} /> };
      default: return { bg: '', border: '', text: '', icon: null };
    }
  };

  return (
    <div className="flex h-screen bg-[#0d1117] text-[#c9d1d9] font-sans selection:bg-[#58a6ff] selection:text-white">
      
      {/* 1. 왼쪽 사이드바 (고정) */}
      <aside className="w-72 flex flex-col border-r border-[#30363d] bg-[#0d1117] hidden lg:flex">
         <div className="flex-1 flex flex-col border-b border-[#30363d] overflow-hidden">
          <div className="p-4 flex justify-between items-center border-b border-[#30363d] bg-[#161b22]">
            <span className="font-bold text-sm text-[#c9d1d9]">My Teams</span>
            <button className="text-[#c9d1d9] hover:text-[#58a6ff]"><Plus size={16} /></button>
          </div>
          <div className="flex-1 overflow-y-auto p-2 space-y-1">
            {teams.map((team) => (
              <div key={team.id} className={`flex items-center gap-3 p-2 rounded-md cursor-pointer transition-colors ${team.isActive ? 'bg-[#161b22] border border-[#8b949e]' : 'hover:bg-[#161b22] border border-transparent'}`}>
                <div className="w-8 h-8 rounded bg-[#21262d] border border-[#30363d] flex items-center justify-center text-xs font-bold text-[#c9d1d9]">
                  {team.name.substring(0, 1)}
                </div>
                <div className="flex-1 min-w-0">
                  <div className={`text-sm font-medium truncate ${team.isActive ? 'text-[#c9d1d9]' : 'text-[#8b949e]'}`}>{team.name}</div>
                  {team.isActive && <div className="text-[10px] text-[#3fb950] flex items-center gap-1"><Circle size={6} fill="currentColor" /> Active Meeting</div>}
                </div>
              </div>
            ))}
          </div>
        </div>
        <div className="flex-1 flex flex-col p-4">
           <span className="font-bold text-sm text-[#c9d1d9] mb-4">Friends</span>
        </div>
      </aside>

      {/* 메인 영역 */}
      <main className="flex-1 flex flex-col min-w-0">
        
        {/* 2. 헤더 */}
        <header className="h-14 border-b border-[#30363d] bg-[#0d1117] flex items-center justify-between px-4 sticky top-0 z-10">
          <nav className="flex items-center text-sm text-[#8b949e] overflow-hidden whitespace-nowrap">
            <span className="hover:text-[#58a6ff] cursor-pointer hidden xl:inline">Loggy 개발팀</span>
            <ChevronRight size={16} className="mx-2 hidden xl:block" />
            <span className="hover:text-[#58a6ff] cursor-pointer hidden md:inline">v1.0 배포 회의</span>
            <ChevronRight size={16} className="mx-2 hidden md:block" />
            <span className="hover:text-[#58a6ff] cursor-pointer flex items-center gap-1">
               <span className="w-2 h-2 rounded-full bg-[#3fb950]"></span> #12 배포
            </span>
            <ChevronRight size={16} className="mx-2" />
            <span className="font-semibold text-[#c9d1d9] flex items-center gap-2 px-2 py-1 rounded bg-[#161b22] border border-[#30363d]">
              <GitBranch size={14} className="text-[#a371f7]" />
              deploy_thursday
            </span>
          </nav>
          
          <div className="flex items-center gap-2">
             <button className="text-[#c9d1d9] bg-[#21262d] border border-[#30363d] hover:bg-[#30363d] px-3 py-1.5 rounded-md text-xs font-medium flex items-center gap-2 transition-colors">
                <PenTool size={14} /> Whiteboard
             </button>
             <div className="w-px h-4 bg-[#30363d] mx-1"></div>
             <button className="text-[#8b949e] hover:text-[#c9d1d9]"><Settings size={18} /></button>
          </div>
        </header>

        {/* 3. 콘텐츠 컨테이너 */}
        <div className="flex-1 flex overflow-hidden">
          
          {/* 중앙: 브랜치 채팅 영역 */}
          <section className="flex-1 flex flex-col bg-[#0d1117] relative">
            <div className="flex-1 overflow-y-auto p-4 space-y-4">
              
              {/* 브랜치 정보 헤더 */}
              <div className="flex items-center gap-3 p-3 rounded-md bg-[rgba(163,113,247,0.1)] border border-[rgba(163,113,247,0.4)] mb-4">
                 <GitBranch size={20} className="text-[#a371f7]" />
                 <div>
                    <h2 className="text-sm font-bold text-[#c9d1d9]">Branch: deploy_thursday</h2>
                    <p className="text-xs text-[#a371f7]">목요일 배포안에 대한 구체적인 실행 계획 논의</p>
                 </div>
              </div>

              {/* 메시지 리스트 */}
              {messages.map((msg) => {
                const isCommit = msg.type !== 'NONE';
                const style = getTagStyle(msg.type);
                return (
                  <div key={msg.id} className={`flex gap-3 ${msg.user === 'System' ? 'justify-center' : ''}`}>
                    {msg.user !== 'System' && (
                      <div className={`w-8 h-8 rounded-full ${msg.avatarColor} flex-shrink-0 flex items-center justify-center text-white text-xs font-bold mt-1`}>
                        {msg.user.substring(0,1)}
                      </div>
                    )}
                    {msg.user === 'System' ? (
                       <div className="bg-[#161b22] text-[#8b949e] text-xs px-3 py-1 rounded-full border border-[#30363d] mb-2">{msg.content}</div>
                    ) : (
                      <div className="flex flex-col max-w-[85%]">
                        <div className="flex items-baseline gap-2 mb-1">
                          <span className="text-sm font-bold text-[#c9d1d9]">{msg.user}</span>
                          <span className="text-xs text-[#8b949e]">{msg.timestamp}</span>
                        </div>
                        {isCommit ? (
                          <div className={`rounded-md border ${style.border} bg-[#0d1117] overflow-hidden shadow-sm`}>
                             <div className={`flex items-center gap-2 px-3 py-1.5 text-xs font-bold ${style.bg} ${style.text} border-b ${style.border}`}>
                                {style.icon} {msg.type}
                             </div>
                             <div className="px-3 py-2 text-sm text-[#c9d1d9]">{msg.content}</div>
                          </div>
                        ) : (
                          <div className="text-sm text-[#c9d1d9] leading-relaxed break-words">{msg.content}</div>
                        )}
                      </div>
                    )}
                  </div>
                );
              })}
              <div ref={messagesEndRef} />
            </div>

            {/* 입력창 */}
            <div className="p-4 border-t border-[#30363d] bg-[#0d1117]">
              <div className="flex gap-2 mb-2 overflow-x-auto pb-1">
                 {(['NONE', 'INFO', 'OPINION', 'QUESTION', 'TODO'] as CommitType[]).map(type => {
                     const style = getTagStyle(type);
                     const isSelected = selectedTag === type;
                     return (
                        <button 
                           key={type}
                           onClick={() => setSelectedTag(type)}
                           className={`px-3 py-1 rounded-full text-xs font-bold border transition-all flex items-center gap-1
                             ${type === 'NONE' 
                               ? (isSelected ? 'bg-[#c9d1d9] text-[#0d1117] border-[#c9d1d9]' : 'bg-[#161b22] text-[#8b949e] border-[#30363d]') 
                               : (isSelected ? `${style.bg} ${style.border} ${style.text} ring-1 ring-offset-1 ring-offset-[#0d1117]` : `bg-[#161b22] text-[#8b949e] border-[#30363d]`)
                             }`}
                        >
                           {type === 'NONE' ? 'Chat' : type}
                        </button>
                     );
                 })}
              </div>
              <form onSubmit={handleSendMessage} className="relative">
                <input 
                  type="text" 
                  value={messageInput}
                  onChange={(e) => setMessageInput(e.target.value)}
                  placeholder={`Message to deploy_thursday...`} 
                  className={`w-full bg-[#161b22] border rounded-md py-3 pl-4 pr-12 text-sm text-[#c9d1d9] focus:outline-none transition-all placeholder-[#8b949e]
                    ${selectedTag !== 'NONE' ? `border-${getTagStyle(selectedTag).text.split('-')[1]} focus:ring-1` : 'border-[#30363d] focus:border-[#58a6ff] focus:ring-[#58a6ff]'}`}
                />
                <button type="submit" className="absolute right-2 top-1/2 transform -translate-y-1/2 text-[#8b949e] hover:text-[#58a6ff] p-1">
                  <Send size={18} />
                </button>
              </form>
            </div>
          </section>

          {/* 🔴 오른쪽 사이드바: 커밋 히스토리 (Commit History) */}
          <aside className="w-80 border-l border-[#30363d] bg-[#0d1117] flex flex-col hidden md:flex">
            <div className="p-3 border-b border-[#30363d] flex justify-between items-center bg-[#161b22]">
              <button className="text-[#8b949e] hover:text-[#c9d1d9] flex items-center gap-1 text-xs px-2 py-1 rounded hover:bg-[#21262d]">
                 <ArrowLeft size={12} /> Issue #12
              </button>
              <span className="text-xs font-bold text-[#c9d1d9] flex items-center gap-2">
                <History size={14} /> COMMITS
              </span>
            </div>

            <div className="flex-1 overflow-y-auto p-4 relative">
              
              {/* 타임라인 수직선 */}
              <div className="absolute left-[29px] top-6 bottom-0 w-px bg-[#30363d]"></div>

              {/* 커밋 로그 아이템 */}
              {commitLogs.map((log) => {
                 const style = getTagStyle(log.type);
                 return (
                    <div key={log.id} className="relative pl-8 mb-6 group cursor-pointer">
                       {/* 타임라인 점 */}
                       <div className={`absolute left-0 top-1 w-3 h-3 rounded-full border-2 border-[#0d1117] z-10 ${style.bg.replace('bg-', 'bg-opacity-100 bg-')}`}></div>
                       
                       <div className="flex items-center gap-2 mb-1">
                          <span className={`text-[10px] font-bold px-1.5 rounded border ${style.border} ${style.text} ${style.bg}`}>
                             {log.type}
                          </span>
                          <span className="text-xs text-[#8b949e] font-mono">{log.hash}</span>
                       </div>
                       
                       <div className="text-sm text-[#c9d1d9] font-medium leading-tight group-hover:text-[#58a6ff] transition-colors mb-1">
                          {log.message}
                       </div>
                       
                       <div className="text-[11px] text-[#8b949e] flex items-center gap-2">
                          <span className="font-bold">{log.author}</span>
                          <span>• {log.timestamp}</span>
                       </div>
                    </div>
                 )
              })}
              
              <div className="relative pl-8 pt-2">
                 <div className="absolute left-[3px] top-3 w-1.5 h-1.5 rounded-full bg-[#30363d]"></div>
                 <span className="text-xs text-[#8b949e] italic">Branch created</span>
              </div>

            </div>
          </aside>

        </div>
      </main>
    </div>
  );
};

export default BranchPage;