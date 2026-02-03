import { useState, useRef, useEffect } from 'react';
import { useParams } from 'react-router-dom';
import { GitPullRequest, CheckCircle2, MessageSquare, Sparkles, User, ArrowLeft, GitMerge, ThumbsUp } from 'lucide-react';
import type { ReviewStatus, PRStatus, Review } from '../types';
import { useTeams } from '../contexts/TeamContext';

// Inline types and placeholder data (previously from data/pullRequests.ts and data/branches.ts)
interface PRInfo {
    id: number;
    title: string;
    author: string;
}

interface ReviewWithAvatar extends Review {
    avatarColor: string;
}

interface SelectedBranch {
    id: number;
    name: string;
    author: string;
}

const prInfo: PRInfo = {
    id: 0,
    title: "PR 없음",
    author: "-"
};

const prReviewsInitial: ReviewWithAvatar[] = [];

const selectedBranches: SelectedBranch[] = [];

const PullRequestPage = () => {
   const { teamId } = useParams();
   const { teams } = useTeams();
   const teamName = teams.find(t => t.id === Number(teamId))?.name || 'Team';
   // --- 상태 관리 ---
   const [prStatus, setPrStatus] = useState<PRStatus>('OPEN');
   const [reviewInput, setReviewInput] = useState("");
   const reviewsEndRef = useRef<HTMLDivElement>(null);

   const [reviews, setReviews] = useState<ReviewWithAvatar[]>(prReviewsInitial);

   // 스크롤 자동 이동

   // 스크롤 자동 이동
   const scrollToBottom = () => {
      reviewsEndRef.current?.scrollIntoView({ behavior: "smooth" });
   };
   useEffect(() => { scrollToBottom(); }, [reviews]);

   // 핸들러: 리뷰 작성
   const handleAddReview = (status: ReviewStatus) => {
      if (!reviewInput.trim() && status === 'COMMENTED') return;

      const newReview: ReviewWithAvatar = {
         id: Date.now(),
         author: "주인님",
         avatarColor: "bg-[#58a6ff]",
         status: status,
         comment: reviewInput || (status === 'APPROVED' ? "LGTM! (Looks Good To Merge)" : "추가 논의가 필요합니다."),
         timestamp: "Now"
      };

      setReviews([...reviews, newReview]);
      setReviewInput("");
   };

   // 핸들러: 머지 실행
   const handleMerge = () => {
      if (window.confirm("이 안건을 최종 결정으로 확정하시겠습니까?")) {
         setPrStatus('MERGED');
      }
   };

   return (
      <div className="flex h-screen bg-[#0d1117] text-[#c9d1d9] font-sans selection:bg-[#58a6ff] selection:text-white">

         {/* 1. 상단 헤더 */}
         <header className="h-14 border-b border-[#30363d] bg-[#0d1117] flex items-center justify-between px-6 sticky top-0 z-10 w-full">
            <nav className="flex items-center text-sm text-[#8b949e]">
               <button className="hover:text-[#c9d1d9] flex items-center gap-1 mr-4">
                  <ArrowLeft size={16} /> Back to Issue
               </button>
               <span className="flex items-center gap-1">
                  <span className="text-[#c9d1d9]">{teamName}</span> / Issue #12 /
                  <span className="font-bold text-[#c9d1d9]">PR #1</span>
               </span>
            </nav>
         </header>

         {/* 2. 메인 컨텐츠 */}
         <div className="flex-1 flex overflow-hidden">

            {/* --- 왼쪽: 제안 내용 --- */}
            <main className="flex-1 overflow-y-auto p-8 border-r border-[#30363d]">
               <div className="max-w-4xl mx-auto space-y-6">

                  {/* PR 헤더 */}
                  <div>
                     <div className="flex items-center gap-3 mb-2">
                        <h1 className="text-3xl font-bold text-[#c9d1d9]">{prInfo.title}</h1>
                        <span className="text-[#8b949e] text-2xl font-light">#{prInfo.id}</span>
                     </div>
                     <div className="flex items-center gap-3 text-sm">
                        {prStatus === 'OPEN' && (
                           <span className="bg-[#238636] text-white px-3 py-1 rounded-full flex items-center gap-1 font-bold">
                              <GitPullRequest size={16} /> Open
                           </span>
                        )}
                        {prStatus === 'MERGED' && (
                           <span className="bg-[#8957e5] text-white px-3 py-1 rounded-full flex items-center gap-1 font-bold">
                              <GitMerge size={16} /> Merged
                           </span>
                        )}
                        <span className="text-[#8b949e]">
                           <span className="font-bold text-[#c9d1d9]">{prInfo.author}</span> wants to merge 2 branches
                        </span>
                     </div>
                  </div>

                  <div className="border-b border-[#30363d]"></div>

                  {/* AI 요약 리포트 */}
                  <div className="bg-[#161b22] border border-[#30363d] rounded-md overflow-hidden shadow-sm">
                     <div className="bg-gradient-to-r from-[rgba(56,139,253,0.1)] to-transparent px-4 py-3 border-b border-[#30363d] flex items-center gap-2">
                        <Sparkles size={16} className="text-[#a371f7]" />
                        <h3 className="font-bold text-[#c9d1d9]">AI Summary Report</h3>
                        <span className="text-xs text-[#8b949e] ml-auto">Generated by Loggy AI</span>
                     </div>
                     <div className="p-6 space-y-4">
                        <div>
                           <h4 className="text-sm font-bold text-[#58a6ff] mb-1">💡 최종 결정 제안</h4>
                           <p className="text-sm text-[#c9d1d9] leading-relaxed">
                              금주 배포는 <strong>목요일 밤 23시</strong>에 진행하며, 배포 직후 1시간 모니터링을 수행합니다.
                           </p>
                        </div>
                        <div>
                           <h4 className="text-sm font-bold text-[#3fb950] mb-1">👍 채택된 근거 (Pros)</h4>
                           <ul className="list-disc list-inside text-sm text-[#8b949e] space-y-1">
                              <li>금요일 업무 시간 핫픽스 대응 가능</li>
                              <li>트래픽 최소 시간대 활용</li>
                           </ul>
                        </div>
                     </div>
                  </div>

                  {/* 브랜치 목록 */}
                  <div className="border border-[#30363d] rounded-md">
                     <div className="px-4 py-2 bg-[#161b22] border-b border-[#30363d] text-sm font-bold text-[#8b949e]">
                        Included Branches ({selectedBranches.length})
                     </div>
                     {selectedBranches.map(branch => (
                        <div key={branch.id} className="px-4 py-3 flex items-center justify-between border-b border-[#30363d] last:border-0">
                           <div className="flex items-center gap-2">
                              <GitMerge size={16} className="text-[#a371f7]" />
                              <span className="text-sm font-mono text-[#c9d1d9]">{branch.name}</span>
                           </div>
                           <div className="flex items-center gap-2 text-xs text-[#8b949e]">
                              <User size={12} /> {branch.author}
                           </div>
                        </div>
                     ))}
                  </div>
               </div>
            </main>

            {/* --- 오른쪽: 리뷰 --- */}
            <aside className="w-96 bg-[#0d1117] border-l border-[#30363d] flex flex-col">
               <div className="p-4 border-b border-[#30363d] bg-[#161b22]">
                  <h3 className="font-bold text-[#c9d1d9] flex items-center gap-2">
                     <MessageSquare size={16} /> Discussion
                  </h3>
               </div>

               <div className="flex-1 overflow-y-auto p-4 space-y-6">
                  {reviews.map((review) => (
                     <div key={review.id} className="relative pl-4">
                        <div className="absolute left-0 top-0 bottom-0 w-0.5 bg-[#30363d]"></div>
                        <div className="flex items-start gap-3 relative z-10">
                           <div className={`w-8 h-8 rounded-full ${review.avatarColor} border-2 border-[#0d1117] flex items-center justify-center text-white text-xs font-bold flex-shrink-0 -ml-4`}>
                              {review.author.substring(0, 1)}
                           </div>
                           <div className="flex-1 bg-[#161b22] border border-[#30363d] rounded-md p-3 relative">
                              <div className="flex items-center justify-between mb-1">
                                 <span className="font-bold text-xs text-[#c9d1d9]">{review.author}</span>
                                 <span className="text-[10px] text-[#8b949e]">{review.timestamp}</span>
                              </div>
                              <div className="mb-2">
                                 {review.status === 'APPROVED' && <span className="text-[10px] flex items-center gap-1 text-[#3fb950] font-bold"><CheckCircle2 size={12} /> Approved</span>}
                                 {review.status === 'COMMENTED' && <span className="text-[10px] flex items-center gap-1 text-[#8b949e] font-bold"><MessageSquare size={12} /> Commented</span>}
                              </div>
                              <p className="text-sm text-[#c9d1d9]">{review.comment}</p>
                           </div>
                        </div>
                     </div>
                  ))}

                  {prStatus === 'MERGED' && (
                     <div className="flex flex-col items-center justify-center p-4 text-[#8957e5] animate-pulse">
                        <GitMerge size={32} />
                        <span className="font-bold mt-2">Merged Successfully!</span>
                     </div>
                  )}
                  <div ref={reviewsEndRef} />
               </div>

               {prStatus === 'OPEN' && (
                  <div className="p-4 border-t border-[#30363d] bg-[#161b22]">
                     <textarea
                        value={reviewInput}
                        onChange={(e) => setReviewInput(e.target.value)}
                        placeholder="Leave a comment..."
                        className="w-full bg-[#0d1117] border border-[#30363d] rounded-md p-3 text-sm text-[#c9d1d9] mb-3 resize-none focus:outline-none focus:border-[#58a6ff]"
                     />
                     <div className="flex gap-2 mb-4">
                        <button onClick={() => handleAddReview('COMMENTED')} className="flex-1 py-2 bg-[#21262d] border border-[#30363d] text-[#c9d1d9] text-sm font-bold rounded-md">Comment</button>
                        <button onClick={() => handleAddReview('APPROVED')} className="flex-1 py-2 bg-[rgba(63,185,80,0.1)] border border-[rgba(63,185,80,0.4)] text-[#3fb950] text-sm font-bold rounded-md flex items-center justify-center gap-2"><ThumbsUp size={16} /> Approve</button>
                     </div>
                     <button onClick={handleMerge} className="w-full py-3 bg-[#238636] text-white text-sm font-bold rounded-md shadow-md flex items-center justify-center gap-2 hover:bg-[#2ea043]">
                        <GitMerge size={18} /> Merge Pull Request
                     </button>
                  </div>
               )}
            </aside>
         </div>
      </div>
   );
};

export default PullRequestPage;