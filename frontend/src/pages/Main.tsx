import { useState, useEffect, useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import { Bell, Plus, Search, GitPullRequest, Monitor, LayoutGrid, Zap, Users } from 'lucide-react';
import type { Notification, NotiType } from '../types';
import { CreateTeamModal } from '../components/team';
import { Sidebar } from '../components/layout';
import { NotificationDropdown } from '../components/common';
import { useAuth } from '../contexts/AuthContext';
import { useTeams } from '../contexts/TeamContext';
import { useNotifications } from '../hooks/useNotifications';
import { getReceivedInvites, respondToInvite } from '../api/team';
import {
   getNotifications,
   markNotificationAsRead,
   deleteNotification,
   markAllNotificationsAsRead,
   deleteAllNotifications,
   type NotificationDto
} from '../api/notification';

// 백엔드 알림 타입을 프론트엔드 NotiType으로 매핑
// 백엔드 NotificationType: PROPOSAL | FRIEND_REQ | TEAM_INVITE | MEETING_INVITE | MEETING_START | MENTION | REOPEN
const mapNotificationType = (backendType: string): NotiType => {
   const typeMap: Record<string, NotiType> = {
      'PROPOSAL': 'PR',
      'FRIEND_REQ': 'FRIEND_REQ',
      'TEAM_INVITE': 'TEAM_INVITE',
      'MEETING_INVITE': 'MEETING_INVITE',
      'MEETING_START': 'MEETING_START',
      'MENTION': 'MENTION',
      'REOPEN': 'ISSUE_REOPEN',
   };
   return typeMap[backendType] || 'MENTION';
};

const MainPage = () => {
   const navigate = useNavigate();
   const { user } = useAuth();
   const { teams, loading: teamsLoading, addTeam, refreshTeams } = useTeams();
   const [isNotiOpen, setIsNotiOpen] = useState(false);
   const [notifications, setNotifications] = useState<Notification[]>([]);
   const [isCreateTeamModalOpen, setIsCreateTeamModalOpen] = useState(false);
   const [searchTerm, setSearchTerm] = useState("");

   // 시간을 상대적 시간 문자열로 변환
   const formatRelativeTime = (dateString: string): string => {
      const date = new Date(dateString);
      const now = new Date();
      const diffMs = now.getTime() - date.getTime();
      const diffMins = Math.floor(diffMs / 60000);
      const diffHours = Math.floor(diffMins / 60);
      const diffDays = Math.floor(diffHours / 24);

      if (diffMins < 1) return 'Now';
      if (diffMins < 60) return `${diffMins}m ago`;
      if (diffHours < 24) return `${diffHours}h ago`;
      return `${diffDays}d ago`;
   };

   // Fetch Invites & Notifications (teams are managed by TeamContext)
   useEffect(() => {
      const fetchNotifications = async () => {
         let inviteNotifications: Notification[] = [];
         let uiNotifications: Notification[] = [];

         try {
            const invites = await getReceivedInvites();
            inviteNotifications = invites
               .filter(inv => inv.status === 'PENDING')
               .map(inv => ({
                  id: inv.id + 100000,
                  type: 'TEAM_INVITE' as NotiType,
                  content: `'${inv.teamName}' 팀에서 초대가 도착했습니다. (from ${inv.inviterName})`,
                  time: formatRelativeTime(inv.createdAt),
                  read: false
               }));
         } catch (error) {
            console.error("Failed to load invites:", error);
         }

         try {
            const notificationsData = await getNotifications(20);
            // Filter out TEAM_INVITE since we already get invites from getReceivedInvites
            uiNotifications = notificationsData
               .filter((n: NotificationDto) => n.type !== 'TEAM_INVITE')
               .map((n: NotificationDto) => ({
                  id: n.id,
                  type: mapNotificationType(n.type),
                  content: n.body || n.title,
                  time: formatRelativeTime(n.createdAt),
                  read: n.isRead
               }));
         } catch (error) {
            console.error("Failed to load notifications:", error);
         }

         setNotifications([...inviteNotifications, ...uiNotifications]);
      };

      fetchNotifications();
   }, []);

   // Real-time notification subscription
   const handleNewNotification = useCallback((notification: NotificationDto) => {
      // Skip TEAM_INVITE - handled by invite list
      if (notification.type === 'TEAM_INVITE') {
         // TODO: Could refresh invites here via getReceivedInvites
         return;
      }
      const newNoti: Notification = {
         id: notification.id,
         type: mapNotificationType(notification.type),
         content: notification.body || notification.title,
         time: formatRelativeTime(notification.createdAt),
         read: notification.isRead
      };
      setNotifications(prev => [newNoti, ...prev]);
   }, []);

   useNotifications(user?.id, handleNewNotification);

   const unreadCount = notifications.filter(n => !n.read).length;

   // 검색 필터링된 팀 목록
   const filteredTeams = teams.filter(team =>
      team.name.toLowerCase().includes(searchTerm.toLowerCase())
   );

   // 알림 핸들러 logic
   const handleMarkAsRead = async (id: number) => {
      try {
         // Team invite notifications have offset IDs (100000+)
         if (id < 100000) {
            await markNotificationAsRead(id);
         }
         setNotifications(notifications.map(n => n.id === id ? { ...n, read: true } : n));
      } catch (error) {
         console.error("Failed to mark notification as read:", error);
      }
   };

   const handleDelete = async (id: number) => {
      try {
         if (id < 100000) {
            await deleteNotification(id);
         }
         setNotifications(notifications.filter(n => n.id !== id));
      } catch (error) {
         console.error("Failed to delete notification:", error);
      }
   };

   const handleMarkAllRead = async () => {
      try {
         await markAllNotificationsAsRead();
         setNotifications(notifications.map(n => ({ ...n, read: true })));
      } catch (error) {
         console.error("Failed to mark all notifications as read:", error);
      }
   };

   const handleDeleteAll = async () => {
      try {
         await deleteAllNotifications();
         // Keep only team invite notifications (they're managed separately)
         setNotifications(notifications.filter(n => n.id >= 100000));
      } catch (error) {
         console.error("Failed to delete all notifications:", error);
      }
   };

   // Team Invite Response Handlers
   const handleAcceptInvite = async (notificationId: number) => {
      const inviteId = notificationId - 100000;  // Reverse the offset
      try {
         await respondToInvite(inviteId, true);
         setNotifications(notifications.filter(n => n.id !== notificationId));
         await refreshTeams();  // Refresh team list to show the new team
         alert('팀 초대를 수락했습니다.');
      } catch (error) {
         console.error("Failed to accept invite:", error);
         alert('초대 수락에 실패했습니다.');
      }
   };

   const handleRejectInvite = async (notificationId: number) => {
      const inviteId = notificationId - 100000;  // Reverse the offset
      try {
         await respondToInvite(inviteId, false);
         setNotifications(notifications.filter(n => n.id !== notificationId));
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
         alert("Failed to create team. Please try again.");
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

         {/* --- 메인 영역 --- */}
         <main className="flex-1 flex flex-col min-w-0 z-10 relative" onClick={() => setIsNotiOpen(false)}>

            {/* 2. 헤더 (알림 기능 추가) */}
            <header className="h-16 px-8 flex items-center justify-between backdrop-blur-sm bg-transparent relative z-50">
               <div>
                  <h1 className="text-xl font-bold text-white flex items-center gap-2">
                     Hello, {user?.name || 'User'} <span className="text-2xl">👋</span>
                  </h1>
                  <p className="text-xs text-[#8b949e]">Here's what's happening in your universe today.</p>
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
                     />
                  </div>

                  <button
                     onClick={() => setIsCreateTeamModalOpen(true)}
                     className="bg-[#238636] hover:bg-[#2ea043] text-white px-4 py-2 rounded-md text-sm font-bold shadow-lg transition-all flex items-center gap-2 h-9"
                  >
                     <Plus size={16} /> New Team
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
                        <div><div className="text-2xl font-bold text-white">{teams.length}</div><div className="text-xs text-[#8b949e] font-medium uppercase">Active Teams</div></div>
                     </div>
                  </div>
                  <div className="bg-[#161b22]/60 border border-[#30363d] p-5 rounded-xl backdrop-blur-md hover:border-[#a371f7]/50 transition-colors group">
                     <div className="flex items-center gap-4">
                        <div className="p-3 rounded-lg bg-[#a371f7]/20 text-[#a371f7] group-hover:scale-110 transition-transform"><Zap size={24} /></div>
                        <div><div className="text-2xl font-bold text-white">12</div><div className="text-xs text-[#8b949e] font-medium uppercase">Total Issues</div></div>
                     </div>
                  </div>
                  <div className="bg-[#161b22]/60 border border-[#30363d] p-5 rounded-xl backdrop-blur-md hover:border-[#3fb950]/50 transition-colors group">
                     <div className="flex items-center gap-4">
                        <div className="p-3 rounded-lg bg-[#238636]/20 text-[#3fb950] group-hover:scale-110 transition-transform"><GitPullRequest size={24} /></div>
                        <div><div className="text-2xl font-bold text-white">5</div><div className="text-xs text-[#8b949e] font-medium uppercase">Pending Reviews</div></div>
                     </div>
                  </div>
               </div>

               {/* 팀 리스트 섹션 */}
               <div className="mb-4 flex items-center justify-between">
                  <h2 className="text-lg font-bold text-white flex items-center gap-2">
                     <Monitor size={18} className="text-[#8b949e]" /> Your Teams
                  </h2>
                  <div className="relative">
                     <Search size={14} className="absolute left-3 top-1/2 -translate-y-1/2 text-[#8b949e]" />
                     <input
                        type="text"
                        placeholder="Search teams..."
                        className="bg-[#161b22]/80 border border-[#30363d] rounded-full py-1.5 pl-9 pr-4 text-xs text-[#c9d1d9] focus:outline-none focus:border-[#58a6ff]"
                        value={searchTerm}
                        onChange={(e) => setSearchTerm(e.target.value)}
                     />
                  </div>
               </div>

               <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">

                  {filteredTeams.map((team) => (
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
                              Created {team.createdAt ? new Date(team.createdAt).toLocaleDateString() : 'Unknown'}
                           </div>
                        </div>

                        <div className="pt-6 border-t border-[#30363d]/50 flex items-center justify-between">
                           <div className="text-sm text-[#c9d1d9] font-medium flex items-center gap-2">
                              <Users size={16} className="text-[#8b949e]" />
                              {team.memberCount} members
                           </div>
                        </div>
                     </div>
                  ))}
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