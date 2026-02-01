import { useState, useRef, useEffect } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { ChevronRight, Plus, Send, Settings, User, GitBranch, ArrowLeft, Info, MessageSquare, HelpCircle, CheckSquare, GitPullRequest, PenSquare, Link, Trash2 } from 'lucide-react';
import type { CommitType, Message } from '../types';
import { issueMessagesInitial, issueBranchMessagesInitial } from '../data/issues';
import { currentUser } from '../data/user';
import { Sidebar } from '../components/layout';
import { CreateBranchModal, EditIssueModal } from '../components/issue';
import { getIssueDetail, getBranches, createBranch, joinBranch, updateIssue, type IssueDetailResponse, type BranchResponse } from '../api';

const IssuePage = () => {
   const navigate = useNavigate();
   const { teamId, meetingId, issueId } = useParams();
   const numericIssueId = Number(issueId);

   // State
   const [messageInput, setMessageInput] = useState("");
   const [branchInput, setBranchInput] = useState("");
   const [selectedTag, setSelectedTag] = useState<CommitType>('NONE');
   const [selectedBranchTag, setSelectedBranchTag] = useState<CommitType>('NONE');
   const [selectedBranchIds, setSelectedBranchIds] = useState<number[]>([]);
   const [sidebarMode, setSidebarMode] = useState<'LIST' | 'CHAT'>('LIST');
   const [activeBranch, setActiveBranch] = useState<BranchResponse | null>(null);
   const [isSettingsOpen, setIsSettingsOpen] = useState(false);
   const [isCreateBranchOpen, setIsCreateBranchOpen] = useState(false);
   const [isEditIssueOpen, setIsEditIssueOpen] = useState(false);

   // Data State
   const [issueDetail, setIssueDetail] = useState<IssueDetailResponse | null>(null);
   const [branches, setBranches] = useState<BranchResponse[]>([]);

   // Mock Data State (Chat still mock for now)
   const [messages, setMessages] = useState<Message[]>(issueMessagesInitial);
   const [branchMessages, setBranchMessages] = useState<Message[]>(issueBranchMessagesInitial);

   // Refs
   const messagesEndRef = useRef<HTMLDivElement>(null);
   const branchMessagesEndRef = useRef<HTMLDivElement>(null);

   // Fetch Data
   useEffect(() => {
      if (!numericIssueId) return;

      const fetchData = async () => {
         try {
            const [issueData, branchList] = await Promise.all([
               getIssueDetail(numericIssueId),
               getBranches(numericIssueId)
            ]);
            setIssueDetail(issueData);
            setBranches(branchList);
         } catch (error) {
            console.error("Failed to fetch issue data:", error);
            // TODO: Handle error UI
         }
      };

      fetchData();
   }, [numericIssueId]);


   // Handlers
   const scrollToBottom = (ref: React.RefObject<HTMLDivElement>) => ref.current?.scrollIntoView({ behavior: "smooth" });
   useEffect(() => { scrollToBottom(messagesEndRef as React.RefObject<HTMLDivElement>); }, [messages]);
   useEffect(() => { scrollToBottom(branchMessagesEndRef as React.RefObject<HTMLDivElement>); }, [branchMessages]);

   const handleMainSend = (e: React.FormEvent) => {
      e.preventDefault();
      if (!messageInput.trim()) return;
      setMessages([...messages, { id: Date.now(), user: currentUser.name, avatarColor: "bg-[#58a6ff]", content: messageInput, timestamp: "Now", type: selectedTag }]);
      setMessageInput(""); setSelectedTag('NONE');
   };

   const handleBranchSend = (e: React.FormEvent) => {
      e.preventDefault();
      if (!branchInput.trim()) return;
      setBranchMessages([...branchMessages, { id: Date.now(), user: currentUser.name, avatarColor: "bg-[#58a6ff]", content: branchInput, timestamp: "Now", type: selectedBranchTag }]);
      setBranchInput(""); setSelectedBranchTag('NONE');
   };

   const handleCreateBranch = async (name: string, description: string) => {
      if (!numericIssueId) return;
      try {
         const newBranch = await createBranch(numericIssueId, { name, description });
         setBranches([newBranch, ...branches]);
         setIsCreateBranchOpen(false);
      } catch (error) {
         console.error("Failed to create branch:", error);
         alert("Failed to create branch. Please try again.");
      }
   };

   const handleUpdateIssue = async (name: string, detail: string) => {
      if (!numericIssueId || !issueDetail) return;
      try {
         const updatedIssue = await updateIssue(numericIssueId, { name, detail });
         setIssueDetail(updatedIssue);
      } catch (error) {
         console.error("Failed to update issue:", error);
         alert("Failed to update issue.");
      }
   };

   const handleDeleteIssue = () => {
      alert("Issue deletion is not yet supported by the server.");
   };

   const openBranchChat = async (branch: BranchResponse) => {
      try {
         await joinBranch(branch.id);
         setActiveBranch(branch);
         setSidebarMode('CHAT');
      } catch (error) {
         console.error("Failed to join branch:", error);
         // TODO: Handle error UI
      }
   };

   const backToBranchList = () => { setSidebarMode('LIST'); setActiveBranch(null); };
   const toggleBranchSelection = (id: number) => {
      setSelectedBranchIds(prev => prev.includes(id) ? prev.filter(bid => bid !== id) : [...prev, id]);
   };

   const toggleMainTag = (type: CommitType) => setSelectedTag(prev => prev === type ? 'NONE' : type);
   const toggleBranchTag = (type: CommitType) => setSelectedBranchTag(prev => prev === type ? 'NONE' : type);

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
         {/* Ambient Background */}
         <div className="absolute top-0 left-0 w-[500px] h-[500px] bg-blue-500/10 rounded-full blur-[120px] pointer-events-none z-0"></div>
         <div className="absolute bottom-0 right-0 w-[500px] h-[500px] bg-purple-500/10 rounded-full blur-[120px] pointer-events-none z-0"></div>

         {/* Global Sidebar */}
         <Sidebar />

         {/* Create Branch Modal */}
         <CreateBranchModal
            isOpen={isCreateBranchOpen}
            onClose={() => setIsCreateBranchOpen(false)}
            onCreate={handleCreateBranch}
         />

         {/* Edit Issue Modal */}
         {issueDetail && (
            <EditIssueModal
               isOpen={isEditIssueOpen}
               onClose={() => setIsEditIssueOpen(false)}
               onUpdate={handleUpdateIssue}
               initialName={issueDetail.name}
               initialDetail={issueDetail.detail}
            />
         )}

         {/* Main Content Area */}
         <main className="flex-1 flex flex-col min-w-0 z-10 relative">
            {/* Header - Consistent with Meeting.tsx */}
            <header className="h-16 px-8 flex items-center justify-between backdrop-blur-sm bg-transparent border-b border-[#30363d]/30 relative z-50">
               <nav className="flex items-center text-sm text-[#8b949e]">
                  <span onClick={() => navigate('/main')} className="hover:text-white cursor-pointer transition-colors">Main</span>
                  <ChevronRight size={16} className="mx-2" />
                  <span onClick={() => navigate(`/team/${teamId}`)} className="hover:text-white cursor-pointer transition-colors">Loggy 개발팀</span>
                  <ChevronRight size={16} className="mx-2" />
                  <span onClick={() => navigate(`/team/${teamId}/meeting/${meetingId}`)} className="hover:text-white cursor-pointer transition-colors">v1.0 배포 회의</span>
                  <ChevronRight size={16} className="mx-2" />
                  <span className="font-bold text-white flex items-center gap-3" title={issueDetail?.detail}>
                     {issueDetail ? (
                        <>
                           #{issueDetail.id} {issueDetail.name}
                           <span className={`text-[10px] px-1.5 py-0.5 rounded-full border font-normal
                              ${issueDetail.status === 'OPEN' ? 'bg-[#238636]/20 text-[#3fb950] border-[#238636]/40' :
                                 issueDetail.status === 'CLOSED' ? 'bg-[#da3633]/20 text-[#ff7b72] border-[#da3633]/40' :
                                    'bg-[#1f6feb]/20 text-[#58a6ff] border-[#1f6feb]/40'}`}>
                              {issueDetail.status}
                           </span>
                        </>
                     ) : 'Loading...'}
                  </span>
               </nav>

               <div className="flex items-center gap-3 relative">
                  <button
                     onClick={() => setIsSettingsOpen(!isSettingsOpen)}
                     className={`text-[#8b949e] hover:text-white p-2 rounded-md transition-all ${isSettingsOpen ? 'bg-[#1f6feb]/20 text-white' : 'hover:bg-[#1f6feb]/20'}`}
                  >
                     <Settings size={18} />
                  </button>

                  {/* Settings Dropdown */}
                  {isSettingsOpen && (
                     <>
                        <div className="fixed inset-0 z-40" onClick={() => setIsSettingsOpen(false)}></div>
                        <div className="absolute top-full right-0 mt-2 w-48 bg-[#161b22] border border-[#30363d] rounded-xl shadow-xl overflow-hidden z-50 animate-in fade-in slide-in-from-top-2 duration-200">
                           <div className="p-1">
                              <button
                                 onClick={() => { setIsSettingsOpen(false); setIsEditIssueOpen(true); }}
                                 className="w-full text-left px-3 py-2 text-sm text-[#c9d1d9] hover:bg-[#1f6feb]/20 hover:text-white rounded-lg flex items-center gap-2 transition-colors"
                              >
                                 <PenSquare size={14} /> Edit Issue
                              </button>
                              <button
                                 onClick={() => {
                                    navigator.clipboard.writeText(window.location.href);
                                    setIsSettingsOpen(false);
                                    alert('Link copied to clipboard!');
                                 }}
                                 className="w-full text-left px-3 py-2 text-sm text-[#c9d1d9] hover:bg-[#1f6feb]/20 hover:text-white rounded-lg flex items-center gap-2 transition-colors"
                              >
                                 <Link size={14} /> Copy Link
                              </button>
                           </div>
                           <div className="h-px bg-[#30363d] my-1 mx-1"></div>
                           <div className="p-1">
                              <button
                                 onClick={() => { setIsSettingsOpen(false); handleDeleteIssue(); }}
                                 className="w-full text-left px-3 py-2 text-sm text-[#f78166] hover:bg-[#da3633]/20 hover:text-[#ff7b72] rounded-lg flex items-center gap-2 transition-colors"
                              >
                                 <Trash2 size={14} /> Delete Issue
                              </button>
                           </div>
                        </div>
                     </>
                  )}
               </div>
            </header>

            {/* Chat Content */}
            <div className="flex-1 flex overflow-hidden">
               <div className="flex-1 flex flex-col relative">

                  {/* Messages */}
                  <div className="flex-1 overflow-y-auto px-6 py-4 space-y-6">
                     {messages.map((msg) => {
                        const isCommit = msg.type !== 'NONE';
                        const style = getTagStyle(msg.type);
                        return (
                           <div key={msg.id} className={`flex gap-4 ${msg.user === 'System' ? 'justify-center' : ''}`}>
                              {msg.user !== 'System' && (
                                 <div className={`w-10 h-10 rounded-xl ${msg.avatarColor} flex-shrink-0 flex items-center justify-center text-white text-xs font-bold shadow-md`}>
                                    {msg.user.substring(0, 1)}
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

                                    {/* Commit Style Preservation */}
                                    {isCommit ? (
                                       <div className={`rounded-xl border ${style.border} bg-[#0d1117]/80 overflow-hidden shadow-[0_0_15px_rgba(0,0,0,0.5)] group`}>
                                          <div className={`flex items-center gap-2 px-4 py-2 text-xs font-bold ${style.bg} ${style.text} border-b ${style.border} backdrop-blur-sm`}>
                                             {style.icon} {msg.type}
                                          </div>
                                          <div className="px-4 py-3 text-sm text-[#c9d1d9] leading-relaxed relative">
                                             {msg.content}
                                             {/* Hover visual cue */}
                                             <div className={`absolute top-0 bottom-0 left-0 w-1 ${style.bg.replace('/20', '')} opacity-0 group-hover:opacity-100 transition-opacity`}></div>
                                          </div>
                                       </div>
                                    ) : (
                                       <div className="text-sm text-[#c9d1d9] leading-relaxed bg-[#161b22]/60 p-3 rounded-r-xl rounded-bl-xl border border-[#30363d]/50 backdrop-blur-sm">
                                          {msg.content}
                                       </div>
                                    )}
                                 </div>
                              )}
                           </div>
                        );
                     })}
                     <div ref={messagesEndRef} />
                  </div>

                  {/* Input Area */}
                  <div className="p-6 pt-4 bg-transparent border-t border-[#30363d]/50">
                     <div className="bg-[#161b22] border border-[#30363d] rounded-xl p-2 shadow-lg flex flex-col gap-2">
                        {/* Commit Type Toggles */}
                        <div className="flex gap-1.5 px-1 pt-1">
                           {(['INFO', 'OPINION', 'QUESTION', 'TODO'] as CommitType[]).map(type => {
                              const style = getTagStyle(type);
                              const isSelected = selectedTag === type;
                              return (
                                 <button key={type} onClick={() => toggleMainTag(type)}
                                    className={`px-2.5 py-1 rounded text-[10px] font-bold border transition-all flex items-center gap-1.5
                                       ${isSelected ? `${style.bg} ${style.border} ${style.text} ring-1 ring-opacity-50` : `bg-[#0d1117] text-[#8b949e] border-[#30363d] hover:border-[#8b949e] hover:text-[#c9d1d9]`}`}>
                                    {type === 'INFO' && <Info size={10} />}
                                    {type === 'OPINION' && <MessageSquare size={10} />}
                                    {type === 'QUESTION' && <HelpCircle size={10} />}
                                    {type === 'TODO' && <CheckSquare size={10} />}
                                    {type}
                                 </button>
                              );
                           })}
                        </div>

                        <form onSubmit={handleMainSend} className="flex gap-2">
                           <input type="text" value={messageInput} onChange={(e) => setMessageInput(e.target.value)}
                              placeholder={`Message as ${selectedTag === 'NONE' ? 'Chat' : selectedTag}...`}
                              className="flex-1 bg-transparent text-sm text-[#c9d1d9] placeholder-[#8b949e] px-3 py-2 focus:outline-none"
                           />
                           <button type="submit" disabled={!messageInput.trim()} className={`p-2 rounded-lg transition-colors ${messageInput.trim() ? 'bg-[#1f6feb] text-white hover:bg-[#388bfd]' : 'bg-[#30363d] text-[#8b949e]'}`}>
                              <Send size={14} />
                           </button>
                        </form>
                     </div>
                  </div>
               </div>

               {/* Right Sidebar (Branches) */}
               <aside className="w-[400px] shrink-0 bg-[#161b22]/60 backdrop-blur-xl border-l border-[#30363d]/50 flex flex-col z-20 transition-all duration-300 shadow-[-10px_0_30px_rgba(0,0,0,0.3)]">
                  {/* Sidebar Header */}
                  <div className="h-16 border-b border-[#30363d]/50 flex items-center px-4 justify-between bg-[#161b22]/50">
                     <div className="flex items-center gap-2 font-bold text-sm text-[#c9d1d9]">
                        {sidebarMode === 'CHAT' && activeBranch ? (
                           <>
                              <button onClick={backToBranchList} className="hover:bg-[#30363d] p-1 rounded-md text-[#8b949e] hover:text-white"><ArrowLeft size={16} /></button>
                              <span className="truncate max-w-[150px]">{activeBranch.name}</span>
                           </>
                        ) : (
                           <>
                              <GitBranch size={16} className="text-[#a371f7]" />
                              <span>Branches</span>
                              <span className="bg-[#30363d] text-[#8b949e] text-xs px-2 py-0.5 rounded-full">{branches.length}</span>
                           </>
                        )}
                     </div>
                  </div>

                  {/* Branch List Content */}
                  {sidebarMode === 'LIST' && (
                     <div className="flex-1 overflow-y-auto p-4 space-y-3 scrollbar-thin scrollbar-thumb-[#30363d]">
                        {/* CTA */}
                        <div className="p-3 rounded-lg border border-[#30363d] bg-[#161b22]/50 mb-4">
                           {selectedBranchIds.length > 0 ? (
                              <button onClick={() => navigate(`/team/${teamId}/meeting/${meetingId}/issue/${issueId}/pr/1`)} className="w-full py-2 text-xs font-bold text-white bg-[#238636] rounded-md hover:bg-[#2ea043] flex items-center justify-center gap-2 transition-all">
                                 <GitPullRequest size={14} /> Create PR ({selectedBranchIds.length})
                              </button>
                           ) : (
                              <button
                                 onClick={() => setIsCreateBranchOpen(true)}
                                 className="w-full py-2 text-xs font-bold text-[#c9d1d9] bg-[#30363d]/50 hover:bg-[#30363d] rounded-md flex items-center justify-center gap-2 transition-colors"
                              >
                                 <Plus size={14} /> New Branch
                              </button>
                           )}
                        </div>

                        {branches.map(branch => {
                           const isSelected = selectedBranchIds.includes(branch.id);
                           return (
                              <div key={branch.id} className={`p-3 rounded-lg border transition-all cursor-pointer group
                                      ${isSelected ? 'bg-[#1f6feb]/10 border-[#1f6feb]/50' : 'bg-[#161b22]/40 border-[#30363d] hover:border-[#8b949e]/50'}`}
                              >
                                 <div className="flex items-start gap-3">
                                    <div className="pt-0.5" onClick={(e) => { e.stopPropagation(); toggleBranchSelection(branch.id); }}>
                                       <div className={`w-4 h-4 rounded border flex items-center justify-center transition-colors ${isSelected ? 'bg-[#1f6feb] border-[#1f6feb]' : 'border-[#8b949e] hover:border-[#c9d1d9]'}`}>
                                          {isSelected && <CheckSquare size={10} className="text-white" />}
                                       </div>
                                    </div>
                                    <div className="flex-1 min-w-0" onClick={() => openBranchChat(branch)}>
                                       <h4 className={`text-sm font-bold mb-1 truncate ${isSelected ? 'text-[#58a6ff]' : 'text-[#c9d1d9]'}`}>{branch.name}</h4>
                                       <p className="text-xs text-[#8b949e] line-clamp-2 mb-2">{branch.description}</p>
                                       <div className="flex items-center justify-between text-[10px] text-[#8b949e]">
                                          <span className="flex items-center gap-1"><User size={10} /> {branch.createdBy.displayName}</span>
                                          <span>{branch.commitCount} commits</span>
                                       </div>
                                    </div>
                                 </div>
                              </div>
                           );
                        })}
                     </div>
                  )}

                  {/* Branch Chat Content */}
                  {sidebarMode === 'CHAT' && activeBranch && (
                     <>
                        <div className="flex-1 overflow-y-auto p-4 space-y-4 bg-[#0d1117]">
                           {/* Chat Messages - Reusing Logic */}
                           {branchMessages.map((msg) => {
                              const isCommit = msg.type !== 'NONE';
                              const style = getTagStyle(msg.type);
                              return (
                                 <div key={msg.id} className={`flex gap-3 ${msg.user === 'System' ? 'justify-center' : ''}`}>
                                    {msg.user !== 'System' && (
                                       <div className={`w-7 h-7 rounded-lg ${msg.avatarColor} flex-shrink-0 flex items-center justify-center text-white text-[10px] font-bold`}>{msg.user[0]}</div>
                                    )}
                                    {msg.user === 'System' ? (
                                       <span className="text-[10px] text-[#8b949e] italic">{msg.content}</span>
                                    ) : (
                                       <div className="flex-1 min-w-0">
                                          <div className="flex items-baseline gap-2 mb-1">
                                             <span className="text-xs font-bold text-[#c9d1d9]">{msg.user}</span>
                                             <span className="text-[10px] text-[#8b949e]">{msg.timestamp}</span>
                                          </div>
                                          {isCommit ? (
                                             <div className={`rounded-lg border ${style.border} bg-[#161b22]`}>
                                                <div className={`flex items-center gap-1.5 px-2 py-1 text-[10px] font-bold ${style.bg} ${style.text} border-b ${style.border}`}>
                                                   {style.icon} {msg.type}
                                                </div>
                                                <div className="p-2 text-xs text-[#c9d1d9]">{msg.content}</div>
                                             </div>
                                          ) : (
                                             <div className="bg-[#161b22] border border-[#30363d] rounded-lg p-2 text-xs text-[#c9d1d9]">{msg.content}</div>
                                          )}
                                       </div>
                                    )}
                                 </div>
                              )
                           })}
                           <div ref={branchMessagesEndRef} />
                        </div>

                        {/* Branch Input */}
                        <div className="p-4 border-t border-[#30363d] bg-[#161b22]/50">
                           <div className="flex gap-1 mb-2">
                              {(['INFO', 'OPINION', 'QUESTION', 'TODO'] as CommitType[]).map(type => (
                                 <button key={type} onClick={() => toggleBranchTag(type)} className={`w-2 h-2 rounded-full ${selectedBranchTag === type ? getTagStyle(type).bg.replace('/20', '') : 'bg-[#30363d]'}`} title={type}></button>
                              ))}
                              <span className="text-[10px] text-[#8b949e] ml-2">{selectedBranchTag !== 'NONE' ? selectedBranchTag : 'Chat'}</span>
                           </div>
                           <form onSubmit={handleBranchSend} className="relative">
                              <input type="text" value={branchInput} onChange={(e) => setBranchInput(e.target.value)}
                                 className="w-full bg-[#0d1117] border border-[#30363d] rounded-lg py-2 pl-3 pr-8 text-xs text-[#c9d1d9] focus:outline-none focus:border-[#a371f7]"
                                 placeholder="Message..."
                              />
                              <button type="submit" className="absolute right-2 top-1/2 -translate-y-1/2 text-[#8b949e] hover:text-white"><Send size={12} /></button>
                           </form>
                        </div>
                     </>
                  )}
               </aside>
            </div>
         </main>
      </div>
   );
};

export default IssuePage;