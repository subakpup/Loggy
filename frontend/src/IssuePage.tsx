import React, { useState, useRef, useEffect } from 'react';
import { ChevronRight, Plus, Search, Send, Settings, Circle, User, GitBranch, ArrowLeft, MoreHorizontal, Info, MessageSquare, HelpCircle, CheckSquare, GitPullRequest, LayoutGrid, Menu, PenTool, Eraser, Square, Type, MousePointer2, Minimize2, X } from 'lucide-react';

// --- 타입 정의 ---
type CommitType = 'NONE' | 'INFO' | 'OPINION' | 'QUESTION' | 'TODO';

interface Message {
  id: number; user: string; avatarColor: string; content: string; timestamp: string; type: CommitType;
}
interface Branch {
  id: number; name: string; desc: string; author: string; lastUpdate: string;
}

const IssuePage = () => {
  // 상태 관리
  const [messageInput, setMessageInput] = useState(""); 
  const [branchInput, setBranchInput] = useState("");   
  const [selectedTag, setSelectedTag] = useState<CommitType>('NONE');
  const [selectedBranchTag, setSelectedBranchTag] = useState<CommitType>('NONE');
  const [selectedBranchIds, setSelectedBranchIds] = useState<number[]>([]);
  const [sidebarMode, setSidebarMode] = useState<'LIST' | 'CHAT'>('LIST');
  const [activeBranch, setActiveBranch] = useState<Branch | null>(null);
  const [isWhiteboardOpen, setIsWhiteboardOpen] = useState(false);

  // Ref (any 타입으로 에러 방지)
  const messagesEndRef = useRef<any>(null);
  const branchMessagesEndRef = useRef<any>(null);

  // 더미 데이터
  const [messages, setMessages] = useState<Message[]>([
    { id: 1, user: "System", avatarColor: "bg-[#30363d]", content: "안건 #12 '배포 일정 논의'가 시작되었습니다.", timestamp: "14:05", type: 'NONE' },
    { id: 2, user: "박백엔", avatarColor: "bg-[#d29922]", content: "이번 배포는 금요일 오후가 좋을 것 같습니다.", timestamp: "14:06", type: 'OPINION' },
    { id: 3, user: "이프론트", avatarColor: "bg-[#db6d28]", content: "금요일은 롤백 대응이 힘들지 않을까요? 관련해서 브랜치 파서 얘기하죠.", timestamp: "14:07", type: 'QUESTION' },
  ]);
  const [branchMessages, setBranchMessages] = useState<Message[]>([
    { id: 101, user: "System", avatarColor: "bg-[#30363d]", content: "Branch created by 최QA", timestamp: "14:15", type: 'NONE' },
    { id: 102, user: "최QA", avatarColor: "bg-[#8b949e]", content: "여기서 목요일 배포에 대한 구체적인 시나리오를 짜봅시다.", timestamp: "14:16", type: 'INFO' },
  ]);
  const branches: Branch[] = [
    { id: 1, name: "deploy_thursday", desc: "목요일 배포안", author: "최QA", lastUpdate: "Just now" },
    { id: 2, name: "deploy_friday", desc: "금요일 배포안", author: "박백엔", lastUpdate: "5m ago" },
    { id: 3, name: "deploy_weekend", desc: "주말 새벽 배포안", author: "이프론트", lastUpdate: "1h ago" },
  ];

  // 핸들러
  const scrollToBottom = (ref: any) => ref.current?.scrollIntoView({ behavior: "smooth" });
  useEffect(() => { scrollToBottom(messagesEndRef); }, [messages]);
  useEffect(() => { scrollToBottom(branchMessagesEndRef); }, [branchMessages]);

  const handleMainSend = (e: React.FormEvent) => {
    e.preventDefault();
    if (!messageInput.trim()) return;
    setMessages([...messages, { id: Date.now(), user: "주인님", avatarColor: "bg-[#58a6ff]", content: messageInput, timestamp: "Now", type: selectedTag }]);
    setMessageInput(""); setSelectedTag('NONE');
  };
  const handleBranchSend = (e: React.FormEvent) => {
    e.preventDefault();
    if (!branchInput.trim()) return;
    setBranchMessages([...branchMessages, { id: Date.now(), user: "주인님", avatarColor: "bg-[#58a6ff]", content: branchInput, timestamp: "Now", type: selectedBranchTag }]);
    setBranchInput(""); setSelectedBranchTag('NONE');
  };
  const openBranchChat = (branch: Branch) => { setActiveBranch(branch); setSidebarMode('CHAT'); };
  const backToBranchList = () => { setSidebarMode('LIST'); setActiveBranch(null); };
  const toggleBranchSelection = (id: number) => {
    if (selectedBranchIds.includes(id)) setSelectedBranchIds(selectedBranchIds.filter(bid => bid !== id));
    else setSelectedBranchIds([...selectedBranchIds, id]);
  };

  // 태그 토글 함수 (Toggle Logic)
  const toggleMainTag = (type: CommitType) => {
    setSelectedTag(prev => prev === type ? 'NONE' : type);
  };
  const toggleBranchTag = (type: CommitType) => {
    setSelectedBranchTag(prev => prev === type ? 'NONE' : type);
  };

  const getTagStyle = (type: CommitType) => {
    switch (type) {
      case 'INFO': return { bg: 'bg-[#1f6feb]/20', border: 'border-[#58a6ff]', text: 'text-[#58a6ff]', icon: <Info size={14} /> };
      case 'OPINION': return { bg: 'bg-[#238636]/20', border: 'border-[#3fb950]', text: 'text-[#3fb950]', icon: <MessageSquare size={14} /> };
      case 'QUESTION': return { bg: 'bg-[#d29922]/20', border: 'border-[#d29922]', text: 'text-[#d29922]', icon: <HelpCircle size={14} /> };
      case 'TODO': return { bg: 'bg-[#bd561d]/20', border: 'border-[#f78166]', text: 'text-[#f78166]', icon: <CheckSquare size={14} /> };
      default: return { bg: '', border: '', text: '', icon: null };
    }
  };

  return (
    <div className="flex h-screen bg-[#0d1117] text-[#c9d1d9] font-sans selection:bg-[#58a6ff] selection:text-white overflow-hidden relative">
       {/* 배경 효과 */}
       <div className="absolute top-0 left-0 w-[500px] h-[500px] bg-blue-500/10 rounded-full blur-[120px] pointer-events-none z-0"></div>
       <div className="absolute bottom-0 right-0 w-[500px] h-[500px] bg-purple-500/10 rounded-full blur-[120px] pointer-events-none z-0"></div>

      {/* 1. 사이드바 (Nav Rail) */}
      <aside className="w-20 flex flex-col items-center py-6 border-r border-[#30363d] bg-[#161b22]/60 backdrop-blur-xl z-20">
         <div className="w-10 h-10 bg-white rounded-full flex items-center justify-center text-[#0d1117] font-bold text-xl mb-6 shadow-[0_0_15px_rgba(255,255,255,0.3)]">L</div>
         <div className="flex-1 space-y-4 w-full px-2">
            <div className="w-full aspect-square rounded-xl bg-[#58a6ff]/20 border border-[#58a6ff]/50 flex items-center justify-center text-[#58a6ff] cursor-pointer shadow-[0_0_10px_rgba(88,166,255,0.3)]">
               <span className="font-bold">L</span>
            </div>
            <div className="w-full aspect-square rounded-xl hover:bg-[#30363d]/50 flex items-center justify-center text-[#8b949e] cursor-pointer transition-colors">A</div>
            <div className="w-full aspect-square rounded-xl hover:bg-[#30363d]/50 flex items-center justify-center text-[#8b949e] cursor-pointer transition-colors">B</div>
         </div>
         <div className="w-10 h-10 rounded-full bg-gradient-to-br from-[#58a6ff] to-[#a371f7] p-[1px] mt-auto">
            <div className="w-full h-full rounded-full bg-[#0d1117] flex items-center justify-center text-xs text-white font-bold">JS</div>
         </div>
      </aside>

      {/* 2. 메인 이슈 컨텍스트 (Left Pane) */}
      <section className="flex-1 flex flex-col border-r border-[#30363d]/50 bg-[#0d1117]/40 backdrop-blur-sm z-10 relative">
         
         {/* 헤더 */}
         <header className="h-16 border-b border-[#30363d]/50 flex items-center justify-between px-6 bg-[#161b22]/30 backdrop-blur-md">
            <div className="flex items-center gap-3">
               <div className="flex flex-col">
                  <span className="text-xs text-[#8b949e] flex items-center gap-1">Loggy 개발팀 <ChevronRight size={10}/> v1.0 배포 회의</span>
                  <div className="flex items-center gap-2">
                     <span className="text-[#3fb950] font-bold text-lg flex items-center gap-2">
                        <Circle size={10} fill="currentColor" className="animate-pulse" /> #12 배포 일정 논의
                     </span>
                  </div>
               </div>
            </div>
            <div className="flex items-center gap-4">
               <div className="flex -space-x-2">
                  {[1,2,3].map(i => <div key={i} className="w-8 h-8 rounded-full border-2 border-[#161b22] bg-[#30363d]"></div>)}
               </div>
               <Settings size={20} className="text-[#8b949e] hover:text-white cursor-pointer" />
            </div>
         </header>

         {/* 채팅 영역 */}
         <div className="flex-1 overflow-y-auto p-6 space-y-6 scrollbar-thin scrollbar-thumb-[#30363d] scrollbar-track-transparent">
            {/* 안건 정보 카드 */}
            <div className="p-5 rounded-xl bg-gradient-to-br from-[#161b22]/80 to-[#0d1117]/80 border border-[#30363d] shadow-lg backdrop-blur-md">
               <h2 className="text-xl font-bold text-white mb-2">🚀 이번 주 배포 일정 확정</h2>
               <p className="text-sm text-[#8b949e] mb-4">안정적인 서비스를 위해 배포 날짜와 롤백 계획을 확정해야 합니다.</p>
               <div className="flex items-center gap-4 text-xs text-[#8b949e]">
                  <span className="bg-[#30363d]/50 px-2 py-1 rounded border border-[#30363d]">Maintainer: 주인님</span>
               </div>
            </div>

            {messages.map((msg) => {
               const isCommit = msg.type !== 'NONE';
               const style = getTagStyle(msg.type);
               return (
                  <div key={msg.id} className={`flex gap-4 ${msg.user === 'System' ? 'justify-center' : ''}`}>
                     {msg.user !== 'System' && (
                        <div className={`w-10 h-10 rounded-xl ${msg.avatarColor} flex-shrink-0 flex items-center justify-center text-white text-xs font-bold shadow-md`}>
                           {msg.user.substring(0,1)}
                        </div>
                     )}
                     {msg.user === 'System' ? (
                        <div className="bg-[#161b22]/80 text-[#8b949e] text-xs px-4 py-1.5 rounded-full border border-[#30363d]">{msg.content}</div>
                     ) : (
                        <div className="flex flex-col max-w-[85%]">
                           <div className="flex items-baseline gap-2 mb-1 pl-1">
                              <span className="text-sm font-bold text-[#c9d1d9]">{msg.user}</span>
                              <span className="text-xs text-[#8b949e]">{msg.timestamp}</span>
                           </div>
                           {isCommit ? (
                              <div className={`rounded-xl border ${style.border} bg-[#0d1117]/80 overflow-hidden shadow-[0_0_15px_rgba(0,0,0,0.5)]`}>
                                 <div className={`flex items-center gap-2 px-4 py-2 text-xs font-bold ${style.bg} ${style.text} border-b ${style.border} backdrop-blur-sm`}>
                                    {style.icon} {msg.type}
                                 </div>
                                 <div className="px-4 py-3 text-sm text-[#c9d1d9]">{msg.content}</div>
                              </div>
                           ) : (
                              <div className="text-sm text-[#c9d1d9] leading-relaxed bg-[#161b22]/60 p-3 rounded-r-xl rounded-bl-xl border border-[#30363d]/50 backdrop-blur-sm">
                                 {msg.content}
                              </div>
                           )}
                        </div>
                     )}
                  </div>
               )
            })}
            <div ref={messagesEndRef} />
         </div>

         {/* 입력창 */}
         <div className="p-5 border-t border-[#30363d]/50 bg-[#161b22]/40 backdrop-blur-md">
            <div className="flex gap-2 mb-3">
               {/* Chat 버튼 제외, 토글 기능 적용 */}
               {(['INFO', 'OPINION', 'QUESTION', 'TODO'] as CommitType[]).map(type => {
                  const style = getTagStyle(type);
                  const isSelected = selectedTag === type;
                  return (
                     <button key={type} onClick={() => toggleMainTag(type)}
                        className={`px-3 py-1 rounded-md text-xs font-bold border transition-all flex items-center gap-1
                           ${isSelected ? `${style.bg} ${style.border} ${style.text} shadow-[0_0_10px_rgba(0,0,0,0.5)] ring-1` : `bg-[#0d1117] text-[#8b949e] border-[#30363d] hover:border-[#8b949e]`}`}>
                        {type}
                     </button>
                  );
               })}
            </div>
            <form onSubmit={handleMainSend} className="relative group">
               <input type="text" value={messageInput} onChange={(e) => setMessageInput(e.target.value)}
                  placeholder={`Message as ${selectedTag === 'NONE' ? 'Chat' : selectedTag}...`} 
                  className={`w-full bg-[#0d1117]/80 border rounded-xl py-4 pl-5 pr-14 text-sm text-[#c9d1d9] focus:outline-none transition-all placeholder-[#8b949e] shadow-inner
                     ${selectedTag !== 'NONE' ? `border-${getTagStyle(selectedTag).text.split('-')[1]} focus:ring-1 focus:ring-offset-0` : 'border-[#30363d] focus:border-[#58a6ff] focus:shadow-[0_0_15px_rgba(88,166,255,0.1)]'}`}
               />
               <button type="submit" className="absolute right-3 top-1/2 transform -translate-y-1/2 text-[#8b949e] hover:text-white p-2 rounded-lg hover:bg-[#30363d] transition-colors"><Send size={18} /></button>
            </form>
         </div>
      </section>

      {/* 3. 우측 사이드바 (Branch & Dynamic Chat) */}
      <aside className="w-[400px] bg-[#161b22]/60 backdrop-blur-xl border-l border-[#30363d]/50 flex flex-col z-20 transition-all duration-300 shadow-[-10px_0_30px_rgba(0,0,0,0.3)]">
         
         {/* 목록 모드 */}
         {sidebarMode === 'LIST' && (
            <>
               <div className="h-16 border-b border-[#30363d]/50 flex justify-between items-center px-6">
                  <span className="text-sm font-bold text-white flex items-center gap-2">
                     <GitBranch size={16} className="text-[#a371f7]" /> BRANCHES
                  </span>
                  <div className="bg-[#a371f7]/20 text-[#a371f7] text-[10px] px-2 py-0.5 rounded border border-[#a371f7]/30">{branches.length} Active</div>
               </div>

               <div className="flex-1 overflow-y-auto p-4 space-y-3">
                  <div className="p-4 rounded-xl bg-gradient-to-r from-[#238636]/20 to-transparent border border-[#238636]/30 mb-6">
                     {selectedBranchIds.length > 0 ? (
                        <button className="w-full py-3 text-sm font-bold text-white bg-[#238636] rounded-lg hover:bg-[#2ea043] flex items-center justify-center gap-2 shadow-[0_0_15px_rgba(35,134,54,0.4)] transition-all transform hover:scale-[1.02]">
                           <GitPullRequest size={18} /> Create PR ({selectedBranchIds.length})
                        </button>
                     ) : (
                        <button className="w-full py-3 text-sm font-bold text-[#c9d1d9] bg-[#0d1117]/50 border border-[#30363d] rounded-lg hover:bg-[#30363d]/50 flex items-center justify-center gap-2 transition-all">
                           <Plus size={18} /> New Branch
                        </button>
                     )}
                  </div>

                  {branches.map((branch) => {
                     const isSelected = selectedBranchIds.includes(branch.id);
                     return (
                        <div key={branch.id} className={`p-4 rounded-xl border cursor-pointer group transition-all duration-200 flex gap-4
                           ${isSelected ? 'bg-[#58a6ff]/10 border-[#58a6ff]/50 shadow-[0_0_15px_rgba(88,166,255,0.1)]' : 'bg-[#0d1117]/40 border-[#30363d] hover:border-[#a371f7]/50 hover:bg-[#161b22]/80'}`}>
                           <div className="pt-1" onClick={(e) => { e.stopPropagation(); toggleBranchSelection(branch.id); }}>
                              <div className={`w-5 h-5 rounded border flex items-center justify-center transition-colors ${isSelected ? 'bg-[#238636] border-[#238636]' : 'border-[#8b949e] bg-[#0d1117]'}`}>
                                 {isSelected && <CheckSquare size={12} className="text-white" />}
                              </div>
                           </div>
                           <div className="flex-1 min-w-0" onClick={() => openBranchChat(branch)}>
                              <div className="flex items-center gap-2 mb-1">
                                 <GitBranch size={16} className={`${isSelected ? 'text-[#58a6ff]' : 'text-[#a371f7]'}`} />
                                 <h4 className={`text-sm font-bold truncate ${isSelected ? 'text-white' : 'text-[#c9d1d9] group-hover:text-white'}`}>{branch.name}</h4>
                              </div>
                              <p className="text-xs text-[#8b949e] mb-3">{branch.desc}</p>
                              <div className="flex justify-between items-center text-[10px] text-[#8b949e]">
                                 <span className="flex items-center gap-1"><User size={10}/> {branch.author}</span>
                                 <span>{branch.lastUpdate}</span>
                              </div>
                           </div>
                        </div>
                     );
                  })}
               </div>
            </>
         )}

         {/* 채팅 모드 (브랜치) */}
         {sidebarMode === 'CHAT' && activeBranch && (
            <>
               <div className="h-16 border-b border-[#30363d]/50 flex items-center gap-3 px-4 bg-[#a371f7]/5">
                  <button onClick={backToBranchList} className="text-[#c9d1d9] hover:text-white hover:bg-[#30363d] p-2 rounded-lg transition-colors">
                     <ArrowLeft size={18} />
                  </button>
                  <div className="flex-1 min-w-0">
                     <div className="flex items-center gap-2 text-white font-bold text-sm">
                        <GitBranch size={16} className="text-[#a371f7]" />
                        <span className="truncate">{activeBranch.name}</span>
                     </div>
                  </div>
                  <button className="text-[#8b949e] hover:text-white"><MoreHorizontal size={20} /></button>
               </div>

               <div className="flex-1 overflow-y-auto p-4 space-y-4 bg-[#0d1117]/30">
                  {branchMessages.map((msg) => {
                     const isCommit = msg.type !== 'NONE';
                     const style = getTagStyle(msg.type);
                     return (
                        <div key={msg.id} className={`flex gap-3 ${msg.user === 'System' ? 'justify-center' : ''}`}>
                           {msg.user !== 'System' && (
                              <div className={`w-8 h-8 rounded-lg ${msg.avatarColor} flex-shrink-0 flex items-center justify-center text-white text-[10px] font-bold`}>
                                 {msg.user.substring(0,1)}
                              </div>
                           )}
                           {msg.user === 'System' ? (
                              <div className="text-[10px] text-[#8b949e] italic border-b border-[#30363d] px-4 pb-1">{msg.content}</div>
                           ) : (
                              <div className="flex flex-col max-w-[90%]">
                                 <div className="flex items-baseline gap-2 mb-1">
                                    <span className="text-xs font-bold text-[#c9d1d9]">{msg.user}</span>
                                    <span className="text-[10px] text-[#8b949e]">{msg.timestamp}</span>
                                 </div>
                                 {isCommit ? (
                                    <div className={`rounded-lg border ${style.border} bg-[#0d1117] overflow-hidden shadow-md`}>
                                        {/* 여기! 커밋 유형 표시 부분 명확하게 추가됨 */}
                                       <div className={`flex items-center gap-1.5 px-3 py-1.5 text-[10px] font-bold ${style.bg} ${style.text} border-b ${style.border}`}>
                                          {style.icon} {msg.type}
                                       </div>
                                       <div className="px-3 py-2 text-xs text-[#c9d1d9]">{msg.content}</div>
                                    </div>
                                 ) : (
                                    <div className="text-sm text-[#c9d1d9] leading-snug bg-[#161b22] p-2 rounded-r-lg rounded-bl-lg border border-[#30363d]">{msg.content}</div>
                                 )}
                              </div>
                           )}
                        </div>
                     );
                  })}
                  <div ref={branchMessagesEndRef} />
               </div>

               <div className="p-4 border-t border-[#30363d]/50 bg-[#161b22]/80 backdrop-blur-md">
                   {/* 브랜치 태그 선택 (Chat 제거 & 토글 적용) */}
                  <div className="flex gap-1 mb-2">
                     {(['INFO', 'OPINION', 'QUESTION', 'TODO'] as CommitType[]).map(type => {
                         const style = getTagStyle(type);
                         const isSelected = selectedBranchTag === type;
                         return (
                            <button key={type} onClick={() => toggleBranchTag(type)}
                               className={`px-2 py-0.5 rounded-md text-[10px] font-bold border transition-all flex items-center gap-1 whitespace-nowrap
                                 ${isSelected ? `${style.bg} ${style.border} ${style.text} ring-1` : `bg-[#0d1117] text-[#8b949e] border-[#30363d] hover:border-[#8b949e]`}`}>
                               {type}
                            </button>
                         );
                     })}
                  </div>
                  <form onSubmit={handleBranchSend} className="relative">
                     <input type="text" value={branchInput} onChange={(e) => setBranchInput(e.target.value)}
                        placeholder={`Message to ${activeBranch.name}...`}
                        className="w-full bg-[#0d1117] border border-[#30363d] rounded-lg py-3 pl-3 pr-10 text-sm text-[#c9d1d9] focus:outline-none focus:border-[#a371f7]"
                     />
                     <button type="submit" className="absolute right-2 top-1/2 transform -translate-y-1/2 text-[#8b949e] hover:text-[#a371f7] p-1"><Send size={16} /></button>
                  </form>
               </div>
            </>
         )}
      </aside>

    </div>
  );
};

export default IssuePage;