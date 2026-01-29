import React, { useState, useRef, useEffect } from 'react';
import { Search, Send, Phone, Video, MoreHorizontal, Image, Paperclip, Smile, Mic, Check, CheckCheck, User, Settings, Bell, Plus } from 'lucide-react';

// --- 타입 정의 ---
interface Friend {
  id: number;
  name: string;
  status: 'online' | 'away' | 'offline';
  avatarColor: string;
  role: string;
  lastMsg: string;
  time: string;
  unread: number;
}

interface ChatMsg {
  id: number;
  sender: 'me' | 'other';
  text: string;
  time: string;
  read: boolean;
}

const DirectMessagePage = () => {
  const [selectedFriendId, setSelectedFriendId] = useState<number | null>(1); // 기본 선택
  const [inputText, setInputText] = useState("");
  const messagesEndRef = useRef<HTMLDivElement>(null);

  // 더미 데이터: 친구 목록
  const friends: Friend[] = [
    { id: 1, name: "박백엔", role: "Backend Dev", status: 'online', avatarColor: "bg-[#d29922]", lastMsg: "API 명세서 깃헙에 올렸어", time: "2m", unread: 0 },
    { id: 2, name: "이프론트", role: "Frontend Dev", status: 'away', avatarColor: "bg-[#db6d28]", lastMsg: "디자인 시안 확인 부탁해", time: "1h", unread: 3 },
    { id: 3, name: "최QA", role: "QA Engineer", status: 'offline', avatarColor: "bg-[#8b949e]", lastMsg: "퇴근합니다~ 내일 뵈어요", time: "5h", unread: 0 },
    { id: 4, name: "정디자", role: "Designer", status: 'online', avatarColor: "bg-[#a371f7]", lastMsg: "로고 색상 코드 보냈습니다.", time: "1d", unread: 0 },
  ];

  // 더미 데이터: 채팅 내역
  const [messages, setMessages] = useState<ChatMsg[]>([
    { id: 1, sender: 'me', text: "백엔님, 이번 로그인 API 응답값 수정되었나요?", time: "14:00", read: true },
    { id: 2, sender: 'other', text: "네! JWT 토큰 만료 시간 포함해서 리턴하도록 변경했습니다.", time: "14:05", read: true },
    { id: 3, sender: 'me', text: "확인했습니다. 스웨거 문서도 업데이트 되었나요?", time: "14:06", read: true },
    { id: 4, sender: 'other', text: "지금 막 업데이트하고 푸시했어요. 확인해보세요!", time: "14:10", read: true },
    { id: 5, sender: 'other', text: "혹시 이슈 있으면 바로 말해주세요.", time: "14:11", read: true },
  ]);

  const selectedFriend = friends.find(f => f.id === selectedFriendId);

  // 스크롤 자동 이동
  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: "smooth" });
  }, [messages, selectedFriendId]);

  const handleSendMessage = (e: React.FormEvent) => {
    e.preventDefault();
    if (!inputText.trim()) return;
    setMessages([...messages, { id: Date.now(), sender: 'me', text: inputText, time: "Now", read: false }]);
    setInputText("");
  };

  return (
    <div className="flex h-screen bg-[#0d1117] text-[#c9d1d9] font-sans selection:bg-[#58a6ff] selection:text-white overflow-hidden relative">
      
      {/* 배경 효과 */}
      <div className="absolute top-0 left-0 w-[500px] h-[500px] bg-blue-500/10 rounded-full blur-[120px] pointer-events-none z-0"></div>
      
      {/* 1. Nav Rail (Global Navigation) */}
      <aside className="w-20 flex flex-col items-center py-6 border-r border-[#30363d] bg-[#161b22]/60 backdrop-blur-xl z-20">
         <div className="w-10 h-10 bg-white rounded-full flex items-center justify-center text-[#0d1117] font-bold text-xl mb-6 shadow-[0_0_15px_rgba(255,255,255,0.3)]">L</div>
         {/* 네비게이션 아이콘들 */}
         <div className="flex-1 w-full px-2 space-y-4">
             {/* Home */}
            <div className="w-full aspect-square rounded-xl hover:bg-[#30363d]/50 flex items-center justify-center text-[#8b949e] cursor-pointer transition-colors">
               <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round"><rect width="7" height="9" x="3" y="3" rx="1"/><rect width="7" height="5" x="14" y="3" rx="1"/><rect width="7" height="9" x="14" y="12" rx="1"/><rect width="7" height="5" x="3" y="16" rx="1"/></svg>
            </div>
             {/* DM (Active) */}
            <div className="w-full aspect-square rounded-xl bg-[#58a6ff]/20 border border-[#58a6ff]/50 flex items-center justify-center text-[#58a6ff] cursor-pointer shadow-[0_0_10px_rgba(88,166,255,0.3)]">
               <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round"><path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/></svg>
            </div>
            {/* Teams */}
            <div className="w-full aspect-square rounded-xl hover:bg-[#30363d]/50 flex items-center justify-center text-[#8b949e] cursor-pointer transition-colors">
               <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round"><path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M23 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/></svg>
            </div>
         </div>
         <div className="w-10 h-10 rounded-full bg-gradient-to-br from-[#58a6ff] to-[#a371f7] p-[1px] mt-auto">
            <div className="w-full h-full rounded-full bg-[#0d1117] flex items-center justify-center text-xs text-white font-bold">JS</div>
         </div>
      </aside>

      {/* 2. Chat List (Left Sidebar) */}
      <div className="w-80 flex flex-col border-r border-[#30363d]/50 bg-[#161b22]/40 backdrop-blur-md z-10">
         <div className="p-4 border-b border-[#30363d]/30">
            <h2 className="text-lg font-bold text-white mb-4 px-2">Messages</h2>
            <div className="relative">
               <Search size={14} className="absolute left-3 top-1/2 -translate-y-1/2 text-[#8b949e]" />
               <input type="text" placeholder="Search direct messages..." 
                  className="w-full bg-[#0d1117]/50 border border-[#30363d] rounded-lg py-2 pl-9 pr-4 text-sm text-[#c9d1d9] focus:outline-none focus:border-[#58a6ff] transition-colors" />
            </div>
         </div>
         
         <div className="flex-1 overflow-y-auto p-2 space-y-1">
            {friends.map(friend => (
               <div 
                  key={friend.id} 
                  onClick={() => setSelectedFriendId(friend.id)}
                  className={`flex items-center gap-3 p-3 rounded-xl cursor-pointer transition-all border border-transparent
                  ${selectedFriendId === friend.id 
                     ? 'bg-[#1f6feb]/10 border-[#1f6feb]/30' 
                     : 'hover:bg-[#30363d]/30 hover:border-[#30363d]/50'}`}
               >
                  <div className="relative">
                     <div className={`w-12 h-12 rounded-full ${friend.avatarColor} flex items-center justify-center text-white font-bold border-2 border-[#161b22]`}>
                        {friend.name.substring(0,1)}
                     </div>
                     <span className={`absolute bottom-0 right-0 w-3.5 h-3.5 rounded-full border-2 border-[#161b22] ${friend.status === 'online' ? 'bg-[#3fb950]' : friend.status === 'away' ? 'bg-[#d29922]' : 'bg-[#8b949e]'}`}></span>
                  </div>
                  <div className="flex-1 min-w-0">
                     <div className="flex justify-between items-center mb-0.5">
                        <span className={`text-sm font-bold truncate ${selectedFriendId === friend.id ? 'text-white' : 'text-[#c9d1d9]'}`}>{friend.name}</span>
                        <span className="text-[10px] text-[#8b949e]">{friend.time}</span>
                     </div>
                     <div className="flex justify-between items-center">
                        <p className={`text-xs truncate max-w-[140px] ${friend.unread > 0 ? 'text-[#c9d1d9] font-medium' : 'text-[#8b949e]'}`}>{friend.lastMsg}</p>
                        {friend.unread > 0 && (
                           <span className="bg-[#1f6feb] text-white text-[10px] font-bold px-1.5 h-4 rounded-full flex items-center justify-center shadow-[0_0_8px_rgba(31,111,235,0.4)]">{friend.unread}</span>
                        )}
                     </div>
                  </div>
               </div>
            ))}
         </div>
      </div>

      {/* 3. Chat Room (Main Area) */}
      <main className="flex-1 flex flex-col min-w-0 bg-[#0d1117]/30 backdrop-blur-sm z-0 relative">
         
         {selectedFriend ? (
            <>
               {/* Chat Header */}
               <header className="h-16 border-b border-[#30363d]/50 flex items-center justify-between px-6 bg-[#161b22]/30 backdrop-blur-md">
                  <div className="flex items-center gap-3">
                     <div className={`w-9 h-9 rounded-full ${selectedFriend.avatarColor} flex items-center justify-center text-white text-sm font-bold`}>
                        {selectedFriend.name.substring(0,1)}
                     </div>
                     <div>
                        <div className="text-sm font-bold text-white flex items-center gap-2">
                           {selectedFriend.name}
                           <span className={`w-2 h-2 rounded-full ${selectedFriend.status === 'online' ? 'bg-[#3fb950]' : 'bg-[#8b949e]'}`}></span>
                        </div>
                        <div className="text-xs text-[#8b949e]">{selectedFriend.role}</div>
                     </div>
                  </div>
                  <div className="flex items-center gap-4 text-[#8b949e]">
                     <button className="hover:text-white hover:bg-[#30363d]/50 p-2 rounded-full transition-colors"><Phone size={20} /></button>
                     <button className="hover:text-white hover:bg-[#30363d]/50 p-2 rounded-full transition-colors"><Video size={20} /></button>
                     <div className="w-px h-4 bg-[#30363d]"></div>
                     <button className="hover:text-white hover:bg-[#30363d]/50 p-2 rounded-full transition-colors"><Bell size={20} /></button>
                     <button className="hover:text-white hover:bg-[#30363d]/50 p-2 rounded-full transition-colors"><MoreHorizontal size={20} /></button>
                  </div>
               </header>

               {/* Messages Area */}
               <div className="flex-1 overflow-y-auto p-6 space-y-6">
                  {/* 날짜 구분선 */}
                  <div className="flex items-center gap-4 py-4">
                     <div className="h-px bg-[#30363d] flex-1"></div>
                     <span className="text-xs text-[#8b949e] font-medium">Today, Jan 30</span>
                     <div className="h-px bg-[#30363d] flex-1"></div>
                  </div>

                  {messages.map((msg) => (
                     <div key={msg.id} className={`flex gap-3 ${msg.sender === 'me' ? 'flex-row-reverse' : ''}`}>
                        {/* Avatar */}
                        {msg.sender === 'other' && (
                           <div className={`w-8 h-8 rounded-full ${selectedFriend.avatarColor} flex items-center justify-center text-white text-xs font-bold mt-1`}>
                              {selectedFriend.name.substring(0,1)}
                           </div>
                        )}
                        
                        {/* Bubble */}
                        <div className={`flex flex-col max-w-[60%] ${msg.sender === 'me' ? 'items-end' : 'items-start'}`}>
                           <div className={`px-4 py-2.5 rounded-2xl text-sm leading-relaxed shadow-md
                              ${msg.sender === 'me' 
                                 ? 'bg-[#1f6feb] text-white rounded-tr-none' 
                                 : 'bg-[#161b22] border border-[#30363d] text-[#c9d1d9] rounded-tl-none'}`}>
                              {msg.text}
                           </div>
                           <div className="flex items-center gap-1 mt-1 px-1">
                              <span className="text-[10px] text-[#8b949e]">{msg.time}</span>
                              {msg.sender === 'me' && (
                                 msg.read ? <CheckCheck size={12} className="text-[#1f6feb]" /> : <Check size={12} className="text-[#8b949e]" />
                              )}
                           </div>
                        </div>
                     </div>
                  ))}
                  <div ref={messagesEndRef} />
               </div>

               {/* Input Area */}
               <div className="p-6 pt-4 bg-transparent">
                  <div className="bg-[#161b22] border border-[#30363d] rounded-xl p-2 shadow-lg flex flex-col gap-2">
                     <textarea 
                        value={inputText}
                        onChange={(e) => setInputText(e.target.value)}
                        onKeyDown={(e) => { if (e.key === 'Enter' && !e.shiftKey) handleSendMessage(e); }}
                        placeholder={`Message ${selectedFriend.name}...`}
                        className="w-full bg-transparent text-sm text-[#c9d1d9] placeholder-[#8b949e] p-2 focus:outline-none resize-none min-h-[44px] max-h-[120px]"
                     />
                     <div className="flex justify-between items-center px-2 pb-1">
                        <div className="flex gap-2 text-[#8b949e]">
                           <button className="hover:text-white p-1 rounded hover:bg-[#30363d] transition-colors"><Plus size={18} /></button>
                           <button className="hover:text-white p-1 rounded hover:bg-[#30363d] transition-colors"><Image size={18} /></button>
                           <button className="hover:text-white p-1 rounded hover:bg-[#30363d] transition-colors"><Paperclip size={18} /></button>
                           <button className="hover:text-white p-1 rounded hover:bg-[#30363d] transition-colors"><Smile size={18} /></button>
                        </div>
                        <button 
                           onClick={handleSendMessage}
                           className={`p-2 rounded-lg transition-all flex items-center gap-2
                           ${inputText.trim() ? 'bg-[#1f6feb] text-white hover:bg-[#388bfd]' : 'bg-[#30363d] text-[#8b949e] cursor-not-allowed'}`}
                        >
                           <span className="text-xs font-bold px-1">Send</span>
                           <Send size={14} />
                        </button>
                     </div>
                  </div>
               </div>
            </>
         ) : (
            // Empty State
            <div className="flex-1 flex flex-col items-center justify-center text-[#8b949e] opacity-70">
               <div className="w-20 h-20 bg-[#30363d]/50 rounded-full flex items-center justify-center mb-4 border border-[#30363d]">
                  <Send size={32} />
               </div>
               <h3 className="text-lg font-bold text-[#c9d1d9]">Your Messages</h3>
               <p className="text-sm">Select a friend to start chatting</p>
            </div>
         )}
      </main>

    </div>
  );
};

export default DirectMessagePage;