import { useState, useEffect, useMemo, useRef, useCallback } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { ChevronRight, Square, Clock, Users, FileText, CheckCircle2, CircleDot, Send, GitBranch, FolderTree, Play, Plus, Bell } from 'lucide-react';
import ReactMarkdown from 'react-markdown';
import { Prism as SyntaxHighlighter } from 'react-syntax-highlighter';
import { oneDark } from 'react-syntax-highlighter/dist/esm/styles/prism';
import { Sidebar } from '../components/layout';
import { NotificationDropdown } from '../components/common';
import { useNotificationContext } from '../contexts/NotificationContext';
import {
   getMeetingDetail,
   startMeeting,
   endMeeting,
   joinMeeting,
   type MeetingDetailResponse
} from '../api/meeting';
import {
   getIssues,
   createIssue,
   createSubIssue,
   type IssueListResponse,
   type IssueCreateRequest,
   type SubIssueCreateRequest
} from '../api/issue';
import { CreateIssueModal } from '../components/meeting/CreateIssueModal';
import { useWebSocket } from '../hooks/useWebSocket';
import { useMeetingEvents } from '../hooks/useMeetingEvents';
import { useMeetingStatus, type MeetingStatusEvent } from '../hooks/useMeetingStatus';
import { useUserStatus, type UserStatusEvent } from '../hooks/useUserStatus';
import { useAuth } from '../contexts/AuthContext';
import { useTeams } from '../contexts/TeamContext';
import { getChatHistory } from '../api/chat';
import { buildAvatarColorMap, getAvatarColor } from '../utils/avatarColors';

const MeetingPage = () => {
   const navigate = useNavigate();
   const { teamId, meetingId } = useParams();
   const numericMeetingId = Number(meetingId);
   const { user: currentUser } = useAuth();
   const { teams } = useTeams();
   const teamName = teams.find(t => t.id === Number(teamId))?.name || '팀';

   // API State
   const [meetingDetail, setMeetingDetail] = useState<MeetingDetailResponse | null>(null);
   const [issues, setIssues] = useState<IssueListResponse[]>([]);
   const [loading, setLoading] = useState(true);

   // Notification State
   const [isNotiOpen, setIsNotiOpen] = useState(false);
   const {
      notifications,
      unreadCount,
      markAsRead,
      deleteNoti,
      markAllRead,
      deleteAll,
      refreshNotifications
   } = useNotificationContext();

   useEffect(() => {
      refreshNotifications();
   }, [refreshNotifications]);

   // Modal State
   const [isCreateIssueModalOpen, setIsCreateIssueModalOpen] = useState(false);
   const [isCreatingIssue, setIsCreatingIssue] = useState(false);

   // WebSocket for chat
   const { messages: wsMessages, sendMessage, prependMessages, setInitialMessages } = useWebSocket('MEETING', numericMeetingId);

   // Real-time issue sync - refresh issues when events received
   const refreshIssues = useCallback(async () => {
      try {
         const updatedIssues = await getIssues(numericMeetingId);
         setIssues(Array.isArray(updatedIssues) ? updatedIssues : []);
      } catch (e) {
         console.error('Failed to refresh issues', e);
      }
   }, [numericMeetingId]);

   useMeetingEvents(numericMeetingId, refreshIssues);

   // Real-time meeting status sync
   const handleMeetingStatusChange = useCallback((event: MeetingStatusEvent) => {
      setMeetingDetail(prev => {
         if (!prev) return null;
         return {
            ...prev,
            status: event.status as "CREATED" | "STARTED" | "FINISHED",
            startedAt: event.startedAt || prev.startedAt,
            finishedAt: event.finishedAt || prev.finishedAt
         };
      });
   }, []);

   useMeetingStatus(numericMeetingId, handleMeetingStatusChange);

   // Real-time user status sync
   const handleUserStatusChange = useCallback((event: UserStatusEvent) => {
      setMeetingDetail(prev => {
         if (!prev) return null;
         return {
            ...prev,
            members: prev.members.map(member =>
               member.userId === event.userId
                  ? { ...member, status: event.status }
                  : member
            )
         };
      });
   }, []);

   useUserStatus(handleUserStatusChange);

   // Infinite Scroll State
   const [isLoadingHistory, setIsLoadingHistory] = useState(false);
   const [hasMoreHistory, setHasMoreHistory] = useState(true);
   const [oldestSeq, setOldestSeq] = useState<number | null>(null);
   const chatContainerRef = useRef<HTMLDivElement>(null);
   const shouldScrollToBottom = useRef(true);

   const memberAvatarColors = useMemo(() => {
      return buildAvatarColorMap(meetingDetail?.members, numericMeetingId);
   }, [meetingDetail, numericMeetingId]);

   const getMemberAvatarColor = useCallback(
      (userId?: number | string) => getAvatarColor(memberAvatarColors, userId),
      [memberAvatarColors]
   );

   // Convert WS messages to UI format
   const messages = useMemo(() => {
      return wsMessages.map((msg, idx) => {
         const member = meetingDetail?.members.find(m => String(m.userId) === String(msg.userId));
         const senderName = member ? member.displayName : (String(msg.userId) === String(currentUser?.id) ? (currentUser?.name || '나') : `사용자 ${msg.userId}`);
         const isMe = String(msg.userId) === String(currentUser?.id);

         const avatarColor = getAvatarColor(memberAvatarColors, msg.userId);

         return {
            id: msg.seq || idx,
            userId: msg.userId,
            user: senderName,
            isMe: isMe, // Helper for UI
            content: msg.content,
            chatType: msg.chatType,
            sendAt: msg.sendAt ? new Date(msg.sendAt) : new Date(),
            timestamp: msg.sendAt ? new Date(msg.sendAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }) : new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
            avatarColor: avatarColor,
         };
      });
   }, [wsMessages, currentUser, meetingDetail, memberAvatarColors]);


   // Sidebar Tab State (Agenda vs Participants)
   const [sidebarTab, setSidebarTab] = useState<'agenda' | 'participants'>('agenda');

   // State for "Live" timer simulation


   // Chat State
   const [chatInput, setChatInput] = useState("");

   // Mention State
   const [mentionQuery, setMentionQuery] = useState<string | null>(null);

   const filteredMembers = useMemo(() => {
      if (mentionQuery === null || !meetingDetail) return [];
      return meetingDetail.members.filter(m => m.displayName.toLowerCase().includes(mentionQuery.toLowerCase()));
   }, [mentionQuery, meetingDetail]);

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
            const meetingData = await getMeetingDetail(numericMeetingId);
            setMeetingDetail(meetingData);

            // Fetch issues separately to handle errors gracefully
            try {
               const issuesData = await getIssues(numericMeetingId);
               setIssues(Array.isArray(issuesData) ? issuesData : []);
            } catch (issueErr) {
               console.error("Failed to load issues", issueErr);
               setIssues([]);
            }
         } catch (e) {
            console.error("Failed to load meeting", e);
         } finally {
            setLoading(false);
         }
      };
      init();
   }, [numericMeetingId]);

   // Load initial chat history
   useEffect(() => {
      if (!numericMeetingId) return;
      const loadInitialHistory = async () => {
         try {
            const history = await getChatHistory('MEETING', numericMeetingId, 0, 50);
            if (history.length > 0) {
               setInitialMessages(history);
               const minSeq = Math.min(...history.map(m => m.seq || Number.MAX_SAFE_INTEGER));
               setOldestSeq(minSeq === Number.MAX_SAFE_INTEGER ? null : minSeq);
               setHasMoreHistory(history.length >= 50);
               shouldScrollToBottom.current = true;
            } else {
               setHasMoreHistory(false);
            }
         } catch (e) {
            console.error("Failed to load chat history", e);
         }
      };
      loadInitialHistory();
   }, [numericMeetingId, setInitialMessages]);

   // Load more history on scroll to top
   const handleChatScroll = async () => {
      const container = chatContainerRef.current;
      if (!container || isLoadingHistory || !hasMoreHistory || !oldestSeq) return;

      if (container.scrollTop === 0) {
         setIsLoadingHistory(true);
         const prevScrollHeight = container.scrollHeight;

         try {
            // Fetch messages older than oldestSeq
            const olderMessages = await getChatHistory('MEETING', numericMeetingId, 0, 50, oldestSeq);

            if (olderMessages.length > 0) {
               prependMessages(olderMessages);

               // Find min seq
               const minSeq = Math.min(...olderMessages.map(m => m.seq || Number.MAX_SAFE_INTEGER));
               setOldestSeq(minSeq === Number.MAX_SAFE_INTEGER ? null : minSeq);

               setHasMoreHistory(olderMessages.length >= 50);

               // Restore scroll position
               requestAnimationFrame(() => {
                  if (container) {
                     container.scrollTop = container.scrollHeight - prevScrollHeight;
                  }
               });
               shouldScrollToBottom.current = false;
            } else {
               setHasMoreHistory(false);
            }
         } catch (e) {
            console.error("Failed to load more history", e);
         } finally {
            setIsLoadingHistory(false);
         }
      }
   };


   // removed manual messages state, using wsMessages derived

   const messagesEndRef = useRef<HTMLDivElement>(null);



   // Helper for robust status check
   const getNormalizedStatus = (status?: string) => {
      if (!status) return 'SCHEDULED';
      const s = status.toUpperCase();
      if (['ACTIVE', 'OPEN', 'LIVE', 'RUNNING', 'STARTED'].includes(s)) return 'ACTIVE';
      if (['ENDED', 'CLOSED', 'FINISHED'].includes(s)) return 'ENDED';
      return 'SCHEDULED'; // Default to SCHEDULED for READY, PLANNED, CREATED etc.
   };

   // Helper for robust role check
   const isOwner = (role?: string) => {
      if (!role) return false;
      const r = role.toUpperCase();
      return ['OWNER', 'LEADER', 'HOST', 'CREATOR'].includes(r);
   };

   // Auto-scroll chat
   const isFirstLoad = useRef(true);
   useEffect(() => {
      let timeoutId: ReturnType<typeof setTimeout> | undefined;
      if (messagesEndRef.current) {
         if (isFirstLoad.current) {
            timeoutId = setTimeout(() => {
               messagesEndRef.current?.scrollIntoView({ behavior: 'auto' });
            }, 50);
            if (messages && messages.length > 0) isFirstLoad.current = false;
         } else {
            messagesEndRef.current.scrollIntoView({ behavior: 'smooth' });
         }
      }
      return () => {
         if (timeoutId) clearTimeout(timeoutId);
      };
   }, [messages]);



   // Actions
   const handleStartMeeting = async () => {
      if (confirm("회의를 시작하시겠습니까? 모든 참가자에게 알림이 전송됩니다.")) {
         try {
            await startMeeting(numericMeetingId);
            // Optimistic update or refetch
            setMeetingDetail(prev => prev ? { ...prev, status: 'STARTED', startedAt: new Date().toISOString() } : null);
         } catch (error: any) {
            console.error("Failed to start meeting", error);
            const errorMsg = error.response?.data?.msg || "회의 시작에 실패했습니다.";

            // Check if it's "Already Started" error and update UI automatically
            if (errorMsg.includes("이미 시작") || errorMsg.includes("already started")) {
               setMeetingDetail(prev => prev ? { ...prev, status: 'STARTED' } : null);
            } else {
               alert(errorMsg);
            }
         }
      }
   };

   const handleEndMeeting = async () => {
      if (confirm("회의를 종료하시겠습니까? 이후 읽기 전용으로 전환됩니다.")) {
         try {
            await endMeeting(numericMeetingId);
            // Navigate to team page after ending meeting
            navigate(`/team/${teamId}`);
         } catch (error: any) {
            console.error("Failed to end meeting", error);
            const errorMsg = error.response?.data?.msg || "회의 종료에 실패했습니다.";
            alert(errorMsg);
         }
      }
   };

   const handleCreateIssue = async (data: IssueCreateRequest) => {
      setIsCreatingIssue(true);
      try {
         await createIssue(numericMeetingId, data);
         // Refresh issues list
         const updatedIssues = await getIssues(numericMeetingId);
         setIssues(Array.isArray(updatedIssues) ? updatedIssues : []);
         setIsCreateIssueModalOpen(false);
      } catch (e) {
         console.error("Failed to create issue", e);
      } finally {
         setIsCreatingIssue(false);
      }
   };

   const handleCreateSubIssue = async (parentId: number, data: SubIssueCreateRequest) => {
      setIsCreatingIssue(true);
      try {
         await createSubIssue(parentId, data);
         const updatedIssues = await getIssues(numericMeetingId);
         setIssues(Array.isArray(updatedIssues) ? updatedIssues : []);
         setIsCreateIssueModalOpen(false);
      } catch (e) {
         console.error("Failed to create sub-issue", e);
      } finally {
         setIsCreatingIssue(false);
      }
   };

   const handleSendMessage = (e: React.FormEvent) => {
      e.preventDefault();
      if (!chatInput.trim() || !currentUser) return;

      // Send via WS
      sendMessage(chatInput, currentUser.id, null);

      setChatInput("");
   };


   // Derived State helpers
   const normalizedStatus = getNormalizedStatus(meetingDetail?.status);
   const currentStatus = normalizedStatus;
   const isOpen = normalizedStatus === 'ACTIVE';
   // isPlanned is true if it's NOT active and NOT ended
   const isPlanned = normalizedStatus === 'SCHEDULED';
   const isClosed = normalizedStatus === 'ENDED';

   const isLeader = String(meetingDetail?.ownerId) === String(currentUser?.id);

   // Calculate final duration if closed
   const finalDuration = useMemo(() => {
      if (isClosed && meetingDetail?.startedAt && meetingDetail?.finishedAt) {
         const start = new Date(meetingDetail.startedAt).getTime();
         const end = new Date(meetingDetail.finishedAt).getTime();
         const seconds = Math.floor((end - start) / 1000);
         const hours = Math.floor(seconds / 3600);
         const mins = Math.floor((seconds % 3600) / 60);
         const secs = seconds % 60;
         return hours > 0
            ? `${hours.toString().padStart(2, '0')}:${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}`
            : `${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}`;
      }
      return null;
   }, [isClosed, meetingDetail?.startedAt, meetingDetail?.finishedAt]);

   // Mock `info` object for backward compatibility with render code or replace usages
   // Replacing usages is better.

   const IssueItem = ({ issue, depth = 0 }: { issue: any, depth?: number }) => {
      const isClosed = issue.status === 'CLOSED';
      return (
         <div className="flex flex-col relative">
            <div
               onClick={() => navigate(`/team/${teamId}/meeting/${meetingId}/issue/${issue.id}`)}
               className={`
                     p-3 rounded-lg border border-[#30363d] 
                     hover:border-[#a371f7]/50 hover:bg-[#161b22]/80 
                     transition-all cursor-pointer group flex gap-3
                     ${depth > 0 ? 'bg-[#0d1117]/20 border-l-4 border-l-[#30363d]' : 'bg-[#0d1117]/40'}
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
                     {issue.subIssues?.length > 0 && (
                        <span className="flex items-center gap-1">
                           <FolderTree size={12} /> {issue.subIssues.length}
                        </span>
                     )}
                     <span className="ml-auto opacity-60">#{issue.id}</span>
                  </div>
               </div>
            </div>

            {/* Sub-issues container with explicit indentation and guide line */}
            {issue.subIssues && issue.subIssues.length > 0 && (
               <div className="flex flex-col mt-2 ml-4 pl-4 border-l-2 border-[#30363d]/30 space-y-2">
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

   if (!meetingDetail) return <div className="text-white p-8">회의를 찾을 수 없습니다</div>;

   return (
      <div className="flex h-screen bg-[#0d1117] text-[#c9d1d9] font-sans selection:bg-[#58a6ff] selection:text-white overflow-hidden relative">
         <div className="absolute top-0 left-0 w-[500px] h-[500px] bg-blue-500/10 rounded-full blur-[120px] pointer-events-none z-0"></div>
         <div className="absolute bottom-0 right-0 w-[500px] h-[500px] bg-purple-500/10 rounded-full blur-[120px] pointer-events-none z-0"></div>

         <Sidebar />

         <main className="flex-1 flex flex-col min-w-0 z-10 relative h-full">

            {/* Header */}
            <header className="h-16 px-8 flex items-center justify-between backdrop-blur-sm bg-transparent border-b border-[#30363d]/30 relative z-50">
               <nav className="flex items-center text-sm text-[#8b949e]">
                  <span onClick={() => navigate('/main')} className="hover:text-white cursor-pointer transition-colors">메인</span>
                  <ChevronRight size={16} className="mx-2" />
                  <span onClick={() => navigate(`/team/${teamId}`)} className="hover:text-white cursor-pointer transition-colors">{teamName}</span>
                  <ChevronRight size={16} className="mx-2" />
                  <span className="font-bold text-white">{meetingDetail.name}</span>
               </nav>

               <div className="flex items-center gap-4">
                  {/* Notification */}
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
                     <NotificationDropdown
                        isOpen={isNotiOpen}
                        onClose={() => setIsNotiOpen(false)}
                        notifications={notifications}
                        onMarkAllRead={async () => await markAllRead()}
                        onDeleteAll={async () => await deleteAll()}
                        onMarkAsRead={async (id: number) => await markAsRead(id)}
                        onDelete={async (id: number) => await deleteNoti(id)}
                     />
                  </div>
                  {/* Status Badge */}
                  {isOpen ? (
                     <div className="flex items-center gap-2 bg-[#1f6feb]/20 text-[#58a6ff] px-3 py-1 rounded-full border border-[#1f6feb]/40 animate-pulse">
                        <span className="w-2 h-2 rounded-full bg-[#58a6ff]"></span>
                        <span className="font-bold text-sm">회의중</span>
                     </div>
                  ) : isPlanned ? (
                     <div className="flex items-center gap-2 bg-[#d29922]/20 text-[#d29922] px-3 py-1 rounded-full border border-[#d29922]/40">
                        <Clock size={14} />
                        <span className="font-bold text-sm">회의예정</span>
                     </div>
                  ) : (
                     <div className="flex items-center gap-2 bg-[#238636]/20 text-[#3fb950] px-3 py-1 rounded-full border border-[#238636]/40">
                        <CheckCircle2 size={14} />
                        <span className="font-bold text-sm">회의종료</span>
                     </div>
                  )}

                  {/* Action Buttons (Start/End) */}
                  <div className="flex items-center gap-3">
                     {isLeader && isPlanned && (
                        <button
                           onClick={handleStartMeeting}
                           className="bg-[#238636] hover:bg-[#2ea043] text-white px-4 py-2 rounded-md text-sm font-bold shadow-lg transition-all flex items-center gap-2 h-9"
                        >
                           <Play size={16} fill="currentColor" /> 회의 시작
                        </button>
                     )}
                     {isLeader && isOpen && (
                        <button
                           onClick={handleEndMeeting}
                           className="bg-[#da3633] hover:bg-[#b62324] text-white px-4 py-2 rounded-md text-sm font-bold shadow-lg transition-all flex items-center gap-2 h-9"
                        >
                           <Square size={16} fill="currentColor" /> 회의 종료
                        </button>
                     )}
                     {isClosed && finalDuration && (
                        <span className="text-[#8b949e] text-sm flex items-center gap-2">
                           진행 시간: {finalDuration}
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
                        <div
                           ref={chatContainerRef}
                           onScroll={handleChatScroll}
                           className="flex-1 overflow-y-auto p-6 space-y-2"
                        >
                           {isLoadingHistory && (
                              <div className="text-center text-[#8b949e] text-sm py-2">불러오는 중...</div>
                           )}
                           {messages.map((msg, index) => {
                              const isMe = String(msg.userId) === String(currentUser?.id);
                              // Find the previous NON-SYSTEM message for sender info grouping
                              let prevMsg: typeof messages[number] | undefined = messages[index - 1];
                              // Skip system messages when checking for consecutive messages
                              if (prevMsg?.chatType === 'SYSTEM') {
                                 prevMsg = index >= 2 ? messages[index - 2] : undefined;
                              }
                              const isNewDay = !prevMsg || prevMsg.sendAt.toDateString() !== msg.sendAt.toDateString();

                              return (
                                 <div key={msg.id} className="flex flex-col">
                                    {/* Hide date separator for SYSTEM messages */}
                                    {isNewDay && msg.chatType !== 'SYSTEM' && (
                                       <div className="flex items-center gap-4 py-4">
                                          <div className="h-px bg-[#30363d] flex-1"></div>
                                          <span className="text-xs text-[#8b949e] font-medium">
                                             {msg.sendAt.toLocaleDateString(undefined, { month: 'short', day: 'numeric', weekday: 'short' })}
                                          </span>
                                          <div className="h-px bg-[#30363d] flex-1"></div>
                                       </div>
                                    )}

                                    {/* System Message Rendering */}
                                    {msg.chatType === 'SYSTEM' ? (
                                       <div className="flex justify-center my-4">
                                          <span className="bg-[#30363d]/50 text-[#8b949e] text-xs px-4 py-1.5 rounded-full border border-[#30363d] font-medium">
                                             {msg.content}
                                          </span>
                                       </div>
                                    ) : (
                                       <div className={`flex gap-3 animate-in fade-in slide-in-from-bottom-2 duration-300 mb-1 ${isMe ? 'flex-row-reverse' : ''}`}>
                                          {(!prevMsg || prevMsg.userId !== msg.userId || isNewDay) ? (
                                             <div className={`w-8 h-8 rounded-full ${msg.avatarColor} flex items-center justify-center text-white text-xs font-bold mt-1 shadow-md shrink-0`}>
                                                {msg.user.substring(0, 1)}
                                             </div>
                                          ) : (
                                             <div className="w-8 shrink-0" />
                                          )}

                                          <div className={`flex flex-col max-w-[70%] ${isMe ? 'items-end' : 'items-start'}`}>
                                             {(!prevMsg || prevMsg.userId !== msg.userId || isNewDay) && (
                                                <div className="flex items-center gap-2 mb-1 px-1">
                                                   <span className="text-xs font-bold text-[#c9d1d9]">{msg.user}</span>
                                                   <span className="text-[10px] text-[#8b949e]">{msg.timestamp}</span>
                                                </div>
                                             )}

                                             <div className={`px-4 py-2.5 rounded-2xl text-base leading-relaxed shadow-md w-full relative group/bubble
                                           ${isMe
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
                                             </div>
                                          </div>
                                       </div>
                                    )}
                                 </div>
                              )
                           })}
                           <div ref={messagesEndRef} />
                        </div>

                        {/* Chat Input */}
                        <div className="p-6 pt-4 bg-transparent border-t border-[#30363d]/50 relative">
                           {/* Mention Popup */}
                           {mentionQuery !== null && filteredMembers.length > 0 && (
                              <div className="absolute bottom-full left-6 mb-2 w-64 bg-[#161b22] border border-[#30363d] rounded-xl shadow-2xl overflow-hidden z-50">
                                 <div className="px-3 py-2 text-xs font-bold text-[#8b949e] border-b border-[#30363d]">구성원</div>
                                 {filteredMembers.map((member) => (
                                    <button
                                       key={member.userId}
                                       onClick={() => insertMention(member.displayName)}
                                       className="w-full text-left px-3 py-2 hover:bg-[#1f6feb] hover:text-white flex items-center gap-2 transition-colors"
                                    >
                                       <div className={`w-5 h-5 rounded-full ${getMemberAvatarColor(member.userId)} flex items-center justify-center text-[10px] text-white font-bold`}>
                                          {member.displayName[0]}
                                       </div>
                                       <span className="text-sm">{member.displayName}</span>
                                    </button>
                                 ))}
                              </div>
                           )}

                           <div className="bg-[#161b22] border border-[#30363d] rounded-xl p-2 shadow-lg flex flex-col gap-2">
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
                                    currentStatus !== 'ACTIVE' ? "회의가 진행 중이 아닙니다." :
                                       "메시지를 입력하세요... (@로 멘션)"
                                 }
                                 disabled={currentStatus !== 'ACTIVE'}
                                 className="w-full bg-transparent text-sm text-[#c9d1d9] placeholder-[#8b949e] p-2 focus:outline-none resize-none min-h-[44px] max-h-[120px] disabled:opacity-50 disabled:cursor-not-allowed"
                              />
                              <div className="flex justify-between items-center px-2 pb-1">
                                 <div></div>
                                 <button
                                    onClick={handleSendMessage}
                                    disabled={currentStatus !== 'ACTIVE' || !chatInput.trim()}
                                    className={`p-2 rounded-lg transition-all flex items-center gap-2
                                     ${currentStatus === 'ACTIVE' && chatInput.trim() ? 'bg-[#1f6feb] text-white hover:bg-[#388bfd]' : 'bg-[#30363d] text-[#8b949e] cursor-not-allowed'}`}
                                 >
                                    <span className="text-xs font-bold px-1">보내기</span>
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
                              <FileText size={20} className="text-[#8b949e]" /> 회의록
                           </h2>
                           <div className="prose prose-invert prose-sm max-w-none bg-[#0d1117] border border-[#30363d] rounded-xl p-8 shadow-sm">
                              <ReactMarkdown>{"*회의록이 없습니다.*"}</ReactMarkdown>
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
                        안건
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
                        참가자
                        <span className="bg-[#1f6feb]/20 text-[#58a6ff] text-[10px] px-1.5 rounded-full">{meetingDetail.members.length}</span>
                     </button>
                  </div>

                  <div className="flex-1 overflow-y-auto p-4 space-y-3 custom-scrollbar">
                     {sidebarTab === 'agenda' ? (
                        <div className="space-y-3">
                           <button
                              onClick={() => setIsCreateIssueModalOpen(true)}
                              disabled={currentStatus !== 'ACTIVE'}
                              className={`w-full flex items-center justify-center gap-2 py-2 px-4 rounded-lg font-medium text-sm transition-colors ${currentStatus === 'ACTIVE' ? 'bg-[#238636] hover:bg-[#2ea043] text-white' : 'bg-[#30363d] text-[#8b949e] cursor-not-allowed'}`}
                           >
                              <Plus size={16} />
                              {currentStatus !== 'ACTIVE' ? '회의가 진행 중이 아닙니다' : '안건 만들기'}
                           </button>
                           {issues.length === 0 ? (
                              <div className="text-center py-10 text-[#8b949e] border border-dashed border-[#30363d] rounded-xl">
                                 안건이 없습니다.
                              </div>
                           ) : (
                              issues.map(issue => (
                                 <IssueItem key={issue.id} issue={issue} />
                              ))
                           )}
                        </div>
                     ) : (
                        // Participants List
                        <div className="space-y-4">
                           {meetingDetail.members.map((member) => {
                              const isMe = String(member.userId) === String(currentUser?.id);
                              const isMemberOwner = isOwner(member.role);

                              // 상태별 색상 헬퍼 함수
                              const getStatusColor = (status: string) => {
                                 switch (status) {
                                    case 'ONLINE': return 'bg-[#3fb950] shadow-[0_0_8px_#3fb950]';
                                    case 'EMPTY': return 'bg-[#d29922] shadow-[0_0_8px_#d29922]';
                                    case 'MEETING': return 'bg-[#f85149] shadow-[0_0_8px_#f85149]';
                                    default: return 'bg-[#30363d] border border-[#8b949e]/30';
                                 }
                              };

                              const getStatusLabel = (status: string) => {
                                 switch (status) {
                                    case 'ONLINE': return '온라인';
                                    case 'EMPTY': return '자리비움';
                                    case 'MEETING': return '회의중';
                                    default: return '오프라인';
                                 }
                              };

                              return (
                                 <div key={member.userId} className={`flex items-center gap-3 p-3 border border-[#30363d] rounded-xl transition-colors ${isMe ? 'bg-[#1f6feb]/10 border-[#1f6feb]/30' : 'bg-[#0d1117]/40 hover:bg-[#161b22]/80'}`}>
                                    <div className={`w-10 h-10 rounded-full flex items-center justify-center text-sm font-bold text-white shadow-inner ${getMemberAvatarColor(member.userId)}`}>
                                       {member.displayName.substring(0, 1)}
                                    </div>
                                    <div>
                                       <div className="flex items-center gap-2">
                                          <span className={`font-bold ${isMe ? 'text-[#58a6ff]' : 'text-[#c9d1d9]'}`}>{member.displayName}</span>
                                          {isMe && <span className="text-[10px] bg-[#1f6feb]/20 text-[#58a6ff] px-1.5 py-0.5 rounded border border-[#1f6feb]/40 font-bold">나</span>}
                                       </div>
                                    </div>

                                    {/* Right Side: Role & Status */}
                                    <div className="ml-auto flex items-center gap-3">
                                       {isMemberOwner ? (
                                          <span className="text-[10px] border border-[#d29922]/40 bg-[#d29922]/10 text-[#d29922] px-2 py-0.5 rounded font-bold">회의장</span>
                                       ) : (
                                          <span className="text-[10px] border border-[#30363d] bg-[#161b22] text-[#8b949e] px-2 py-0.5 rounded font-bold">구성원</span>
                                       )}

                                       {/* Status Dot */}
                                       <div className="relative group/status">
                                          <div className={`w-2.5 h-2.5 rounded-full ${getStatusColor(member.status)}`}></div>
                                          <span className="absolute right-0 top-4 scale-0 group-hover/status:scale-100 bg-[#161b22] border border-[#30363d] text-xs text-[#c9d1d9] px-2 py-1 rounded transition-transform whitespace-nowrap z-50">
                                             {getStatusLabel(member.status)}
                                          </span>
                                       </div>
                                    </div>
                                 </div>
                              );
                           })}
                        </div>
                     )}
                  </div>
               </aside>
            </div>
         </main>

         {/* Create Issue Modal */}
         <CreateIssueModal
            isOpen={isCreateIssueModalOpen}
            onClose={() => setIsCreateIssueModalOpen(false)}
            onCreate={handleCreateIssue}
            onCreateSubIssue={handleCreateSubIssue}
            isLoading={isCreatingIssue}
            members={meetingDetail.members}
            meetingId={numericMeetingId}
         />
      </div>
   );
};

export default MeetingPage;
