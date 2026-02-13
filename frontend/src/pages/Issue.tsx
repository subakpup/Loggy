import { useState, useRef, useEffect, useMemo, useCallback } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { ChevronRight, Plus, Send, Settings, User, GitBranch, ArrowLeft, Info, MessageSquare, HelpCircle, CheckSquare, GitPullRequest, PenSquare, Link, Trash2, RefreshCw, X, FileText, PenTool, Bell } from 'lucide-react';
import type { CommitType } from '../types';
import { Sidebar } from '../components/layout';
import { NotificationDropdown, Avatar } from '../components/common';
import { useNotificationContext } from '../contexts/NotificationContext';
import { CreateBranchModal, EditIssueModal, CreatePRModal, PRReviewModal } from '../components/issue';
import Whiteboard from '../components/whiteboard/Whiteboard';
import {
   getIssueDetail, getBranches, createBranch, joinBranch, updateIssue, reopenIssue, getDecisionRecordStatus,
   type IssueDetailResponse, type BranchResponse, type DecisionStatusResponse
} from '../api';
import { getMeetingDetail, type MeetingDetailResponse } from '../api/meeting';
import { useTeams } from '../contexts/TeamContext';
import { useWebSocket } from '../hooks/useWebSocket';
import { useIssueEvents } from '../hooks/useIssueEvents';
import { useIssueStatusEvents } from '../hooks/useIssueStatusEvents';
import { useAuth } from '../contexts/AuthContext';
import { useUI } from '../contexts/UIContext';
import { getChatHistory } from '../api/chat';
import { buildAvatarColorMap, getAvatarColor } from '../utils/avatarColors';

const IssuePage = () => {
   const navigate = useNavigate();
   const { teamId, meetingId, issueId } = useParams();
   const numericIssueId = Number(issueId);
   const numericMeetingId = Number(meetingId);
   const { teams } = useTeams();
   const teamName = teams.find(t => t.id === Number(teamId))?.name || '팀';
   const { user: currentUser } = useAuth();
   const { setIsBranchChatOpen } = useUI();

   // Cleanup: reset branch chat state when leaving page
   useEffect(() => {
      return () => {
         setIsBranchChatOpen(false);
      };
   }, [setIsBranchChatOpen]);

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
   const [isCreatePROpen, setIsCreatePROpen] = useState(false);
   const [isReviewPROpen, setIsReviewPROpen] = useState(false);
   const [isEditIssueOpen, setIsEditIssueOpen] = useState(false);
   const [decisionStatus, setDecisionStatus] = useState<DecisionStatusResponse | null>(null);

   // Notification State
   const [isNotiOpen, setIsNotiOpen] = useState(false);
   const {
      notifications,
      unreadCount,
      markAsRead,
      deleteNoti,
      markAllRead,
      deleteAll,
      refreshNotifications,
      getNotificationLink
   } = useNotificationContext();

   useEffect(() => {
      refreshNotifications();
   }, [refreshNotifications]);

   // Whiteboard State
   const [isIssueWhiteboardOpen, setIsIssueWhiteboardOpen] = useState(false);
   const [isBranchWhiteboardOpen, setIsBranchWhiteboardOpen] = useState(false);

   // Data State
   const [issueDetail, setIssueDetail] = useState<IssueDetailResponse | null>(null);
   const [branches, setBranches] = useState<BranchResponse[]>([]);
   const [meetingDetail, setMeetingDetail] = useState<MeetingDetailResponse | null>(null);

   const memberAvatarColors = useMemo(() => {
      return buildAvatarColorMap(meetingDetail?.members, numericMeetingId);
   }, [meetingDetail, numericMeetingId]);

   const getMemberAvatarColor = useCallback(
      (userId?: number | string) => getAvatarColor(memberAvatarColors, userId),
      [memberAvatarColors]
   );

   // Track previous branchWsMessages length for commit count updates
   const prevBranchMsgCountRef = useRef(0);

   // Reply State (for QUESTION -> ANSWER)
   const [replyTo, setReplyTo] = useState<{ id: number; user: string; content: string } | null>(null);
   const [branchReplyTo, setBranchReplyTo] = useState<{ id: number; user: string; content: string } | null>(null);

   // Real-time branch sync - refresh branches when events received
   const refreshBranches = useCallback(async () => {
      try {
         const branchList = await getBranches(numericIssueId);
         setBranches(branchList);
      } catch (e) {
         console.error('Failed to refresh branches', e);
      }
   }, [numericIssueId]);

   useIssueEvents(numericIssueId, refreshBranches);

   // Issue 상태 변경 이벤트 구독 (다른 사용자가 PR 생성 시 실시간 반영)
   useIssueStatusEvents(numericIssueId, (event) => {
      if (event.eventType === 'STATUS_CHANGED' && issueDetail) {
         setIssueDetail({ ...issueDetail, status: event.data.status });
         // 안건이 종료되면 화이트보드 자동 닫기
         if (event.data.status !== 'OPEN') {
            setIsIssueWhiteboardOpen(false);
            setIsBranchWhiteboardOpen(false);
         }
      }
   });

   // Issue 채팅용 WebSocket
   const {
      messages: wsMessages,
      sendMessage,
      setInitialMessages,
      prependMessages
   } = useWebSocket('ISSUE', numericIssueId);

   // 무한 스크롤 state
   const [isLoadingHistory, setIsLoadingHistory] = useState(false);
   const [hasMoreHistory, setHasMoreHistory] = useState(true);
   const [oldestSeq, setOldestSeq] = useState<number | null>(null);

   // 브랜치 채팅용 별도 훅 (activeBranch 변경 시 재연결)
   const {
      messages: branchWsMessages,
      sendMessage: sendBranchMessage,
      setInitialMessages: setBranchInitialMessages,
   } = useWebSocket('BRANCH', activeBranch?.id || 0);

   // Refs
   const messagesEndRef = useRef<HTMLDivElement>(null);
   const branchMessagesEndRef = useRef<HTMLDivElement>(null);
   const chatContainerRef = useRef<HTMLDivElement>(null);
   const shouldScrollToBottom = useRef(true);

   // Update branch commit count when new commit messages arrive in branch chat
   useEffect(() => {
      if (!activeBranch) {
         prevBranchMsgCountRef.current = 0;
         return;
      }
      const prevCount = prevBranchMsgCountRef.current;
      const currentCount = branchWsMessages.length;
      if (currentCount > prevCount && prevCount > 0) {
         // Count new commits (not NONE, not SYSTEM) among newly added messages
         const newMessages = branchWsMessages.slice(prevCount);
         const newCommits = newMessages.filter(msg =>
            msg.chatType && (msg.chatType as string) !== 'NONE' && (msg.chatType as string) !== 'SYSTEM'
         ).length;
         if (newCommits > 0) {
            setBranches(prev => prev.map(b =>
               b.id === activeBranch.id ? { ...b, commitCount: b.commitCount + newCommits } : b
            ));
         }
      }
      prevBranchMsgCountRef.current = currentCount;
   }, [branchWsMessages.length, activeBranch]);

   // Fetch Data
   useEffect(() => {
      if (!numericIssueId || !numericMeetingId) return;
      // ... (기존 데이터 로딩 유지)
      const fetchData = async () => {
         try {
            const [issueData, branchList, meetingData] = await Promise.all([
               getIssueDetail(numericIssueId),
               getBranches(numericIssueId),
               getMeetingDetail(numericMeetingId)
            ]);
            setIssueDetail(issueData);
            setBranches(branchList);
            setMeetingDetail(meetingData);
         } catch (error) {
            console.error("Failed to fetch issue data:", error);
         }
      };
      fetchData();
   }, [numericIssueId, numericMeetingId]);

   // Decision Status Polling
   useEffect(() => {
      // Only poll for decision record if the issue is CLOSED (implying decision process started)
      if (!numericIssueId || issueDetail?.status !== 'CLOSED') return;

      const checkStatus = async () => {
         try {
            const status = await getDecisionRecordStatus(numericIssueId);
            setDecisionStatus(status);

            // Stop polling if completed or failed
            if (status.status === 'COMPLETED' || status.status === 'FAILED') {
               return true; // stop
            }
         } catch (e) {
            console.error("Failed to check decision status", e);
         }
         return false;
      };

      // Initial check
      checkStatus();

      // Poll every 5s if processing
      const interval = setInterval(async () => {
         const stop = await checkStatus();
         if (stop) clearInterval(interval);
      }, 5000);

      return () => clearInterval(interval);
   }, [numericIssueId, issueDetail?.status]);



   // 초기 Issue 채팅 히스토리 로드 (최신 50개)
   useEffect(() => {
      if (!numericIssueId) return;
      const loadInitialHistory = async () => {
         try {
            // beforeSeq 없이 호출하면 최신 메시지 반환 (Backend 로직)
            const history = await getChatHistory('ISSUE', numericIssueId, 0, 50);
            if (history.length > 0) {
               setInitialMessages(history); // useWebSocket 훅의 setInitialMessages 사용
               // seq 중 가장 작은 값 찾기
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
   }, [numericIssueId, setInitialMessages]);

   // 스크롤 핸들러 (무한 스크롤)
   const handleScroll = async () => {
      const container = chatContainerRef.current;
      if (!container || isLoadingHistory || !hasMoreHistory || !oldestSeq) return;

      if (container.scrollTop === 0) {
         setIsLoadingHistory(true);
         const currentScrollHeight = container.scrollHeight;

         try {
            // oldestSeq보다 작은(오래된) 메시지 요청
            const olderMessages = await getChatHistory('ISSUE', numericIssueId, 0, 50, oldestSeq);

            if (olderMessages.length > 0) {
               prependMessages(olderMessages); // useWebSocket 훅의 prepend 사용

               const minSeq = Math.min(...olderMessages.map(m => m.seq || Number.MAX_SAFE_INTEGER));
               setOldestSeq(minSeq);
               setHasMoreHistory(olderMessages.length >= 50);

               // 스크롤 위치 유지
               requestAnimationFrame(() => {
                  if (container) {
                     container.scrollTop = container.scrollHeight - currentScrollHeight;
                  }
               });
               shouldScrollToBottom.current = false;
            } else {
               setHasMoreHistory(false);
            }
         } catch (error) {
            console.error("Failed to load older messages:", error);
         } finally {
            setIsLoadingHistory(false);
         }
      }
   };

   // 브랜치 전환 시 히스토리 로드 (기존 유지, 추후 브랜치 작업 시 수정)
   useEffect(() => {
      if (!activeBranch) return;
      const loadBranchHistory = async () => {
         try {
            const history = await getChatHistory('BRANCH', activeBranch.id, 0, 50);
            setBranchInitialMessages(history);
         } catch (e) {
            console.error("Failed to load branch chat history", e);
         }
      };
      loadBranchHistory();
   }, [activeBranch?.id, setBranchInitialMessages]);

   // WS 메시지를 UI 형식으로 변환
   const messages = useMemo(() => {
      return wsMessages.map((msg, idx) => {
         // Look up user name from meeting members
         const member = meetingDetail?.members.find(m => String(m.userId) === String(msg.userId));
         const senderName = member ? member.displayName : (String(msg.userId) === String(currentUser?.id) ? (currentUser?.name || '나') : `사용자 ${msg.userId}`);

         return {
            id: msg.id ?? msg.seq ?? idx,
            user: senderName,
            avatarColor: getMemberAvatarColor(msg.userId),
            content: msg.content,
            timestamp: msg.sendAt
               ? new Date(msg.sendAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
               : '지금',
            type: (msg.chatType as CommitType) || 'NONE',
            refChatId: msg.refChatId,
         };
      });
   }, [wsMessages, currentUser, meetingDetail, getMemberAvatarColor]);

   // 브랜치 메시지 변환
   const branchMessages = useMemo(() => {
      if (!activeBranch) return [];
      return branchWsMessages.map((msg, idx) => {
         // Look up user name from meeting members
         const member = meetingDetail?.members.find(m => String(m.userId) === String(msg.userId));
         const senderName = member ? member.displayName : (String(msg.userId) === String(currentUser?.id) ? (currentUser?.name || '나') : `사용자 ${msg.userId}`);

         return {
            id: msg.id ?? msg.seq ?? idx,
            user: senderName,
            avatarColor: getMemberAvatarColor(msg.userId),
            content: msg.content,
            timestamp: msg.sendAt
               ? new Date(msg.sendAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
               : '지금',
            type: (msg.chatType as CommitType) || 'NONE',
            refChatId: msg.refChatId,
         };
      });
   }, [branchWsMessages, currentUser, activeBranch, meetingDetail, getMemberAvatarColor]);

   // Handlers
   const scrollToBottom = (ref: React.RefObject<HTMLDivElement>) => {
      if (shouldScrollToBottom.current) {
         ref.current?.scrollIntoView({ behavior: "smooth" });
      }
   };

   // 메시지 갱신 시 스크롤 제어
   useEffect(() => {
      // 새 메시지가 오면 (길이가 늘어나면)
      if (messages.length > 0) {
         scrollToBottom(messagesEndRef as React.RefObject<HTMLDivElement>);
         // 내가 보낸 메시지거나 스크롤이 이미 바닥에 있었다면 shouldScrollToBottom을 true로 설정하는 로직 필요
         // 여기서는 단순화하여 항상 true로 두되, infinite scroll 시에는 false로 막음
         if (!isLoadingHistory) {
            shouldScrollToBottom.current = true;
         }
      }
   }, [messages, isLoadingHistory]);
   useEffect(() => { scrollToBottom(branchMessagesEndRef as React.RefObject<HTMLDivElement>); }, [branchMessages]);

   const handleMainSend = (e: React.FormEvent) => {
      e.preventDefault();
      if (!messageInput.trim() || !currentUser) return;

      // 답글 모드: ANSWER 타입 + refChatId (msg.id = DB id)
      if (replyTo) {
         sendMessage(messageInput, currentUser.id, 'ANSWER', replyTo.id);
         setReplyTo(null);
      } else {
         const chatType = selectedTag === 'NONE' ? null : selectedTag;
         sendMessage(messageInput, currentUser.id, chatType);
      }

      setMessageInput("");
      setSelectedTag('NONE');
   };

   const handleBranchSend = (e: React.FormEvent) => {
      e.preventDefault();
      if (!branchInput.trim() || !currentUser || !activeBranch) return;

      // 답글 모드: ANSWER 타입 + refChatId (msg.id = DB id)
      if (branchReplyTo) {
         sendBranchMessage(branchInput, currentUser.id, 'ANSWER', branchReplyTo.id);
         setBranchReplyTo(null);
      } else {
         const chatType = selectedBranchTag === 'NONE' ? null : selectedBranchTag;
         sendBranchMessage(branchInput, currentUser.id, chatType);
      }

      setBranchInput("");
      setSelectedBranchTag('NONE');
   };

   const handleCreateBranch = async (name: string, description: string) => {
      if (!numericIssueId) return;
      try {
         const newBranch = await createBranch(numericIssueId, { name, description });
         setBranches([newBranch, ...branches]);
         setIsCreateBranchOpen(false);
      } catch (error) {
         console.error("Failed to create branch:", error);
         alert("의견 생성에 실패했습니다. 다시 시도해 주세요.");
      }
   };

   const handleUpdateIssue = async (name: string, detail: string) => {
      if (!numericIssueId || !issueDetail) return;
      try {
         const updatedIssue = await updateIssue(numericIssueId, { name, detail });
         setIssueDetail(updatedIssue);
      } catch (error) {
         console.error("Failed to update issue:", error);
         alert("안건 업데이트에 실패했습니다.");
      }
   };

   const handleDeleteIssue = () => {
      alert("안건 삭제는 아직 서버에서 지원하지 않습니다.");
   };

   const handleReopenIssue = async () => {
      if (!numericIssueId) return;
      try {
         await reopenIssue(numericIssueId);
         const updatedIssue = await getIssueDetail(numericIssueId);
         setIssueDetail(updatedIssue);
         setIsSettingsOpen(false);
      } catch (error) {
         console.error("Failed to reopen issue:", error);
         alert("안건을 다시 여는 데 실패했습니다.");
      }
   };


   const openBranchChat = async (branch: BranchResponse) => {
      try {
         await joinBranch(branch.id);
         setActiveBranch(branch);
         setSidebarMode('CHAT');
         setIsBranchChatOpen(true);
      } catch (error) {
         console.error("Failed to join branch:", error);
         // TODO: Handle error UI
      }
   };

   const backToBranchList = () => {
      setSidebarMode('LIST');
      setActiveBranch(null);
      setIsBranchChatOpen(false);
      refreshBranches(); // 서버에서 최신 commitCount 반영
   };
   const toggleBranchSelection = (id: number) => {
      setSelectedBranchIds(prev => prev.includes(id) ? prev.filter(bid => bid !== id) : [...prev, id]);
   };

   const handlePRCreated = () => {
      setSelectedBranchIds([]);
      // PR 생성 성공 시 issueDetail 상태를 IN_REVIEW로 변경
      if (issueDetail) {
         setIssueDetail({ ...issueDetail, status: 'IN_REVIEW' });
      }
   };

   const toggleMainTag = (type: CommitType) => setSelectedTag(prev => prev === type ? 'NONE' : type);
   const toggleBranchTag = (type: CommitType) => setSelectedBranchTag(prev => prev === type ? 'NONE' : type);

   const getTagStyle = (type: CommitType) => {
      switch (type) {
         case 'INFO': return { bg: 'bg-[#1f6feb]/20', border: 'border-[#58a6ff]', text: 'text-[#58a6ff]', icon: <Info size={14} /> };
         case 'OPINION': return { bg: 'bg-[#238636]/20', border: 'border-[#3fb950]', text: 'text-[#3fb950]', icon: <MessageSquare size={14} /> };
         case 'QUESTION': return { bg: 'bg-[#d29922]/20', border: 'border-[#d29922]', text: 'text-[#d29922]', icon: <HelpCircle size={14} /> };
         case 'ANSWER': return { bg: 'bg-[#a371f7]/20', border: 'border-[#a371f7]', text: 'text-[#a371f7]', icon: <MessageSquare size={14} /> };
         case 'TODO': return { bg: 'bg-[#bd561d]/20', border: 'border-[#f78166]', text: 'text-[#f78166]', icon: <CheckSquare size={14} /> };
         case 'SYSTEM': return { bg: 'bg-[#30363d]/20', border: 'border-[#8b949e]', text: 'text-[#8b949e]', icon: null };
         default: return { bg: '', border: '', text: '', icon: null };
      }
   };

   const getTagLabel = (type: CommitType) => {
      switch (type) {
         case 'INFO': return '정보';
         case 'OPINION': return '입장';
         case 'QUESTION': return '질문';
         case 'ANSWER': return '답변';
         case 'TODO': return '할 일';
         case 'SYSTEM': return '시스템';
         default: return type;
      }
   };

   const getIssueStatusLabel = (status?: string) => {
      switch (status) {
         case 'OPEN': return '진행 중';
         case 'CLOSED': return '종료';
         case 'IN_REVIEW': return '검토 중';
         default: return status || '';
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

         {/* Create PR Modal */}
         {issueDetail && isCreatePROpen && (
            <CreatePRModal
               isOpen={isCreatePROpen}
               onClose={() => setIsCreatePROpen(false)}
               issueDetail={issueDetail}
               selectedBranchIds={selectedBranchIds}
               branches={branches}
               onSuccess={handlePRCreated}
            />
         )}

         {/* PR Review Modal */}
         {issueDetail && isReviewPROpen && (
            <PRReviewModal
               isOpen={isReviewPROpen}
               onClose={() => setIsReviewPROpen(false)}
               issueId={issueDetail.id}
               issueName={issueDetail.name}
               branches={branches}
               onReviewed={(accepted) => {
                  if (accepted) {
                     setIssueDetail({ ...issueDetail, status: 'CLOSED' });
                  } else {
                     setIssueDetail({ ...issueDetail, status: 'OPEN' });
                  }
                  setIsReviewPROpen(false);
               }}
            />
         )}

         {/* Main Content Area */}
         <main className="flex-1 flex flex-col min-w-0 z-10 relative">
            {/* Header - Consistent with Meeting.tsx */}
            <header className="h-16 px-8 flex items-center justify-between backdrop-blur-sm bg-transparent border-b border-[#30363d]/30 relative z-50">
               <nav className="flex items-center text-sm text-[#8b949e]">
                  <span onClick={() => navigate('/main')} className="hover:text-white cursor-pointer transition-colors">메인</span>
                  <ChevronRight size={16} className="mx-2" />
                  <span onClick={() => navigate(`/team/${teamId}`)} className="hover:text-white cursor-pointer transition-colors">{teamName}</span>
                  <ChevronRight size={16} className="mx-2" />
                  <span onClick={() => navigate(`/team/${teamId}/meeting/${meetingId}`)} className="hover:text-white cursor-pointer transition-colors">{meetingDetail?.name || '회의'}</span>
                  <ChevronRight size={16} className="mx-2" />
                  <span className="font-bold text-white flex items-center gap-3" title={issueDetail?.detail}>
                     {issueDetail ? (
                        <>
                           #{issueDetail.id} {issueDetail.name}
                           <span className={`text-[10px] px-1.5 py-0.5 rounded-full border font-normal
                              ${issueDetail.status === 'OPEN' ? 'bg-[#238636]/20 text-[#3fb950] border-[#238636]/40' :
                                 issueDetail.status === 'CLOSED' ? 'bg-[#da3633]/20 text-[#ff7b72] border-[#da3633]/40' :
                                    'bg-[#1f6feb]/20 text-[#58a6ff] border-[#1f6feb]/40'}`}>
                              {getIssueStatusLabel(issueDetail.status)}
                           </span>
                           {issueDetail.maintainer && (
                              <span className="flex items-center gap-1 text-xs text-[#8b949e] font-normal ml-2 border-l border-[#30363d] pl-3">
                                 <User size={12} />
                                 결정권자: <span className="text-[#c9d1d9]">{issueDetail.maintainer.displayName}</span>
                              </span>
                           )}
                        </>
                     ) : '불러오는 중...'}
                  </span>
               </nav>

               <div className="flex items-center gap-3 relative">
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
                        getNotificationLink={getNotificationLink}
                     />
                  </div>

                  {/* Whiteboard Toggle - only when OPEN */}
                  {issueDetail?.status === 'OPEN' && (
                     <button
                        onClick={() => setIsIssueWhiteboardOpen(!isIssueWhiteboardOpen)}
                        className={`p-2 rounded-md transition-all ${isIssueWhiteboardOpen ? 'bg-[#a371f7] text-white' : 'text-[#8b949e] hover:text-white hover:bg-[#a371f7]/20'}`}
                        title="화이트보드 토글"
                     >
                        <PenTool size={18} />
                     </button>
                  )}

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
                              {issueDetail?.status === 'OPEN' && (
                                 <button
                                    onClick={() => { setIsSettingsOpen(false); setIsEditIssueOpen(true); }}
                                    className="w-full text-left px-3 py-2 text-sm text-[#c9d1d9] hover:bg-[#1f6feb]/20 hover:text-white rounded-lg flex items-center gap-2 transition-colors"
                                 >
                                    <PenSquare size={14} /> 안건 수정
                                 </button>
                              )}
                              <button
                                 onClick={() => {
                                    navigator.clipboard.writeText(window.location.href);
                                    setIsSettingsOpen(false);
                                    alert('링크가 클립보드에 복사되었습니다!');
                                 }}
                                 className="w-full text-left px-3 py-2 text-sm text-[#c9d1d9] hover:bg-[#1f6feb]/20 hover:text-white rounded-lg flex items-center gap-2 transition-colors"
                              >
                                 <Link size={14} /> 링크 복사
                              </button>
                           </div>
                           <div className="h-px bg-[#30363d] my-1 mx-1"></div>
                           <div className="p-1">
                              {issueDetail?.status === 'CLOSED' && (
                                 <button
                                    onClick={handleReopenIssue}
                                    className="w-full text-left px-3 py-2 text-sm text-[#3fb950] hover:bg-[#238636]/20 rounded-lg flex items-center gap-2 transition-colors"
                                 >
                                    <RefreshCw size={14} /> 안건 다시 열기
                                 </button>
                              )}
                              <button
                                 onClick={() => { setIsSettingsOpen(false); handleDeleteIssue(); }}
                                 className="w-full text-left px-3 py-2 text-sm text-[#f78166] hover:bg-[#da3633]/20 hover:text-[#ff7b72] rounded-lg flex items-center gap-2 transition-colors"
                              >
                                 <Trash2 size={14} /> 안건 삭제
                              </button>
                           </div>
                        </div>
                     </>
                  )}
               </div>
            </header>

            {/* Chat Content */}
            <div className="flex-1 flex overflow-hidden">
               <div className="flex-1 flex flex-col relative min-w-0">
                  {/* Messages */}
                  <div
                     className="flex-1 overflow-y-auto px-6 py-4 space-y-6 relative transition-colors duration-300"
                     ref={chatContainerRef}
                     onScroll={handleScroll}
                  >
                     {/* Whiteboard Overlay - 메시지 영역 내부 */}
                     {isIssueWhiteboardOpen && (
                        <Whiteboard
                           scopeType="ISSUE"
                           scopeId={numericIssueId}
                           enabled={isIssueWhiteboardOpen}
                        />
                     )}
                     {isLoadingHistory && (
                        <div className="flex justify-center p-2">
                           <div className="animate-spin rounded-full h-4 w-4 border-b-2 border-white"></div>
                        </div>
                     )}
                     {messages.map((msg) => {
                        const isCommit = msg.type !== 'NONE' && msg.type !== 'SYSTEM';
                        const style = getTagStyle(msg.type);
                        const isSystem = msg.type === 'SYSTEM' || msg.user === 'System';

                        // Find referenced message for ANSWER
                        const refMsg = msg.type === 'ANSWER' && msg.refChatId
                           ? messages.find(m => m.id === msg.refChatId)
                           : null;

                        return (
                           <div key={msg.id} className={`flex gap-4 ${isSystem ? 'justify-center' : ''} ${isIssueWhiteboardOpen ? 'opacity-60 pointer-events-none' : ''}`}>
                              {!isSystem && (
                                 <Avatar name={msg.user} avatarColor={msg.avatarColor} size="md" className="flex-shrink-0" />
                              )}
                              {isSystem ? (
                                 <div className="bg-[#161b22]/80 text-[#8b949e] text-xs px-4 py-1.5 rounded-full border border-[#30363d]">{msg.content}</div>
                              ) : (
                                 <div className="flex flex-col max-w-[85%]">
                                    <div className="flex items-baseline gap-2 mb-1 pl-1">
                                       <span className="text-sm font-bold text-[#c9d1d9]">{msg.user}</span>
                                       <span className="text-xs text-[#8b949e]">{msg.timestamp}</span>
                                    </div>

                                    {/* Commit Style Preservation */}
                                    {isCommit ? (
                                       <div className={`rounded-xl border ${style.border} bg-[#0d1117]/80 overflow-hidden shadow-[0_0_15px_rgba(0,0,0,0.5)] group`} id={`msg-${msg.id}`}>
                                          <div className={`flex items-center gap-2 px-4 py-2 text-xs font-bold ${style.bg} ${style.text} border-b ${style.border} backdrop-blur-sm`}>
                                             {msg.type === 'ANSWER' && refMsg ? (
                                                <div className="flex items-center gap-2 w-full cursor-pointer hover:underline" onClick={() => document.getElementById(`msg-${refMsg.id}`)?.scrollIntoView({ behavior: 'smooth', block: 'center' })}>
                                                   <div className="flex items-center gap-1 shrink-0">
                                                      {style.icon}
                                                      <span>{refMsg.user}님께:</span>
                                                   </div>
                                                   <span className="truncate font-normal opacity-80 min-w-0 flex-1">"{refMsg.content}"</span>
                                                </div>
                                             ) : (
                                                <>
                                                   {style.icon} {getTagLabel(msg.type)}
                                                </>
                                             )}
                                          </div>



                                          <div className="px-4 py-3 text-sm text-[#c9d1d9] leading-relaxed relative">
                                             {msg.content}
                                             {/* Hover visual cue */}
                                             <div className={`absolute top-0 bottom-0 left-0 w-1 ${style.bg.replace('/20', '')} opacity-0 group-hover:opacity-100 transition-opacity`}></div>
                                          </div>
                                          {/* QUESTION 타입일 때 답글 버튼 표시 - ANSWER로 명칭 변경 및 색상 통일 */}
                                          {msg.type === 'QUESTION' && (
                                             <button
                                                onClick={() => setReplyTo({ id: msg.id, user: msg.user, content: msg.content })}
                                                className="w-full text-left px-4 py-2 text-[10px] text-[#d29922] hover:text-[#eac54f] hover:bg-[#d29922]/10 flex items-center gap-1 border-t border-[#30363d]/30 transition-colors"
                                             >
                                                <MessageSquare size={10} /> 답변
                                             </button>
                                          )}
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
                     {issueDetail?.status === 'CLOSED' || issueDetail?.status === 'IN_REVIEW' ? (
                        <div className="bg-[#161b22] border border-[#30363d] rounded-xl p-4 text-center">
                           <p className="text-sm text-[#8b949e]">
                              이 안건은 {issueDetail?.status === 'CLOSED' ? '종료' : '검토 중'}입니다. 채팅이 비활성화됩니다.
                           </p>
                        </div>
                     ) : (
                        <div className="bg-[#161b22] border border-[#30363d] rounded-xl shadow-lg flex flex-col overflow-hidden w-full">
                           {/* 답글 대상 표시 */}
                           {replyTo && (
                              <div className="px-3 py-2 text-xs font-bold bg-[#a371f7]/20 text-[#a371f7] border-b border-[#a371f7] flex items-center gap-2 max-w-full">
                                 <HelpCircle size={12} className="shrink-0" />
                                 <span className="shrink-0">{replyTo.user}님께 답글:</span>
                                 <span className="italic truncate flex-1 min-w-0 font-normal opacity-80">"{replyTo.content}"</span>
                                 <button onClick={() => setReplyTo(null)} className="hover:text-white transition-colors shrink-0 ml-auto p-1 hover:bg-[#a371f7]/20 rounded">
                                    <X size={12} />
                                 </button>
                              </div>
                           )}

                           <div className="p-2 flex flex-col gap-2">
                              {/* Commit Type Toggles (답글 모드가 아닐 때만 표시) */}
                              {!replyTo && (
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
                                             {getTagLabel(type)}
                                          </button>
                                       );
                                    })}
                                 </div>
                              )}

                              <form onSubmit={handleMainSend} className="flex gap-2">
                                 <input type="text" value={messageInput} onChange={(e) => setMessageInput(e.target.value)}
                                    placeholder={replyTo ? '답글을 입력하세요...' : `메시지 입력 (${selectedTag === 'NONE' ? '채팅' : getTagLabel(selectedTag)})...`}
                                    className="flex-1 bg-transparent text-sm text-[#c9d1d9] placeholder-[#8b949e] px-3 py-2 focus:outline-none"
                                 />
                                 <button type="submit" disabled={!messageInput.trim()} className={`p-2 rounded-lg transition-colors ${messageInput.trim() ? 'bg-[#1f6feb] text-white hover:bg-[#388bfd]' : 'bg-[#30363d] text-[#8b949e]'}`}>
                                    <Send size={14} />
                                 </button>
                              </form>
                           </div>
                        </div>
                     )}
                  </div>
               </div>

               {/* Right Sidebar (Branches) */}
               <aside className="w-[400px] shrink-0 bg-[#161b22]/60 backdrop-blur-xl border-l border-[#30363d]/50 flex flex-col z-20 transition-all duration-300 shadow-[-10px_0_30px_rgba(0,0,0,0.3)]">
                  {/* Sidebar Header */}
                  <div className="h-16 border-b border-[#30363d]/50 flex items-center px-4 justify-between bg-[#161b22]/50">
                     <div className="flex items-center gap-2 font-bold text-sm text-[#c9d1d9] flex-1 min-w-0">
                        {sidebarMode === 'CHAT' && activeBranch ? (
                           <>
                              <button onClick={backToBranchList} className="hover:bg-[#30363d] p-1 rounded-md text-[#8b949e] hover:text-white"><ArrowLeft size={16} /></button>
                              <span className="truncate max-w-[150px]">{activeBranch.name}</span>
                           </>
                        ) : (
                           <>
                              <GitBranch size={16} className="text-[#a371f7]" />
                              <span>의견</span>
                              <span className="bg-[#30363d] text-[#8b949e] text-xs px-2 py-0.5 rounded-full">{branches.length}</span>
                           </>
                        )}
                     </div>
                     {/* Branch Whiteboard Toggle - only when OPEN */}
                     {sidebarMode === 'CHAT' && activeBranch && issueDetail?.status === 'OPEN' && (
                        <button
                           onClick={() => setIsBranchWhiteboardOpen(!isBranchWhiteboardOpen)}
                           className={`p-1.5 ml-2 rounded-md transition-all shrink-0 ${isBranchWhiteboardOpen ? 'bg-[#a371f7] text-white' : 'text-[#8b949e] hover:text-white hover:bg-[#a371f7]/20'}`}
                           title="의견 화이트보드 토글"
                        >
                           <PenTool size={16} />
                        </button>
                     )}
                  </div>

                  {/* Branch List Content */}
                  {sidebarMode === 'LIST' && (
                     <div className="flex-1 overflow-y-auto p-4 space-y-3 scrollbar-thin scrollbar-thumb-[#30363d]">
                        {/* CTA - Dynamic based on Status */}
                        <div className="p-3 rounded-lg border border-[#30363d] bg-[#161b22]/50 mb-4">
                           {issueDetail?.status === 'OPEN' ? (
                              selectedBranchIds.length > 0 ? (
                                 <button onClick={() => setIsCreatePROpen(true)} className="w-full py-2 text-xs font-bold text-white bg-[#238636] rounded-md hover:bg-[#2ea043] flex items-center justify-center gap-2 transition-all">
                                    <GitPullRequest size={14} /> 결정 제안 만들기 ({selectedBranchIds.length})
                                 </button>
                              ) : (
                                 <button
                                    onClick={() => setIsCreateBranchOpen(true)}
                                    className="w-full py-2 text-xs font-bold text-[#c9d1d9] bg-[#30363d]/50 hover:bg-[#30363d] rounded-md flex items-center justify-center gap-2 transition-colors"
                                 >
                                    <Plus size={14} /> 새 의견
                                 </button>
                              )
                           ) : issueDetail?.status === 'IN_REVIEW' ? (
                              currentUser?.id === issueDetail.maintainer?.id ? (
                                 <button
                                    onClick={() => setIsReviewPROpen(true)}
                                    className="w-full py-2 text-xs font-bold text-white bg-[#a371f7] rounded-md hover:bg-[#b088ff] flex items-center justify-center gap-2 transition-all"
                                 >
                                    <GitPullRequest size={14} /> 결정 제안 검토
                                 </button>
                              ) : (
                                 <div className="w-full py-2 text-xs font-bold text-[#8b949e] bg-[#161b22] border border-[#30363d] rounded-md flex items-center justify-center gap-2 cursor-not-allowed">
                                    <GitPullRequest size={14} /> 검토 대기
                                 </div>
                              )
                           ) : decisionStatus?.status === 'COMPLETED' ? (
                              <button
                                 onClick={() => navigate(`/team/${teamId}/meeting/${meetingId}/decision/${numericIssueId}`)}
                                 className="w-full py-2 text-xs font-bold text-white bg-[#1f6feb] rounded-md hover:bg-[#388bfd] flex items-center justify-center gap-2 transition-all"
                              >
                                 <FileText size={14} /> 결정문 보기
                              </button>
                           ) : (
                              <div className="flex items-center justify-center gap-2 text-xs text-[#c9d1d9] py-2 px-3 rounded-md border border-[#1f6feb]/60 bg-[#1b2230] animate-pulse">
                                 <RefreshCw size={12} className="animate-spin text-[#58a6ff]" />
                                 결정문 생성 중...
                              </div>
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
                                          <span>{branch.commitCount} 핵심 발언</span>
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
                     <div className="flex-1 flex flex-col relative overflow-hidden">
                        <div className={`flex-1 overflow-y-auto p-4 space-y-4 relative ${isBranchWhiteboardOpen ? '' : 'bg-[#0d1117]'}`}>
                           {/* Branch Whiteboard - 메시지 영역 내부 */}
                           {isBranchWhiteboardOpen && (
                              <Whiteboard
                                 scopeType="BRANCH"
                                 scopeId={activeBranch.id}
                                 enabled={isBranchWhiteboardOpen}
                              />
                           )}
                           {/* Chat Messages - Reusing Logic */}
                           {branchMessages.map((msg) => {
                              const isCommit = msg.type !== 'NONE';
                              const style = getTagStyle(msg.type);

                              // Find referenced message for ANSWER
                              const refMsg = msg.type === 'ANSWER' && msg.refChatId
                                 ? branchMessages.find(m => m.id === msg.refChatId)
                                 : null;

                              return (
                                 <div key={msg.id} className={`flex gap-3 ${msg.user === 'System' ? 'justify-center' : ''} ${isBranchWhiteboardOpen ? 'opacity-60 pointer-events-none' : ''}`}>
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

                                          {/* Referenced Context for ANSWER - Above Message REMOVED */}

                                          {isCommit ? (
                                             <div className={`rounded-lg border ${style.border} bg-[#161b22]`} id={`branch-msg-${msg.id}`}>
                                                <div className={`flex items-center gap-1.5 px-2 py-1 text-[10px] font-bold ${style.bg} ${style.text} border-b ${style.border}`}>
                                                   {msg.type === 'ANSWER' && refMsg ? (
                                                      <div className="flex items-center gap-1 w-full cursor-pointer hover:underline" onClick={() => document.getElementById(`branch-msg-${refMsg.id}`)?.scrollIntoView({ behavior: 'smooth', block: 'center' })}>
                                                         <div className="flex items-center gap-1 shrink-0">
                                                            {style.icon}
                                                            <span>{refMsg.user}님께:</span>
                                                         </div>
                                                         <span className="truncate min-w-0 flex-1 opacity-80 font-normal">"{refMsg.content}"</span>
                                                      </div>
                                                   ) : (
                                                      <>
                                                         {style.icon} {getTagLabel(msg.type)}
                                                      </>
                                                   )}
                                                </div>
                                                <div className="p-2 text-xs text-[#c9d1d9]">{msg.content}</div>
                                                {/* QUESTION 타입일 때 ANSWER 버튼 표시 */}
                                                {msg.type === 'QUESTION' && (
                                                   <button
                                                      onClick={() => setBranchReplyTo({ id: msg.id, user: msg.user, content: msg.content })}
                                                      className="w-full text-left px-2 py-1 text-[10px] text-[#d29922] hover:text-[#eac54f] hover:bg-[#d29922]/10 flex items-center gap-1 border-t border-[#30363d]/30 transition-colors"
                                                   >
                                                      <MessageSquare size={10} /> 답변
                                                   </button>
                                                )}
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
                           {issueDetail?.status === 'CLOSED' || issueDetail?.status === 'IN_REVIEW' ? (
                              <div className="bg-[#161b22] border border-[#30363d] rounded-xl p-3 text-center">
                                 <p className="text-xs text-[#8b949e]">
                                    채팅이 비활성화됩니다.
                                 </p>
                              </div>
                           ) : (
                              <div className="bg-[#161b22] border border-[#30363d] rounded-xl shadow-lg flex flex-col overflow-hidden w-full">
                                 {/* Reply Context Bar for Branch - Moved to Top */}
                                 {branchReplyTo && (
                                    <div className="px-3 py-2 text-xs font-bold bg-[#a371f7]/20 text-[#a371f7] border-b border-[#a371f7] flex items-center gap-2 max-w-full">
                                       <HelpCircle size={12} className="shrink-0" />
                                       <span className="shrink-0">Reply to {branchReplyTo.user}:</span>
                                       <span className="italic truncate flex-1 min-w-0 font-normal opacity-80">"{branchReplyTo.content}"</span>
                                       <button onClick={() => setBranchReplyTo(null)} className="hover:text-white transition-colors shrink-0 ml-auto p-1 hover:bg-[#a371f7]/20 rounded">
                                          <X size={12} />
                                       </button>
                                    </div>
                                 )}

                                 <div className="p-2 flex flex-col gap-2">
                                    {!branchReplyTo && (
                                       <div className="flex gap-1.5 overflow-x-auto pb-1 scrollbar-none px-1">
                                          {(['INFO', 'OPINION', 'QUESTION', 'TODO'] as CommitType[]).map(type => {
                                             const style = getTagStyle(type);
                                             const isSelected = selectedBranchTag === type;
                                             return (
                                                <button key={type} onClick={() => toggleBranchTag(type)}
                                                   className={`px-2 py-0.5 rounded text-[10px] font-bold border transition-all flex items-center gap-1 shrink-0
                                                      ${isSelected ? `${style.bg} ${style.border} ${style.text} ring-1 ring-opacity-50` : `bg-[#0d1117] text-[#8b949e] border-[#30363d] hover:border-[#8b949e] hover:text-[#c9d1d9]`}`}>
                                                   {type === 'INFO' && <Info size={10} />}
                                                   {type === 'OPINION' && <MessageSquare size={10} />}
                                                   {type === 'QUESTION' && <HelpCircle size={10} />}
                                                   {type === 'TODO' && <CheckSquare size={10} />}
                                                   {getTagLabel(type)}
                                                </button>
                                             );
                                          })}
                                       </div>
                                    )}

                                    <form onSubmit={handleBranchSend} className="relative flex">
                                       <input type="text" value={branchInput} onChange={(e) => setBranchInput(e.target.value)}
                                          className="flex-1 bg-transparent text-xs text-[#c9d1d9] placeholder-[#8b949e] px-2 py-2 focus:outline-none"
                                          placeholder={branchReplyTo ? '답글을 입력하세요...' : "메시지..."}
                                       />
                                       <button type="submit" disabled={!branchInput.trim()}
                                          className={`p-1.5 rounded-lg transition-colors mr-1 ${branchInput.trim() ? 'bg-[#1f6feb] text-white hover:bg-[#388bfd]' : 'bg-[#30363d] text-[#8b949e]'}`}>
                                          <Send size={12} />
                                       </button>
                                    </form>
                                 </div>
                              </div>
                           )}
                        </div>
                     </div>
                  )}
               </aside>
            </div>
         </main>
      </div>
   );
};

export default IssuePage;
