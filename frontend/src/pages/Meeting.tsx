import { useState, useEffect, useMemo, useRef } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { ChevronRight, Square, Clock, Users, FileText, CheckCircle2, CircleDot, Send, GitBranch, FolderTree, Play, Plus, Image, Paperclip, Smile } from 'lucide-react';
import ReactMarkdown from 'react-markdown';
import { Prism as SyntaxHighlighter } from 'react-syntax-highlighter';
import { oneDark } from 'react-syntax-highlighter/dist/esm/styles/prism';
import { Sidebar } from '../components/layout';
import { teamMembers } from '../data/teamMembers';
import { currentUser } from '../data/user';
import {
   getMeetingDetail,
   startMeeting,
   endMeeting,
   joinMeeting,
   type MeetingDetailResponse
} from '../api/meeting';
import { useWebSocket } from '../hooks/useWebSocket';


const MeetingPage = () => {
   const navigate = useNavigate();
   const { teamId, meetingId } = useParams();
   const numericMeetingId = Number(meetingId);

   // API State
   const [meetingDetail, setMeetingDetail] = useState<MeetingDetailResponse | null>(null);
   const [loading, setLoading] = useState(true);

   // WebSocket
   const { messages: wsMessages, sendMessage } = useWebSocket('MEETING', numericMeetingId);

   // Convert WS messages to UI format
   const messages = useMemo(() => {
      return wsMessages.map((msg, idx) => ({
         id: msg.seq || idx, // Use sequence or index
         user: msg.userId === currentUser.id ? currentUser.name : `User ${msg.userId}`, // Basic mapping, ideally need user map
         content: msg.content,
         timestamp: msg.sendAt ? new Date(msg.sendAt).toLocaleTimeString() : new Date().toLocaleTimeString(),
         avatarColor: 'bg-blue-500', // Default
         type: msg.chatType === 'COMMIT' ? null : null, // Todo: map types
         refId: msg.refChatId
      }));
   }, [wsMessages]);


   // Sidebar Tab State (Agenda vs Participants)
   const [sidebarTab, setSidebarTab] = useState<'agenda' | 'participants'>('agenda');

   // Mock Issues for now (Agenda) - Will replace later if API ready
   const issues: any[] = [];

   // State for "Live" timer simulation
   const [elapsedTime, setElapsedTime] = useState(0);

   // Chat State
   const [chatInput, setChatInput] = useState("");
   const [replyingTo, setReplyingTo] = useState<any | null>(null);
   const [isQuestionMode, setIsQuestionMode] = useState(false);

   // Mention State
   const [mentionQuery, setMentionQuery] = useState<string | null>(null);

   const filteredMembers = useMemo(() => {
      if (mentionQuery === null) return [];
      return teamMembers.filter(m => m.displayName.toLowerCase().includes(mentionQuery.toLowerCase()));
   }, [mentionQuery]);

   const handleInput = (val: string) => {
      setChatInput(val);
      const lastWord = val.split(/\s/).pop();
      if (lastWord && lastWord.startsWith('@')) {
         setMentionQuery(lastWord.slice(1));
      } else {
         setMentionQuery(null);
      }
   };

   const insertMention = (name: string) => {
      const words = chatInput.split(/\s/);
      words.pop();
      const newVal = [...words, `@${name} `].join(' ');
      setChatInput(newVal);
      setMentionQuery(null);
   };

   // Fetch Data
   useEffect(() => {
      if (!numericMeetingId) return;
      const init = async () => {
         try {
            // Join First (to ensure access)
            await joinMeeting(numericMeetingId);
            const data = await getMeetingDetail(numericMeetingId);
            setMeetingDetail(data);
         } catch (e) {
            console.error("Failed to load meeting", e);
         } finally {
            setLoading(false);
         }
      };
      init();
   }, [numericMeetingId]);


   // removed manual messages state, using wsMessages derived

   const messagesEndRef = useRef<HTMLDivElement>(null);

   // Timer Logic (Simple Client Side for now)
   useEffect(() => {
      let interval: ReturnType<typeof setInterval>;
      if (meetingDetail?.status === 'ACTIVE') {
         interval = setInterval(() => {
            setElapsedTime(prev => prev + 1);
         }, 1000);
      }
      return () => clearInterval(interval);
   }, [meetingDetail?.status]);

   // Auto-scroll chat
   useEffect(() => {
      messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
   }, [messages]);

   const formatTime = (seconds: number) => {
      const mins = Math.floor(seconds / 60);
      const secs = seconds % 60;
      return `${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}`;
   };

   // Actions
   const handleStartMeeting = async () => {
      if (confirm("Start the meeting? All participants will be notified.")) {
         try {
            await startMeeting(numericMeetingId);
            // Optimistic update or refetch
            setMeetingDetail(prev => prev ? { ...prev, status: 'ACTIVE' } : null);
         } catch (e) { console.error(e); }
      }
   };

   const handleEndMeeting = async () => {
      if (confirm("End the meeting? Access will be read-only.")) {
         try {
            const result = await endMeeting(numericMeetingId);
            setMeetingDetail(result);
         } catch (e) { console.error(e); }
      }
   };

   const handleSendMessage = (e: React.FormEvent) => {
      e.preventDefault();
      if (!chatInput.trim()) return;

      // Send via WS
      sendMessage(chatInput, currentUser.id, isQuestionMode ? 'SYSTEM' : null); // Simple mapping for now

      setChatInput("");
      setReplyingTo(null);
      setIsQuestionMode(false);
   };


   // Derived State helpers
   const currentStatus = meetingDetail?.status || 'SCHEDULED';
   const isOpen = currentStatus === 'ACTIVE';
   const isPlanned = currentStatus === 'SCHEDULED';
   const isClosed = currentStatus === 'ENDED';

   // Mock `info` object for backward compatibility with render code or replace usages
   // Replacing usages is better.

   const IssueItem = ({ issue, depth = 0 }: { issue: any, depth?: number }) => {
      const isClosed = issue.status === 'CLOSED';
      return (
         <div className="flex flex-col">
            <div
               onClick={() => navigate(`/team/${teamId}/meeting/${meetingId}/issue/${issue.id}`)}
               className={`
                        p-3 rounded-lg border border-[#30363d] 
                        hover:border-[#a371f7]/50 hover:bg-[#161b22]/80 
                        transition-all cursor-pointer group flex gap-3
                        ${depth > 0 ? 'ml-6 border-l-2 border-l-[#30363d]/50 bg-[#0d1117]/20 mt-2' : 'bg-[#0d1117]/40'}
                    `}
            >
               <div className="pt-0.5">
                  {isClosed ? (
                     <CheckCircle2 size={16} className="text-[#8b949e]" />
                  ) : (
                     <CircleDot size={16} className="text-[#3fb950]" />
                  )}
               </div>
               <div className="flex-1 min-w-0">
                  <h4 className={`text-sm font-bold truncate mb-1 ${isClosed ? 'text-[#8b949e] line-through' : 'text-[#c9d1d9] group-hover:text-white'}`}>
                     {issue.name}
                  </h4>
                  <div className="flex items-center gap-3 text-[10px] text-[#8b949e]">
                     <span className="flex items-center gap-1">
                        <GitBranch size={12} className={issue.branchCount > 0 ? "text-[#a371f7]" : ""} />
                        {issue.branchCount}
                     </span>
                     {issue.subIssues.length > 0 && (
                        <span className="flex items-center gap-1">
                           <FolderTree size={12} /> {issue.subIssues.length}
                        </span>
                     )}
                     <span className="ml-auto opacity-60">#{issue.id}</span>
                  </div>
               </div>
            </div>
            {issue.subIssues && issue.subIssues.length > 0 && (
               <div className="flex flex-col space-y-2 mt-2">
                  {issue.subIssues.map((sub: any) => (
                     <IssueItem key={sub.id} issue={sub} depth={depth + 1} />
                  ))}
               </div>
            )}
         </div>
      );
   };

   if (loading) {
      return (
         <div className="flex h-screen bg-[#0d1117] items-center justify-center text-[#c9d1d9]">
            <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-[#58a6ff]"></div>
         </div>
      );
   }

   if (!meetingDetail) return <div className="text-white p-8">Meeting not found</div>;

   return (
      <div className="flex h-screen bg-[#0d1117] text-[#c9d1d9] font-sans selection:bg-[#58a6ff] selection:text-white overflow-hidden relative">
         <div className="absolute top-0 left-0 w-[500px] h-[500px] bg-blue-500/10 rounded-full blur-[120px] pointer-events-none z-0"></div>
         <div className="absolute bottom-0 right-0 w-[500px] h-[500px] bg-purple-500/10 rounded-full blur-[120px] pointer-events-none z-0"></div>

         <Sidebar />

         <main className="flex-1 flex flex-col min-w-0 z-10 relative h-full">

            {/* Header */}
            <header className="h-16 px-8 flex items-center justify-between backdrop-blur-sm bg-transparent border-b border-[#30363d]/30 relative z-50">
               <nav className="flex items-center text-sm text-[#8b949e]">
                  <span onClick={() => navigate('/main')} className="hover:text-white cursor-pointer transition-colors">Main</span>
                  <ChevronRight size={16} className="mx-2" />
                  <span onClick={() => navigate(`/team/${teamId}`)} className="hover:text-white cursor-pointer transition-colors">Team</span>
                  <ChevronRight size={16} className="mx-2" />
                  <span className="font-bold text-white">{meetingDetail.name}</span>
               </nav>

               <div className="flex items-center gap-4">
                  {/* Status Badge */}
                  {isOpen ? (
                     <div className="flex items-center gap-2 bg-[#1f6feb]/20 text-[#58a6ff] px-3 py-1 rounded-full border border-[#1f6feb]/40 animate-pulse">
                        <span className="w-2 h-2 rounded-full bg-[#58a6ff]"></span>
                        <span className="font-bold text-sm">OPEN {formatTime(elapsedTime)}</span>
                     </div>
                  ) : isPlanned ? (
                     <div className="flex items-center gap-2 bg-[#d29922]/20 text-[#d29922] px-3 py-1 rounded-full border border-[#d29922]/40">
                        <Clock size={14} />
                        <span className="font-bold text-sm">Ready to Start</span>
                     </div>
                  ) : (
                     <div className="flex items-center gap-2 bg-[#238636]/20 text-[#3fb950] px-3 py-1 rounded-full border border-[#238636]/40">
                        <CheckCircle2 size={14} />
                        <span className="font-bold text-sm">Ended</span>
                     </div>
                  )}

                  {/* Action Buttons (Start/End) */}
                  <div className="flex items-center gap-3">
                     {isPlanned && (
                        <button
                           onClick={handleStartMeeting}
                           className="bg-[#238636] hover:bg-[#2ea043] text-white px-4 py-2 rounded-md text-sm font-bold shadow-lg transition-all flex items-center gap-2 h-9"
                        >
                           <Play size={16} fill="currentColor" /> Start Meeting
                        </button>
                     )}
                     {isOpen && (
                        <button
                           onClick={handleEndMeeting}
                           className="bg-[#da3633] hover:bg-[#b62324] text-white px-4 py-2 rounded-md text-sm font-bold shadow-lg transition-all flex items-center gap-2 h-9"
                        >
                           <Square size={16} fill="currentColor" /> End Meeting
                        </button>
                     )}
                     {isClosed && (
                        <span className="text-[#8b949e] text-sm flex items-center gap-2">
                           {/* Duration: {info.duration} */}
                        </span>
                     )}
                  </div>
               </div>
            </header>

            {/* Content Area */}
            <div className="flex-1 overflow-hidden flex flex-col lg:flex-row">

               {/* Center Pane: Chat (Live/Planned) or Record (Closed) */}
               <div className="flex-1 flex flex-col border-r border-[#30363d]/50 bg-[#0d1117]/40 backdrop-blur-sm relative">
                  {!isClosed ? (
                     <>
                        {/* Chat Messages */}
                        <div className="flex-1 overflow-y-auto p-6 space-y-6">
                           {/* Date Separator */}
                           <div className="flex items-center gap-4 py-4">
                              <div className="h-px bg-[#30363d] flex-1"></div>
                              <span className="text-xs text-[#8b949e] font-medium">Today, Jan 30</span>
                              <div className="h-px bg-[#30363d] flex-1"></div>
                           </div>

                           {messages.map((msg) => (
                              <div key={msg.id} className={`flex gap-3 animate-in fade-in slide-in-from-bottom-2 duration-300 ${msg.user === currentUser.name ? 'flex-row-reverse' : ''}`}>
                                 <div className={`w-8 h-8 rounded-full ${msg.avatarColor} flex items-center justify-center text-white text-xs font-bold mt-1 shadow-md shrink-0`}>
                                    {msg.user.substring(0, 1)}
                                 </div>
                                 <div className={`flex flex-col max-w-[70%] ${msg.user === currentUser.name ? 'items-end' : 'items-start'}`}>
                                    <div className="flex items-center gap-2 mb-1 px-1">
                                       <span className="text-xs font-bold text-[#c9d1d9]">{msg.user}</span>
                                       <span className="text-[10px] text-[#8b949e]">{msg.timestamp}</span>
                                       {/* Type Badge */}
                                       {msg.type === 'QUESTION' && <span className="text-[10px] bg-[#d29922]/20 text-[#d29922] border border-[#d29922]/30 px-1.5 rounded font-bold">QUESTION</span>}
                                       {msg.type === 'ANSWER' && <span className="text-[10px] bg-[#238636]/20 text-[#3fb950] border border-[#238636]/30 px-1.5 rounded font-bold">ANSWER</span>}
                                    </div>

                                    {/* Quote the referenced question if it is an answer */}
                                    {msg.type === 'ANSWER' && msg.refId && (
                                       <div className="text-xs text-[#8b949e] bg-[#0d1117]/50 p-2 rounded-lg mb-1 border-l-2 border-[#30363d] w-full">
                                          Replying to Question #{msg.refId}
                                       </div>
                                    )}

                                    <div className={`px-4 py-2.5 rounded-2xl text-sm leading-relaxed shadow-md w-full relative group/bubble
                                        ${msg.user === currentUser.name
                                          ? 'bg-[#1f6feb] text-white rounded-tr-none'
                                          : 'bg-[#161b22] border border-[#30363d] text-[#c9d1d9] rounded-tl-none'}`}>
                                       <ReactMarkdown
                                          components={{
                                             code({ node, inline, className, children, ...props }: any) {
                                                const match = /language-(\w+)/.exec(className || '');
                                                return !inline && match ? (
                                                   <SyntaxHighlighter
                                                      style={oneDark}
                                                      language={match[1]}
                                                      PreTag="div"
                                                      {...props}
                                                      customStyle={{ margin: 0, borderRadius: '0.375rem', background: '#0d1117' }}
                                                   >
                                                      {String(children).replace(/\n$/, '')}
                                                   </SyntaxHighlighter>
                                                ) : (
                                                   <code className={`${className} bg-black/20 rounded px-1 py-0.5`} {...props}>
                                                      {children}
                                                   </code>
                                                );
                                             }
                                          }}
                                       >
                                          {msg.content}
                                       </ReactMarkdown>

                                       {/* Reply Action: Only on Questions */}
                                       {msg.type === 'QUESTION' && (
                                          <button
                                             onClick={() => setReplyingTo(msg)}
                                             className="absolute -right-8 top-0 p-1.5 text-[#8b949e] hover:text-white bg-[#30363d] rounded-full opacity-0 group-hover/bubble:opacity-100 transition-opacity shadow-lg z-10"
                                             title="Reply to this Question"
                                          >
                                             <Send size={12} className="rotate-180" />
                                          </button>
                                       )}
                                    </div>
                                 </div>
                              </div>
                           ))}
                           <div ref={messagesEndRef} />
                        </div>

                        {/* Chat Input */}
                        <div className="p-6 pt-4 bg-transparent border-t border-[#30363d]/50 relative">
                           {/* Mention Popup */}
                           {mentionQuery !== null && filteredMembers.length > 0 && (
                              <div className="absolute bottom-full left-6 mb-2 w-64 bg-[#161b22] border border-[#30363d] rounded-xl shadow-2xl overflow-hidden z-50">
                                 <div className="px-3 py-2 text-xs font-bold text-[#8b949e] border-b border-[#30363d]">Members</div>
                                 {filteredMembers.map((member) => (
                                    <button
                                       key={member.userId}
                                       onClick={() => insertMention(member.displayName)}
                                       className="w-full text-left px-3 py-2 hover:bg-[#1f6feb] hover:text-white flex items-center gap-2 transition-colors"
                                    >
                                       <div className="w-5 h-5 rounded-full bg-gray-500 flex items-center justify-center text-[10px] text-white font-bold">
                                          {member.displayName[0]}
                                       </div>
                                       <span className="text-sm">{member.displayName}</span>
                                    </button>
                                 ))}
                              </div>
                           )}

                           {/* Reply Context Bar */}
                           {replyingTo && (
                              <div className="flex items-center justify-between bg-[#1f6feb]/10 border border-[#1f6feb]/30 rounded-t-xl mx-2 p-2 px-4 shadow-inner">
                                 <div className="text-xs text-[#58a6ff] flex items-center gap-2">
                                    <Send size={12} className="rotate-180" />
                                    Replying to <strong>{replyingTo.user}</strong>'s Question
                                 </div>
                                 <button onClick={() => setReplyingTo(null)} className="text-[#8b949e] hover:text-white"><Plus size={14} className="rotate-45" /></button>
                              </div>
                           )}

                           <div className={`bg-[#161b22] border border-[#30363d] rounded-xl p-2 shadow-lg flex flex-col gap-2 ${replyingTo ? 'rounded-t-none border-t-0' : ''}`}>
                              <textarea
                                 value={chatInput}
                                 onChange={(e) => handleInput(e.target.value)}
                                 onKeyDown={(e) => {
                                    if (e.nativeEvent.isComposing) return;
                                    if (e.key === 'Enter' && !e.shiftKey) {
                                       if (mentionQuery !== null && filteredMembers.length > 0) {
                                          e.preventDefault();
                                          insertMention(filteredMembers[0].displayName);
                                       } else {
                                          handleSendMessage(e);
                                       }
                                    }
                                 }}
                                 placeholder={
                                    currentStatus !== 'ACTIVE' ? "Meeting is not live." :
                                       replyingTo ? "Write an answer..." :
                                          isQuestionMode ? "Ask a question..." :
                                             "Type a message... (@ to mention)"
                                 }
                                 disabled={currentStatus !== 'ACTIVE'}
                                 className="w-full bg-transparent text-sm text-[#c9d1d9] placeholder-[#8b949e] p-2 focus:outline-none resize-none min-h-[44px] max-h-[120px] disabled:opacity-50 disabled:cursor-not-allowed"
                              />
                              <div className="flex justify-between items-center px-2 pb-1">
                                 <div className="flex gap-2 text-[#8b949e]">
                                    {/* Feature: Question Mode Toggle */}
                                    <button
                                       onClick={() => setIsQuestionMode(!isQuestionMode)}
                                       className={`p-1 rounded transition-colors ${isQuestionMode ? 'text-[#d29922] bg-[#d29922]/10' : 'hover:text-white hover:bg-[#30363d]'}`}
                                       title="Ask a Question"
                                    >
                                       <CircleDot size={18} />
                                    </button>
                                    <div className="w-px h-4 bg-[#30363d] mx-1"></div>
                                    <button className="hover:text-white p-1 rounded hover:bg-[#30363d] transition-colors"><Image size={18} /></button>
                                    <button className="hover:text-white p-1 rounded hover:bg-[#30363d] transition-colors"><Paperclip size={18} /></button>
                                    <button className="hover:text-white p-1 rounded hover:bg-[#30363d] transition-colors"><Smile size={18} /></button>
                                 </div>
                                 <button
                                    onClick={handleSendMessage}
                                    disabled={currentStatus !== 'ACTIVE' || !chatInput.trim()}
                                    className={`p-2 rounded-lg transition-all flex items-center gap-2
                                    ${currentStatus === 'ACTIVE' && chatInput.trim() ? (replyingTo ? 'bg-[#3fb950] text-[#0d1117] hover:bg-[#56d364]' : (isQuestionMode ? 'bg-[#d29922] text-[#0d1117] hover:bg-[#eac54f]' : 'bg-[#1f6feb] text-white hover:bg-[#388bfd]')) : 'bg-[#30363d] text-[#8b949e] cursor-not-allowed'}`}
                                 >
                                    <span className="text-xs font-bold px-1">{replyingTo ? 'Answer' : (isQuestionMode ? 'Ask' : 'Send')}</span>
                                    <Send size={14} />
                                 </button>
                              </div>
                           </div>
                        </div>
                     </>
                  ) : (
                     <div className="flex-1 overflow-y-auto p-8 custom-scrollbar">
                        <div className="max-w-4xl mx-auto">
                           <h2 className="text-xl font-bold text-white mb-6 flex items-center gap-2">
                              <FileText size={20} className="text-[#8b949e]" /> Meeting Record
                           </h2>
                           <div className="prose prose-invert prose-sm max-w-none bg-[#0d1117] border border-[#30363d] rounded-xl p-8 shadow-sm">
                              <ReactMarkdown>{"*No meeting record available.*"}</ReactMarkdown>
                           </div>
                        </div>
                     </div>
                  )}
               </div>

               {/* Right Pane: Agenda Tab vs Participants Tab */}
               <aside className="w-[400px] shrink-0 bg-[#161b22]/60 backdrop-blur-xl border-l border-[#30363d]/50 flex flex-col z-20 transition-all duration-300 shadow-[-10px_0_30px_rgba(0,0,0,0.3)]">

                  {/* Tab Header */}
                  <div className="h-16 border-b border-[#30363d]/50 flex items-center px-4 gap-2">
                     <button
                        onClick={() => setSidebarTab('agenda')}
                        className={`flex-1 py-2 rounded-md font-bold text-sm transition-all flex items-center justify-center gap-2 ${sidebarTab === 'agenda'
                           ? 'bg-[#30363d] text-white shadow-sm'
                           : 'text-[#8b949e] hover:text-[#c9d1d9] hover:bg-[#30363d]/50'
                           }`}
                     >
                        <CircleDot size={16} className={sidebarTab === 'agenda' ? "text-[#a371f7]" : ""} />
                        Agenda
                        {issues.length > 0 && <span className="bg-[#a371f7]/20 text-[#a371f7] text-[10px] px-1.5 rounded-full">{issues.length}</span>}
                     </button>
                     <button
                        onClick={() => setSidebarTab('participants')}
                        className={`flex-1 py-2 rounded-md font-bold text-sm transition-all flex items-center justify-center gap-2 ${sidebarTab === 'participants'
                           ? 'bg-[#30363d] text-white shadow-sm'
                           : 'text-[#8b949e] hover:text-[#c9d1d9] hover:bg-[#30363d]/50'
                           }`}
                     >
                        <Users size={16} className={sidebarTab === 'participants' ? "text-[#58a6ff]" : ""} />
                        Participants
                        <span className="bg-[#1f6feb]/20 text-[#58a6ff] text-[10px] px-1.5 rounded-full">{meetingDetail.members.length}</span>
                     </button>
                  </div>

                  <div className="flex-1 overflow-y-auto p-4 space-y-3 custom-scrollbar">
                     {sidebarTab === 'agenda' ? (
                        issues.length === 0 ? (
                           <div className="text-center py-10 text-[#8b949e] border border-dashed border-[#30363d] rounded-xl">
                              No agenda items.
                           </div>
                        ) : (
                           issues.map(issue => (
                              <IssueItem key={issue.id} issue={issue} />
                           ))
                        )
                     ) : (
                        // Participants List
                        // Participants List
                        <div className="space-y-4">
                           {/* Import teamMembers at top of file needed? It is already used in Team.tsx, let's assume availability or add import manually if needed. Wait, I need to check imports first using view_file... actually I can add import in a separate block if missing. I'll assume current context and map teamMembers. Wait, I need to make sure teamMembers is imported in Meeting.tsx first. */
                              // Better to use a multi-step approach: 1. Add import, 2. Replace list.
                           }
                           {/* Let's just do the list logic here assuming I added import. */
                              teamMembers.map((member) => {
                                 const isMe = member.userId === currentUser.id;
                                 const isLeader = member.role === 'LEADER';
                                 // Simulate Online Status (Random for others, True for Me)
                                 const isOnline = isMe || [2, 3].includes(member.userId);

                                 return (
                                    <div key={member.userId} className={`flex items-center gap-3 p-3 border border-[#30363d] rounded-xl transition-colors ${isMe ? 'bg-[#1f6feb]/10 border-[#1f6feb]/30' : 'bg-[#0d1117]/40 hover:bg-[#161b22]/80'}`}>
                                       <div className={`w-10 h-10 rounded-full flex items-center justify-center text-sm font-bold text-white shadow-inner ${isMe ? 'bg-[#1f6feb]' : 'bg-gradient-to-br from-blue-500 to-purple-500'}`}>
                                          {member.displayName.substring(0, 1)}
                                       </div>
                                       <div>
                                          <div className="flex items-center gap-2">
                                             <span className={`font-bold ${isMe ? 'text-[#58a6ff]' : 'text-[#c9d1d9]'}`}>{member.displayName}</span>
                                             {isMe && <span className="text-[10px] bg-[#1f6feb]/20 text-[#58a6ff] px-1.5 py-0.5 rounded border border-[#1f6feb]/40 font-bold">ME</span>}
                                          </div>
                                          <div className="text-xs text-[#8b949e]">{member.email}</div>
                                       </div>

                                       {/* Right Side: Role & Status */}
                                       <div className="ml-auto flex items-center gap-3">
                                          {isLeader ? (
                                             <span className="text-[10px] border border-[#d29922]/40 bg-[#d29922]/10 text-[#d29922] px-2 py-0.5 rounded font-bold">LEADER</span>
                                          ) : (
                                             <span className="text-[10px] border border-[#30363d] bg-[#161b22] text-[#8b949e] px-2 py-0.5 rounded font-bold">MEMBER</span>
                                          )}

                                          {/* Status Dot */}
                                          <div className="relative group/status">
                                             <div className={`w-2.5 h-2.5 rounded-full ${isOnline ? 'bg-[#3fb950] shadow-[0_0_8px_#3fb950]' : 'bg-[#30363d] border border-[#8b949e]/30'}`}></div>
                                             <span className="absolute right-0 top-4 scale-0 group-hover/status:scale-100 bg-[#161b22] border border-[#30363d] text-xs text-[#c9d1d9] px-2 py-1 rounded transition-transform whitespace-nowrap z-50">
                                                {isOnline ? 'Online' : 'Offline'}
                                             </span>
                                          </div>
                                       </div>
                                    </div>
                                 );
                              })
                           }
                        </div>
                     )}
                  </div>
               </aside>
            </div>
         </main>
      </div>
   );
};

export default MeetingPage;