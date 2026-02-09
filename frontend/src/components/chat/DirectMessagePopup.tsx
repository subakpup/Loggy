import React, { useState, useRef, useEffect } from 'react';
import { MessageCircle, X, Search, ChevronLeft, Send, MoreHorizontal, Loader2 } from 'lucide-react';
import { useAuth } from '../../contexts/AuthContext';
import { useDmSessionContext } from '../../contexts/DmSessionContext';
import {
   getDmMessages,
   type DmMessageDto
} from '../../api/dm';


const DirectMessagePopup = () => {
   const { user: currentUser } = useAuth();
   const { sessions, totalUnread, loadingSessions, refreshSessions, markSessionAsRead, sendMessage, subscribeToMessages } = useDmSessionContext();

   const [isOpen, setIsOpen] = useState(false);
   const [activeSession, setActiveSession] = useState<{ sessionId: number; otherUserId: number; otherUserName: string } | null>(null);
   const [inputText, setInputText] = useState("");
   const messagesEndRef = useRef<HTMLDivElement>(null);

   // Search state
   const [searchTerm, setSearchTerm] = useState("");

   // Chat messages state (local - only for current chat)
   const [messages, setMessages] = useState<DmMessageDto[]>([]);
   const [loadingMessages, setLoadingMessages] = useState(false);

   // Scroll state
   const isFirstLoad = useRef(true);
   const shouldScrollToBottom = useRef(false);

   // Filtered sessions from context
   const filteredSessions = sessions.filter(s =>
      s.otherUserName.toLowerCase().includes(searchTerm.toLowerCase())
   );

   // Load sessions when popup opens (from context)
   useEffect(() => {
      if (isOpen && !activeSession) {
         refreshSessions();
      }
   }, [isOpen, activeSession, refreshSessions]);

   // Open chat with a session
   const openChat = async (session: { sessionId: number; otherUserId: number; otherUserName: string; unreadCount: number }) => {
      setActiveSession({
         sessionId: session.sessionId,
         otherUserId: session.otherUserId,
         otherUserName: session.otherUserName
      });
      setLoadingMessages(true);
      isFirstLoad.current = true;

      try {
         const msgs = await getDmMessages(session.sessionId, 0, 50);
         setMessages(msgs);
         // Mark as read via context (updates sidebar too!)
         await markSessionAsRead(session.sessionId);
      } catch (error) {
         console.error('Failed to load messages:', error);
      } finally {
         setLoadingMessages(false);
      }
   };

   // Handle send message
   const handleSendMessage = (e: React.FormEvent) => {
      e.preventDefault();
      if (!inputText.trim() || !activeSession || !currentUser) return;

      shouldScrollToBottom.current = true;
      sendMessage(activeSession.sessionId, inputText);
      setInputText("");
   };

   // Back to list
   const goBackToList = () => {
      setActiveSession(null);
      setMessages([]);
      refreshSessions();
   };

   // Close popup
   const closePopup = () => {
      setIsOpen(false);
      setActiveSession(null);
      setMessages([]);
      setSearchTerm("");
   };

   // Subscribe to real-time messages
   useEffect(() => {
      const unsubscribe = subscribeToMessages((message: DmMessageDto) => {
         // Only add message if it's for the current active session
         if (activeSession && message.sessionId === activeSession.sessionId) {
            setMessages(prev => {
               // Prevent duplicates
               if (prev.some(m => m.id === message.id)) return prev;
               shouldScrollToBottom.current = true;
               return [...prev, message];
            });
            // Mark as read since we're viewing this chat
            markSessionAsRead(activeSession.sessionId).catch(console.error);
         }
      });
      return unsubscribe;
   }, [activeSession, subscribeToMessages, markSessionAsRead]);

   // Scroll management
   useEffect(() => {
      if (activeSession) {
         isFirstLoad.current = true;
      }
   }, [activeSession]);

   useEffect(() => {
      let timeoutId: ReturnType<typeof setTimeout> | undefined;
      if (activeSession && isOpen && messagesEndRef.current) {
         if (isFirstLoad.current && messages.length > 0) {
            timeoutId = setTimeout(() => {
               messagesEndRef.current?.scrollIntoView({ behavior: "auto" });
            }, 50);
            isFirstLoad.current = false;
         } else if (shouldScrollToBottom.current) {
            messagesEndRef.current.scrollIntoView({ behavior: "smooth" });
            shouldScrollToBottom.current = false;
         }
      }
      return () => {
         if (timeoutId) clearTimeout(timeoutId);
      };
   }, [messages, activeSession, isOpen]);

   // Format time for list
   const formatTime = (dateStr: string | null) => {
      if (!dateStr) return '';
      const date = new Date(dateStr);
      const now = new Date();
      if (date.toDateString() === now.toDateString()) {
         return date.toLocaleTimeString('ko-KR', { hour: '2-digit', minute: '2-digit' });
      }
      return date.toLocaleDateString('ko-KR', { month: 'short', day: 'numeric' });
   };

   // Format message time
   const formatMessageTime = (dateStr: string) => {
      const date = new Date(dateStr);
      return date.toLocaleTimeString('ko-KR', { hour: '2-digit', minute: '2-digit' });
   };

   return (
      <div className="fixed bottom-6 right-6 z-50 font-sans">

         {/* 1. DM Panel */}
         {isOpen && (
            <div className="absolute bottom-16 right-0 w-[360px] h-[550px] bg-[#161b22]/95 backdrop-blur-xl border border-[#30363d] rounded-2xl shadow-[0_0_50px_rgba(0,0,0,0.5)] flex flex-col overflow-hidden animate-fade-in-up origin-bottom-right">

               {/* --- A. Session List View --- */}
               {!activeSession && (
                  <>
                     {/* Header */}
                     <div className="p-4 border-b border-[#30363d]/50 flex justify-between items-center bg-[#161b22]/50">
                        <h3 className="font-bold text-white text-lg">메시지</h3>
                        <button onClick={closePopup}>
                           <X size={20} className="text-[#8b949e] hover:text-white transition-colors" />
                        </button>
                     </div>

                     {/* Search */}
                     <div className="px-4 py-3">
                        <div className="relative">
                           <Search size={14} className="absolute left-3 top-1/2 -translate-y-1/2 text-[#8b949e]" />
                           <input
                              type="text"
                              value={searchTerm}
                              onChange={(e) => setSearchTerm(e.target.value)}
                              placeholder="대화 검색..."
                              className="w-full bg-[#0d1117] border border-[#30363d] rounded-lg py-2 pl-9 pr-3 text-sm text-[#c9d1d9] focus:outline-none focus:border-[#58a6ff] placeholder-[#8b949e]"
                           />
                        </div>
                     </div>

                     {/* Session List */}
                     <div className="flex-1 overflow-y-auto p-2 space-y-1">
                        {loadingSessions ? (
                           <div className="flex justify-center items-center py-8">
                              <Loader2 size={24} className="animate-spin text-[#58a6ff]" />
                           </div>
                        ) : filteredSessions.length === 0 ? (
                           <div className="flex flex-col items-center justify-center py-12 text-center">
                              <MessageCircle size={40} className="text-[#30363d] mb-3" />
                              <p className="text-[#8b949e] text-sm">
                                 {searchTerm ? '검색 결과가 없습니다' : '대화가 없습니다'}
                              </p>
                           </div>
                        ) : (
                           filteredSessions.map(session => (
                              <div
                                 key={session.sessionId}
                                 onClick={() => openChat(session)}
                                 className="flex items-center gap-3 p-3 rounded-xl hover:bg-[#30363d]/50 cursor-pointer transition-colors group"
                              >
                                 <div className="relative flex-shrink-0">
                                    <div className="w-10 h-10 rounded-full bg-gradient-to-br from-[#58a6ff] to-[#a371f7] flex items-center justify-center text-white font-bold border-2 border-[#161b22]">
                                       {session.otherUserName.substring(0, 1)}
                                    </div>
                                 </div>
                                 <div className="flex-1 min-w-0">
                                    <div className="flex justify-between items-baseline mb-0.5">
                                       <span className="font-bold text-[#c9d1d9] text-sm group-hover:text-white truncate">
                                          {session.otherUserName}
                                       </span>
                                       <span className="text-[10px] text-[#8b949e] flex-shrink-0 ml-2">
                                          {formatTime(session.lastMessageAt)}
                                       </span>
                                    </div>
                                    <div className="flex justify-between items-center">
                                       <p className={`text-xs truncate max-w-[180px] ${session.unreadCount > 0 ? 'text-white font-semibold' : 'text-[#8b949e]'}`}>
                                          {session.lastMessage || '대화를 시작하세요'}
                                       </p>
                                       {session.unreadCount > 0 && (
                                          <span className="bg-[#1f6feb] text-white text-[10px] font-bold px-1.5 min-w-[18px] h-[18px] rounded-full flex items-center justify-center flex-shrink-0">
                                             {session.unreadCount}
                                          </span>
                                       )}
                                    </div>
                                 </div>
                              </div>
                           ))
                        )}
                     </div>
                  </>
               )}

               {/* --- B. Chat View --- */}
               {activeSession && (
                  <>
                     {/* Chat Header */}
                     <div className="h-14 border-b border-[#30363d]/50 flex items-center justify-between px-3 bg-[#161b22]/80">
                        <div className="flex items-center gap-2">
                           <button
                              onClick={goBackToList}
                              className="p-1 hover:bg-[#30363d] rounded text-[#c9d1d9] transition-colors"
                           >
                              <ChevronLeft size={20} />
                           </button>
                           <div className="w-8 h-8 rounded-full bg-gradient-to-br from-[#58a6ff] to-[#a371f7] flex items-center justify-center text-white text-xs font-bold">
                              {activeSession.otherUserName.substring(0, 1)}
                           </div>
                           <div>
                              <div className="text-sm font-bold text-white leading-none">
                                 {activeSession.otherUserName}
                              </div>
                           </div>
                        </div>
                        <button className="text-[#8b949e] hover:text-white p-2 transition-colors">
                           <MoreHorizontal size={18} />
                        </button>
                     </div>

                     {/* Messages Area */}
                     <div className="flex-1 overflow-y-auto p-4 space-y-3 bg-[#0d1117]/30">
                        {loadingMessages ? (
                           <div className="flex justify-center items-center h-full">
                              <Loader2 size={28} className="animate-spin text-[#58a6ff]" />
                           </div>
                        ) : messages.length === 0 ? (
                           <div className="flex flex-col items-center justify-center h-full text-center">
                              <Send size={32} className="text-[#30363d] mb-3" />
                              <p className="text-[#8b949e] text-sm">첫 메시지를 보내보세요!</p>
                           </div>
                        ) : (
                           messages.map(msg => {
                              const isMe = msg.senderId === currentUser?.id;
                              return (
                                 <div key={msg.id} className={`flex ${isMe ? 'justify-end' : 'justify-start'}`}>
                                    <div className="flex flex-col max-w-[80%]">
                                       <div className={`px-3 py-2 rounded-2xl text-sm leading-snug
                                          ${isMe
                                             ? 'bg-[#1f6feb] text-white rounded-br-none'
                                             : 'bg-[#30363d] text-[#c9d1d9] rounded-bl-none'}`}
                                       >
                                          {msg.content}
                                       </div>
                                       <span className={`text-[10px] text-[#8b949e] mt-0.5 ${isMe ? 'text-right' : 'text-left'}`}>
                                          {formatMessageTime(msg.sendAt)}
                                       </span>
                                    </div>
                                 </div>
                              );
                           })
                        )}
                        <div ref={messagesEndRef} />
                     </div>

                     {/* Input Area */}
                     <div className="p-3 border-t border-[#30363d]/50 bg-[#161b22]">
                        <form onSubmit={handleSendMessage} className="flex items-center gap-2">
                           <input
                              type="text"
                              value={inputText}
                              onChange={(e) => setInputText(e.target.value)}
                              placeholder="메시지 입력..."
                              className="flex-1 bg-[#0d1117] border border-[#30363d] rounded-full py-2 px-4 text-sm text-[#c9d1d9] focus:outline-none focus:border-[#58a6ff] placeholder-[#8b949e]"
                           />
                           <button
                              type="submit"
                              disabled={!inputText.trim()}
                              className={`p-2 rounded-full transition-all ${inputText.trim()
                                 ? 'bg-[#1f6feb] text-white hover:bg-[#388bfd]'
                                 : 'text-[#30363d]'
                                 }`}
                           >
                              <Send size={16} />
                           </button>
                        </form>
                     </div>
                  </>
               )}

            </div>
         )}

         {/* 2. FAB Button */}
         <button
            onClick={() => setIsOpen(!isOpen)}
            className={`w-14 h-14 rounded-full flex items-center justify-center text-white shadow-[0_0_20px_rgba(31,111,235,0.4)] transition-all duration-300 hover:scale-110 active:scale-95
               ${isOpen ? 'bg-[#30363d] rotate-90' : 'bg-gradient-to-r from-[#1f6feb] to-[#a371f7]'}`}
         >
            {isOpen ? <X size={24} /> : (
               <div className="relative">
                  <MessageCircle size={26} />
                  {totalUnread > 0 && (
                     <span className="absolute -top-1 -right-1 min-w-[18px] h-[18px] bg-[#f85149] text-white text-[10px] font-bold rounded-full flex items-center justify-center px-1 border-2 border-[#1f6feb]">
                        {totalUnread > 99 ? '99+' : totalUnread}
                     </span>
                  )}
               </div>
            )}
         </button>

      </div>
   );
};

export default DirectMessagePopup;
