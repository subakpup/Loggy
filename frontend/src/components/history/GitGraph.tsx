import { useState } from 'react';
import { ChevronRight, ChevronDown, FileText, GitBranch, GitCommit, GitPullRequest, CheckCircle2, XCircle, FileCheck, Flag } from 'lucide-react';
import type { HistoryIssue, HistoryBranch, CommitChat, ChatType } from '../../api/history';

interface GitGraphProps {
    meetingName: string;
    issues: HistoryIssue[];
    onIssueClick: (issueId: number) => void;
    onBranchClick: (branchId: number) => void;
}

const getChatTypeStyle = (chatType: ChatType) => {
    switch (chatType) {
        case 'INFO':
            return { bg: 'bg-[#1f6feb]/20', text: 'text-[#58a6ff]', label: 'INFO' };
        case 'OPINION':
            return { bg: 'bg-[#238636]/20', text: 'text-[#3fb950]', label: 'OPINION' };
        case 'QUESTION':
            return { bg: 'bg-[#d29922]/20', text: 'text-[#d29922]', label: 'QUESTION' };
        case 'ANSWER':
            return { bg: 'bg-[#a371f7]/20', text: 'text-[#a371f7]', label: 'ANSWER' };
        case 'TODO':
            return { bg: 'bg-[#bd561d]/20', text: 'text-[#f78166]', label: 'TODO' };
        default:
            return { bg: 'bg-[#30363d]/20', text: 'text-[#8b949e]', label: chatType };
    }
};

// Commit Node
const CommitNode = ({ chat }: { chat: CommitChat }) => {
    const style = getChatTypeStyle(chat.chatType);
    return (
        <div className="flex items-start gap-3 ml-8 py-1">
            <div className="flex items-center gap-2 min-w-0">
                <GitCommit size={14} className="text-[#8b949e] shrink-0" />
                <span className={`text-[10px] font-bold px-1.5 py-0.5 rounded ${style.bg} ${style.text}`}>
                    {style.label}
                </span>
                <span className="text-xs text-[#58a6ff] font-medium shrink-0">{chat.userName}:</span>
                <span className="text-xs text-[#c9d1d9] truncate">{chat.content}</span>
            </div>
        </div>
    );
};

// Branch Node with commits
const BranchNode = ({
    branch,
    commits,
    isExpanded,
    onToggle,
    onClick
}: {
    branch: HistoryBranch;
    commits: CommitChat[];
    isExpanded: boolean;
    onToggle: () => void;
    onClick: () => void;
}) => {
    const statusStyle = branch.status === 'ACCEPTED'
        ? 'text-[#3fb950]'
        : branch.status === 'REJECTED'
            ? 'text-[#f85149]'
            : 'text-[#d29922]';

    return (
        <div className="ml-4">
            {/* Branch line connector */}
            <div className="flex items-center gap-1 text-[#30363d] text-xs font-mono">
                <span>├──</span>
            </div>

            {/* Branch header */}
            <div className="flex items-center gap-2 py-1 ml-4">
                <button
                    onClick={onToggle}
                    className="text-[#8b949e] hover:text-white transition-colors"
                >
                    {isExpanded ? <ChevronDown size={14} /> : <ChevronRight size={14} />}
                </button>
                <GitBranch size={14} className={statusStyle} />
                <span
                    className={`text-sm font-medium cursor-pointer hover:underline ${statusStyle}`}
                    onClick={onClick}
                >
                    (Branch: {branch.name})
                </span>
                <span className="text-xs text-[#8b949e]">
                    [{isExpanded ? '-' : '+'}]
                </span>
                {branch.status === 'ACCEPTED' && (
                    <CheckCircle2 size={12} className="text-[#3fb950]" />
                )}
                {branch.status === 'REJECTED' && (
                    <XCircle size={12} className="text-[#f85149]" />
                )}
            </div>

            {/* Commits */}
            {isExpanded && commits.length > 0 && (
                <div className="ml-4 border-l-2 border-[#30363d] pl-2">
                    {commits.map((chat) => (
                        <CommitNode key={chat.id} chat={chat} />
                    ))}
                </div>
            )}
        </div>
    );
};

// Issue Node with branches
const IssueNode = ({
    issue,
    branchCommits,
    onIssueClick,
    onBranchClick
}: {
    issue: HistoryIssue;
    branchCommits: Map<number, CommitChat[]>;
    onIssueClick: (issueId: number) => void;
    onBranchClick: (branchId: number) => void;
}) => {
    const [expandedBranches, setExpandedBranches] = useState<Set<number>>(new Set());
    const [isDecisionExpanded, setIsDecisionExpanded] = useState(false);

    const toggleBranch = (branchId: number) => {
        setExpandedBranches(prev => {
            const next = new Set(prev);
            if (next.has(branchId)) {
                next.delete(branchId);
            } else {
                next.add(branchId);
            }
            return next;
        });
    };

    const statusColor = issue.status === 'CLOSED'
        ? 'text-[#8b949e]'
        : issue.status === 'IN_REVIEW'
            ? 'text-[#d29922]'
            : 'text-[#3fb950]';

    const acceptedBranch = issue.branches.find(b => b.status === 'ACCEPTED');

    return (
        <div className="py-2">
            {/* Issue header */}
            <div className="flex items-center gap-2">
                <span className="text-[#30363d] font-mono">│</span>
                <div className="w-3 h-3 rounded-full bg-[#1f6feb] border-2 border-[#0d1117]"></div>
                <span className={`text-sm font-bold ${statusColor}`}>(Issue)</span>
                <span
                    className="text-sm text-[#58a6ff] font-medium cursor-pointer hover:underline"
                    onClick={() => onIssueClick(issue.id)}
                >
                    #{issue.id} {issue.name}
                </span>
            </div>

            {/* Branch fork indicator */}
            {issue.branches.length > 0 && (
                <div className="text-[#30363d] font-mono text-xs ml-1">
                    │\
                    <br />
                    │ \
                </div>
            )}

            {/* Branches */}
            {issue.branches.map((branch) => (
                <BranchNode
                    key={branch.id}
                    branch={branch}
                    commits={branchCommits.get(branch.id) || []}
                    isExpanded={expandedBranches.has(branch.id)}
                    onToggle={() => toggleBranch(branch.id)}
                    onClick={() => onBranchClick(branch.id)}
                />
            ))}

            {/* Merge indicator for closed issues */}
            {issue.status === 'CLOSED' && acceptedBranch && (
                <>
                    <div className="text-[#30363d] font-mono text-xs ml-1">
                        │  ┌──┘
                        <br />
                        │ / &nbsp;&nbsp;(Merge) 결정 확정
                    </div>
                    <div className="flex items-center gap-2 py-1">
                        <span className="text-[#30363d] font-mono">●</span>
                        <CheckCircle2 size={14} className="text-[#3fb950]" />
                        <span className="text-sm text-[#3fb950] font-medium">
                            (Merged) 최종 결정: {acceptedBranch.name}
                        </span>
                    </div>
                </>
            )}

            {/* Decision Record for closed issues */}
            {issue.status === 'CLOSED' && (
                <div className="py-1">
                    <div className="flex items-center gap-2">
                        <span className="text-[#30363d] font-mono">●</span>
                        <button
                            onClick={() => setIsDecisionExpanded(!isDecisionExpanded)}
                            className="text-[#8b949e] hover:text-white transition-colors"
                        >
                            {isDecisionExpanded ? <ChevronDown size={14} /> : <ChevronRight size={14} />}
                        </button>
                        <FileCheck size={14} className="text-[#a371f7]" />
                        <span className="text-sm text-[#a371f7] font-medium">
                            (Decision Record) [결정문]
                        </span>
                        <span
                            className="text-xs text-[#58a6ff] cursor-pointer hover:underline"
                            onClick={() => onIssueClick(issue.id)}
                        >
                            #{issue.id} Closed
                        </span>
                        <span className="text-xs text-[#8b949e]">
                            [{isDecisionExpanded ? '-' : '+'}]
                        </span>
                    </div>
                    {isDecisionExpanded && (
                        <div className="ml-8 mt-2 p-3 bg-[#161b22] border border-[#30363d] rounded-lg text-sm text-[#c9d1d9]">
                            <p className="text-[#8b949e] italic">결정 내용을 보려면 Decision Record를 클릭하세요.</p>
                        </div>
                    )}
                </div>
            )}

            {/* Vertical line separator */}
            <div className="text-[#30363d] font-mono text-xs ml-1 py-1">
                │
            </div>
        </div>
    );
};

// Main GitGraph Component
const GitGraph = ({ meetingName, issues, onIssueClick, onBranchClick }: GitGraphProps) => {
    const [isMinutesExpanded, setIsMinutesExpanded] = useState(false);

    // For now, we'll use empty commits - they should be loaded when branch is expanded
    const branchCommits = new Map<number, CommitChat[]>();

    return (
        <div className="font-mono text-sm p-6 overflow-auto">
            {/* Meeting Start */}
            <div className="flex items-center gap-3 pb-4">
                <div className="w-4 h-4 rounded-full bg-[#a371f7] border-2 border-[#0d1117] shadow-lg shadow-[#a371f7]/30"></div>
                <Flag size={16} className="text-[#a371f7]" />
                <span className="text-[#a371f7] font-bold">(Start)</span>
                <span className="text-white font-bold">[Repository]</span>
                <span className="text-[#c9d1d9]">{meetingName}</span>
            </div>

            {/* Vertical line */}
            <div className="text-[#30363d] font-mono ml-1">
                │
            </div>

            {/* Issues */}
            {issues.map((issue) => (
                <IssueNode
                    key={issue.id}
                    issue={issue}
                    branchCommits={branchCommits}
                    onIssueClick={onIssueClick}
                    onBranchClick={onBranchClick}
                />
            ))}

            {/* Meeting End */}
            <div className="flex items-center gap-3 py-4">
                <div className="w-4 h-4 rounded-full bg-[#f85149] border-2 border-[#0d1117] shadow-lg shadow-[#f85149]/30"></div>
                <Flag size={16} className="text-[#f85149]" />
                <span className="text-[#f85149] font-bold">(End Meeting)</span>
                <span className="text-[#8b949e]">회의 종료</span>
            </div>

            {/* Vertical line */}
            <div className="text-[#30363d] font-mono ml-1">
                │
            </div>

            {/* Meeting Minutes */}
            <div className="py-4">
                <div className="flex items-center gap-3">
                    <div className="w-4 h-4 rounded-full bg-[#1f6feb] border-2 border-[#0d1117] shadow-lg shadow-[#1f6feb]/30"></div>
                    <button
                        onClick={() => setIsMinutesExpanded(!isMinutesExpanded)}
                        className="text-[#8b949e] hover:text-white transition-colors"
                    >
                        {isMinutesExpanded ? <ChevronDown size={14} /> : <ChevronRight size={14} />}
                    </button>
                    <FileText size={16} className="text-[#1f6feb]" />
                    <span className="text-[#1f6feb] font-bold">(Meeting Minutes)</span>
                    <span className="text-[#c9d1d9]">[최종 회의록] {meetingName}</span>
                    <span className="text-xs text-[#8b949e]">
                        [{isMinutesExpanded ? '-' : '+'}]
                    </span>
                </div>

                {isMinutesExpanded && (
                    <div className="ml-8 mt-3 p-4 bg-[#161b22] border border-[#30363d] rounded-lg">
                        <h4 className="text-sm font-bold text-white mb-3">회의 결과 요약</h4>
                        <ul className="space-y-2 text-sm text-[#c9d1d9]">
                            {issues.filter(i => i.status === 'CLOSED').map((issue, idx) => {
                                const acceptedBranch = issue.branches.find(b => b.status === 'ACCEPTED');
                                return (
                                    <li key={issue.id} className="flex items-start gap-2">
                                        <span className="text-[#8b949e]">{idx + 1}.</span>
                                        <span className="text-[#58a6ff]">#{issue.id} {issue.name}:</span>
                                        <span className="text-[#3fb950]">
                                            {acceptedBranch ? acceptedBranch.name : '결정됨'}
                                        </span>
                                    </li>
                                );
                            })}
                            {issues.filter(i => i.status !== 'CLOSED').length > 0 && (
                                <li className="text-[#d29922] pt-2 border-t border-[#30363d]">
                                    진행 중인 이슈: {issues.filter(i => i.status !== 'CLOSED').length}건
                                </li>
                            )}
                        </ul>
                    </div>
                )}
            </div>
        </div>
    );
};

export default GitGraph;
