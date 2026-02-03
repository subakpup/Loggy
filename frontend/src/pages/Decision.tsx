import { FileText, Calendar, Users, Download, CheckCircle2, ArrowLeft, Printer, History, BookOpen } from 'lucide-react';

// Inline types and placeholder data (previously from data/decisions.ts)
interface DecisionRecord {
    id: number;
    issueId: number;
    title: string;
    status: 'ACCEPTED' | 'REJECTED';
    context: string;
    decision: string;
    consequences: string[];
}

interface MeetingMinutes {
    meetingTitle: string;
    date: string;
    participants: string[];
    actionItems: string[];
}

const decisionRecord: DecisionRecord = {
    id: 0,
    issueId: 0,
    title: "결정문 없음",
    status: 'ACCEPTED',
    context: "결정문 데이터를 불러올 수 없습니다.",
    decision: "-",
    consequences: []
};

const minutes: MeetingMinutes = {
    meetingTitle: "회의 없음",
    date: "-",
    participants: [],
    actionItems: []
};

const DecisionPage = () => {

   return (
      <div className="flex h-screen bg-[#0d1117] text-[#c9d1d9] font-sans selection:bg-[#58a6ff] selection:text-white">

         {/* 1. 왼쪽 사이드바 (문서 목록) */}
         <aside className="w-72 flex flex-col border-r border-[#30363d] bg-[#0d1117] hidden lg:flex">
            <div className="p-4 border-b border-[#30363d] bg-[#161b22]">
               <h2 className="text-sm font-bold text-[#c9d1d9] flex items-center gap-2">
                  <BookOpen size={16} /> Meeting Docs
               </h2>
            </div>
            <div className="flex-1 overflow-y-auto p-2 space-y-1">
               {/* 현재 문서 */}
               <div className="flex items-center gap-3 p-2 rounded-md bg-[rgba(56,139,253,0.1)] border border-[#58a6ff] cursor-pointer">
                  <FileText size={16} className="text-[#58a6ff]" />
                  <div className="flex-1 min-w-0">
                     <div className="text-sm font-bold text-[#c9d1d9] truncate">v1.0 배포 전략 회의</div>
                     <div className="text-xs text-[#8b949e]">Jan 29 • Finalized</div>
                  </div>
               </div>
               {/* 과거 문서들 */}
               <div className="flex items-center gap-3 p-2 rounded-md hover:bg-[#161b22] cursor-pointer transition-colors opacity-60">
                  <FileText size={16} className="text-[#8b949e]" />
                  <div className="flex-1 min-w-0">
                     <div className="text-sm font-medium text-[#c9d1d9] truncate">기획안 2차 리뷰</div>
                     <div className="text-xs text-[#8b949e]">Jan 20 • Finalized</div>
                  </div>
               </div>
               <div className="flex items-center gap-3 p-2 rounded-md hover:bg-[#161b22] cursor-pointer transition-colors opacity-60">
                  <FileText size={16} className="text-[#8b949e]" />
                  <div className="flex-1 min-w-0">
                     <div className="text-sm font-medium text-[#c9d1d9] truncate">DB 스키마 설계</div>
                     <div className="text-xs text-[#8b949e]">Jan 15 • Finalized</div>
                  </div>
               </div>
            </div>
         </aside>

         {/* 2. 메인 영역 (문서 뷰어) */}
         <main className="flex-1 flex flex-col min-w-0 bg-[#0d1117]">

            {/* 헤더 */}
            <header className="h-14 border-b border-[#30363d] bg-[#0d1117] flex items-center justify-between px-6 sticky top-0 z-10 print:hidden">
               <div className="flex items-center gap-4 text-sm text-[#8b949e]">
                  <button className="hover:text-[#c9d1d9] flex items-center gap-1">
                     <ArrowLeft size={16} /> Back to Dashboard
                  </button>
                  <div className="h-4 w-px bg-[#30363d]"></div>
                  <span className="text-[#c9d1d9] font-bold">Meeting Results</span>
               </div>
               <div className="flex items-center gap-2">
                  <button className="px-3 py-1.5 text-xs font-medium text-[#c9d1d9] bg-[#21262d] border border-[#30363d] rounded-md hover:bg-[#30363d] flex items-center gap-2">
                     <Printer size={14} /> Print
                  </button>
                  <button className="px-3 py-1.5 text-xs font-medium text-white bg-[#238636] border border-[#238636] rounded-md hover:bg-[#2ea043] flex items-center gap-2">
                     <Download size={14} /> Export PDF
                  </button>
               </div>
            </header>

            {/* 문서 본문 */}
            <div className="flex-1 overflow-y-auto p-8 lg:p-12">
               <div className="max-w-4xl mx-auto bg-[#0d1117] min-h-screen">

                  {/* 회의 제목 영역 */}
                  <div className="mb-8 border-b border-[#30363d] pb-6">
                     <h1 className="text-4xl font-bold text-[#c9d1d9] mb-4">{minutes.meetingTitle}</h1>
                     <div className="flex flex-wrap gap-6 text-sm text-[#8b949e]">
                        <div className="flex items-center gap-2">
                           <Calendar size={16} /> {minutes.date}
                        </div>
                        <div className="flex items-center gap-2">
                           <Users size={16} /> {minutes.participants.join(", ")}
                        </div>
                        <div className="flex items-center gap-2">
                           <History size={16} /> Duration: 1h 30m
                        </div>
                     </div>
                  </div>

                  {/* 섹션 1: 결정문 (Decision Records) */}
                  <section className="mb-12">
                     <h2 className="text-2xl font-bold text-[#c9d1d9] mb-4 flex items-center gap-2">
                        <CheckCircle2 className="text-[#3fb950]" /> Decisions
                     </h2>
                     <p className="text-[#8b949e] mb-4 text-sm">
                        본 회의를 통해 확정된 안건 및 결정 사항입니다. (AI Generated)
                     </p>

                     {/* 결정문 카드 */}
                     <div className="bg-[#161b22] border border-[#30363d] rounded-lg p-6 shadow-sm">
                        <div className="flex justify-between items-start mb-4">
                           <div>
                              <span className="text-xs font-mono text-[#8b949e] mb-1 block">Issue #{decisionRecord.issueId}</span>
                              <h3 className="text-xl font-bold text-[#58a6ff]">{decisionRecord.title}</h3>
                           </div>
                           <span className="bg-[rgba(63,185,80,0.15)] text-[#3fb950] border border-[rgba(63,185,80,0.4)] text-xs font-bold px-3 py-1 rounded-full">
                              ACCEPTED
                           </span>
                        </div>

                        <div className="space-y-6">
                           <div>
                              <h4 className="text-sm font-bold text-[#c9d1d9] uppercase mb-2 border-b border-[#30363d] pb-1">Context (배경)</h4>
                              <p className="text-sm text-[#c9d1d9] leading-relaxed">{decisionRecord.context}</p>
                           </div>

                           <div>
                              <h4 className="text-sm font-bold text-[#c9d1d9] uppercase mb-2 border-b border-[#30363d] pb-1">Decision (결정 사항)</h4>
                              <p className="text-sm text-[#c9d1d9] leading-relaxed font-semibold">{decisionRecord.decision}</p>
                           </div>

                           <div>
                              <h4 className="text-sm font-bold text-[#c9d1d9] uppercase mb-2 border-b border-[#30363d] pb-1">Consequences (결과 및 영향)</h4>
                              <ul className="text-sm text-[#c9d1d9] space-y-1">
                                 {decisionRecord.consequences.map((item, idx) => (
                                    <li key={idx} className="leading-relaxed">{item}</li>
                                 ))}
                              </ul>
                           </div>
                        </div>
                     </div>
                  </section>

                  {/* 섹션 2: 액션 아이템 (Action Items) */}
                  <section className="mb-12">
                     <h2 className="text-2xl font-bold text-[#c9d1d9] mb-4 flex items-center gap-2">
                        <FileText className="text-[#f78166]" /> Action Items
                     </h2>
                     <div className="bg-[#161b22] border border-[#30363d] rounded-lg overflow-hidden">
                        {minutes.actionItems.map((item, idx) => (
                           <div key={idx} className="p-4 border-b border-[#30363d] last:border-0 flex items-start gap-3">
                              <input type="checkbox" className="mt-1 w-4 h-4 rounded border-gray-600 bg-[#0d1117] accent-[#238636]" />
                              <span className="text-sm text-[#c9d1d9]">{item}</span>
                           </div>
                        ))}
                     </div>
                  </section>

                  {/* 푸터 */}
                  <div className="text-center text-xs text-[#8b949e] py-8 border-t border-[#30363d]">
                     Document generated by Loggy AI • {minutes.date}
                  </div>

               </div>
            </div>

         </main>
      </div>
   );
};

export default DecisionPage;