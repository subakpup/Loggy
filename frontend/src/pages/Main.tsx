import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { Bell, Plus, Search, GitPullRequest, Monitor, LayoutGrid, Zap, Users } from 'lucide-react';

import { CreateTeamModal } from '../components/team';
import { Sidebar } from '../components/layout';
import { NotificationDropdown } from '../components/common';
import { getDashboardSummary } from '../api/dashboard';
import { useAuth } from '../contexts/AuthContext';
import { useTeams } from '../contexts/TeamContext';
import { useNotificationContext } from '../contexts/NotificationContext';
// Remvoed api imports as they are handled in context now



const MainPage = () => {
   const navigate = useNavigate();

   const { user } = useAuth();
   const { teams, loading: teamsLoading, addTeam, refreshTeams } = useTeams();

   const {
      notifications,
      unreadCount,
      markAsRead,
      deleteNoti,
      markAllRead,
      deleteAll,
      acceptInvite,
      rejectInvite,
      refreshNotifications,
      getNotificationLink
   } = useNotificationContext();

   const [isNotiOpen, setIsNotiOpen] = useState(false);
   const [isCreateTeamModalOpen, setIsCreateTeamModalOpen] = useState(false);
   const [searchTerm, setSearchTerm] = useState("");
   const [openIssueCount, setOpenIssueCount] = useState(0);
   const [pendingReviewCount, setPendingReviewCount] = useState(0);
   const [statsLoading, setStatsLoading] = useState(false);

   // 검색 필터링된 팀 목록
   const filteredTeams = teams.filter(team =>
      team.name.toLowerCase().includes(searchTerm.toLowerCase())
   );

   // Refresh notifications when entering Main (optional but good practice)
   useEffect(() => {
      refreshNotifications();
   }, [refreshNotifications]);

   // Load dashboard summary from backend
   useEffect(() => {
      let cancelled = false;

      const loadSummary = async () => {
         if (!user) return;
         setStatsLoading(true);
         try {
            const summary = await getDashboardSummary();
            if (!cancelled) {
               setOpenIssueCount(summary.openIssueCount);
               setPendingReviewCount(summary.pendingReviewCount);
            }
         } catch (error) {
            console.error('Failed to load dashboard summary:', error);
         } finally {
            if (!cancelled) setStatsLoading(false);
         }
      };

      loadSummary();
      return () => { cancelled = true; };
   }, [user?.id, teams.length]);

   // Handlers using Context
   const handleMarkAsRead = async (id: number) => {
      await markAsRead(id);
   };

   const handleDelete = async (id: number) => {
      await deleteNoti(id);
   };

   const handleMarkAllRead = async () => {
      await markAllRead();
   };

   const handleDeleteAll = async () => {
      await deleteAll();
   };

   // Team Invite Response Handlers
   const handleAcceptInvite = async (notificationId: number) => {
      try {
         await acceptInvite(notificationId);
         await refreshTeams();
         alert('팀 초대를 수락했습니다.');
      } catch (error) {
         console.error("Failed to accept invite:", error);
         alert('초대 수락에 실패했습니다.');
      }
   };

   const handleRejectInvite = async (notificationId: number) => {
      try {
         await rejectInvite(notificationId);
         alert('팀 초대를 거절했습니다.');
      } catch (error) {
         console.error("Failed to reject invite:", error);
         alert('초대 거절에 실패했습니다.');
      }
   };

   // 팀 생성 핸들러
   const handleCreateTeam = async (name: string) => {
      try {
         await addTeam({ name });
      } catch (error) {
         console.error("Failed to create team:", error);
         alert("팀 생성에 실패했습니다. 다시 시도해주세요.");
      }
   };

   if (teamsLoading) {
      return (
         <div className="flex h-screen bg-[#0d1117] items-center justify-center text-[#c9d1d9]">
            <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-[#58a6ff]"></div>
         </div>
      );
   }

   return (
      <div className="flex h-screen bg-[#0d1117] text-[#c9d1d9] font-sans selection:bg-[#58a6ff] selection:text-white overflow-hidden relative">

         {/* --- 배경 효과 --- */}
         <div className="absolute top-0 left-0 w-[500px] h-[500px] bg-blue-500/10 rounded-full blur-[120px] pointer-events-none z-0"></div>
         <div className="absolute bottom-0 right-0 w-[500px] h-[500px] bg-purple-500/10 rounded-full blur-[120px] pointer-events-none z-0"></div>

         {/* --- 1. 왼쪽 사이드바 --- */}
         <Sidebar />

         {/* --- 메인 영역 ---- */}
         <main className="flex-1 flex flex-col min-w-0 z-10 relative" onClick={() => setIsNotiOpen(false)}>

            {/* 2. 헤더 (알림 기능 추가) */}
            <header className="h-16 px-8 flex items-center justify-between backdrop-blur-sm bg-transparent relative z-50">
               <div>
                  <h1 className="text-xl font-bold text-white flex items-center gap-2">
                     안녕하세요, {user?.name || 'User'}님 <span className="text-2xl">👋</span>
                  </h1>
                  <p className="text-xs text-[#8b949e]">오늘 당신의 공간에서 벌어지는 일들을 확인해보세요.</p>
               </div>

               <div className="flex items-center gap-4">
                  {/* 알림 버튼 */}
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

                     {/* 알림 드롭다운 (Refactored) */}
                     <NotificationDropdown
                        isOpen={isNotiOpen}
                        onClose={() => setIsNotiOpen(false)}
                        notifications={notifications}
                        onMarkAllRead={handleMarkAllRead}
                        onDeleteAll={handleDeleteAll}
                        onMarkAsRead={handleMarkAsRead}
                        onDelete={handleDelete}
                        onAcceptInvite={handleAcceptInvite}
                        onRejectInvite={handleRejectInvite}
                        getNotificationLink={getNotificationLink}
                     />
                  </div>

                  <button
                     onClick={() => setIsCreateTeamModalOpen(true)}
                     className="bg-[#238636] hover:bg-[#2ea043] text-white px-4 py-2 rounded-md text-sm font-bold shadow-lg transition-all flex items-center gap-2 h-9"
                  >
                     <Plus size={16} /> 새 팀
                  </button>
               </div>
            </header>

            {/* 3. 콘텐츠 영역 */}
            <div className="flex-1 overflow-y-auto p-8 pt-4">

               {/* 상단 통계 카드 */}
               <div className="grid grid-cols-1 md:grid-cols-3 gap-6 mb-8">
                  <div className="bg-[#161b22]/60 border border-[#30363d] p-5 rounded-xl backdrop-blur-md hover:border-[#58a6ff]/50 transition-colors group">
                     <div className="flex items-center gap-4">
                        <div className="p-3 rounded-lg bg-[#1f6feb]/20 text-[#58a6ff] group-hover:scale-110 transition-transform"><LayoutGrid size={24} /></div>
                        <div><div className="text-2xl font-bold text-white">{teams.length}</div><div className="text-xs text-[#8b949e] font-medium uppercase">참가중인 팀</div></div>
                     </div>
                  </div>
                  <div className="bg-[#161b22]/60 border border-[#30363d] p-5 rounded-xl backdrop-blur-md hover:border-[#a371f7]/50 transition-colors group">
                     <div className="flex items-center gap-4">
                        <div className="p-3 rounded-lg bg-[#a371f7]/20 text-[#a371f7] group-hover:scale-110 transition-transform"><Zap size={24} /></div>
                        <div><div className="text-2xl font-bold text-white">{statsLoading ? '...' : openIssueCount}</div><div className="text-xs text-[#8b949e] font-medium uppercase">진행 중인 안건</div></div>
                     </div>
                  </div>
                  <div className="bg-[#161b22]/60 border border-[#30363d] p-5 rounded-xl backdrop-blur-md hover:border-[#3fb950]/50 transition-colors group">
                     <div className="flex items-center gap-4">
                        <div className="p-3 rounded-lg bg-[#238636]/20 text-[#3fb950] group-hover:scale-110 transition-transform"><GitPullRequest size={24} /></div>
                        <div><div className="text-2xl font-bold text-white">{pendingReviewCount}</div><div className="text-xs text-[#8b949e] font-medium uppercase">검토 대기</div></div>
                     </div>
                  </div>
               </div>

               {/* 팀 리스트 섹션 */}
               <div className="mb-4 flex items-center justify-between">
                  <h2 className="text-lg font-bold text-white flex items-center gap-2">
                     <Monitor size={18} className="text-[#8b949e]" /> 내 팀
                  </h2>
                  <div className="relative">
                     <Search size={14} className="absolute left-3 top-1/2 -translate-y-1/2 text-[#8b949e]" />
                     <input
                        type="text"
                        placeholder="팀 검색..."
                        className="bg-[#161b22]/80 border border-[#30363d] rounded-full py-1.5 pl-9 pr-4 text-xs text-[#c9d1d9] focus:outline-none focus:border-[#58a6ff]"
                        value={searchTerm}
                        onChange={(e) => setSearchTerm(e.target.value)}
                     />
                  </div>
               </div>

               <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">

                  {filteredTeams.length > 0 ? (
                     filteredTeams.map((team) => (
                        <div key={team.id} onClick={() => navigate(`/team/${team.id}`)} className="group relative bg-[#161b22]/60 border border-[#30363d] rounded-xl p-6 hover:border-[#58a6ff]/50 transition-all cursor-pointer backdrop-blur-md overflow-hidden hover:shadow-[0_0_30px_rgba(0,0,0,0.3)] h-80 flex flex-col justify-between">

                           <div>
                              <div className="flex justify-between items-start mb-6">
                                 <div className="w-14 h-14 rounded-2xl bg-gradient-to-br from-[#21262d] to-[#161b22] border border-[#30363d] flex items-center justify-center text-2xl font-bold text-white shadow-inner group-hover:text-[#58a6ff] transition-colors">
                                    {team.name.substring(0, 1)}
                                 </div>
                                 <span className={`text-xs font-bold px-2.5 py-1 rounded-md border ${team.myRole === 'LEADER' ? 'border-[#f78166]/30 text-[#f78166] bg-[#f78166]/10' : 'border-[#30363d] text-[#8b949e]'}`}>
                                    {team.myRole}
                                 </span>
                              </div>

                              <h3 className="text-xl font-bold text-white group-hover:text-[#58a6ff] transition-colors mb-2 truncate">
                                 {team.name}
                              </h3>

                              <div className="text-xs text-[#8b949e] flex items-center gap-2">
                                 <span className="w-2 h-2 rounded-full bg-[#30363d]"></span>
                                 생성됨 {team.createdAt ? new Date(team.createdAt).toLocaleDateString() : '알 수 없음'}
                              </div>
                           </div>

                           <div className="pt-6 border-t border-[#30363d]/50 flex items-center justify-between">
                              <div className="text-sm text-[#c9d1d9] font-medium flex items-center gap-2">
                                 <Users size={16} className="text-[#8b949e]" />
                                 {team.memberCount}명
                              </div>
                           </div>
                        </div>
                     ))
                  ) : (
                     <div className="col-span-full flex flex-col items-center justify-center p-12 text-center bg-[#161b22]/40 border border-[#30363d] border-dashed rounded-xl backdrop-blur-sm animate-in fade-in zoom-in-95 duration-300">
                        <div className="w-24 h-24 rounded-full bg-[#161b22] border-2 border-[#30363d] flex items-center justify-center mb-6 relative group overflow-hidden shadow-lg">
                           <div className="absolute inset-0 bg-gradient-to-tr from-blue-500/20 to-purple-500/20 opacity-0 group-hover:opacity-100 transition-opacity duration-500"></div>
                           {searchTerm ? (
                              <Search size={36} className="text-[#8b949e] group-hover:text-[#c9d1d9] transition-colors" />
                           ) : (
                              <>
                                 <Users size={36} className="text-[#8b949e] group-hover:text-[#c9d1d9] transition-colors" />
                                 <div className="absolute top-6 right-6 w-3 h-3 bg-[#f78166] rounded-full animate-ping opacity-75"></div>
                              </>
                           )}
                        </div>
                        <h3 className="text-xl font-bold text-white mb-2">
                           {searchTerm ? '검색 결과가 없습니다' : '팀이 없습니다'}
                        </h3>
                        <p className="text-[#8b949e] text-sm max-w-md mb-8 leading-relaxed">
                           {searchTerm
                              ? `"${searchTerm}"에 해당하는 팀을 찾지 못했어요. 다른 키워드를 시도해보세요.`
                              : "아직 소속된 팀이 없습니다. 새 팀을 만들어 협업을 시작해보세요!"}
                        </p>

                        {!searchTerm && (
                           <button
                              onClick={() => setIsCreateTeamModalOpen(true)}
                              className="group relative inline-flex items-center justify-center px-8 py-3 font-bold text-white transition-all duration-200 bg-[#238636] rounded-full focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-[#238636] hover:bg-[#2ea043] hover:scale-105 shadow-[0_0_20px_rgba(46,160,67,0.4)] overflow-hidden"
                           >
                              <span className="relative flex items-center gap-2">
                                 <Plus size={20} className="group-hover:rotate-90 transition-transform duration-300" />
                                 새 팀 만들기
                              </span>
                           </button>
                        )}
                     </div>
                  )}
               </div>
            </div>

            {/* 팀 생성 모달 */}
            <CreateTeamModal
               isOpen={isCreateTeamModalOpen}
               onClose={() => setIsCreateTeamModalOpen(false)}
               onCreate={handleCreateTeam}
            />
         </main>
      </div>
   );
};

export default MainPage;
