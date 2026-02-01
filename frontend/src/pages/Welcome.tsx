import { GitBranch, GitCommit, GitPullRequest, ArrowRight, Terminal, Globe, Cpu, ChevronRight, Play } from 'lucide-react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../hooks';

const WelcomePage = () => {
   const navigate = useNavigate();
   const { isAuthenticated } = useAuth();

   const handleGetStarted = () => {
      if (isAuthenticated) {
         navigate('/main');
      } else {
         navigate('/login');
      }
   };

   return (
      <div className="min-h-screen bg-[#0d1117] text-white font-sans selection:bg-[#7ee787] selection:text-[#0d1117] overflow-x-hidden">

         {/* --- 1. 배경 효과 (Glow) --- */}
         <div className="fixed top-0 left-1/2 -translate-x-1/2 w-[1000px] h-[600px] bg-blue-500/20 rounded-full blur-[120px] pointer-events-none z-0" />
         <div className="fixed bottom-0 right-0 w-[800px] h-[600px] bg-purple-500/10 rounded-full blur-[100px] pointer-events-none z-0" />

         {/* --- 2. 네비게이션 (Navbar) --- */}
         <nav className="relative z-50 flex items-center justify-between px-6 py-6 max-w-7xl mx-auto">
            <div className="flex items-center gap-2">
               <div className="w-8 h-8 rounded-full bg-white text-[#0d1117] flex items-center justify-center font-bold text-lg">L</div>
               <span className="text-xl font-bold tracking-tight">Loggy</span>
            </div>
            <div className="hidden md:flex items-center gap-8 text-sm font-medium text-[#c9d1d9]">
               <a href="#" className="hover:text-white transition-colors">Product</a>
               <a href="#" className="hover:text-white transition-colors">Solutions</a>
               <a href="#" className="hover:text-white transition-colors">Open Source</a>
               <a href="#" className="hover:text-white transition-colors">Pricing</a>
            </div>
            <div className="flex items-center gap-4">
               <button
                  onClick={() => navigate('/login')}
                  className="text-[#c9d1d9] hover:text-white text-sm font-medium transition-colors"
               >
                  Sign In
               </button>
               <button
                  onClick={() => navigate('/signup')}
                  className="bg-white text-[#0d1117] px-4 py-2 rounded-md text-sm font-bold hover:bg-[#c9d1d9] transition-colors border border-transparent"
               >
                  Sign Up
               </button>
            </div>
         </nav>

         {/* --- 3. 히어로 섹션 (Hero) --- */}
         <section className="relative z-10 pt-20 pb-32 px-6 max-w-7xl mx-auto text-center">

            {/* 상단 뱃지 */}
            <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full border border-[#30363d] bg-[#161b22]/50 backdrop-blur-sm mb-8 animate-fade-in-up">
               <span className="w-2 h-2 rounded-full bg-[#238636] animate-pulse"></span>
               <span className="text-xs font-medium text-[#c9d1d9]">v1.0 is finally here</span>
               <ChevronRight size={12} className="text-[#8b949e]" />
            </div>

            {/* 메인 카피 */}
            <h1 className="text-5xl md:text-7xl font-extrabold tracking-tight mb-8 leading-tight">
               Where developers <br />
               <span className="text-transparent bg-clip-text bg-gradient-to-r from-[#7ee787] via-[#a371f7] to-[#58a6ff]">
                  branch, discuss, & merge.
               </span>
            </h1>

            <p className="text-xl text-[#8b949e] max-w-2xl mx-auto mb-10 leading-relaxed">
               Loggy brings the <strong>Git Flow</strong> structure to your team meetings. <br />
               Visualize discussions, commit your opinions, and merge decisions without losing context.
            </p>

            {/* CTA 버튼 */}
            <div className="flex flex-col sm:flex-row items-center justify-center gap-4 mb-20">
               <div className="relative group">
                  <div className="absolute -inset-0.5 bg-gradient-to-r from-[#7ee787] to-[#238636] rounded-md blur opacity-30 group-hover:opacity-100 transition duration-200"></div>
                  <button
                     onClick={handleGetStarted}
                     className="relative flex items-center gap-2 bg-[#238636] text-white px-8 py-3.5 rounded-md font-bold text-lg hover:bg-[#2ea043] transition-all"
                  >
                     Get Started <ArrowRight size={20} />
                  </button>
               </div>
               <button className="flex items-center gap-2 px-8 py-3.5 rounded-md font-bold text-lg text-[#c9d1d9] border border-[#30363d] hover:border-[#8b949e] hover:bg-[#161b22] transition-all">
                  <Play size={20} className="fill-current" /> Watch Demo
               </button>
            </div>

            {/* --- UI Mockup (기울어진 화면 효과) --- */}
            <div className="relative mx-auto max-w-5xl perspective-1000">
               {/* 가짜 브라우저 창 */}
               <div className="relative bg-[#0d1117] border border-[#30363d] rounded-xl shadow-2xl overflow-hidden transform rotate-x-12 hover:rotate-x-0 transition-transform duration-700 ease-out border-t border-t-[#58a6ff]/20">

                  {/* 브라우저 헤더 */}
                  <div className="h-10 bg-[#161b22] border-b border-[#30363d] flex items-center px-4 gap-2">
                     <div className="flex gap-1.5">
                        <div className="w-3 h-3 rounded-full bg-[#ff5f56]"></div>
                        <div className="w-3 h-3 rounded-full bg-[#ffbd2e]"></div>
                        <div className="w-3 h-3 rounded-full bg-[#27c93f]"></div>
                     </div>
                     <div className="flex-1 text-center text-xs text-[#8b949e] font-mono">loggy.workspace/dashboard</div>
                  </div>

                  {/* 브라우저 내용 (이미지 대신 코드로 구현한 미니 UI) */}
                  <div className="flex h-[400px] text-left">
                     {/* 사이드바 */}
                     <div className="w-16 border-r border-[#30363d] bg-[#0d1117] flex flex-col items-center py-4 gap-4">
                        <div className="w-8 h-8 rounded bg-[#21262d] border border-[#30363d]"></div>
                        <div className="w-8 h-8 rounded bg-[#21262d] border border-[#30363d] opacity-50"></div>
                     </div>
                     {/* 메인 */}
                     <div className="flex-1 flex flex-col">
                        <div className="h-12 border-b border-[#30363d] flex items-center px-4 justify-between">
                           <span className="text-sm font-bold text-[#c9d1d9]">v1.0 배포 회의</span>
                           <span className="text-xs bg-[#238636] text-white px-2 py-0.5 rounded-full">Active</span>
                        </div>
                        <div className="flex-1 flex">
                           <div className="flex-1 p-4 space-y-3">
                              <div className="flex gap-3">
                                 <div className="w-8 h-8 rounded-full bg-[#58a6ff]"></div>
                                 <div className="bg-[#161b22] p-3 rounded-lg border border-[#30363d] w-3/4">
                                    <div className="h-2 w-1/3 bg-[#30363d] rounded mb-2"></div>
                                    <div className="h-2 w-full bg-[#30363d] rounded opacity-50"></div>
                                 </div>
                              </div>
                              <div className="flex gap-3 justify-end">
                                 <div className="bg-[#1f6feb]/20 p-3 rounded-lg border border-[#1f6feb]/50 w-2/3">
                                    <div className="flex items-center gap-2 mb-2">
                                       <GitPullRequest size={14} className="text-[#58a6ff]" />
                                       <span className="text-xs text-[#58a6ff] font-bold">Created PR #1</span>
                                    </div>
                                    <div className="h-2 w-full bg-[#58a6ff]/20 rounded"></div>
                                 </div>
                                 <div className="w-8 h-8 rounded-full bg-[#d29922]"></div>
                              </div>
                           </div>
                           {/* 우측 패널 */}
                           <div className="w-64 border-l border-[#30363d] bg-[#161b22]/50 p-4">
                              <div className="flex items-center gap-2 text-[#8b949e] mb-4">
                                 <GitBranch size={16} /> <span className="text-xs font-bold">BRANCHES</span>
                              </div>
                              <div className="space-y-2">
                                 {[1, 2, 3].map(i => (
                                    <div key={i} className="h-10 bg-[#0d1117] border border-[#30363d] rounded flex items-center px-3 gap-2">
                                       <div className="w-2 h-2 rounded-full bg-[#a371f7]"></div>
                                       <div className="h-2 w-20 bg-[#30363d] rounded"></div>
                                    </div>
                                 ))}
                              </div>
                           </div>
                        </div>
                     </div>
                  </div>

                  {/* 하단 그라데이션 오버레이 */}
                  <div className="absolute bottom-0 left-0 w-full h-32 bg-gradient-to-t from-[#0d1117] to-transparent"></div>
               </div>
               {/* 글로우 효과 (뒤) */}
               <div className="absolute -inset-4 bg-gradient-to-r from-[#7ee787] to-[#a371f7] rounded-xl blur-xl opacity-20 -z-10"></div>
            </div>
         </section>

         {/* --- 4. 기능 그리드 (Feature Grid) --- */}
         <section className="py-32 px-6 max-w-7xl mx-auto">
            <div className="text-center mb-20">
               <h2 className="text-3xl md:text-5xl font-bold mb-6">Built for technical teams</h2>
               <p className="text-[#8b949e] text-lg max-w-2xl mx-auto">
                  Loggy translates your meeting workflow into the Git concepts you use every day.
               </p>
            </div>

            <div className="grid md:grid-cols-3 gap-8">
               {/* Feature 1 */}
               <div className="bg-[#161b22] border border-[#30363d] rounded-xl p-8 hover:border-[#8b949e] transition-colors group">
                  <div className="w-12 h-12 bg-[#1f6feb]/20 rounded-lg flex items-center justify-center mb-6 text-[#58a6ff] group-hover:scale-110 transition-transform">
                     <GitBranch size={24} />
                  </div>
                  <h3 className="text-xl font-bold mb-3 text-[#c9d1d9]">Branching Arguments</h3>
                  <p className="text-[#8b949e] leading-relaxed">
                     Don't let discussions get tangled. Create a <strong>Branch</strong> for each diverging opinion and discuss in isolated contexts.
                  </p>
               </div>

               {/* Feature 2 */}
               <div className="bg-[#161b22] border border-[#30363d] rounded-xl p-8 hover:border-[#8b949e] transition-colors group">
                  <div className="w-12 h-12 bg-[#238636]/20 rounded-lg flex items-center justify-center mb-6 text-[#3fb950] group-hover:scale-110 transition-transform">
                     <GitCommit size={24} />
                  </div>
                  <h3 className="text-xl font-bold mb-3 text-[#c9d1d9]">Commit Opinions</h3>
                  <p className="text-[#8b949e] leading-relaxed">
                     Flag important statements as <strong>Commits</strong>. Tag them as INFO, OPINION, or TODO to build a clear history log.
                  </p>
               </div>

               {/* Feature 3 */}
               <div className="bg-[#161b22] border border-[#30363d] rounded-xl p-8 hover:border-[#8b949e] transition-colors group">
                  <div className="w-12 h-12 bg-[#a371f7]/20 rounded-lg flex items-center justify-center mb-6 text-[#a371f7] group-hover:scale-110 transition-transform">
                     <GitPullRequest size={24} />
                  </div>
                  <h3 className="text-xl font-bold mb-3 text-[#c9d1d9]">Merge & Decision Records</h3>
                  <p className="text-[#8b949e] leading-relaxed">
                     Consolidate branches into a <strong>Pull Request</strong>. Once approved, AI automatically generates a Decision Record.
                  </p>
               </div>
            </div>
         </section>

         {/* --- 5. 신뢰도 섹션 (Trusted by) --- */}
         <section className="py-20 border-y border-[#30363d] bg-[#161b22]/30">
            <div className="max-w-7xl mx-auto px-6 text-center">
               <p className="text-sm font-bold text-[#8b949e] uppercase tracking-wider mb-10">Trusted by innovative teams</p>
               <div className="flex flex-wrap justify-center gap-12 opacity-50 grayscale hover:grayscale-0 transition-all duration-500">
                  {/* 가짜 로고들 */}
                  <div className="flex items-center gap-2 text-xl font-bold text-white"><Globe size={24} /> GlobalTech</div>
                  <div className="flex items-center gap-2 text-xl font-bold text-white"><Cpu size={24} /> ChipAI</div>
                  <div className="flex items-center gap-2 text-xl font-bold text-white"><Terminal size={24} /> DevCorps</div>
               </div>
            </div>
         </section>

         {/* --- 6. 하단 CTA (Bottom) --- */}
         <section className="py-32 px-6 text-center relative overflow-hidden">
            <div className="absolute top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 w-[600px] h-[600px] bg-gradient-to-r from-[#238636] to-[#2ea043] rounded-full blur-[150px] opacity-20 -z-10"></div>

            <h2 className="text-4xl md:text-6xl font-bold mb-8 text-[#c9d1d9]">
               Ready to commit?
            </h2>
            <p className="text-xl text-[#8b949e] mb-10 max-w-2xl mx-auto">
               Join thousands of developers who are streamlining their meetings with the workflow they already love.
            </p>
            <button className="bg-white text-[#0d1117] px-10 py-4 rounded-full font-bold text-xl hover:scale-105 transition-transform shadow-[0_0_20px_rgba(255,255,255,0.3)]">
               Start using Loggy for free
            </button>
         </section>

         {/* --- 7. 푸터 (Footer) --- */}
         <footer className="py-12 px-6 border-t border-[#30363d] text-sm text-[#8b949e] bg-[#0d1117]">
            <div className="max-w-7xl mx-auto flex flex-col md:flex-row justify-between items-center gap-4">
               <div className="flex items-center gap-2">
                  <div className="w-6 h-6 rounded-full bg-[#8b949e] text-[#0d1117] flex items-center justify-center font-bold text-xs">L</div>
                  <span>© 2026 Loggy Inc.</span>
               </div>
               <div className="flex gap-6">
                  <a href="#" className="hover:text-[#c9d1d9] hover:underline">Terms</a>
                  <a href="#" className="hover:text-[#c9d1d9] hover:underline">Privacy</a>
                  <a href="#" className="hover:text-[#c9d1d9] hover:underline">Status</a>
                  <a href="#" className="hover:text-[#c9d1d9] hover:underline">Docs</a>
               </div>
            </div>
         </footer>

      </div>
   );
};

export default WelcomePage;