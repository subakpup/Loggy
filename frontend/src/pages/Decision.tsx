import { useEffect, useState } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import ReactMarkdown from 'react-markdown';
import remarkGfm from 'remark-gfm';
import { ChevronRight, CheckCircle2, Printer, Download, ListTodo } from 'lucide-react';
import { getDecisionRecord, getIssueDetail, type DecisionRecordResponse, type IssueDetailResponse } from '../api';
import { getMeetingDetail, type MeetingDetailResponse } from '../api/meeting';
import { Sidebar } from '../components/layout';
import { useTeams } from '../contexts/TeamContext';

const DecisionPage = () => {
   const { teamId, meetingId, decisionId } = useParams();
   const navigate = useNavigate();
   const { teams } = useTeams();
   const teamName = teams.find(t => t.id === Number(teamId))?.name || 'Team';
   const [record, setRecord] = useState<DecisionRecordResponse | null>(null);
   const [meeting, setMeeting] = useState<MeetingDetailResponse | null>(null);
   const [issue, setIssue] = useState<IssueDetailResponse | null>(null);
   const [isLoading, setIsLoading] = useState(true);

   // Markdown Components Style for GitLab-like Dark Theme
   const markdownComponents = {
      h1: ({ node, ...props }: any) => <h1 className="text-2xl font-bold text-white border-b border-[#30363d] pb-2 mb-4 mt-6" {...props} />,
      h2: ({ node, ...props }: any) => <h2 className="text-xl font-bold text-white border-b border-[#30363d] pb-2 mb-3 mt-5" {...props} />,
      h3: ({ node, ...props }: any) => <h3 className="text-lg font-bold text-[#c9d1d9] mb-2 mt-4" {...props} />,
      p: ({ node, ...props }: any) => <p className="text-[#c9d1d9] leading-relaxed mb-3" {...props} />,
      ul: ({ node, ...props }: any) => <ul className="list-disc list-outside pl-6 mb-3 space-y-1 text-[#c9d1d9]" {...props} />,
      ol: ({ node, ...props }: any) => <ol className="list-decimal list-outside pl-6 mb-3 space-y-1 text-[#c9d1d9]" {...props} />,
      li: ({ node, ...props }: any) => <li className="leading-relaxed" {...props} />,
      blockquote: ({ node, ...props }: any) => <blockquote className="border-l-4 border-[#30363d] pl-4 py-1 text-[#8b949e] italic mb-4" {...props} />,
      a: ({ node, ...props }: any) => <a className="text-[#58a6ff] hover:underline cursor-pointer" {...props} />,
      code: ({ node, inline, className, children, ...props }: any) => {
         return inline ? (
            <code className="bg-[rgba(110,118,129,0.4)] text-[85%] rounded px-1.5 py-0.5 font-mono text-[#c9d1d9]" {...props}>{children}</code>
         ) : (
            <div className="bg-[#161b22] rounded-md p-4 mb-4 overflow-x-auto border border-[#30363d]">
               <code className="font-mono text-sm text-[#c9d1d9] block" {...props}>{children}</code>
            </div>
         );
      },
      table: ({ node, ...props }: any) => <div className="overflow-x-auto mb-4 border border-[#30363d] rounded-md"><table className="w-full text-left border-collapse" {...props} /></div>,
      th: ({ node, ...props }: any) => <th className="bg-[#161b22] border-b border-[#30363d] p-3 font-semibold text-[#c9d1d9] text-sm" {...props} />,
      td: ({ node, ...props }: any) => <td className="border-b border-[#30363d] p-3 text-sm text-[#c9d1d9] last:border-0" {...props} />,
   };

   useEffect(() => {
      // The route param is :decisionId, but effectively we treat it as issueId for fetching record
      if (!decisionId || !meetingId) return;

      const fetchData = async () => {
         setIsLoading(true);
         try {
            const effectiveIssueId = Number(decisionId);

            // Parallel fetch for efficiency
            const [meetingData, recordData, issueData] = await Promise.all([
               getMeetingDetail(Number(meetingId)),
               getDecisionRecord(effectiveIssueId),
               getIssueDetail(effectiveIssueId)
            ]);

            setMeeting(meetingData);
            setRecord(recordData);
            setIssue(issueData);

         } catch (e) {
            console.error("Failed to load decision data", e);
         } finally {
            setIsLoading(false);
         }
      };

      fetchData();
   }, [decisionId, meetingId]);

   // AI Summary Parsing Logic
   const parseAiSummary = (summaryText: string) => {
      if (!summaryText) return { commits: [], summary: "" };

      // Handle various summary delimiters (case-insensitive)
      // Patterns: "Summary:", "summary:", "요약:", "전체 요약:", "종합:", etc.
      const summaryPatterns = [
         /#{1,4}\s*SUMMARY/i,
         /Summary\s*:/i,
         /요약\s*:/,
         /전체\s*요약\s*:/,
         /종합\s*:/,
         /결론\s*:/
      ];

      let commitPart = summaryText;
      let finalSummary = "";

      // Try each pattern to find the summary section
      for (const pattern of summaryPatterns) {
         const match = summaryText.match(pattern);
         if (match && match.index !== undefined) {
            commitPart = summaryText.substring(0, match.index);
            finalSummary = summaryText.substring(match.index + match[0].length).trim();
            break;
         }
      }

      // Parse commits: "[Tag] Content [Tag] Content"
      // Only process parts that actually start with a bracket pattern
      const rawLines = commitPart.split('[').filter(line => line.trim().length > 0);
      const commits = rawLines
         .map(line => {
            const closeBracketIndex = line.indexOf(']');
            if (closeBracketIndex === -1) {
               // No closing bracket - this might be leftover text, skip it
               return null;
            }

            const tag = line.substring(0, closeBracketIndex).trim();
            const content = line.substring(closeBracketIndex + 1).trim();

            // Skip if tag is empty or content is empty
            if (!tag || !content) return null;

            return { tag, content };
         })
         .filter((commit): commit is { tag: string; content: string } => commit !== null);

      return { commits, summary: finalSummary };
   };

   if (isLoading) {
      return (
         <div className="flex h-screen items-center justify-center bg-[#0d1117] text-[#c9d1d9]">
            <div className="flex flex-col items-center gap-4">
               <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-[#58a6ff]"></div>
               <p className="text-sm font-medium animate-pulse">Loading Decision Record...</p>
            </div>
         </div>
      );
   }

   if (!record) {
      return (
         <div className="flex h-screen items-center justify-center bg-[#0d1117] text-[#c9d1d9]">
            <div className="text-center">
               <h2 className="text-xl font-bold mb-2">Record Not Found</h2>
               <button onClick={() => navigate(-1)} className="text-[#58a6ff] hover:underline text-sm">Go Back</button>
            </div>
         </div>
      );
   }

   const { commits, summary: aiSummaryText } = parseAiSummary(record.aiCommitSummary);

   return (
      <div className="flex h-screen bg-[#0d1117] text-[#c9d1d9] font-sans selection:bg-[#58a6ff] selection:text-white">

         {/* Reusing Common Sidebar */}
         <Sidebar />

         {/* Main Content */}
         <main className="flex-1 flex flex-col min-w-0 bg-[#0d1117] overflow-hidden">

            {/* Header / Breadcrumbs - Consistent with Issue.tsx */}
            <header className="h-16 px-8 flex items-center justify-between backdrop-blur-sm bg-transparent border-b border-[#30363d]/30 relative z-50 shrink-0">
               <nav className="flex items-center text-sm text-[#8b949e]">
                  <span onClick={() => navigate('/main')} className="hover:text-white cursor-pointer transition-colors">Main</span>
                  <ChevronRight size={16} className="mx-2" />
                  <span onClick={() => navigate(`/team/${teamId}`)} className="hover:text-white cursor-pointer transition-colors">{teamName}</span>
                  <ChevronRight size={16} className="mx-2" />
                  <span onClick={() => navigate(`/team/${teamId}/meeting/${meetingId}`)} className="hover:text-white cursor-pointer transition-colors">{meeting?.name || 'Meeting'}</span>
                  <ChevronRight size={16} className="mx-2" />
                  <span className="font-bold text-white truncate max-w-[200px]">Decision: {record.issueName}</span>
               </nav>

               <div className="flex items-center gap-2">
                  <button className="px-3 py-1.5 text-xs font-bold text-[#c9d1d9] bg-[#21262d] border border-[#30363d] rounded-md hover:bg-[#30363d] flex items-center gap-2 transition-colors">
                     <Printer size={14} /> Print
                  </button>
                  <button className="px-3 py-1.5 text-xs font-bold text-white bg-[#238636] border border-[#238636] rounded-md hover:bg-[#2ea043] flex items-center gap-2 transition-colors shadow-sm">
                     <Download size={14} /> Export
                  </button>
               </div>
            </header>

            {/* Content Area (GitLab Style Layout) */}
            <div className="flex-1 overflow-y-auto scrollbar-thin scrollbar-thumb-[#30363d] scrollbar-track-transparent">
               <div className="max-w-[1400px] mx-auto p-6 lg:p-10 flex flex-col min-h-full">

                  {/* Title Header */}
                  <div className="border-b border-[#30363d] pb-6 mb-6">
                     <div className="flex items-start justify-between gap-4">
                        <div>
                           <h1 className="text-3xl font-semibold text-white tracking-tight mb-2">
                              {record.issueName} <span className="text-[#8b949e] font-light">#{issue?.id}</span>
                           </h1>
                           <div className="flex items-center gap-3 text-sm">
                              <span className="bg-[#238636] text-white px-2 py-0.5 rounded-full text-xs font-bold border border-[rgba(255,255,255,0.1)] flex items-center gap-1">
                                 <CheckCircle2 size={12} /> Decided
                              </span>
                              <span className="text-[#8b949e]">
                                 Decision created <span title={new Date(record.createdAt).toLocaleString()} className="hover:underline cursor-help">{new Date(record.createdAt).toLocaleDateString()}</span> by <span className="text-[#c9d1d9] font-semibold">{record.decider}</span>
                              </span>
                           </div>
                        </div>
                     </div>
                  </div>

                  {/* Two Column Layout */}
                  <div className="flex flex-col lg:flex-row gap-8 lg:gap-12 flex-1">

                     {/* LEFT: Main Content Stream (flex-1) */}
                     <div className="flex-1 space-y-10 min-w-0">

                        {/* 1. Decision Reason (Main Description Style) */}
                        <section className="relative pl-8 border-l-2 border-[#30363d]">
                           <div className="absolute -left-[9px] top-0 w-4 h-4 rounded-full bg-[#1f6feb] border-4 border-[#0d1117]"></div>
                           <h2 className="text-lg font-bold text-[#c9d1d9] mb-3 flex items-center gap-2">
                              Decision Reason
                           </h2>
                           <div className="text-[#c9d1d9] text-base leading-relaxed overflow-x-auto">
                              <ReactMarkdown
                                 remarkPlugins={[remarkGfm]}
                                 components={markdownComponents}
                              >
                                 {record.decisionReason}
                              </ReactMarkdown>
                           </div>
                        </section>

                        {/* 2. Proposal Context */}
                        <section className="relative pl-8 border-l-2 border-[#30363d]">
                           <div className="absolute -left-[9px] top-0 w-4 h-4 rounded-full bg-[#30363d] border-4 border-[#0d1117]"></div>
                           <h2 className="text-lg font-bold text-[#c9d1d9] mb-3">Proposal Context</h2>
                           <div className="prose prose-invert max-w-none">
                              {record.prReason && record.prReason.length > 0 ? (
                                 <ul className="space-y-2 list-disc list-outside ml-4 marker:text-[#8b949e]">
                                    {record.prReason.map((reason, idx) => (
                                       <li key={idx} className="text-[#c9d1d9] leading-relaxed pl-1">{reason}</li>
                                    ))}
                                 </ul>
                              ) : (
                                 <p className="text-[#8b949e] italic">No proposal context provided.</p>
                              )}
                           </div>
                        </section>

                        {/* 3. Action Items */}
                        <section className="relative pl-8 border-l-2 border-[#30363d]">
                           <div className="absolute -left-[9px] top-0 w-4 h-4 rounded-full bg-[#f78166] border-4 border-[#0d1117]"></div>
                           <h2 className="text-lg font-bold text-[#c9d1d9] mb-3">Action Items</h2>
                           <div className="bg-[#161b22] border border-[#30363d] rounded-md overflow-hidden">
                              {record.todos && record.todos.length > 0 ? (
                                 <div className="divide-y divide-[#30363d]">
                                    {record.todos.map((todo, idx) => (
                                       <label key={idx} className="flex items-start gap-3 p-3 hover:bg-[#0d1117] transition-colors cursor-default">
                                          <input type="checkbox" checked readOnly className="mt-1 w-4 h-4 rounded border-gray-600 bg-[#0d1117] accent-[#238636] cursor-default" />
                                          <span className="text-[#c9d1d9] text-sm">{todo}</span>
                                       </label>
                                    ))}
                                 </div>
                              ) : (
                                 <div className="p-4 text-center text-[#8b949e] italic text-sm">No action items.</div>
                              )}
                           </div>
                        </section>

                        {/* 4. AI Meeting Summary */}
                        <section className="relative pl-8 border-l-2 border-[#30363d]">
                           <div className="absolute -left-[9px] top-0 w-4 h-4 rounded-full bg-[#a371f7] border-4 border-[#0d1117]"></div>
                           <h2 className="text-lg font-bold text-[#c9d1d9] mb-3 flex items-center gap-2">
                              AI Meeting Summary <span className="text-xs font-normal text-[#8b949e] border border-[#30363d] rounded-full px-2 py-0.5">Automated</span>
                           </h2>

                           {aiSummaryText && (
                              <div className="mb-4 p-4 rounded-md bg-[rgba(163,113,247,0.1)] border border-[rgba(163,113,247,0.2)]">
                                 <h4 className="text-[#a371f7] text-xs font-bold uppercase mb-3 flex items-center gap-2 border-b border-[rgba(163,113,247,0.2)] pb-2">
                                    <ListTodo size={14} /> Summary
                                 </h4>
                                 {aiSummaryText.includes('-') ? (
                                    <ul className="space-y-2">
                                       {aiSummaryText.split('-').map((point, i) => {
                                          const trimmed = point.trim();
                                          if (!trimmed) return null;
                                          return (
                                             <li key={i} className="flex items-start gap-2 text-[#c9d1d9] text-sm leading-relaxed">
                                                <span className="mt-1.5 w-1 h-1 rounded-full bg-[#a371f7] shrink-0 opacity-70" />
                                                <span>{trimmed}</span>
                                             </li>
                                          );
                                       })}
                                    </ul>
                                 ) : (
                                    <p className="text-[#c9d1d9] text-sm font-medium leading-relaxed">
                                       {aiSummaryText}
                                    </p>
                                 )}
                              </div>
                           )}

                           <div className="space-y-3">
                              {commits.map((commit, idx) => (
                                 <div key={idx} className="flex gap-3 text-sm group">
                                    <div className="flex-shrink-0 w-24 text-right pt-0.5">
                                       <span className="inline-block px-2 py-0.5 text-[10px] font-bold uppercase tracking-wider text-[#8b949e] border border-[#30363d] rounded-md group-hover:text-[#58a6ff] group-hover:border-[#58a6ff]/50 transition-colors">
                                          {commit.tag}
                                       </span>
                                    </div>
                                    <p className="text-[#c9d1d9] leading-relaxed pt-0.5">{commit.content}</p>
                                 </div>
                              ))}
                           </div>
                        </section>
                     </div>

                     {/* RIGHT: Sidebar Metadata (Fixed width) */}
                     <aside className="w-full lg:w-72 shrink-0 space-y-6 pt-1">

                        {/* Assignee / Decider */}
                        <div className="border-b border-[#30363d] pb-4">
                           <div className="flex items-center justify-between mb-2 group cursor-pointer">
                              <h3 className="text-xs font-bold text-[#8b949e] group-hover:text-[#58a6ff] transition-colors">Decider</h3>
                           </div>
                           <div className="flex items-center gap-2 text-sm text-[#c9d1d9] font-medium">
                              <div className="w-6 h-6 rounded-full bg-gradient-to-br from-[#1f6feb] to-[#58a6ff] flex items-center justify-center text-[10px] text-white font-bold shadow-sm">
                                 {record.decider[0]}
                              </div>
                              {record.decider}
                           </div>
                        </div>

                        {/* Labels / Branches */}
                        <div className="border-b border-[#30363d] pb-4">
                           <div className="flex items-center justify-between mb-2 group cursor-pointer">
                              <h3 className="text-xs font-bold text-[#8b949e] group-hover:text-[#58a6ff] transition-colors">Source Branch</h3>
                           </div>
                           <div className="flex flex-wrap gap-2">
                              {record.decisionOpinion && record.decisionOpinion.map((branch, idx) => (
                                 <span key={idx} className="inline-flex items-center px-2 py-0.5 rounded-full text-xs font-medium bg-[#a371f7]/15 text-[#a371f7] border border-[#a371f7]/30" title={branch}>
                                    {branch}
                                 </span>
                              ))}
                              {(!record.decisionOpinion || record.decisionOpinion.length === 0) && (
                                 <span className="text-[#8b949e] text-sm">None</span>
                              )}
                           </div>
                        </div>

                        {/* Milestone / Meeting */}
                        <div className="border-b border-[#30363d] pb-4">
                           <div className="flex items-center justify-between mb-2 group cursor-pointer">
                              <h3 className="text-xs font-bold text-[#8b949e] group-hover:text-[#58a6ff] transition-colors">Meeting</h3>
                           </div>
                           <div className="text-sm text-[#c9d1d9]">
                              <div className="font-medium truncate" title={meeting?.name}>{meeting?.name || 'Unknown Meeting'}</div>
                              <div className="text-xs text-[#8b949e] mt-0.5">{teamName}</div>
                           </div>
                        </div>

                        {/* Date info */}
                        <div className="border-b border-[#30363d] pb-4">
                           <div className="flex items-center justify-between mb-2 group">
                              <h3 className="text-xs font-bold text-[#8b949e]">Date</h3>
                           </div>
                           <div className="text-sm text-[#c9d1d9]">
                              {new Date(record.createdAt).toLocaleDateString(undefined, { year: 'numeric', month: 'short', day: 'numeric' })}
                           </div>
                        </div>

                        {/* Participants (Mock for visual completeness) */}
                        <div>
                           <div className="flex items-center justify-between mb-2 group">
                              <h3 className="text-xs font-bold text-[#8b949e]">Participants</h3>
                              <span className="text-xs text-[#8b949e] bg-[#30363d] px-1.5 rounded-full">1</span>
                           </div>
                           <div className="flex -space-x-1 overflow-hidden p-1">
                              <div className="w-6 h-6 rounded-full bg-[#30363d] border border-[#0d1117] flex items-center justify-center text-[9px] text-[#c9d1d9]" title="Mock User">
                                 {record.decider[0]}
                              </div>
                           </div>
                        </div>

                     </aside>
                  </div>

               </div>
            </div>
         </main>
      </div>
   );
};

export default DecisionPage;