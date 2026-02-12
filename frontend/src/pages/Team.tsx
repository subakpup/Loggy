import { useState, useEffect, useCallback } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { ChevronRight, Bell, User as UserIcon, Plus, Search, Settings, MessageSquare, UserPlus, Trash2 } from 'lucide-react';

import { useAuth } from '../contexts/AuthContext';
import { useTeams } from '../contexts/TeamContext';
import { useTeamEvents, type TeamEvent } from '../hooks/useTeamEvents';
import { useUserStatus, type UserStatusEvent } from '../hooks/useUserStatus';
import { useNotificationContext } from '../contexts/NotificationContext';
// Remvoed api imports as they are handled in context now

import { Sidebar } from '../components/layout';
import Avatar from '../components/common/Avatar';
import { CreateMeetingModal, InviteMemberModal } from '../components/team';
import { NotificationDropdown } from '../components/common';
import {
   getTeamDetail,
   inviteMember,
   removeMember,
   leaveTeam,
   deleteTeam,
   updateTeam,
   delegateLeader,
   getTeamInvites,
   cancelInvite,
   type TeamMemberResponse,
   type UserSearchResponse,
   type TeamInviteResponse
} from '../api/team';
import { getMeetings, createMeeting, type MeetingListResponse } from '../api/meeting';

const TeamPage = () => {
   const navigate = useNavigate();
   const { teamId } = useParams();
   const numericTeamId = Number(teamId);
   const { user } = useAuth();
   const { refreshTeams } = useTeams();

   const [activeTab, setActiveTab] = useState<'meetings' | 'members' | 'settings'>('meetings');
   const [loading, setLoading] = useState(true);

   // Modals
   const [isCreateMeetingModalOpen, setIsCreateMeetingModalOpen] = useState(false);
   const [isInviteModalOpen, setIsInviteModalOpen] = useState(false);

   // Notification State (Actions from Context)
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

   // Search State
   const [searchTerm, setSearchTerm] = useState("");

   // Data State
   const [meetings, setMeetings] = useState<MeetingListResponse[]>([]);
   const [members, setMembers] = useState<TeamMemberResponse[]>([]);
   const [teamName, setTeamName] = useState("");
   const [myRole, setMyRole] = useState<string>("");
   const [selectedNewLeaderId, setSelectedNewLeaderId] = useState<number | null>(null);
   const [pendingInvites, setPendingInvites] = useState<TeamInviteResponse[]>([]);

   const isLeader = myRole === 'LEADER';

   // Fetch Team Detail on Mount
   useEffect(() => {
      if (!numericTeamId) return;

      const fetchData = async () => {
         try {
            const teamDetail = await getTeamDetail(numericTeamId);
            setTeamName(teamDetail.name);
            setMembers(teamDetail.members);

            // Fetch Meetings
            const meetingsData = await getMeetings(numericTeamId);
            setMeetings(meetingsData);

            // Fetch Pending Invites (Outbound)
            try {
               const invitesData = await getTeamInvites(numericTeamId);
               setPendingInvites(invitesData.filter(i => i.status === 'PENDING'));
            } catch {
               setPendingInvites([]);
            }

            // Determine My Role
            const me = teamDetail.members.find(m => m.userId === user?.id);
            if (me) {
               setMyRole(me.role);
            } else {
               setMyRole("MEMBER");
            }

         } catch (error) {
            console.error("Failed to fetch team detail:", error);
         } finally {
            setLoading(false);
         }
      };

      fetchData();
   }, [numericTeamId, user?.id]);

   // Refresh notifications when entering Team page
   useEffect(() => {
      refreshNotifications();
   }, [refreshNotifications]);

   // Real-time team events subscription
   const handleTeamEvent = useCallback((event: TeamEvent) => {
      if (event.teamId !== numericTeamId) return;

      switch (event.eventType) {
         case 'MEMBER_JOINED':
            // Refresh members list
            getTeamDetail(numericTeamId).then(teamDetail => {
               setMembers(teamDetail.members);
            }).catch(console.error);
            // Remove accepted invite from pending list
            setPendingInvites(prev => prev.filter(i => i.targetUserId !== event.userId));
            break;
         case 'MEETING_CREATED':
            getMeetings(numericTeamId).then(setMeetings).catch(console.error);
            break;
         case 'MEMBER_KICKED':
            // If current user was kicked, navigate away
            if (event.userId === user?.id) {
               alert('이 팀에서 제외되었습니다.');
               refreshTeams();
               navigate('/main');
            } else {
               // Remove the kicked member from local state
               setMembers(prev => prev.filter(m => m.userId !== event.userId));
            }
            break;
         case 'TEAM_DELETED':
            alert('이 팀이 삭제되었습니다.');
            refreshTeams();
            navigate('/main');
            break;
      }
   }, [numericTeamId, user?.id, refreshTeams, navigate]);

   useTeamEvents(user?.id, handleTeamEvent);

   // Real-time user status sync (for member list)
   const handleUserStatusChange = useCallback((event: UserStatusEvent) => {
      setMembers(prev => prev.map(member =>
         member.userId === event.userId
            ? { ...member, status: event.status as any }
            : member
      ));
   }, []);

   useUserStatus(handleUserStatusChange);


   // --- Handlers ---

   // Create Meeting
   const handleCreateMeeting = async (name: string, participantIds: number[]) => {
      try {
         await createMeeting(numericTeamId, { name, participantIds });
         // Refresh list
         const updatedMeetings = await getMeetings(numericTeamId);
         setMeetings(updatedMeetings);
         setIsCreateMeetingModalOpen(false);
      } catch (error) {
         console.error("Failed to create meeting:", error);
         alert("회의 생성에 실패했습니다.");
      }
   };

   // Member Management
   const handleInviteMember = async (user: UserSearchResponse) => {
      try {
         const newInvite = await inviteMember(numericTeamId, user.id);
         alert(`${user.displayName}님에게 초대를 보냈습니다.`);
         // Add the new invite to pending list immediately
         setPendingInvites(prev => [...prev, newInvite]);
      } catch (error) {
         console.error("Failed to invite member:", error);
         alert("구성원 초대에 실패했습니다.");
      }
   };

   const handleRemoveMember = async (targetUserId: number) => {
      if (confirm('이 구성원을 제거하시겠습니까?')) {
         try {
            await removeMember(numericTeamId, targetUserId);
            setMembers(members.filter(m => m.userId !== targetUserId));
         } catch (error) {
            console.error("Failed to remove member:", error);
            alert("구성원 제거에 실패했습니다.");
         }
      }
   };

   const handleCancelInvite = async (inviteId: number) => {
      if (confirm('이 초대를 취소하시겠습니까?')) {
         try {
            await cancelInvite(numericTeamId, inviteId);
            setPendingInvites(pendingInvites.filter(i => i.id !== inviteId));
         } catch (error) {
            console.error("Failed to cancel invite:", error);
            alert("초대 취소에 실패했습니다.");
         }
      }
   };

   // Team Settings Handlers
   const handleRenameTeam = async () => {
      try {
         await updateTeam(numericTeamId, teamName);
         await refreshTeams();  // Update team list
         alert(`팀 이름이 "${teamName}"(으)로 변경되었습니다.`);
      } catch (error) {
         console.error("Failed to rename team:", error);
         alert("팀 이름 변경에 실패했습니다.");
      }
   };

   const handleTransferOwnership = async (newLeaderId: number) => {
      if (confirm('팀장을 위임하시겠습니까? 이 작업은 되돌릴 수 없습니다.')) {
         try {
            await delegateLeader(numericTeamId, newLeaderId);
            alert('팀장이 위임되었습니다.');
            // Refresh team data to update roles
            const teamDetail = await getTeamDetail(numericTeamId);
            setMembers(teamDetail.members);
            const me = teamDetail.members.find(m => m.userId === user?.id);
            setMyRole(me?.role || 'MEMBER');
            await refreshTeams();  // Update team list (role changed)
         } catch (error) {
            console.error('Failed to transfer ownership:', error);
            alert('팀장 위임에 실패했습니다.');
         }
      }
   };

   const handleLeaveTeam = async () => {
      if (isLeader) {
         alert("팀장은 팀을 나갈 수 없습니다. 먼저 팀장을 위임해주세요.");
         return;
      }

      if (confirm("이 팀을 나가시겠습니까?")) {
         try {
            await leaveTeam(numericTeamId);
            alert("팀에서 나갔습니다.");
            await refreshTeams();  // Update team list
            navigate('/main');
         } catch (error) {
            console.error("Failed to leave team:", error);
            alert("팀 나가기에 실패했습니다.");
         }
      }
   };

   const handleDeleteTeam = async () => {
      const confirmation = prompt(`확인을 위해 아래에 "${teamName}"을(를) 입력해주세요`);
      if (confirmation === teamName) {
         try {
            await deleteTeam(numericTeamId);
            alert("팀이 삭제되었습니다.");
            await refreshTeams();  // Update team list
            navigate('/main');
         } catch (error) {
            console.error("Failed to delete team:", error);
            alert("팀 삭제에 실패했습니다.");
         }
      } else {
         if (confirmation !== null) alert("팀 이름이 일치하지 않습니다.");
      }
   };

   // Notifications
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

   // Reset search when tab changes
   useEffect(() => {
      setSearchTerm("");
   }, [activeTab]);

   // Filtering
   const filteredMeetings = meetings.filter(m =>
      m.name.toLowerCase().includes(searchTerm.toLowerCase())
   );
   const filteredMembers = members.filter(m =>
      m.displayName.toLowerCase().includes(searchTerm.toLowerCase())
   );

   if (loading) {
      return (
         <div className="flex h-screen bg-[#0d1117] items-center justify-center text-[#c9d1d9]">
            <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-[#58a6ff]"></div>
         </div>
      );
   }

   return (
      <div className="flex h-screen bg-[#0d1117] text-[#c9d1d9] font-sans selection:bg-[#58a6ff] selection:text-white overflow-hidden relative">
         <div className="absolute top-0 left-0 w-[500px] h-[500px] bg-blue-500/10 rounded-full blur-[120px] pointer-events-none z-0"></div>
         <div className="absolute bottom-0 right-0 w-[500px] h-[500px] bg-purple-500/10 rounded-full blur-[120px] pointer-events-none z-0"></div>

         <Sidebar />

         <main className="flex-1 flex flex-col min-w-0 z-10 relative" onClick={() => setIsNotiOpen(false)}>
            {/* Header */}
            <header className="h-16 px-8 flex items-center justify-between backdrop-blur-sm bg-transparent border-b border-[#30363d]/30 relative z-50">
               <nav className="flex items-center text-sm text-[#8b949e]">
                  <span onClick={() => navigate('/main')} className="hover:text-white cursor-pointer transition-colors">메인</span>
                  <ChevronRight size={16} className="mx-2" />
                  <span className="font-bold text-white">{teamName}</span>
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
                        onMarkAllRead={handleMarkAllRead}
                        onDeleteAll={handleDeleteAll}
                        onMarkAsRead={handleMarkAsRead}
                        onDelete={handleDelete}
                        getNotificationLink={getNotificationLink}
                     />
                  </div>

                  <button
                     onClick={() => setIsCreateMeetingModalOpen(true)}
                     className="bg-[#238636] hover:bg-[#2ea043] text-white px-4 py-2 rounded-md text-sm font-bold shadow-lg transition-all flex items-center gap-2 h-9"
                  >
                     <Plus size={16} /> 새 회의
                  </button>
               </div>
            </header>

            {/* Tabs & Search */}
            <div className="px-8 border-b border-[#30363d]/30 backdrop-blur-md sticky top-0 z-20 flex justify-between items-center">
               <div className="flex gap-8">
                  <button onClick={() => setActiveTab('meetings')} className={`py-4 text-sm font-bold border-b-2 transition-colors flex items-center gap-2 ${activeTab === 'meetings' ? 'border-[#f78166] text-white' : 'border-transparent text-[#8b949e] hover:text-[#c9d1d9]'}`}>
                     <MessageSquare size={16} /> 회의
                  </button>
                  <button onClick={() => setActiveTab('members')} className={`py-4 text-sm font-bold border-b-2 transition-colors flex items-center gap-2 ${activeTab === 'members' ? 'border-[#f78166] text-white' : 'border-transparent text-[#8b949e] hover:text-[#c9d1d9]'}`}>
                     <UserIcon size={16} /> 구성원
                  </button>
                  <button onClick={() => setActiveTab('settings')} className={`py-4 text-sm font-bold border-b-2 transition-colors flex items-center gap-2 ${activeTab === 'settings' ? 'border-[#f78166] text-white' : 'border-transparent text-[#8b949e] hover:text-[#c9d1d9]'}`}>
                     <Settings size={16} /> 설정
                  </button>
               </div>

               {(activeTab === 'meetings' || activeTab === 'members') && (
                  <div className="relative">
                     <Search size={14} className="absolute left-3 top-1/2 -translate-y-1/2 text-[#8b949e]" />
                     <input
                        type="text"
                        placeholder={activeTab === 'meetings' ? "회의 검색..." : "구성원 검색..."}
                        value={searchTerm}
                        onChange={(e) => setSearchTerm(e.target.value)}
                        className="bg-[#161b22]/80 border border-[#30363d] rounded-full py-1.5 pl-9 pr-4 text-xs text-[#c9d1d9] focus:outline-none focus:border-[#58a6ff] w-64 transition-all focus:w-80"
                     />
                  </div>
               )}
            </div>

            {/* Content */}
            <div className="flex-1 overflow-y-auto p-8">
               {activeTab === 'meetings' && (
                  <div className="max-w-5xl mx-auto space-y-4">
                     {filteredMeetings.length > 0 ? (
                        filteredMeetings.map((meeting) => (
                           <div key={meeting.id} onClick={() => {
                              if (meeting.status === 'FINISHED') {
                                 navigate(`/team/${teamId}/meeting/${meeting.id}/record`);
                              } else {
                                 navigate(`/team/${teamId}/meeting/${meeting.id}`);
                              }
                           }} className="group relative bg-[#161b22]/60 border border-[#30363d] rounded-xl p-6 hover:border-[#58a6ff]/50 transition-all cursor-pointer backdrop-blur-md hover:shadow-[0_0_20px_rgba(0,0,0,0.3)] flex items-start justify-between overflow-hidden">
                              <div className="absolute left-0 top-0 bottom-0 w-1 bg-gradient-to-b from-[#58a6ff] to-[#a371f7] scale-y-0 group-hover:scale-y-100 transition-transform duration-300 origin-top"></div>
                              <div className="flex-1">
                                 <div className="flex items-center gap-3 mb-2">
                                    <h3 className="text-xl font-bold text-white group-hover:text-[#58a6ff] transition-colors">{meeting.name}</h3>
                                    {meeting.status === 'STARTED' && (
                                       <span className="bg-[#1f6feb]/20 text-[#58a6ff] text-[10px] font-bold px-2 py-0.5 rounded-full border border-[#1f6feb]/40 flex items-center gap-1 animate-pulse shadow-[0_0_10px_rgba(88,166,255,0.2)]">
                                          <span className="w-1.5 h-1.5 rounded-full bg-[#58a6ff]"></span> 회의중
                                       </span>
                                    )}
                                    {meeting.status === 'FINISHED' && <span className="text-[#8b949e] text-xs px-2 py-0.5 rounded-full border border-[#30363d] bg-[#161b22]">회의종료</span>}
                                    {meeting.status === 'CREATED' && <span className="text-[#d29922] text-xs px-2 py-0.5 rounded-full border border-[#d29922]/30 bg-[#d29922]/10">회의예정</span>}
                                 </div>
                                 <div className="text-xs text-[#8b949e] flex items-center gap-2 mt-2">
                                    <span className="w-2 h-2 rounded-full bg-[#30363d]"></span>
                                    {meeting.participantCount} 참가자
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
                                    <MessageSquare size={36} className="text-[#8b949e] group-hover:text-[#c9d1d9] transition-colors" />
                                    <div className="absolute top-6 right-6 w-3 h-3 bg-[#58a6ff] rounded-full animate-pulse opacity-75"></div>
                                 </>
                              )}
                           </div>
                           <h3 className="text-xl font-bold text-white mb-2">
                              {searchTerm ? '검색 결과가 없습니다' : '예정된 회의가 없습니다'}
                           </h3>
                           <p className="text-[#8b949e] text-sm max-w-md mb-8 leading-relaxed">
                              {searchTerm
                                 ? `"${searchTerm}"에 해당하는 회의를 찾지 못했어요. 다른 키워드를 시도해보세요.`
                                 : "이 팀에는 아직 예정된 회의가 없습니다. 새 회의를 만들어 협업을 시작해보세요!"}
                           </p>

                           {!searchTerm && (
                              <button
                                 onClick={() => setIsCreateMeetingModalOpen(true)}
                                 className="group relative inline-flex items-center justify-center px-8 py-3 font-bold text-white transition-all duration-200 bg-[#238636] rounded-full focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-[#238636] hover:bg-[#2ea043] hover:scale-105 shadow-[0_0_20px_rgba(46,160,67,0.4)] overflow-hidden"
                              >
                                 <span className="relative flex items-center gap-2">
                                    <Plus size={20} className="group-hover:rotate-90 transition-transform duration-300" />
                                    새 회의 만들기
                                 </span>
                              </button>
                           )}
                        </div>
                     )}
                  </div>
               )}

               {activeTab === 'members' && (
                  <div className="max-w-4xl mx-auto">
                     <div className="flex justify-between items-center mb-6">
                        <h2 className="text-xl font-bold text-white">팀 구성원 ({members.length})</h2>
                        <button
                           onClick={() => setIsInviteModalOpen(true)}
                           className="bg-[#238636] hover:bg-[#2ea043] text-white px-4 py-2 rounded-md text-sm font-bold shadow-lg flex items-center gap-2 transition-all"
                        >
                           <UserPlus size={16} /> 구성원 초대
                        </button>
                     </div>
                     <div className="bg-[#161b22]/60 border border-[#30363d] rounded-xl overflow-hidden backdrop-blur-md">
                        {filteredMembers.map((member) => (
                           <div key={member.userId} className="group flex items-center justify-between p-4 border-b border-[#30363d] last:border-b-0 hover:bg-[#30363d]/30 transition-colors">
                              <div className="flex items-center gap-4">
                                 <Avatar name={member.displayName} size="md" />
                                 <div>
                                    <div className="flex items-center gap-2">
                                       <span className="font-bold text-white">{member.displayName}</span>
                                       {member.role === 'LEADER' && <span className="text-[10px] bg-[#1f6feb]/20 text-[#58a6ff] px-1.5 py-0.5 rounded border border-[#1f6feb]/40 font-bold">팀장</span>}
                                    </div>
                                    <div className="text-sm text-[#8b949e]">{member.email}</div>
                                 </div>
                              </div>
                              <div className="flex items-center justify-end h-8">
                                 <div className="text-xs text-[#8b949e] whitespace-nowrap">참여 {new Date(member.joinedAt).toLocaleDateString()}</div>

                                 {/* Only Leader can delete others, and cannot delete themselves */}
                                 {isLeader && member.userId !== user?.id && (
                                    <div className="w-0 opacity-0 group-hover:w-8 group-hover:opacity-100 transition-all duration-300 ease-out overflow-hidden flex justify-end">
                                       <button
                                          onClick={(e) => {
                                             e.stopPropagation();
                                             handleRemoveMember(member.userId);
                                          }}
                                          className="text-[#8b949e] hover:text-[#f85149] p-1 rounded-md hover:bg-[#30363d] transition-colors"
                                          title="구성원 제거"
                                       >
                                          <Trash2 size={16} />
                                       </button>
                                    </div>
                                 )}
                              </div>
                           </div>
                        ))}
                     </div>

                     {/* Pending Invites Section */}
                     {isLeader && pendingInvites.length > 0 && (
                        <div className="mt-6">
                           <h3 className="text-lg font-bold text-white mb-4">대기 중인 초대 ({pendingInvites.length})</h3>
                           <div className="bg-[#161b22]/60 border border-[#30363d] rounded-xl overflow-hidden backdrop-blur-md">
                              {pendingInvites.map((invite) => (
                                 <div key={invite.id} className="group flex items-center justify-between p-4 border-b border-[#30363d] last:border-b-0 hover:bg-[#30363d]/30 transition-colors">
                                    <div className="flex items-center gap-4">
                                       <Avatar name={invite.targetUserName} size="md" />
                                       <div>
                                          <div className="flex items-center gap-2">
                                             <span className="font-bold text-white">{invite.targetUserName}</span>
                                             <span className="text-[10px] bg-[#d29922]/20 text-[#d29922] px-1.5 py-0.5 rounded border border-[#d29922]/40 font-bold">대기 중</span>
                                          </div>
                                          <div className="text-sm text-[#8b949e]">{invite.inviterName}님이 초대함</div>
                                       </div>
                                    </div>
                                    <div className="flex items-center gap-2">
                                       <div className="text-xs text-[#8b949e] whitespace-nowrap">
                                          발송 {new Date(invite.createdAt).toLocaleDateString()}
                                       </div>
                                       <button
                                          onClick={(e) => {
                                             e.stopPropagation();
                                             handleCancelInvite(invite.id);
                                          }}
                                          className="text-[#8b949e] hover:text-[#f85149] p-1 rounded-md hover:bg-[#30363d] transition-colors"
                                          title="초대 취소"
                                       >
                                          <Trash2 size={16} />
                                       </button>
                                    </div>
                                 </div>
                              ))}
                           </div>
                        </div>
                     )}
                  </div>
               )}

               {activeTab === 'settings' && (
                  <div className="max-w-3xl mx-auto space-y-8">

                     {/* Admin Settings (Leader Only) */}
                     {isLeader && (
                        <div className="space-y-4">
                           <h3 className="text-lg font-bold text-white border-b border-[#30363d] pb-2">팀 관리</h3>
                           <div className="space-y-2">
                              <label className="block text-sm font-bold text-[#c9d1d9]">팀 이름</label>
                              <div className="flex gap-2">
                                 <input
                                    type="text"
                                    value={teamName}
                                    onChange={(e) => setTeamName(e.target.value)}
                                    className="flex-1 bg-[#0d1117] border border-[#30363d] rounded-md px-3 py-2 text-white focus:border-[#58a6ff] focus:ring-1 focus:ring-[#58a6ff] outline-none transition-all"
                                 />
                                 <button
                                    onClick={handleRenameTeam}
                                    className="px-4 py-2 bg-[#21262d] border border-[#30363d] rounded-md text-[#c9d1d9] font-bold hover:bg-[#30363d] hover:text-white transition-colors"
                                 >
                                    이름 변경
                                 </button>
                              </div>
                           </div>
                        </div>
                     )}

                     {/* Danger Zone */}
                     <div className="space-y-4">
                        <h3 className="text-lg font-bold text-[#f85149] border-b border-[#30363d] pb-2">주의</h3>
                        <div className="bg-[#161b22]/40 border border-[#f85149]/30 rounded-lg p-4 space-y-4">

                           {/* Transfer & Delete (Leader Only) */}
                           {isLeader && (
                              <>
                                 <div className="flex items-center justify-between gap-4">
                                    <div className="flex-1">
                                       <div className="font-bold text-[#c9d1d9]">팀장 위임</div>
                                       <div className="text-sm text-[#8b949e]">팀장을 다른 사용자에게 위임합니다.</div>
                                    </div>
                                    <div className="flex items-center gap-2">
                                       <select
                                          value={selectedNewLeaderId ?? ''}
                                          onChange={(e) => setSelectedNewLeaderId(e.target.value ? Number(e.target.value) : null)}
                                          className="bg-[#0d1117] border border-[#30363d] rounded-md px-3 py-1.5 text-sm text-[#c9d1d9] focus:border-[#58a6ff] focus:ring-1 focus:ring-[#58a6ff] outline-none transition-all min-w-[150px]"
                                       >
                                          <option value="">구성원 선택</option>
                                          {members.filter(m => m.userId !== user?.id).map(member => (
                                             <option key={member.userId} value={member.userId}>
                                                {member.displayName}
                                             </option>
                                          ))}
                                       </select>
                                       <button
                                          onClick={() => selectedNewLeaderId && handleTransferOwnership(selectedNewLeaderId)}
                                          disabled={!selectedNewLeaderId}
                                          className="px-4 py-1.5 border border-[#30363d] rounded-md text-[#c9d1d9] text-sm font-bold hover:bg-[#b62324] hover:border-[#b62324] hover:text-white transition-colors disabled:opacity-50 disabled:cursor-not-allowed disabled:hover:bg-transparent disabled:hover:border-[#30363d] disabled:hover:text-[#c9d1d9]"
                                       >
                                          위임
                                       </button>
                                    </div>
                                 </div>
                                 <div className="w-full h-[1px] bg-[#30363d]/50"></div>
                              </>
                           )}


                           {/* Leave Team (Visible to All) */}
                           <div className="flex items-center justify-between">
                              <div><div className="font-bold text-[#c9d1d9]">팀 나가기</div><div className="text-sm text-[#8b949e]">이 팀에 대한 접근 권한을 해제합니다.</div></div>
                              <button
                                 onClick={handleLeaveTeam}
                                 className="px-4 py-1.5 border border-[#30363d] rounded-md text-[#c9d1d9] text-sm font-bold hover:bg-[#b62324] hover:border-[#b62324] hover:text-white transition-colors"
                              >
                                 팀 나가기
                              </button>
                           </div>

                           {/* Delete Team (Leader Only) */}
                           {isLeader && (
                              <>
                                 <div className="w-full h-[1px] bg-[#30363d]/50"></div>
                                 <div className="flex items-center justify-between">
                                    <div><div className="font-bold text-[#c9d1d9]">팀 삭제</div><div className="text-sm text-[#8b949e]">이 팀과 모든 데이터를 영구적으로 삭제합니다.</div></div>
                                    <button
                                       onClick={handleDeleteTeam}
                                       className="px-4 py-1.5 border border-[#f85149]/50 rounded-md text-[#f85149] text-sm font-bold hover:bg-[#b62324] hover:border-[#b62324] hover:text-white transition-colors"
                                    >
                                       팀 삭제
                                    </button>
                                 </div>
                              </>
                           )}
                        </div>
                     </div>
                  </div>
               )}
            </div>

            {/* Modals */}
            <CreateMeetingModal
               isOpen={isCreateMeetingModalOpen}
               onClose={() => setIsCreateMeetingModalOpen(false)}
               onCreate={handleCreateMeeting}
               members={members.map(m => ({
                  userId: m.userId,
                  displayName: m.displayName,
                  email: m.email,
                  role: m.role as 'LEADER' | 'MEMBER',
                  joinedAt: m.joinedAt,
                  status: 'ACTIVE', // Default mapping
               }))}
            />

            <InviteMemberModal
               isOpen={isInviteModalOpen}
               onClose={() => setIsInviteModalOpen(false)}
               onInvite={handleInviteMember}
            />
         </main>
      </div>
   );
};

export default TeamPage;
