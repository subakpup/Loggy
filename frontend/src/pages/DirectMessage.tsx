import { useState, useRef, useEffect } from 'react';
import { Search, Send, Phone, Video, MoreHorizontal, Image, Paperclip, Smile, Check, CheckCheck, Bell, Plus } from 'lucide-react';
import { NavRail } from '../components/layout';
import type { ChatMsg } from '../types';
import { friendsWithChat } from '../data/friends';
import type { FriendWithChat } from '../data/friends';
import { dmMessagesInitial } from '../data/messages';

const DirectMessagePage = () => {
   const [selectedFriendId, setSelectedFriendId] = useState<number | null>(1);
   const [inputText, setInputText] = useState("");
   const messagesEndRef = useRef<HTMLDivElement>(null);

   const friends: FriendWithChat[] = friendsWithChat;
   const [messages, setMessages] = useState<ChatMsg[]>(dmMessagesInitial);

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
         <NavRail />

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
                           {friend.name.substring(0, 1)}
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
                           {selectedFriend.name.substring(0, 1)}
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
                                 {selectedFriend.name.substring(0, 1)}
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