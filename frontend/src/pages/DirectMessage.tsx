import React, { useState, useEffect, useRef, useCallback } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { Send, User, ChevronLeft, MoreVertical, Trash2, UserMinus, MessageSquare, Search } from 'lucide-react';
import { useAuth } from '../contexts/AuthContext';
import { Sidebar } from '../components/layout/Sidebar';
import { ChatMessageList, type ChatMessage } from '../components/chat';
import { useDmWebSocket } from '../hooks';
import {
   createOrGetDmSession,
   getDmMessages,
   markDmAsRead,
   getDmSessions,
   leaveDmSession,
   type DmMessageDto,
   type DmSessionDto
} from '../api/dm';
import { deleteFriend } from '../api/friend';
import { getUserProfile } from '../api/user';

const DirectMessage = () => {
   const { friendId: friendIdParam } = useParams();
   const friendId = friendIdParam ? Number(friendIdParam) : null;
   const navigate = useNavigate();
   const { user: currentUser } = useAuth();
   const messagesEndRef = useRef<HTMLDivElement>(null);

   // DM List State
   const [dmSessions, setDmSessions] = useState<DmSessionDto[]>([]);
   const [loadingList, setLoadingList] = useState(true);

   // Chat State
   const [sessionId, setSessionId] = useState<number | null>(null);
   const [messages, setMessages] = useState<DmMessageDto[]>([]);
   const [inputMessage, setInputMessage] = useState('');
   const [isLoading, setIsLoading] = useState(false);
   const [isMenuOpen, setIsMenuOpen] = useState(false);

   // Infinite Scroll State
   const [oldestSeq, setOldestSeq] = useState<number | null>(null);
   const [hasMore, setHasMore] = useState(true);
   const [isLoadingHistory, setIsLoadingHistory] = useState(false);
   const chatContainerRef = useRef<HTMLDivElement>(null);
   const shouldScrollToBottom = useRef(false);

   // Friend info for header (fetched separately for direct URL access)
   const [friendInfo, setFriendInfo] = useState<{ id: number; displayName: string } | null>(null);

   // Search State
   const [searchTerm, setSearchTerm] = useState("");

   // Filtered DM Sessions
   const filteredSessions = dmSessions.filter(session =>
      session.otherUserName.toLowerCase().includes(searchTerm.toLowerCase())
   );

   // 1. Load DM List (Overview)
   const loadSessions = useCallback(async () => {
      try {
         setLoadingList(true);
         const list = await getDmSessions();
         setDmSessions(list);
      } catch (error) {
         console.error('Failed to load DM sessions:', error);
      } finally {
         setLoadingList(false);
      }
   }, []);

   useEffect(() => {
      if (!friendId) {
         loadSessions();
      }
   }, [friendId, loadSessions]);

   // 2. Initialize Chat Room if friendId exists
   useEffect(() => {
      const initChat = async () => {
         if (!friendId || !currentUser) {
            setSessionId(null);
            setFriendInfo(null);
            return;
         }

         setIsLoading(true);
         try {
            // Get Session ID (creates or restores members)
            const session = await createOrGetDmSession(friendId);
            setSessionId(session.sessionId);

            // Load Messages (Latest)
            // 초기 로딩: lastSeq=0, beforeSeq=undefined -> 최신 50개 조회
            const msgs = await getDmMessages(session.sessionId, 0, 50);

            if (msgs.length > 0) {
               setMessages(msgs);
               setOldestSeq(msgs[0].seq);
               setHasMore(msgs.length >= 50);
            } else {
               setMessages([]);
               setHasMore(false);
            }

            // Mark as read
            await markDmAsRead(session.sessionId);

            // Try to find friend info from sessions first
            const existing = dmSessions.find(s => s.otherUserId === friendId);
            if (existing) {
               setFriendInfo({ id: existing.otherUserId, displayName: existing.otherUserName });
            } else {
               // Fetch user profile for direct URL access
               try {
                  const profile = await getUserProfile(friendId);
                  setFriendInfo({ id: friendId, displayName: profile.displayName });
               } catch {
                  setFriendInfo({ id: friendId, displayName: 'User' });
               }
            }
         } catch (error) {
            console.error('Failed to init DM:', error);
            navigate('/dm');
         } finally {
            setIsLoading(false);
         }
      };

      initChat();
   }, [friendId, currentUser, navigate, dmSessions]);

   // 3. WebSocket Handler - with deduplication and list update
   const handleNewMessage = useCallback((message: DmMessageDto) => {
      // Chat room view - add message if it's for current session
      if (sessionId && message.sessionId === sessionId) {
         shouldScrollToBottom.current = true;
         setMessages(prev => {
            // Deduplicate by message ID
            if (prev.some(m => m.id === message.id)) return prev;
            return [...prev, message];
         });
         markDmAsRead(sessionId).catch(console.error);
      }

      // List view - update session list when message arrives
      if (!friendId) {
         setDmSessions(prev => {
            const idx = prev.findIndex(s => s.sessionId === message.sessionId);
            if (idx >= 0) {
               // Update existing session
               const updated = [...prev];
               updated[idx] = {
                  ...updated[idx],
                  lastMessage: message.content,
                  lastMessageAt: message.sendAt,
                  unreadCount: updated[idx].unreadCount + (message.senderId !== currentUser?.id ? 1 : 0)
               };
               // Re-sort by lastMessageAt
               return updated.sort((a, b) =>
                  new Date(b.lastMessageAt || 0).getTime() - new Date(a.lastMessageAt || 0).getTime()
               );
            }
            // New session - reload full list
            loadSessions();
            return prev;
         });
      }
   }, [sessionId, friendId, currentUser?.id, loadSessions]);

   const { sendDmMessage } = useDmWebSocket(currentUser?.id, handleNewMessage);

   // 4. Send Message - optimistic update, actual message comes via WebSocket
   const handleSendMessage = async (e: React.FormEvent) => {
      e.preventDefault();
      if (!inputMessage.trim() || !sessionId || !currentUser) return;

      const messageContent = inputMessage;
      setInputMessage('');

      // Send via WebSocket (no return value - message comes back via subscription)
      shouldScrollToBottom.current = true;
      sendDmMessage(sessionId, messageContent);
   };

   // Infinite Scroll Handler
   const handleScroll = async () => {
      if (!chatContainerRef.current || isLoadingHistory || !hasMore || !sessionId || oldestSeq === null) return;

      if (chatContainerRef.current.scrollTop === 0) {
         setIsLoadingHistory(true);
         const currentScrollHeight = chatContainerRef.current.scrollHeight;

         try {
            // Fetch older messages (before oldestSeq)
            const olderMsgs = await getDmMessages(sessionId, 0, 50, oldestSeq);

            if (olderMsgs.length > 0) {
               setMessages(prev => [...olderMsgs, ...prev]);
               setOldestSeq(olderMsgs[0].seq);
               setHasMore(olderMsgs.length >= 50);

               // Restore scroll position
               requestAnimationFrame(() => {
                  if (chatContainerRef.current) {
                     chatContainerRef.current.scrollTop = chatContainerRef.current.scrollHeight - currentScrollHeight;
                  }
               });
            } else {
               setHasMore(false);
            }
         } catch (error) {
            console.error("Failed to load older messages:", error);
         } finally {
            setIsLoadingHistory(false);
         }
      }
   };

   // Scroll to bottom
   const isFirstLoad = useRef(true);

   // Reset scroll state when entering a new chat room
   useEffect(() => {
      isFirstLoad.current = true;
   }, [friendId]);

   useEffect(() => {
      let timeoutId: ReturnType<typeof setTimeout> | undefined;
      if (messagesEndRef.current) {
         if (isFirstLoad.current) {
            // Defer scroll to ensure DOM render completion
            timeoutId = setTimeout(() => {
               if (messagesEndRef.current) {
                  messagesEndRef.current.scrollIntoView({ behavior: 'auto' });
               }
            }, 50);

            if (messages.length > 0) isFirstLoad.current = false;
         } else if (shouldScrollToBottom.current) {
            messagesEndRef.current.scrollIntoView({ behavior: 'smooth' });
            shouldScrollToBottom.current = false;
         }
      }
      return () => {
         if (timeoutId) clearTimeout(timeoutId);
      };
   }, [messages, friendId]);

   // Handle Leave Chat
   const handleLeaveChat = async () => {
      if (!sessionId) return;
      if (window.confirm("대화방을 나가시겠습니까? 목록에서 삭제되지만 대화 내용은 유지됩니다.")) {
         try {
            await leaveDmSession(sessionId);
            navigate('/dm');
         } catch (error) {
            console.error("Failed to leave chat:", error);
         }
      }
   };

   // Handle Delete Friend
   const handleDeleteFriend = async () => {
      if (!friendId) return;
      if (window.confirm("친구를 삭제하시겠습니까? 이 작업은 되돌릴 수 없습니다.")) {
         try {
            await deleteFriend(friendId);
            navigate('/dm');
         } catch (error) {
            console.error("Failed to delete friend:", error);
         }
      }
   };

   const formatListTime = (dateStr: string | null) => {
      if (!dateStr) return '';
      const date = new Date(dateStr);
      const now = new Date();
      if (date.toDateString() === now.toDateString()) {
         return date.toLocaleTimeString('ko-KR', { hour: '2-digit', minute: '2-digit' });
      }
      return date.toLocaleDateString('ko-KR', { month: 'short', day: 'numeric' });
   };

   return (
      <div className="flex h-screen bg-[#0d1117] text-[#c9d1d9] overflow-hidden">
         <Sidebar />

         <div className="flex-1 flex flex-col relative w-full h-full bg-gradient-to-br from-[#0d1117] via-[#161b22] to-[#0d1117]">
            {/* View: DM List */}
            {!friendId ? (
               <div className="flex-1 flex flex-col max-w-3xl mx-auto w-full p-6">
                  <h2 className="text-2xl font-bold text-white mb-6 flex items-center gap-2">
                     Direct Messages
                     <span className="text-sm font-normal text-[#8b949e] bg-[#30363d] px-2 py-0.5 rounded-full">{dmSessions.length}</span>
                  </h2>

                  {/* Search Bar */}
                  <div className="relative mb-6">
                     <Search className="absolute left-3 top-1/2 -translate-y-1/2 text-[#8b949e]" size={18} />
                     <input
                        type="text"
                        placeholder="대화 상대 검색..."
                        value={searchTerm}
                        onChange={(e) => setSearchTerm(e.target.value)}
                        className="w-full bg-[#161b22] border border-[#30363d] text-white rounded-lg py-2.5 pl-10 pr-4 focus:outline-none focus:border-[#58a6ff] focus:ring-1 focus:ring-[#58a6ff] transition-all placeholder-[#8b949e]"
                     />
                  </div>

                  {loadingList ? (
                     <div className="flex justify-center p-12">
                        <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-[#58a6ff]"></div>
                     </div>
                  ) : filteredSessions.length === 0 ? (
                     <div className="flex flex-col items-center justify-center flex-1 bg-[#161b22]/50 rounded-xl border border-[#30363d] p-12 text-center">
                        <div className="w-16 h-16 bg-[#21262d] rounded-full flex items-center justify-center mb-4">
                           <MessageSquare size={32} className="text-[#8b949e]" />
                        </div>
                        <h3 className="text-lg font-bold text-white mb-2">
                           {searchTerm ? '검색 결과가 없습니다' : '대화가 없습니다'}
                        </h3>
                        <p className="text-[#8b949e] mb-6">
                           {searchTerm ? '다른 이름으로 검색해보세요.' : '사이드바에서 친구를 선택하여 대화를 시작하세요!'}
                        </p>
                     </div>
                  ) : (
                     <div className="bg-[#161b22]/50 rounded-xl border border-[#30363d] divide-y divide-[#30363d] overflow-hidden">
                        {filteredSessions.map(session => (
                           <div
                              key={session.sessionId}
                              onClick={() => navigate(`/dm/${session.otherUserId}`)}
                              className="p-4 flex items-center gap-4 hover:bg-[#21262d]/50 transition-colors cursor-pointer group"
                           >
                              <div className="w-12 h-12 rounded-full bg-gradient-to-br from-[#58a6ff] to-[#a371f7] p-[1px] flex-shrink-0">
                                 <div className="w-full h-full rounded-full bg-[#0d1117] flex items-center justify-center">
                                    <span className="font-bold text-white text-lg">{session.otherUserName.substring(0, 1)}</span>
                                 </div>
                              </div>
                              <div className="flex-1 min-w-0">
                                 <div className="flex justify-between items-baseline mb-1">
                                    <span className="font-bold text-white truncate">{session.otherUserName}</span>
                                    <span className="text-xs text-[#8b949e] flex-shrink-0 ml-2">{formatListTime(session.lastMessageAt)}</span>
                                 </div>
                                 <div className="flex justify-between items-center">
                                    <p className="text-sm text-[#8b949e] truncate pr-4">{session.lastMessage || '대화를 시작하세요'}</p>
                                    {session.unreadCount > 0 && (
                                       <span className="bg-[#1f6feb] text-white text-xs font-bold px-2 py-0.5 rounded-full min-w-[20px] text-center">
                                          {session.unreadCount}
                                       </span>
                                    )}
                                 </div>
                              </div>
                           </div>
                        ))}
                     </div>
                  )}
               </div>
            ) : (
               // View: DM Room
               <div className="flex flex-col h-full">
                  {/* Chat Header */}
                  <div className="h-16 px-6 border-b border-[#30363d] bg-[#161b22]/80 backdrop-blur-md flex items-center justify-between z-10">
                     <div className="flex items-center gap-3">
                        <button
                           onClick={() => navigate('/dm')}
                           className="p-2 -ml-2 text-[#8b949e] hover:text-white hover:bg-[#30363d] rounded-full transition-colors"
                        >
                           <ChevronLeft size={24} />
                        </button>
                        <div className="flex items-center gap-3">
                           <div className="w-9 h-9 rounded-full bg-gradient-to-br from-[#58a6ff] to-[#a371f7] p-[1px]">
                              <div className="w-full h-full rounded-full bg-[#0d1117] flex items-center justify-center">
                                 <span className="font-bold text-white text-sm">
                                    {friendInfo?.displayName?.substring(0, 1) || <User size={16} />}
                                 </span>
                              </div>
                           </div>
                           <div>
                              <div className="font-bold text-white leading-tight">
                                 {friendInfo?.displayName || 'Loading...'}
                              </div>
                           </div>
                        </div>
                     </div>

                     {/* Menu Actions */}
                     <div className="relative">
                        <button
                           onClick={() => setIsMenuOpen(!isMenuOpen)}
                           className="p-2 text-[#8b949e] hover:text-white hover:bg-[#30363d] rounded-full transition-colors"
                        >
                           <MoreVertical size={20} />
                        </button>

                        {isMenuOpen && (
                           <>
                              <div className="fixed inset-0 z-10" onClick={() => setIsMenuOpen(false)} />
                              <div className="absolute right-0 top-full mt-2 w-48 bg-[#161b22] border border-[#30363d] rounded-lg shadow-xl z-20 py-1 overflow-hidden">
                                 <button
                                    onClick={handleLeaveChat}
                                    className="w-full flex items-center gap-2 px-4 py-2.5 text-sm text-[#c9d1d9] hover:bg-[#30363d] transition-colors"
                                 >
                                    <Trash2 size={16} /> 대화방 나가기
                                 </button>
                                 <button
                                    onClick={handleDeleteFriend}
                                    className="w-full flex items-center gap-2 px-4 py-2.5 text-sm text-[#f85149] hover:bg-[#30363d] transition-colors"
                                 >
                                    <UserMinus size={16} /> 친구 삭제
                                 </button>
                              </div>
                           </>
                        )}
                     </div>
                  </div>

                  {/* Messages Area */}
                  <div
                     ref={chatContainerRef}
                     onScroll={handleScroll}
                     className="flex-1 overflow-y-auto px-6 py-4 space-y-2 custom-scrollbar"
                  >
                     {/* Loading Indicator for History */}
                     {isLoadingHistory && (
                        <div className="flex justify-center py-2">
                           <div className="w-5 h-5 border-2 border-[#58a6ff] border-t-transparent rounded-full animate-spin"></div>
                        </div>
                     )}
                     <ChatMessageList
                        messages={messages.map(msg => ({
                           id: msg.id || msg.seq,
                           content: msg.content,
                           senderId: msg.senderId,
                           sendAt: msg.sendAt,
                           user: msg.senderId === currentUser?.id
                              ? { name: currentUser?.name || 'Me', avatarColor: 'bg-gradient-to-br from-[#1f6feb] to-[#58a6ff]' }
                              : { name: friendInfo?.displayName || 'Friend', avatarColor: 'bg-gradient-to-br from-[#a371f7] to-[#d2a8ff]' }
                        } as ChatMessage))}
                        currentUserId={currentUser?.id || 0}
                        showAvatars={true}
                        showUserNames={true}
                        showDateSeparators={true}
                        showMarkdown={false}
                        isLoading={isLoading}
                        emptyState={
                           <div className="flex flex-col items-center justify-center h-full text-center">
                              <div className="w-16 h-16 bg-[#21262d] rounded-full flex items-center justify-center mb-4">
                                 <Send size={28} className="text-[#8b949e]" />
                              </div>
                              <h3 className="text-lg font-bold text-white mb-2">대화를 시작하세요!</h3>
                              <p className="text-[#8b949e]">{friendInfo?.displayName || '상대방'}에게 첫 메시지를 보내보세요.</p>
                           </div>
                        }
                     />
                     <div ref={messagesEndRef} />
                  </div>

                  {/* Input Area */}
                  <div className="p-4 bg-[#161b22]/80 backdrop-blur-md border-t border-[#30363d]">
                     <form onSubmit={handleSendMessage} className="max-w-4xl mx-auto relative">
                        <input
                           type="text"
                           value={inputMessage}
                           onChange={(e) => setInputMessage(e.target.value)}
                           placeholder="메시지를 입력하세요..."
                           disabled={!sessionId}
                           className="w-full bg-[#0d1117] border border-[#30363d] text-white placeholder-[#8b949e] rounded-full py-3 pl-5 pr-12 focus:outline-none focus:border-[#58a6ff] focus:ring-1 focus:ring-[#58a6ff] transition-all disabled:opacity-50"
                        />
                        <button
                           type="submit"
                           disabled={!inputMessage.trim() || !sessionId}
                           className="absolute right-2 top-1/2 transform -translate-y-1/2 p-2 bg-[#238636] hover:bg-[#2ea043] text-white rounded-full transition-all shadow-md disabled:opacity-0 disabled:scale-95"
                        >
                           <Send size={16} />
                        </button>
                     </form>
                  </div>
               </div>
            )}
         </div>
      </div>
   );
};

export default DirectMessage;
