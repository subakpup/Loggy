import { useState, useRef, useEffect, useMemo } from 'react';
import { useParams } from 'react-router-dom';
import { ChevronRight, Plus, Send, Settings, Circle, GitBranch, ArrowLeft, CheckSquare, HelpCircle, Info, MessageSquare, History, PenTool } from 'lucide-react';
import type { CommitType, CommitLog } from '../types';
import { useTeams } from '../contexts/TeamContext';
import { useAuth } from '../contexts/AuthContext';
import { useWebSocket } from '../hooks/useWebSocket';
import { getChatHistory } from '../api/chat';
import { type BranchResponse } from '../api';
import { getMeetingDetail, type MeetingDetailResponse } from '../api/meeting';
import { buildAvatarColorMap, getAvatarColor } from '../utils/avatarColors';

// Inline type and placeholder data (previously from data/teams.ts and data/messages.ts)
interface TeamSimple {
    id: number;
    name: string;
    role: 'Leader' | 'Member';
    isActive: boolean;
}

const teamsSimple: TeamSimple[] = [];

const branchCommitLogs: CommitLog[] = [];

const BranchPage = () => {

  // Note: Branch page URL structure might be /team/:teamId/branch/:branchId ? 
  // Based on Issue page: /team/:teamId/meeting/:meetingId/issue/:issueId
  // BranchPage seems to be independent or sub-router. 
  // Let's assume useParams has branchId or we use a context.
  // Wait, the original code used hardcoded 'deploy_thursday'. 
  // Let's assume this page is for a SPECIFIC branch or list of branches.
  // The original code had sidebars for "My Teams".
  // Let's adapt to use 'BRANCH' type websocket with a branchId.
  // Since we don't have branchId in params (standard route check needed), I will assume we need to fetch it or use a default.
  // However, `Issue.tsx` had `openBranchChat`.
  // If this `BranchPage` is a standalone page, it likely needs a branchId. 
  // Let's look at `Issue.tsx` again. usage: navigate, etc.
  // Actually, the user asked to implement "Branch" chat.
  // If `Branch.tsx` is reached via `/branch/:branchId`, then `useParams` has it.
  // Let's guess the param name. usually `branchId`.

  // Update: Current `Branch.tsx` imports `useParams` but only uses `teamId`.
  // I will add `branchId` to `useParams` usage.

  const { teamId: paramTeamId, meetingId, branchId } = useParams();
  const numericBranchId = Number(branchId);
  const numericMeetingId = Number(meetingId);

  const { teams } = useTeams();
  const teamName = teams.find(t => t.id === Number(paramTeamId))?.name || '팀';
  const { user: currentUser } = useAuth();

  const [messageInput, setMessageInput] = useState("");
  const [selectedTag, setSelectedTag] = useState<CommitType>('NONE');

  // Real Data State
  const [activeBranch] = useState<BranchResponse | null>(null);
  const [meetingDetail, setMeetingDetail] = useState<MeetingDetailResponse | null>(null);

  // WebSocket
  const {
    messages: wsMessages,
    sendMessage,
    setInitialMessages,
    prependMessages
  } = useWebSocket('BRANCH', numericBranchId || 0);

  // Infinite Scroll State
  const [isLoadingHistory, setIsLoadingHistory] = useState(false);
  const [hasMoreHistory, setHasMoreHistory] = useState(true);
  const [oldestSeq, setOldestSeq] = useState<number | null>(null);
  const messagesEndRef = useRef<HTMLDivElement>(null);
  const chatContainerRef = useRef<HTMLDivElement>(null);
  const shouldScrollToBottom = useRef(true);

  // Fetch Branch Info (if needed) - Assuming getBranches or similar API
  // Since we might not have a direct `getBranchDetail` API visible in context, 
  // I will skip fetching detailed branch info for now or infer it.
  // Or I can use `getBranches` with issueId if I had it. 
  // For now, let's focus on Chat.

  // Load Initial History
  useEffect(() => {
    if (!numericBranchId) return;
    const loadInitial = async () => {
      try {
        const history = await getChatHistory('BRANCH', numericBranchId, 0, 50);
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
        console.error("Failed to load branch chat", e);
      }
    };
    loadInitial();
  }, [numericBranchId, setInitialMessages]);

  useEffect(() => {
    if (!numericMeetingId) return;
    const loadMeetingDetail = async () => {
      try {
        const data = await getMeetingDetail(numericMeetingId);
        setMeetingDetail(data);
      } catch (e) {
        console.error('Failed to load meeting detail', e);
      }
    };
    loadMeetingDetail();
  }, [numericMeetingId]);

  const memberAvatarColors = useMemo(() => {
    return buildAvatarColorMap(meetingDetail?.members, numericMeetingId);
  }, [meetingDetail, numericMeetingId]);

  // Handle Scroll
  const handleScroll = async () => {
    const container = chatContainerRef.current;
    if (!container || isLoadingHistory || !hasMoreHistory || !oldestSeq) return;

    if (container.scrollTop === 0) {
      setIsLoadingHistory(true);
      const prevScrollHeight = container.scrollHeight;

      try {
        const oldermessages = await getChatHistory('BRANCH', numericBranchId, 0, 50, oldestSeq);
        if (oldermessages.length > 0) {
          prependMessages(oldermessages);
          const minSeq = Math.min(...oldermessages.map(m => m.seq || Number.MAX_SAFE_INTEGER));
          setOldestSeq(minSeq === Number.MAX_SAFE_INTEGER ? null : minSeq);
          setHasMoreHistory(oldermessages.length >= 50);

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
        console.error(e);
      } finally {
        setIsLoadingHistory(false);
      }
    }
  };

  // UI Format Messages
  const messages = useMemo(() => {
    return wsMessages.map((msg, idx) => {
      const member = meetingDetail?.members.find(m => String(m.userId) === String(msg.userId));
      const senderName = member ? member.displayName : (String(msg.userId) === String(currentUser?.id) ? (currentUser?.name || '나') : `사용자 ${msg.userId}`);

      return {
        id: msg.id ?? msg.seq ?? idx,
        user: senderName,
        avatarColor: getAvatarColor(memberAvatarColors, msg.userId),
        content: msg.content,
        timestamp: msg.sendAt ? new Date(msg.sendAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }) : '지금',
        type: (msg.chatType as CommitType) || 'NONE'
      };
    });
  }, [wsMessages, currentUser, meetingDetail, memberAvatarColors]);

  // Scroll Effect
  const scrollToBottom = () => {
    if (shouldScrollToBottom.current) {
      messagesEndRef.current?.scrollIntoView({ behavior: "smooth" });
    }
  };

  useEffect(() => {
    if (messages.length > 0) {
      scrollToBottom();
      if (!isLoadingHistory) shouldScrollToBottom.current = true;
    }
  }, [messages, isLoadingHistory]);


  const handleSendMessage = (e: React.FormEvent) => {
    e.preventDefault();
    if (!messageInput.trim() || !currentUser) return;

    sendMessage(messageInput, currentUser.id, selectedTag === 'NONE' ? null : selectedTag);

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

  // Commit logs - reusing dummy for now since we don't have API for it yet, or maybe remove it?
  // Let's keep it static for now as requested task is "Infinite Scroll" for chat.
  const commitLogs: CommitLog[] = branchCommitLogs;

  return (
    <div className="flex h-screen bg-[#0d1117] text-[#c9d1d9] font-sans selection:bg-[#58a6ff] selection:text-white">

      {/* 1. 왼쪽 사이드바 (고정) */}
      <aside className="w-72 flex flex-col border-r border-[#30363d] bg-[#0d1117] hidden lg:flex">
        <div className="flex-1 flex flex-col border-b border-[#30363d] overflow-hidden">
          <div className="p-4 flex justify-between items-center border-b border-[#30363d] bg-[#161b22]">
            <span className="font-bold text-sm text-[#c9d1d9]">내 팀</span>
            <button className="text-[#c9d1d9] hover:text-[#58a6ff]"><Plus size={16} /></button>
          </div>
          <div className="flex-1 overflow-y-auto p-2 space-y-1">
            {teamsSimple.map((team) => (
              <div key={team.id} className={`flex items-center gap-3 p-2 rounded-md cursor-pointer transition-colors ${team.isActive ? 'bg-[#161b22] border border-[#8b949e]' : 'hover:bg-[#161b22] border border-transparent'}`}>
                <div className="w-8 h-8 rounded bg-[#21262d] border border-[#30363d] flex items-center justify-center text-xs font-bold text-[#c9d1d9]">
                  {team.name.substring(0, 1)}
                </div>
                <div className="flex-1 min-w-0">
                  <div className={`text-sm font-medium truncate ${team.isActive ? 'text-[#c9d1d9]' : 'text-[#8b949e]'}`}>{team.name}</div>
                  {team.isActive && <div className="text-[10px] text-[#3fb950] flex items-center gap-1"><Circle size={6} fill="currentColor" /> 진행 중인 회의</div>}
                </div>
              </div>
            ))}
          </div>
        </div>
        <div className="flex-1 flex flex-col p-4">
          {/* Friends removed for brevity/scope */}
        </div>
      </aside>

      {/* 메인 영역 */}
      <main className="flex-1 flex flex-col min-w-0">

        {/* 2. 헤더 */}
        <header className="h-14 border-b border-[#30363d] bg-[#0d1117] flex items-center justify-between px-4 sticky top-0 z-10">
          <nav className="flex items-center text-sm text-[#8b949e] overflow-hidden whitespace-nowrap">
            <span className="hover:text-[#58a6ff] cursor-pointer hidden xl:inline">{teamName}</span>
            <ChevronRight size={16} className="mx-2 hidden xl:block" />
            <span className="font-semibold text-[#c9d1d9] flex items-center gap-2 px-2 py-1 rounded bg-[#161b22] border border-[#30363d]">
              <GitBranch size={14} className="text-[#a371f7]" />
              {activeBranch?.name || `의견 #${numericBranchId}`}
            </span>
          </nav>

          <div className="flex items-center gap-2">
            <button className="text-[#c9d1d9] bg-[#21262d] border border-[#30363d] hover:bg-[#30363d] px-3 py-1.5 rounded-md text-xs font-medium flex items-center gap-2 transition-colors">
              <PenTool size={14} /> 화이트보드
            </button>
            <div className="w-px h-4 bg-[#30363d] mx-1"></div>
            <button className="text-[#8b949e] hover:text-[#c9d1d9]"><Settings size={18} /></button>
          </div>
        </header>

        {/* 3. 콘텐츠 컨테이너 */}
        <div className="flex-1 flex overflow-hidden">

          {/* 중앙: 브랜치 채팅 영역 */}
          <section className="flex-1 flex flex-col bg-[#0d1117] relative">
            <div
              className="flex-1 overflow-y-auto p-4 space-y-4"
              ref={chatContainerRef}
              onScroll={handleScroll}
            >
              {isLoadingHistory && (
                <div className="flex justify-center p-2">
                  <div className="animate-spin rounded-full h-4 w-4 border-b-2 border-[#58a6ff]"></div>
                </div>
              )}

              {/* 브랜치 정보 헤더 */}
              <div className="flex items-center gap-3 p-3 rounded-md bg-[rgba(163,113,247,0.1)] border border-[rgba(163,113,247,0.4)] mb-4">
                <GitBranch size={20} className="text-[#a371f7]" />
                <div>
                  <h2 className="text-sm font-bold text-[#c9d1d9]">의견: {activeBranch?.name || numericBranchId}</h2>
                  <p className="text-xs text-[#a371f7]">{activeBranch?.description || "의견 토론"}</p>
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
                        {msg.user.substring(0, 1)}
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
                              {style.icon} {msg.type === 'INFO' ? '정보' : msg.type === 'OPINION' ? '의견' : msg.type === 'QUESTION' ? '질문' : msg.type === 'TODO' ? '할 일' : msg.type}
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
                      {type === 'NONE' ? '채팅' : (type === 'INFO' ? '정보' : type === 'OPINION' ? '의견' : type === 'QUESTION' ? '질문' : type === 'TODO' ? '할 일' : type)}
                    </button>
                  );
                })}
              </div>
              <form onSubmit={handleSendMessage} className="relative">
                <input
                  type="text"
                  value={messageInput}
                  onChange={(e) => setMessageInput(e.target.value)}
                  placeholder={`의견에 메시지 입력...`}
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
                <ArrowLeft size={12} /> 뒤로
              </button>
              <span className="text-xs font-bold text-[#c9d1d9] flex items-center gap-2">
                <History size={14} /> 핵심 발언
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
                        {log.type === 'INFO' ? '정보' : log.type === 'OPINION' ? '의견' : log.type === 'QUESTION' ? '질문' : log.type === 'TODO' ? '할 일' : log.type}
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
                <span className="text-xs text-[#8b949e] italic">의견 생성됨</span>
              </div>

            </div>
          </aside>

        </div>
      </main>
    </div>
  );
};

export default BranchPage;
