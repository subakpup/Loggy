import { useState, useEffect, useMemo } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { ChevronRight, FileText, Edit3, Save, Calendar, Users, Clock, Network } from 'lucide-react';
import { MilkdownEditor } from '../components/common';
import { Sidebar } from '../components/layout';
import { useTeams } from '../contexts/TeamContext';
import { useAuth } from '../contexts/AuthContext';
import {
   getMeetingDetail,
   getMeetingRecord,
   getMeetingRecordDraft,
   saveMeetingRecord,
   type MeetingDetailResponse,
   type MeetingRecordResponse
} from '../api/meeting';
import { getGitGraph, type GitGraphResponse } from '../api/history';
import GitGraph from '../components/history/GitGraph';
import { buildAvatarColorMap, getAvatarColor } from '../utils/avatarColors';

const MeetingRecordPage = () => {
   const { teamId, meetingId } = useParams();
   const navigate = useNavigate();
   const numericMeetingId = Number(meetingId);
   const { teams } = useTeams();
   const { user: currentUser } = useAuth();
   const teamName = teams.find(t => t.id === Number(teamId))?.name || 'Team';

   const [meeting, setMeeting] = useState<MeetingDetailResponse | null>(null);
   const [record, setRecord] = useState<MeetingRecordResponse | null>(null);
   const [content, setContent] = useState('');
   const [isEditing, setIsEditing] = useState(false);
   const [isSaved, setIsSaved] = useState(false);
   const [isLoading, setIsLoading] = useState(true);
   const [isSaving, setIsSaving] = useState(false);
   const [error, setError] = useState<string | null>(null);

   // Tab & History State
   const [activeTab, setActiveTab] = useState<'record' | 'history'>('history');
   const [gitGraphData, setGitGraphData] = useState<GitGraphResponse | null>(null);
   const [isLoadingHistory, setIsLoadingHistory] = useState(false);

   const isLeader = meeting && String(meeting.ownerId) === String(currentUser?.id);

   const memberAvatarColors = useMemo(() => {
      return buildAvatarColorMap(meeting?.members, numericMeetingId);
   }, [meeting, numericMeetingId]);

   useEffect(() => {
      if (!numericMeetingId) return;

      const fetchData = async () => {
         setIsLoading(true);
         setError(null);
         try {
            // Fetch meeting detail
            const meetingData = await getMeetingDetail(numericMeetingId);
            setMeeting(meetingData);

            // Try to fetch saved meeting record first
            let recordSaved = false;
            try {
               const recordData = await getMeetingRecord(numericMeetingId);
               setRecord(recordData);
               setContent(recordData.content);
               setIsSaved(true);
               setIsEditing(false);
               recordSaved = true;
            } catch {
               // No saved record, fetch draft
               try {
                  const draftData = await getMeetingRecordDraft(numericMeetingId);
                  setContent(draftData.content);
                  setIsSaved(false);
                  setIsEditing(true);
               } catch (draftError) {
                  console.error("Failed to load draft", draftError);
                  setContent('*No meeting record draft available.*');
                  setIsEditing(true);
               }
            }

            // 회의 종료 + 회의록 미저장 → Owner만 접근 가능
            const isOwner = String(meetingData.ownerId) === String(currentUser?.id);
            if (meetingData.status === 'FINISHED' && !recordSaved && !isOwner) {
               setError("회의록이 아직 작성되지 않았습니다. 회의장만 접근할 수 있습니다.");
               return;
            }
         } catch (e) {
            console.error("Failed to load meeting record data", e);
            setError("회의록을 불러오지 못했습니다.");
         } finally {
            setIsLoading(false);
         }
      };

      fetchData();
   }, [numericMeetingId, currentUser?.id]);

   // Load History Data when tab switches to history
   useEffect(() => {
      if (activeTab !== 'history' || !numericMeetingId || gitGraphData) return;

      const loadHistoryData = async () => {
         setIsLoadingHistory(true);
         try {
            const graphData = await getGitGraph(numericMeetingId);
            setGitGraphData(graphData);
         } catch (e) {
            console.error("Failed to load history data", e);
         } finally {
            setIsLoadingHistory(false);
         }
      };
      loadHistoryData();
   }, [activeTab, numericMeetingId, gitGraphData]);

   const handleSave = async () => {
      if (!content.trim()) {
         alert("Meeting record content cannot be empty.");
         return;
      }

      setIsSaving(true);
      try {
         const savedRecord = await saveMeetingRecord(numericMeetingId, content);
         setRecord(savedRecord);
         setIsSaved(true);
         setIsEditing(false);
      } catch (e) {
         console.error("Failed to save meeting record", e);
         alert("Failed to save meeting record.");
      } finally {
         setIsSaving(false);
      }
   };

   // Calculate meeting duration
   const getDuration = () => {
      if (meeting?.startedAt && meeting?.finishedAt) {
         const start = new Date(meeting.startedAt).getTime();
         const end = new Date(meeting.finishedAt).getTime();
         const seconds = Math.floor((end - start) / 1000);
         const hours = Math.floor(seconds / 3600);
         const mins = Math.floor((seconds % 3600) / 60);
         if (hours > 0) {
            return `${hours}h ${mins}m`;
         }
         return `${mins}m`;
      }
      return null;
   };

   if (isLoading) {
      return (
         <div className="flex h-screen items-center justify-center bg-[#0d1117] text-[#c9d1d9]">
            <div className="flex flex-col items-center gap-4">
               <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-[#58a6ff]"></div>
               <p className="text-sm font-medium animate-pulse">회의록 불러오는 중...</p>
            </div>
         </div>
      );
   }

   if (error) {
      return (
         <div className="flex h-screen items-center justify-center bg-[#0d1117] text-[#c9d1d9]">
            <div className="text-center">
               <h2 className="text-xl font-bold mb-2 text-[#f85149]">{error}</h2>
               <button onClick={() => navigate(-1)} className="text-[#58a6ff] hover:underline text-sm">뒤로가기</button>
            </div>
         </div>
      );
   }

   return (
      <div className="flex h-screen bg-[#0d1117] text-[#c9d1d9] font-sans selection:bg-[#58a6ff] selection:text-white overflow-hidden relative">
         <div className="absolute top-0 left-0 w-[500px] h-[500px] bg-blue-500/10 rounded-full blur-[120px] pointer-events-none z-0"></div>
         <div className="absolute bottom-0 right-0 w-[500px] h-[500px] bg-purple-500/10 rounded-full blur-[120px] pointer-events-none z-0"></div>

         <Sidebar />

         <main className="flex-1 flex flex-col min-w-0 z-10 relative h-full overflow-hidden">
            {/* Header */}
            <header className="h-16 px-8 flex items-center justify-between backdrop-blur-sm bg-transparent border-b border-[#30363d]/30 relative z-50 shrink-0">
               <nav className="flex items-center text-sm text-[#8b949e]">
                  <span onClick={() => navigate('/main')} className="hover:text-white cursor-pointer transition-colors">메인</span>
                  <ChevronRight size={16} className="mx-2" />
                  <span onClick={() => navigate(`/team/${teamId}`)} className="hover:text-white cursor-pointer transition-colors">{teamName}</span>
                  <ChevronRight size={16} className="mx-2" />
                  <span className="font-bold text-white flex items-center gap-2">
                     <FileText size={16} className="text-[#a371f7]" />
                     {meeting?.name || '회의'} - 회의록
                  </span>
               </nav>

               <div className="flex items-center gap-3">
                  {/* Status Badge */}
                  {isSaved ? (
                     <div className="flex items-center gap-2 bg-[#238636]/20 text-[#3fb950] px-3 py-1 rounded-full border border-[#238636]/40 text-xs font-bold">
                        <Save size={12} /> 저장됨
                     </div>
                  ) : (
                     <div className="flex items-center gap-2 bg-[#d29922]/20 text-[#d29922] px-3 py-1 rounded-full border border-[#d29922]/40 text-xs font-bold">
                        <Edit3 size={12} /> 초안
                     </div>
                  )}

                  {/* Action Buttons (Leader only) */}
                  {isLeader && isEditing && (
                     <button
                        onClick={handleSave}
                        disabled={isSaving}
                        className="px-4 py-2 text-sm font-bold text-white bg-[#238636] border border-[#238636] rounded-md hover:bg-[#2ea043] transition-colors flex items-center gap-2 disabled:opacity-50"
                     >
                        <Save size={14} />
                        {isSaving ? '저장 중...' : '저장'}
                     </button>
                  )}
               </div>
            </header>

            {/* Tab Navigation */}
            <div className="h-14 border-b border-[#30363d]/50 flex items-center px-8 gap-2 bg-[#0d1117]/60 shrink-0">
               <button
                  onClick={() => setActiveTab('history')}
                  className={`flex items-center gap-2 px-4 py-2 rounded-lg font-medium text-sm transition-all ${activeTab === 'history'
                     ? 'bg-[#a371f7] text-white shadow-lg'
                     : 'text-[#8b949e] hover:text-white hover:bg-[#30363d]/50'
                     }`}
               >
                  <Network size={16} />
                  히스토리
               </button>
               <button
                  onClick={() => setActiveTab('record')}
                  className={`flex items-center gap-2 px-4 py-2 rounded-lg font-medium text-sm transition-all ${activeTab === 'record'
                     ? 'bg-[#1f6feb] text-white shadow-lg'
                     : 'text-[#8b949e] hover:text-white hover:bg-[#30363d]/50'
                     }`}
               >
                  <FileText size={16} />
                  회의록
               </button>
            </div>

            {/* Content Area */}
            <div className="flex-1 overflow-y-auto scrollbar-thin scrollbar-thumb-[#30363d] scrollbar-track-transparent">
               {activeTab === 'record' ? (
                  // Meeting Record Tab Content
                  <div className="max-w-[1400px] mx-auto p-6 lg:p-10 flex flex-col min-h-full">

                     {/* Title Header */}
                     <div className="border-b border-[#30363d] pb-6 mb-6">
                        <div className="flex items-start justify-between gap-4">
                           <div>
                              <h1 className="text-3xl font-semibold text-white tracking-tight mb-2 flex items-center gap-3">
                                 <FileText size={28} className="text-[#a371f7]" />
                                 회의록
                              </h1>
                              <div className="flex items-center gap-4 text-sm text-[#8b949e]">
                                 <span className="flex items-center gap-1">
                                    <Calendar size={14} />
                                    {meeting?.finishedAt ? new Date(meeting.finishedAt).toLocaleDateString() : 'N/A'}
                                 </span>
                                 <span className="flex items-center gap-1">
                                    <Users size={14} />
                                    {meeting?.members.length || 0} 참석자
                                 </span>
                                 {getDuration() && (
                                    <span className="flex items-center gap-1">
                                       <Clock size={14} />
                                       {getDuration()}
                                    </span>
                                 )}
                              </div>
                           </div>
                        </div>
                     </div>

                     {/* Two Column Layout */}
                     <div className="flex flex-col lg:flex-row gap-8 lg:gap-12 flex-1">

                        {/* LEFT: Main Content - Milkdown WYSIWYG Editor */}
                        <div className="flex-1 min-w-0">
                           {isEditing && (
                              <div className="flex items-center gap-2 mb-2 text-sm text-[#8b949e]">
                                 <Edit3 size={14} />
                                 <span className="font-bold">편집기</span>
                                 <span className="text-xs text-[#6e7681]">• 마크다운 입력 시 즉시 렌더링됩니다</span>
                              </div>
                           )}
                           <MilkdownEditor
                              key={isEditing ? 'edit' : 'view'}
                              value={content}
                              onChange={setContent}
                              readOnly={!isEditing}
                           />
                        </div>

                        {/* RIGHT: Sidebar Metadata */}
                        <aside className="w-full lg:w-72 shrink-0 space-y-6 pt-1">

                           {/* Meeting Info */}
                           <div className="border-b border-[#30363d] pb-4">
                              <h3 className="text-xs font-bold text-[#8b949e] mb-2">회의</h3>
                              <div className="text-sm text-[#c9d1d9]">
                                 <div className="font-medium truncate" title={meeting?.name}>{meeting?.name || '알 수 없는 회의'}</div>
                                 <div className="text-xs text-[#8b949e] mt-0.5">{teamName}</div>
                              </div>
                           </div>

                           {/* Owner */}
                           <div className="border-b border-[#30363d] pb-4">
                              <h3 className="text-xs font-bold text-[#8b949e] mb-2">회의장</h3>
                              <div className="flex items-center gap-2 text-sm text-[#c9d1d9] font-medium">
                                 <div className={`w-6 h-6 rounded-full ${getAvatarColor(memberAvatarColors, meeting?.ownerId)} flex items-center justify-center text-[10px] text-white font-bold shadow-sm`}>
                                    {meeting?.members.find(m => m.userId === meeting.ownerId)?.displayName[0] || 'O'}
                                 </div>
                                 {meeting?.members.find(m => m.userId === meeting.ownerId)?.displayName || '회의장'}
                              </div>
                           </div>

                           {/* Date */}
                           <div className="border-b border-[#30363d] pb-4">
                              <h3 className="text-xs font-bold text-[#8b949e] mb-2">회의 날짜</h3>
                              <div className="text-sm text-[#c9d1d9]">
                                 {meeting?.finishedAt
                                    ? new Date(meeting.finishedAt).toLocaleDateString(undefined, { year: 'numeric', month: 'short', day: 'numeric' })
                                    : '없음'}
                              </div>
                           </div>

                           {/* Record Status */}
                           <div className="border-b border-[#30363d] pb-4">
                              <h3 className="text-xs font-bold text-[#8b949e] mb-2">회의록 상태</h3>
                              <div className="text-sm">
                                 {isSaved ? (
                                    <span className="text-[#3fb950] font-medium">저장됨</span>
                                 ) : (
                                    <span className="text-[#d29922] font-medium">초안 (미저장)</span>
                                 )}
                              </div>
                              {record?.createdAt && (
                                 <div className="text-xs text-[#8b949e] mt-1">
                                    마지막 저장: {new Date(record.createdAt).toLocaleString()}
                                 </div>
                              )}
                           </div>

                           {/* Participants */}
                           <div>
                              <div className="flex items-center justify-between mb-2">
                                 <h3 className="text-xs font-bold text-[#8b949e]">참석자</h3>
                                 <span className="text-xs text-[#8b949e] bg-[#30363d] px-1.5 rounded-full">{meeting?.members.length || 0}</span>
                              </div>
                              <div className="flex flex-wrap gap-2">
                                 {meeting?.members.slice(0, 8).map((member) => (
                                    <div
                                       key={member.userId}
                                       className={`w-7 h-7 rounded-full ${getAvatarColor(memberAvatarColors, member.userId)} border border-[#0d1117] flex items-center justify-center text-[10px] text-white`}
                                       title={member.displayName}
                                    >
                                       {member.displayName[0]}
                                    </div>
                                 ))}
                                 {(meeting?.members.length || 0) > 8 && (
                                    <div className="w-7 h-7 rounded-full bg-[#30363d] border border-[#0d1117] flex items-center justify-center text-[10px] text-[#8b949e]">
                                       +{(meeting?.members.length || 0) - 8}
                                    </div>
                                 )}
                              </div>
                           </div>

                        </aside>
                     </div>
                  </div>
               ) : (
                  // History Tab Content
                  isLoadingHistory ? (
                     <div className="flex items-center justify-center h-full py-20">
                        <div className="flex flex-col items-center gap-4">
                           <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-[#a371f7]"></div>
                           <p className="text-sm text-[#8b949e]">히스토리 불러오는 중...</p>
                        </div>
                     </div>
                  ) : gitGraphData ? (
                     <GitGraph
                        meetingName={gitGraphData.meeting.name}
                        issues={gitGraphData.issues}
                     />
                  ) : (
                     <div className="flex items-center justify-center h-full py-20 text-[#8b949e]">
                        히스토리 데이터를 불러올 수 없습니다.
                     </div>
                  )
               )}
            </div>
         </main>
      </div>
   );
};

export default MeetingRecordPage;
