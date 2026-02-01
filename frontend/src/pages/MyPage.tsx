import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { User, Mail, Github, Link, MapPin, Calendar, Layers, GitCommit, GitPullRequest, Zap, Settings, Camera, Save, Bell, LogOut, MessageSquare } from 'lucide-react';
import { activities, generateContributionLevel } from '../data/activities';
import { useAuth } from '../contexts/AuthContext';
import { NavRail } from '../components/layout';


const MyPage = () => {
   const navigate = useNavigate();
   const { logout } = useAuth();
   const [activeTab, setActiveTab] = useState<'overview' | 'settings'>('overview');

   const handleLogout = () => {
      logout();
      navigate('/');
   };

   // 잔디(Contribution) 생성기 - data에서 level 함수 활용
   const generateContribution = () => {
      return Array.from({ length: 160 }).map((_, i) => {
         const level = generateContributionLevel();
         let color = "bg-[#161b22]"; // 빈칸
         if (level === 1) color = "bg-[#0e4429]";
         if (level === 2) color = "bg-[#006d32]";
         if (level === 3) color = "bg-[#39d353] shadow-[0_0_5px_#39d353]"; // 빛나는 잔디
         return <div key={i} className={`w-3 h-3 rounded-sm ${color}`} title={`${level} contributions`} />;
      });
   };

   return (
      <div className="flex h-screen bg-[#0d1117] text-[#c9d1d9] font-sans selection:bg-[#58a6ff] selection:text-white overflow-hidden relative">

         {/* 배경 효과 */}
         <div className="absolute top-0 left-0 w-[600px] h-[600px] bg-blue-500/10 rounded-full blur-[120px] pointer-events-none z-0"></div>
         <div className="absolute bottom-0 right-0 w-[600px] h-[600px] bg-purple-500/10 rounded-full blur-[120px] pointer-events-none z-0"></div>

         {/* 1. 사이드바 (Nav Rail - Compact) */}
         <NavRail />

         {/* 2. 메인 컨텐츠 */}
         <main className="flex-1 flex flex-col min-w-0 z-10 relative overflow-y-auto">

            {/* 헤더 */}
            <header className="h-16 px-8 flex items-center justify-between backdrop-blur-md bg-[#0d1117]/30 border-b border-[#30363d]/50 sticky top-0 z-30">
               <h1 className="text-xl font-bold text-white flex items-center gap-2">My Profile</h1>
               <button className="text-[#8b949e] hover:text-white flex items-center gap-2 text-sm">
                  <LogOut size={16} /> Sign out
               </button>
            </header>

            <div className="max-w-6xl mx-auto w-full p-8 flex flex-col md:flex-row gap-8">

               {/* --- A. 좌측 프로필 카드 --- */}
               <aside className="w-full md:w-80 flex-shrink-0">
                  <div className="relative group">
                     <div className="w-64 h-64 rounded-full border-4 border-[#30363d] overflow-hidden mx-auto md:mx-0 relative">
                        <div className="w-full h-full bg-gradient-to-br from-[#58a6ff] to-[#a371f7] flex items-center justify-center text-6xl font-bold text-white">
                           JS
                        </div>
                        {/* 호버 시 프로필 변경 아이콘 */}
                        <div className="absolute inset-0 bg-black/50 flex items-center justify-center opacity-0 group-hover:opacity-100 transition-opacity cursor-pointer">
                           <Camera size={32} className="text-white" />
                        </div>
                     </div>
                     {/* 상태 표시 (Online) */}
                     <div className="absolute bottom-5 right-8 md:right-[calc(100%-17rem)] w-8 h-8 bg-[#0d1117] rounded-full flex items-center justify-center">
                        <div className="w-5 h-5 bg-[#3fb950] rounded-full border-2 border-[#0d1117] shadow-[0_0_10px_#3fb950]"></div>
                     </div>
                  </div>

                  <div className="mt-6 space-y-4">
                     <div>
                        <h2 className="text-3xl font-bold text-white">주인님</h2>
                        <p className="text-xl text-[#8b949e] font-light">GitMaster</p>
                     </div>

                     <button className="w-full py-2 bg-[#21262d] border border-[#30363d] rounded-md text-sm font-bold text-[#c9d1d9] hover:bg-[#30363d] transition-colors">
                        Edit profile
                     </button>

                     <div className="text-sm text-[#c9d1d9] space-y-2">
                        <div className="flex items-center gap-2"><User size={16} className="text-[#8b949e]" /> Full Stack Developer</div>
                        <div className="flex items-center gap-2"><Mail size={16} className="text-[#8b949e]" /> master@loggy.com</div>
                        <div className="flex items-center gap-2"><Github size={16} className="text-[#8b949e]" /> @master_dev</div>
                        <div className="flex items-center gap-2"><MapPin size={16} className="text-[#8b949e]" /> Seoul, Korea</div>
                        <div className="flex items-center gap-2"><Link size={16} className="text-[#8b949e]" /> loggy.io</div>
                     </div>

                     <div className="pt-4 border-t border-[#30363d]">
                        <h3 className="font-bold text-white mb-2">Achievements</h3>
                        <div className="flex flex-wrap gap-2">
                           <span className="px-2 py-1 rounded-full bg-[#a371f7]/20 text-[#a371f7] border border-[#a371f7]/30 text-xs font-bold">🚀 Beta Tester</span>
                           <span className="px-2 py-1 rounded-full bg-[#3fb950]/20 text-[#3fb950] border border-[#3fb950]/30 text-xs font-bold">🌲 Forest Master</span>
                           <span className="px-2 py-1 rounded-full bg-[#58a6ff]/20 text-[#58a6ff] border border-[#58a6ff]/30 text-xs font-bold">🔥 100 Commits</span>
                        </div>
                     </div>
                  </div>
               </aside>

               {/* --- B. 우측 메인 컨텐츠 --- */}
               <div className="flex-1">

                  {/* 탭 네비게이션 */}
                  <div className="border-b border-[#30363d] mb-6 flex gap-6">
                     <button
                        onClick={() => setActiveTab('overview')}
                        className={`pb-3 text-sm font-bold flex items-center gap-2 border-b-2 transition-colors ${activeTab === 'overview' ? 'border-[#f78166] text-white' : 'border-transparent text-[#8b949e] hover:text-[#c9d1d9]'}`}
                     >
                        <Layers size={16} /> Overview
                     </button>
                     <button
                        onClick={() => setActiveTab('settings')}
                        className={`pb-3 text-sm font-bold flex items-center gap-2 border-b-2 transition-colors ${activeTab === 'settings' ? 'border-[#f78166] text-white' : 'border-transparent text-[#8b949e] hover:text-[#c9d1d9]'}`}
                     >
                        <Settings size={16} /> Settings
                     </button>
                  </div>

                  {/* 탭 1: Overview (활동 내역) */}
                  {activeTab === 'overview' && (
                     <div className="space-y-6 animate-fade-in-up">

                        {/* 1. Contribution Graph (잔디) */}
                        <div className="bg-[#161b22]/60 border border-[#30363d] rounded-xl p-6 backdrop-blur-md">
                           <h3 className="text-sm font-bold text-white mb-4">1,234 contributions in the last year</h3>
                           <div className="flex flex-wrap gap-1 justify-center md:justify-start">
                              {generateContribution()}
                           </div>
                           <div className="flex items-center gap-2 text-xs text-[#8b949e] mt-4 justify-end">
                              <span>Less</span>
                              <div className="w-3 h-3 bg-[#161b22] rounded-sm"></div>
                              <div className="w-3 h-3 bg-[#0e4429] rounded-sm"></div>
                              <div className="w-3 h-3 bg-[#006d32] rounded-sm"></div>
                              <div className="w-3 h-3 bg-[#39d353] rounded-sm"></div>
                              <span>More</span>
                           </div>
                        </div>

                        {/* 2. 통계 카드 */}
                        <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
                           <div className="bg-[#161b22]/60 border border-[#30363d] p-4 rounded-xl flex items-center gap-4 hover:border-[#58a6ff]/50 transition-colors">
                              <div className="p-3 bg-[#58a6ff]/10 rounded-lg text-[#58a6ff]"><GitCommit size={24} /></div>
                              <div><div className="text-2xl font-bold text-white">452</div><div className="text-xs text-[#8b949e]">Total Commits</div></div>
                           </div>
                           <div className="bg-[#161b22]/60 border border-[#30363d] p-4 rounded-xl flex items-center gap-4 hover:border-[#a371f7]/50 transition-colors">
                              <div className="p-3 bg-[#a371f7]/10 rounded-lg text-[#a371f7]"><GitPullRequest size={24} /></div>
                              <div><div className="text-2xl font-bold text-white">38</div><div className="text-xs text-[#8b949e]">PRs Merged</div></div>
                           </div>
                           <div className="bg-[#161b22]/60 border border-[#30363d] p-4 rounded-xl flex items-center gap-4 hover:border-[#3fb950]/50 transition-colors">
                              <div className="p-3 bg-[#3fb950]/10 rounded-lg text-[#3fb950]"><Zap size={24} /></div>
                              <div><div className="text-2xl font-bold text-white">128</div><div className="text-xs text-[#8b949e]">Issues Solved</div></div>
                           </div>
                        </div>

                        {/* 3. 최근 활동 타임라인 */}
                        <div>
                           <h3 className="font-bold text-white mb-4">Activity Log</h3>
                           <div className="space-y-4">
                              {activities.map((act) => (
                                 <div key={act.id} className="flex gap-4 group">
                                    <div className="flex flex-col items-center">
                                       <div className="w-8 h-8 rounded-full bg-[#1f6feb]/20 border border-[#1f6feb]/40 flex items-center justify-center text-[#58a6ff]">
                                          {act.type === 'COMMIT' && <GitCommit size={14} />}
                                          {act.type === 'PR' && <GitPullRequest size={14} />}
                                          {act.type === 'MEETING' && <Calendar size={14} />}
                                          {act.type === 'COMMENT' && <MessageSquare size={14} />}
                                       </div>
                                       <div className="w-px h-full bg-[#30363d] my-2 group-last:hidden"></div>
                                    </div>
                                    <div className="pb-6">
                                       <div className="flex items-baseline gap-2">
                                          <span className="text-sm font-bold text-[#c9d1d9] hover:text-[#58a6ff] cursor-pointer">{act.title}</span>
                                          <span className="text-xs text-[#8b949e]">{act.time}</span>
                                       </div>
                                       <div className="text-xs text-[#8b949e] mt-0.5">{act.repo}</div>
                                    </div>
                                 </div>
                              ))}
                           </div>
                        </div>
                     </div>
                  )}

                  {/* 탭 2: Settings (설정) */}
                  {activeTab === 'settings' && (
                     <div className="max-w-2xl space-y-8 animate-fade-in-up">

                        {/* 기본 정보 */}
                        <section>
                           <h3 className="text-lg font-bold text-white mb-4 pb-2 border-b border-[#30363d]">Public Profile</h3>
                           <div className="space-y-4">
                              <div className="grid grid-cols-2 gap-4">
                                 <div>
                                    <label className="block text-sm font-bold text-[#c9d1d9] mb-1">Name</label>
                                    <input type="text" defaultValue="주인님" className="w-full bg-[#0d1117] border border-[#30363d] rounded-md py-2 px-3 text-sm focus:outline-none focus:border-[#58a6ff]" />
                                 </div>
                                 <div>
                                    <label className="block text-sm font-bold text-[#c9d1d9] mb-1">Public Email</label>
                                    <input type="email" defaultValue="master@loggy.com" className="w-full bg-[#0d1117] border border-[#30363d] rounded-md py-2 px-3 text-sm focus:outline-none focus:border-[#58a6ff]" />
                                 </div>
                              </div>
                              <div>
                                 <label className="block text-sm font-bold text-[#c9d1d9] mb-1">Bio</label>
                                 <textarea rows={3} defaultValue="Full Stack Developer building the Loggy Universe." className="w-full bg-[#0d1117] border border-[#30363d] rounded-md py-2 px-3 text-sm focus:outline-none focus:border-[#58a6ff] resize-none" />
                              </div>
                              <button className="px-4 py-2 bg-[#238636] text-white text-sm font-bold rounded-md hover:bg-[#2ea043] flex items-center gap-2">
                                 <Save size={16} /> Update Profile
                              </button>
                           </div>
                        </section>

                        {/* 알림 설정 */}
                        <section>
                           <h3 className="text-lg font-bold text-white mb-4 pb-2 border-b border-[#30363d]">Notifications</h3>
                           <div className="space-y-3">
                              {['Email me when someone comments', 'Email me when PR is merged', 'Browser notifications for meetings'].map((label, i) => (
                                 <div key={i} className="flex items-center justify-between p-3 bg-[#161b22] border border-[#30363d] rounded-lg">
                                    <div className="flex items-center gap-3">
                                       <Bell size={16} className="text-[#8b949e]" />
                                       <span className="text-sm text-[#c9d1d9]">{label}</span>
                                    </div>
                                    <div className="relative inline-block w-10 h-5 align-middle select-none">
                                       <input type="checkbox" defaultChecked={i === 0} className="peer appearance-none w-10 h-5 bg-[#30363d] rounded-full cursor-pointer checked:bg-[#238636] transition-colors" />
                                       <span className="absolute left-1 top-1 w-3 h-3 bg-white rounded-full transition-transform peer-checked:translate-x-5 pointer-events-none"></span>
                                    </div>
                                 </div>
                              ))}
                           </div>
                        </section>

                        {/* 계정 보안 */}
                        <section>
                           <h3 className="text-lg font-bold text-white mb-4 pb-2 border-b border-[#30363d]">Account</h3>
                           <button onClick={handleLogout} className="w-full p-4 border border-[#30363d] rounded-lg bg-[#161b22] flex justify-between items-center hover:border-[#58a6ff] transition-colors group">
                              <div className="flex items-center gap-3">
                                 <LogOut size={18} className="text-[#8b949e] group-hover:text-[#58a6ff]" />
                                 <div className="text-left">
                                    <h4 className="text-sm font-bold text-[#c9d1d9]">Sign Out</h4>
                                    <p className="text-xs text-[#8b949e]">Sign out of your account</p>
                                 </div>
                              </div>
                           </button>
                        </section>

                        {/* 계정 삭제 */}
                        <section>
                           <h3 className="text-lg font-bold text-[#f78166] mb-4 pb-2 border-b border-[#30363d]">Danger Zone</h3>
                           <div className="p-4 border border-[#f78166]/50 rounded-lg bg-[#f78166]/5 flex justify-between items-center">
                              <div>
                                 <h4 className="text-sm font-bold text-[#c9d1d9]">Delete Account</h4>
                                 <p className="text-xs text-[#8b949e]">Once you delete your account, there is no going back.</p>
                              </div>
                              <button className="px-4 py-2 bg-[#0d1117] border border-[#30363d] text-[#f78166] text-sm font-bold rounded-md hover:border-[#f78166] hover:bg-[#f78166]/10 transition-colors">
                                 Delete account
                              </button>
                           </div>
                        </section>

                     </div>
                  )}
               </div>
            </div>

         </main>
      </div>
   );
};

export default MyPage;