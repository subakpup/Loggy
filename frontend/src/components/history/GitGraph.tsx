import { useState, useCallback } from 'react';
import { ChevronRight, ChevronDown, GitBranch, CheckCircle2, FileCheck, Flag, Rocket, MessageSquare, Clock, Sparkles, ListChecks, ListTodo } from 'lucide-react';
import type {
    HistoryIssue,
    HistoryBranch,
    CommitChat,
    ChatType,
    DecisionRecord,
    ProposalHistory,
    BranchDetailResponse,
    IssueDetailResponse
} from '../../api/history';
import { getHistoryBranchDetail, getHistoryIssueDetail } from '../../api/history';

interface GitGraphProps {
    meetingName: string;
    issues: HistoryIssue[];
}

// Global Glow Styles Helper
const getGlowStyle = (color: string) => ({
    boxShadow: `0 0 10px ${color}60, 0 0 20px ${color}30`
});

// ChatType 스타일
const getChatTypeStyle = (chatType: ChatType) => {
    switch (chatType) {
        case 'INFO':
            return { color: '#60a5fa', bg: 'bg-blue-500/10', border: 'border-blue-500/50', label: '정보' };
        case 'OPINION':
            return { color: '#4ade80', bg: 'bg-green-500/10', border: 'border-green-500/50', label: '입장' };
        case 'QUESTION':
            return { color: '#facc15', bg: 'bg-yellow-500/10', border: 'border-yellow-500/50', label: '질문' };
        case 'ANSWER':
            return { color: '#c084fc', bg: 'bg-purple-500/10', border: 'border-purple-500/50', label: '답변' };
        case 'TODO':
            return { color: '#fb923c', bg: 'bg-orange-500/10', border: 'border-orange-500/50', label: '할 일' };
        default:
            return { color: '#9ca3af', bg: 'bg-gray-500/10', border: 'border-gray-500/50', label: chatType };
    }
};

// 커밋 노드
const CommitNode = ({ chat }: { chat: CommitChat }) => {
    const style = getChatTypeStyle(chat.chatType);

    return (
        <div className="relative pl-8 py-2 group">
            {/* Timeline Connector */}
            <div className="absolute left-[11px] top-0 bottom-0 w-[2px] bg-[#30363d]/30 group-last:bottom-[50%]"></div>

            {/* Node Dot */}
            <div
                className="absolute left-[7px] top-3 w-2.5 h-2.5 rounded-full border border-[#0d1117] z-10 transition-transform hover:scale-125"
                style={{ backgroundColor: style.color, ...getGlowStyle(style.color) }}
            ></div>

            {/* Hardware-accelerated glass card */}
            <div className={`p-3 rounded-lg border ${style.border} ${style.bg} backdrop-blur-sm transition-all hover:bg-opacity-20`}>
                <div className="flex items-center gap-2 mb-1">
                    <span className={`text-[10px] font-bold px-1.5 py-0.5 rounded border ${style.border} text-white bg-black/20`}>
                        {style.label}
                    </span>
                    <span className="text-xs font-bold text-white">{chat.userName}</span>
                    <span className="text-[10px] text-[#8b949e]">{chat.sendAt ? new Date(chat.sendAt).toLocaleString('ko-KR', { month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' }) : '방금'}</span>
                </div>
                <div className="text-sm text-[#c9d1d9] leading-relaxed break-all">
                    {chat.content}
                </div>
            </div>
        </div>
    );
};

// PR 노드
const PRNode = ({ proposal }: { proposal: ProposalHistory }) => {
    return (
        <div className="relative pl-8 py-2 group">
            <div className="absolute left-[11px] top-0 bottom-0 w-[2px] bg-[#30363d]/30 group-last:bottom-[50%]"></div>

            {/* Node */}
            <div
                className="absolute left-[6px] top-3 w-3 h-3 rounded-md border border-[#0d1117] bg-[#d29922] z-10 flex items-center justify-center transform rotate-45"
                style={getGlowStyle('#d29922')}
            >
            </div>

            <div className="p-3 rounded-lg border border-[#d29922]/50 bg-[#d29922]/10 backdrop-blur-sm">
                <div className="flex items-center gap-2 mb-1">
                    <Rocket size={14} className="text-[#d29922]" />
                    <span className="text-xs font-bold text-[#d29922]">결정 제안</span>
                    <span className="text-xs text-[#8b949e]">{proposal.creatorName}님</span>
                </div>
                <div className="text-sm font-bold text-white mb-2">"{proposal.title}"</div>

                {proposal.review && (
                    <div className={`mt-2 p-2 rounded border ${proposal.review.status === 'ACCEPTED' ? 'border-green-500/30 bg-green-500/10' : 'border-red-500/30 bg-red-500/10'}`}>
                        <div className="flex items-center gap-2 text-xs font-bold mb-1">
                            <MessageSquare size={12} className={proposal.review.status === 'ACCEPTED' ? 'text-green-400' : 'text-red-400'} />
                            <span className={proposal.review.status === 'ACCEPTED' ? 'text-green-400' : 'text-red-400'}>
                                {proposal.review.status === 'ACCEPTED' ? '확정' : '반려'}
                            </span>
                            <span className="text-[#8b949e]">{proposal.review.reviewerName}님</span>
                        </div>
                        {proposal.review.comment && (
                            <div className="text-xs text-[#c9d1d9]">
                                {proposal.review.comment}
                            </div>
                        )}
                    </div>
                )}
            </div>
        </div>
    );
};

// 브랜치 노드
const BranchNode = ({ branch }: { branch: HistoryBranch }) => {
    const [isExpanded, setIsExpanded] = useState(false);
    const [branchData, setBranchData] = useState<BranchDetailResponse | null>(null);
    const [isLoading, setIsLoading] = useState(false);

    const statusColor = branch.status === 'ACCEPTED' ? '#4ade80' : branch.status === 'REJECTED' ? '#f87171' : '#facc15';

    const handleToggle = useCallback(async () => {
        if (!isExpanded && !branchData) {
            setIsLoading(true);
            try {
                const data = await getHistoryBranchDetail(branch.id);
                setBranchData(data);
            } catch (e) {
                console.error('Failed to load branch detail', e);
            } finally {
                setIsLoading(false);
            }
        }
        setIsExpanded(!isExpanded);
    }, [isExpanded, branchData, branch.id]);

    return (
        <div className="relative pl-8 py-2">
            {/* Timeline Line from Parent */}
            <div className="absolute left-[11px] top-0 bottom-0 w-[2px] bg-[#30363d]/30"></div>

            {/* Branch Header Node */}
            <div className="relative flex items-center gap-3">
                {/* Connector Curve */}
                <div className="absolute left-[-15px] top-[14px] w-[14px] h-[2px] bg-[#30363d]/50"></div>

                {/* Branch Node Icon */}
                <div
                    onClick={handleToggle}
                    className="w-6 h-6 rounded-lg bg-[#161b22] border border-[#30363d] flex items-center justify-center cursor-pointer hover:border-white transition-colors z-10"
                    style={{ borderColor: isExpanded ? statusColor : '#30363d' }}
                >
                    <GitBranch size={14} style={{ color: statusColor }} />
                </div>

                {/* Branch Card */}
                <div
                    onClick={handleToggle}
                    className="flex-1 p-3 rounded-lg border border-[#30363d] bg-[#161b22]/80 hover:bg-[#30363d]/30 cursor-pointer transition-all flex items-center justify-between group"
                >
                    <div className="flex items-center gap-2">
                        <span className="font-mono text-sm font-bold text-[#c9d1d9] max-w-[200px] truncate">{branch.name}</span>
                        {branch.status === 'ACCEPTED' && <span className="px-1.5 py-0.5 rounded-full bg-green-500/20 text-green-400 text-[10px] border border-green-500/30">확정</span>}
                        {branch.status === 'REJECTED' && <span className="px-1.5 py-0.5 rounded-full bg-red-500/20 text-red-400 text-[10px] border border-red-500/30">반려</span>}
                    </div>
                    <div className="flex items-center gap-2 text-xs text-[#8b949e]">
                        {isLoading ? '불러오는 중...' : (isExpanded ? <ChevronDown size={14} /> : <ChevronRight size={14} />)}
                    </div>
                </div>
            </div>

            {/* Children (Commits) */}
            {isExpanded && branchData && (
                <div className="mt-2 relative">
                    {/* Sub-timeline */}
                    <div className="absolute left-[34px] top-0 bottom-4 w-[2px] bg-[#30363d]/20"></div>
                    <div className="pl-6">
                        {branchData.commitChats.map((chat) => (
                            <CommitNode key={chat.id} chat={chat} />
                        ))}
                        {branchData.proposal && (
                            <PRNode proposal={branchData.proposal} />
                        )}
                    </div>
                </div>
            )}
        </div>
    );
};

// Helper: AI Summary Parsing Logic
const parseAiSummary = (summaryText: string) => {
    if (!summaryText) return { commits: [], summary: "" };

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

    for (const pattern of summaryPatterns) {
        const match = summaryText.match(pattern);
        if (match && match.index !== undefined) {
            commitPart = summaryText.substring(0, match.index);
            finalSummary = summaryText.substring(match.index + match[0].length).trim();
            break;
        }
    }

    const rawLines = commitPart.split('[').filter(line => line.trim().length > 0);
    const commits = rawLines
        .map(line => {
            const closeBracketIndex = line.indexOf(']');
            if (closeBracketIndex === -1) return null;

            const tag = line.substring(0, closeBracketIndex).trim();
            const content = line.substring(closeBracketIndex + 1).trim();

            if (!tag || !content) return null;

            return { tag, content };
        })
        .filter((commit): commit is { tag: string; content: string } => commit !== null);

    return { commits, summary: finalSummary };
};

// Decision Record 노드
const DecisionRecordNode = ({ issue }: { issue: HistoryIssue }) => {
    const [isExpanded, setIsExpanded] = useState(false);
    const [decisionData, setDecisionData] = useState<DecisionRecord | null>(null);
    const [isLoading, setIsLoading] = useState(false);

    const handleToggle = useCallback(async () => {
        if (!isExpanded && !decisionData) {
            setIsLoading(true);
            try {
                const data = await getHistoryIssueDetail(issue.id);
                setDecisionData(data.decisionRecord);
            } catch (e) {
                console.error('Failed to load decision record', e);
            } finally {
                setIsLoading(false);
            }
        }
        setIsExpanded(!isExpanded);
    }, [isExpanded, decisionData, issue.id]);

    const aiData = decisionData ? parseAiSummary(decisionData.aiCommitSummary || '') : { commits: [], summary: '' };

    return (
        <div className="relative pl-8 py-2">
            <div className="absolute left-[11px] top-0 bottom-0 w-[2px] bg-[#30363d]/30 group-last:bottom-[50%]"></div>

            <div className="relative flex items-center gap-3">
                <div className="absolute left-[-15px] top-[14px] w-[14px] h-[2px] bg-[#30363d]/50"></div>

                <div
                    onClick={handleToggle}
                    className="w-6 h-6 rounded-lg bg-[#161b22] border border-[#a371f7]/50 flex items-center justify-center cursor-pointer hover:scale-110 transition-transform z-10"
                    style={getGlowStyle('#a371f7')}
                >
                    <FileCheck size={14} className="text-[#a371f7]" />
                </div>

                <div
                    onClick={handleToggle}
                    className="flex-1 p-3 rounded-lg border border-[#a371f7]/30 bg-[#a371f7]/10 hover:bg-[#a371f7]/20 cursor-pointer transition-all"
                >
                    <div className="flex items-center justify-between">
                        <span className="text-sm font-bold text-[#a371f7]">결정문 #{issue.id}</span>
                        {isLoading ? <span className="text-xs text-[#a371f7] animate-pulse">불러오는 중...</span> : (isExpanded ? <ChevronDown size={14} className="text-[#a371f7]" /> : <ChevronRight size={14} className="text-[#a371f7]" />)}
                    </div>
                </div>
            </div>

            {isExpanded && decisionData && (
                <div className="ml-12 mt-2 p-5 bg-[#0d1117] border border-[#30363d] rounded-xl shadow-inner relative overflow-hidden">
                    <div className="absolute top-0 right-0 p-4 opacity-10">
                        <FileCheck size={100} className="text-[#a371f7]" />
                    </div>
                    <div className="space-y-4 relative z-10 text-sm">
                        {/* Issue Name */}
                        <div>
                            <span className="text-[#8b949e] text-xs uppercase tracking-wider font-bold">안건</span>
                            <div className="text-white font-medium text-lg mt-1">{decisionData.issueName}</div>
                        </div>

                        <div className="p-3 bg-[#30363d]/20 rounded-lg border border-[#30363d]/50">
                            <span className="text-[#8b949e] text-xs uppercase tracking-wider font-bold block mb-1">결정자</span>
                            <div className="text-blue-400 font-bold">{decisionData.decider}</div>
                        </div>

                        {/* Decision Reason */}
                        {decisionData.decisionReason && (
                            <div className="bg-[#30363d]/30 p-3 rounded-lg border border-[#30363d]">
                                <span className="text-[#8b949e] text-xs uppercase tracking-wider font-bold block mb-2">결정 이유</span>
                                <div className="text-[#c9d1d9] leading-relaxed whitespace-pre-wrap">{decisionData.decisionReason}</div>
                            </div>
                        )}

                        {/* Opinions */}
                        {decisionData.decisionOpinion && decisionData.decisionOpinion.length > 0 && (
                            <div>
                                <span className="text-[#8b949e] text-xs uppercase tracking-wider font-bold flex items-center gap-1 mb-2">
                                    <ListChecks size={12} /> 결정 의견
                                </span>
                                <div className="space-y-1">
                                    {decisionData.decisionOpinion.map((opinion, i) => (
                                        <div key={i} className="flex items-start gap-2 text-green-400/90 bg-green-500/5 px-2 py-1.5 rounded border border-green-500/10">
                                            <span className="mt-1.5 w-1.5 h-1.5 rounded-full bg-green-500 shrink-0"></span>
                                            {opinion}
                                        </div>
                                    ))}
                                </div>
                            </div>
                        )}

                        {/* PR Reasons */}
                        {decisionData.prReason && decisionData.prReason.length > 0 && (
                            <div>
                                <span className="text-[#8b949e] text-xs uppercase tracking-wider font-bold flex items-center gap-1 mb-2">
                                    <Rocket size={12} /> 결정 제안 근거
                                </span>
                                <div className="space-y-1">
                                    {decisionData.prReason.map((reason, i) => (
                                        <div key={i} className="flex items-start gap-2 text-[#eac54f]/90 bg-[#eac54f]/5 px-2 py-1.5 rounded border border-[#eac54f]/10">
                                            <span className="mt-1.5 w-1.5 h-1.5 rounded-full bg-[#eac54f] shrink-0"></span>
                                            {reason}
                                        </div>
                                    ))}
                                </div>
                            </div>
                        )}

                        {/* Todos */}
                        {decisionData.todos && decisionData.todos.length > 0 && (
                            <div>
                                <span className="text-[#8b949e] text-xs uppercase tracking-wider font-bold flex items-center gap-1 mb-2">
                                    <CheckCircle2 size={12} /> 할 일
                                </span>
                                <div className="space-y-1">
                                    {decisionData.todos.map((todo, i) => (
                                        <div key={i} className="flex items-start gap-2 text-orange-400/90 bg-orange-500/5 px-2 py-1.5 rounded border border-orange-500/10">
                                            <span className="mt-1.5 w-1.5 h-1.5 rounded-full bg-orange-500 shrink-0"></span>
                                            {todo}
                                        </div>
                                    ))}
                                </div>
                            </div>
                        )}

                        {/* AI Summary - New Style */}
                        {(aiData.summary || aiData.commits.length > 0) && (
                            <div className="bg-purple-500/5 p-4 rounded-lg border border-purple-500/20 mt-2">
                                <span className="text-purple-400 text-xs uppercase tracking-wider font-bold flex items-center gap-2 mb-3">
                                    <Sparkles size={12} /> AI 회의 요약
                                </span>

                                {aiData.summary && (
                                    <div className="mb-4 p-3 rounded bg-[#a371f7]/10 border border-[#a371f7]/20">
                                        <h4 className="text-[#a371f7] text-[10px] font-bold uppercase mb-2 flex items-center gap-1 border-b border-[#a371f7]/20 pb-1">
                                            <ListTodo size={12} /> 요약
                                        </h4>
                                        {aiData.summary.includes('-') ? (
                                            <ul className="space-y-1">
                                                {aiData.summary.split('-').map((point, i) => {
                                                    const trimmed = point.trim();
                                                    if (!trimmed) return null;
                                                    return (
                                                        <li key={i} className="flex items-start gap-2 text-[#c9d1d9] text-xs leading-relaxed">
                                                            <span className="mt-1.5 w-1 h-1 rounded-full bg-[#a371f7] shrink-0 opacity-70" />
                                                            <span>{trimmed}</span>
                                                        </li>
                                                    );
                                                })}
                                            </ul>
                                        ) : (
                                            <p className="text-[#c9d1d9] text-xs leading-relaxed">{aiData.summary}</p>
                                        )}
                                    </div>
                                )}

                                <div className="space-y-2">
                                    {aiData.commits.map((commit, idx) => {
                                        const tagLabel = commit.tag === 'INFO' ? '정보' : commit.tag === 'OPINION' ? '입장' : commit.tag === 'QUESTION' ? '질문' : commit.tag === 'ANSWER' ? '답변' : commit.tag === 'TODO' ? '할 일' : commit.tag;
                                        return (
                                        <div key={idx} className="flex gap-2 text-xs group">
                                            <div className="flex-shrink-0 w-20 text-right pt-0.5">
                                                <span className="inline-block px-1.5 py-0.5 text-[9px] font-bold uppercase tracking-wider text-[#8b949e] border border-[#30363d] rounded group-hover:text-[#58a6ff] group-hover:border-[#58a6ff]/50 transition-colors">
                                                    {tagLabel}
                                                </span>
                                            </div>
                                            <p className="text-[#c9d1d9] leading-relaxed opacity-90">{commit.content}</p>
                                        </div>
                                        );
                                    })}
                                </div>
                            </div>
                        )}
                    </div>
                </div>
            )}
        </div>
    );
};

// 이슈 노드
const IssueNode = ({ issue }: { issue: HistoryIssue }) => {
    const [isExpanded, setIsExpanded] = useState(false);
    const [issueDetail, setIssueDetail] = useState<IssueDetailResponse | null>(null);
    const [isLoading, setIsLoading] = useState(false);

    const handleToggle = useCallback(async () => {
        if (!isExpanded && !issueDetail) {
            setIsLoading(true);
            try {
                const data = await getHistoryIssueDetail(issue.id);
                setIssueDetail(data);
            } catch (e) {
                console.error('Failed to load issue detail', e);
            } finally {
                setIsLoading(false);
            }
        }
        setIsExpanded(!isExpanded);
    }, [isExpanded, issueDetail, issue.id]);

    const statusInfo = issue.status === 'CLOSED'
        ? { color: '#8b949e', icon: CheckCircle2 }
        : issue.status === 'IN_REVIEW'
            ? { color: '#facc15', icon: Clock }
            : { color: '#60a5fa', icon: GitBranch };

    return (
        <div className="relative pl-6 pb-6">
            {/* Main Timeline Line */}
            <div className="absolute left-[31px] top-[20px] bottom-0 w-[2px] bg-gradient-to-b from-[#30363d] to-[#30363d]/10"></div>

            {/* Issue Header */}
            <div className="flex items-center gap-4 mb-4">
                <div
                    className="w-12 h-12 rounded-2xl bg-[#161b22] border-2 flex items-center justify-center z-10 shadow-xl relative overflow-hidden group"
                    style={{ borderColor: statusInfo.color, ...getGlowStyle(statusInfo.color) }}
                >
                    {/* Inner sheen */}
                    <div className="absolute inset-0 bg-gradient-to-br from-white/10 to-transparent opacity-0 group-hover:opacity-100 transition-opacity"></div>
                    <statusInfo.icon size={24} style={{ color: statusInfo.color }} />
                </div>
                <div className="flex-1">
                    <div className="flex items-center gap-2 mb-1">
                        <span className="text-xs font-bold px-2 py-0.5 rounded-full border"
                            style={{ borderColor: statusInfo.color, color: statusInfo.color, backgroundColor: `${statusInfo.color}10` }}>
                            {issue.status === 'CLOSED' ? '종료' : issue.status === 'IN_REVIEW' ? '검토 중' : '진행 중'}
                        </span>
                        <span className="text-xs text-[#8b949e]">#{issue.id}</span>
                    </div>
                    <h3 className="text-xl font-bold text-white tracking-tight">{issue.name}</h3>
                </div>
                <button
                    onClick={handleToggle}
                    className="p-2 rounded-lg border border-[#30363d] bg-[#161b22]/80 hover:bg-[#30363d]/30 transition-all text-[#8b949e] hover:text-white"
                    aria-label="Toggle issue commit chats"
                >
                    {isLoading ? (
                        <span className="text-[10px]">...</span>
                    ) : isExpanded ? (
                        <ChevronDown size={16} />
                    ) : (
                        <ChevronRight size={16} />
                    )}
                </button>
            </div>

            {/* Issue Commit Chats */}
            {isExpanded && (
                <div className="mt-2 relative">
                    <div className="absolute left-[34px] top-0 bottom-4 w-[2px] bg-[#30363d]/20"></div>
                    <div className="pl-6">
                        {isLoading ? (
                            <div className="text-xs text-[#8b949e] py-2">커밋 채팅 불러오는 중...</div>
                        ) : issueDetail && issueDetail.commitChats.length > 0 ? (
                            issueDetail.commitChats.map((chat) => (
                                <CommitNode key={chat.id} chat={chat} />
                            ))
                        ) : (
                            <div className="text-xs text-[#8b949e] py-2">커밋 채팅이 없습니다.</div>
                        )}
                    </div>
                </div>
            )}

            {/* Children Container */}
            <div className="pl-6 space-y-1">
                {issue.branches.map((branch) => (
                    <BranchNode key={branch.id} branch={branch} />
                ))}
            </div>

            {/* Decision Record Footer */}
            {issue.status === 'CLOSED' && (
                <div className="pl-6 mt-2">
                    <DecisionRecordNode issue={issue} />
                </div>
            )}

            {/* Recursive Children (Sub-issues) */}
            {issue.children && issue.children.length > 0 && (
                <div className="pl-12 mt-4 border-l-2 border-[#30363d] border-dashed ml-[31px]">
                    {issue.children.map((child) => (
                        <IssueNode key={child.id} issue={child} />
                    ))}
                </div>
            )}
        </div>
    );
};

// 메인 GitGraph 컴포넌트
const GitGraph = ({ meetingName, issues }: GitGraphProps) => {
    return (
        <div className="relative p-8 bg-[#0d1117] min-h-full font-sans antialiased overflow-hidden">
            {/* Ambient Background */}
            <div className="absolute top-0 right-0 w-[500px] h-[500px] bg-blue-500/5 rounded-full blur-[100px] pointer-events-none"></div>

            {/* Start Marker */}
            <div className="relative pl-6 pb-8">
                <div className="absolute left-[31px] top-6 bottom-0 w-[2px] bg-gradient-to-b from-transparent via-[#30363d] to-[#30363d]"></div>
                <div className="flex items-center gap-4">
                    <div className="w-12 h-12 rounded-full border-4 border-[#0d1117] bg-white flex items-center justify-center z-10 shadow-[0_0_20px_rgba(255,255,255,0.3)]">
                        <Flag size={20} className="text-black" />
                    </div>
                    <div>
                        <div className="text-xs font-bold text-[#8b949e] uppercase tracking-widest">기록 시작</div>
                        <h1 className="text-2xl font-bold text-transparent bg-clip-text bg-gradient-to-r from-white to-[#8b949e]">
                            {meetingName}
                        </h1>
                    </div>
                </div>
            </div>

            {/* Issues Visualisation */}
            <div className="relative z-10">
                {issues.length === 0 ? (
                    <div className="py-20 text-center text-[#8b949e] border-2 border-dashed border-[#30363d] rounded-2xl mx-10 bg-[#161b22]/50">
                        <p>아직 기록된 히스토리가 없습니다.</p>
                    </div>
                ) : (
                    issues.map((issue) => (
                        <IssueNode key={issue.id} issue={issue} />
                    ))
                )}
            </div>

            {/* End Marker */}
            <div className="relative pl-6 pt-4">
                <div className="absolute left-[31px] top-[-20px] h-[40px] w-[2px] bg-gradient-to-b from-[#30363d] to-transparent"></div>
                <div className="flex items-center gap-4">
                    <div className="w-12 h-12 rounded-full border-4 border-[#0d1117] bg-[#f85149] flex items-center justify-center z-10 shadow-[0_0_20px_rgba(248,81,73,0.3)]">
                        <div className="w-4 h-4 bg-[#0d1117] rounded-sm"></div>
                    </div>
                    <div>
                        <div className="text-xs font-bold text-[#f85149] uppercase tracking-widest">히스토리 끝</div>
                    </div>
                </div>
            </div>
        </div>
    );
};

export default GitGraph;
