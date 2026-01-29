import React, { useState, useRef, useEffect } from 'react';
import { MessageCircle, X, Search, User, Circle, ChevronLeft, Send, Image, Paperclip, MoreHorizontal } from 'lucide-react';

// --- 타입 정의 ---
interface Friend {
  id: number;
  name: string;
  status: 'online' | 'away' | 'offline';
  avatarColor: string;
  lastMsg: string;
  time: string;
  unread: number;
}

interface ChatMsg {
  id: number;
  sender: 'me' | 'other';
  text: string;
  time: string;
}

const DirectMessage = () => {
  const [isOpen, setIsOpen] = useState(false);
  const [activeFriend, setActiveFriend] = useState<Friend | null>(null);
  const [inputText, setInputText] = useState("");
  const messagesEndRef = useRef<HTMLDivElement>(null);

  // 더미 데이터: 친구 목록
  const friends: Friend[] = [
    { id: 1, name: "박백엔", status: 'online', avatarColor: "bg-[#d29922]", lastMsg: "API 명세서 확인했어?", time: "2m", unread: 2 },
    { id: 2, name: "이프론트", status: 'away', avatarColor: "bg-[#db6d28]", lastMsg: "디자인 시안 좀...", time: "1h", unread: 0 },
    { id: 3, name: "최QA", status: 'online', avatarColor: "bg-[#8b949e]", lastMsg: "버그 리포트 올림", time: "3h", unread: 0 },
    { id: 4, name: "정디자", status: 'offline', avatarColor: "bg-[#a371f7]", lastMsg: "퇴근합니다~", time: "1d", unread: 0 },
  ];

  // 더미 데이터: 채팅 내용 (박백엔과의 대화 예시)
  const [chatHistory, setChatHistory] = useState<ChatMsg[]>([
    { id: 1, sender: 'other', text: "주인님, 로그인 API 명세서 확인했어?", time: "14:20" },
    { id: 2, sender: 'other', text: "파라미터가 좀 바뀐 것 같은데.", time: "14:21" },
  ]);

  // 스크롤 자동 이동
  useEffect(() => {
    if (activeFriend && isOpen) {
      messagesEndRef.current?.scrollIntoView({ behavior: "smooth" });
    }
  }, [chatHistory, activeFriend, isOpen]);

  const handleSendMessage = (e: React.FormEvent) => {
    e.preventDefault();
    if (!inputText.trim()) return;
    setChatHistory([...chatHistory, { id: Date.now(), sender: 'me', text: inputText, time: "Now" }]);
    setInputText("");
  };

  return (
    <div className="fixed bottom-6 right-6 z-50 font-sans">
      
      {/* 1. DM 패널 (열렸을 때만 표시) */}
      {isOpen && (
        <div className="absolute bottom-16 right-0 w-[360px] h-[550px] bg-[#161b22]/90 backdrop-blur-xl border border-[#30363d] rounded-2xl shadow-[0_0_50px_rgba(0,0,0,0.5)] flex flex-col overflow-hidden animate-fade-in-up origin-bottom-left">
          
          {/* --- A. 친구 목록 뷰 --- */}
          {!activeFriend && (
            <>
              {/* 헤더 */}
              <div className="p-4 border-b border-[#30363d]/50 flex justify-between items-center bg-[#161b22]/50">
                 <h3 className="font-bold text-white text-lg">Messages</h3>
                 <button onClick={() => setIsOpen(false)}><X size={20} className="text-[#8b949e] hover:text-white" /></button>
              </div>
              
              {/* 검색 */}
              <div className="px-4 py-3">
                 <div className="relative">
                    <Search size={14} className="absolute left-3 top-1/2 -translate-y-1/2 text-[#8b949e]" />
                    <input type="text" placeholder="Search friends..." className="w-full bg-[#0d1117] border border-[#30363d] rounded-lg py-2 pl-9 pr-3 text-sm text-[#c9d1d9] focus:outline-none focus:border-[#58a6ff]" />
                 </div>
              </div>

              {/* 리스트 */}
              <div className="flex-1 overflow-y-auto p-2 space-y-1">
                 {friends.map(friend => (
                    <div key={friend.id} onClick={() => setActiveFriend(friend)} className="flex items-center gap-3 p-3 rounded-xl hover:bg-[#30363d]/50 cursor-pointer transition-colors group">
                       <div className="relative">
                          <div className={`w-10 h-10 rounded-full ${friend.avatarColor} flex items-center justify-center text-white font-bold border-2 border-[#161b22]`}>
                             {friend.name.substring(0,1)}
                          </div>
                          <span className={`absolute bottom-0 right-0 w-3 h-3 rounded-full border-2 border-[#161b22] ${friend.status === 'online' ? 'bg-[#3fb950]' : friend.status === 'away' ? 'bg-[#d29922]' : 'bg-[#8b949e]'}`}></span>
                       </div>
                       <div className="flex-1 min-w-0">
                          <div className="flex justify-between items-baseline mb-0.5">
                             <span className="font-bold text-[#c9d1d9] text-sm group-hover:text-white">{friend.name}</span>
                             <span className="text-[10px] text-[#8b949e]">{friend.time}</span>
                          </div>
                          <div className="flex justify-between items-center">
                             <p className={`text-xs truncate max-w-[160px] ${friend.unread > 0 ? 'text-white font-bold' : 'text-[#8b949e]'}`}>{friend.lastMsg}</p>
                             {friend.unread > 0 && (
                                <span className="bg-[#1f6feb] text-white text-[10px] font-bold px-1.5 h-4 rounded-full flex items-center justify-center">{friend.unread}</span>
                             )}
                          </div>
                       </div>
                    </div>
                 ))}
              </div>
            </>
          )}

          {/* --- B. 1:1 채팅 뷰 --- */}
          {activeFriend && (
             <>
               {/* 채팅 헤더 */}
               <div className="h-14 border-b border-[#30363d]/50 flex items-center justify-between px-3 bg-[#161b22]/80">
                  <div className="flex items-center gap-2">
                     <button onClick={() => setActiveFriend(null)} className="p-1 hover:bg-[#30363d] rounded text-[#c9d1d9]">
                        <ChevronLeft size={20} />
                     </button>
                     <div className="relative">
                        <div className={`w-8 h-8 rounded-full ${activeFriend.avatarColor} flex items-center justify-center text-white text-xs font-bold`}>
                           {activeFriend.name.substring(0,1)}
                        </div>
                        <span className={`absolute bottom-0 right-0 w-2.5 h-2.5 rounded-full border-2 border-[#161b22] ${activeFriend.status === 'online' ? 'bg-[#3fb950]' : 'bg-[#8b949e]'}`}></span>
                     </div>
                     <div>
                        <div className="text-sm font-bold text-white leading-none">{activeFriend.name}</div>
                        <div className="text-[10px] text-[#8b949e]">Active now</div>
                     </div>
                  </div>
                  <button className="text-[#8b949e] hover:text-white p-2"><MoreHorizontal size={18} /></button>
               </div>

               {/* 메시지 영역 */}
               <div className="flex-1 overflow-y-auto p-4 space-y-3 bg-[#0d1117]/30">
                  <div className="text-center text-[10px] text-[#8b949e] my-2">Today</div>
                  {chatHistory.map(msg => (
                     <div key={msg.id} className={`flex ${msg.sender === 'me' ? 'justify-end' : 'justify-start'}`}>
                        <div className={`max-w-[80%] px-3 py-2 rounded-2xl text-sm leading-snug
                           ${msg.sender === 'me' 
                              ? 'bg-[#1f6feb] text-white rounded-br-none' 
                              : 'bg-[#30363d] text-[#c9d1d9] rounded-bl-none'}`}>
                           {msg.text}
                        </div>
                     </div>
                  ))}
                  <div ref={messagesEndRef} />
               </div>

               {/* 입력창 */}
               <div className="p-3 border-t border-[#30363d]/50 bg-[#161b22]">
                  <form onSubmit={handleSendMessage} className="flex items-center gap-2">
                     <button type="button" className="text-[#8b949e] hover:text-[#c9d1d9]"><Image size={18}/></button>
                     <input 
                        type="text" 
                        value={inputText}
                        onChange={(e) => setInputText(e.target.value)}
                        placeholder="Message..." 
                        className="flex-1 bg-[#0d1117] border border-[#30363d] rounded-full py-2 px-4 text-sm text-[#c9d1d9] focus:outline-none focus:border-[#58a6ff]"
                     />
                     <button type="submit" disabled={!inputText.trim()} className={`${inputText.trim() ? 'text-[#58a6ff]' : 'text-[#30363d]'} transition-colors`}>
                        <Send size={18} />
                     </button>
                  </form>
               </div>
             </>
          )}

        </div>
      )}

      {/* 2. 원형 트리거 버튼 (FAB) */}
      <button 
        onClick={() => setIsOpen(!isOpen)}
        className={`w-14 h-14 rounded-full flex items-center justify-center text-white shadow-[0_0_20px_rgba(31,111,235,0.4)] transition-all duration-300 hover:scale-110 active:scale-95
          ${isOpen ? 'bg-[#30363d] rotate-90' : 'bg-gradient-to-r from-[#1f6feb] to-[#a371f7]'}`}
      >
        {isOpen ? <X size={24} /> : (
           <div className="relative">
              <MessageCircle size={26} />
              {/* 안 읽은 메시지 뱃지 */}
              <span className="absolute -top-1 -right-1 w-3.5 h-3.5 bg-[#f78166] rounded-full border-2 border-[#1f6feb] box-content"></span>
           </div>
        )}
      </button>

    </div>
  );
};

export default DirectMessage;