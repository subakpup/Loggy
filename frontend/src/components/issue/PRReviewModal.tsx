
import { useState, useEffect } from 'react';
import { X, GitPullRequest, GitCommit, CheckCircle2, XCircle, FileText, Info, MessageSquare, HelpCircle, CheckSquare } from 'lucide-react';
import { getProposalDetail, reviewProposal, type ProposalDetailResponse, type BranchResponse } from '../../api';
import { getChatHistory, type ChatMessageDto } from '../../api/chat';
import { client } from '../../api/client';
import type { CommitType } from '../../types';
import type { ApiResponse } from '../../types/api';

interface PRReviewModalProps {
    isOpen: boolean;
    onClose: () => void;
    issueId: number;
    issueName: string;
    branches: BranchResponse[];
    onReviewed: (accepted: boolean) => void;
}

interface BranchCommits {
    branchId: number;
    commits: ChatMessageDto[];
}

interface ProposalListItem {
    id: number;
    status: string;
    createdAt: string;
}

export const PRReviewModal = ({
    isOpen,
    onClose,
    issueId,
    issueName,
    branches,
    onReviewed
}: PRReviewModalProps) => {
    const [proposalId, setProposalId] = useState<number | null>(null);
    const [proposalDetail, setProposalDetail] = useState<ProposalDetailResponse | null>(null);
    const [branchCommits, setBranchCommits] = useState<BranchCommits[]>([]);
    const [isLoading, setIsLoading] = useState(true);
    const [isSubmitting, setIsSubmitting] = useState(false);
    const [reviewComment, setReviewComment] = useState('');
    const [action, setAction] = useState<'ACCEPT' | 'REJECT' | null>(null);

    useEffect(() => {
        if (isOpen && issueId) {
            const fetchData = async () => {
                setIsLoading(true);
                try {
                    // 1. Fetch proposals by issueId and get the first one
                    const proposalsResponse = await client.get<ApiResponse<ProposalListItem[]>>(
                        `/issues/${issueId}/proposals`
                    ) as unknown as ApiResponse<ProposalListItem[]>;
                    const proposals = proposalsResponse.data;

                    if (!proposals || proposals.length === 0) {
                        console.error("No proposals found for this issue");
                        setIsLoading(false);
                        return;
                    }

                    const currentProposalId = proposals[0].id;
                    setProposalId(currentProposalId);

                    // 2. Fetch Proposal Detail
                    const detail = await getProposalDetail(currentProposalId);
                    setProposalDetail(detail);

                    // 2. Fetch Commits for involved branches
                    if (detail.branches && detail.branches.length > 0) {
                        const promises = detail.branches.map(async (id) => {
                            const history = await getChatHistory('BRANCH', id, 0, 50);
                            const commits = history.filter(msg =>
                                msg.chatType && (msg.chatType as string) !== 'NONE' && (msg.chatType as string) !== 'SYSTEM'
                            );
                            return { branchId: id, commits };
                        });
                        const results = await Promise.all(promises);
                        setBranchCommits(results);
                    }
                } catch (error) {
                    console.error("Failed to fetch PR details:", error);
                } finally {
                    setIsLoading(false);
                }
            };
            fetchData();
        }
    }, [isOpen, issueId]);

    const handleReview = async () => {
        if (!action || !proposalId) return;
        if (!reviewComment.trim()) {
            alert("리뷰 코멘트를 입력해주세요.");
            return;
        }

        setIsSubmitting(true);
        try {
            await reviewProposal(proposalId, {
                status: action === 'ACCEPT' ? 'ACCEPTED' : 'REJECTED',
                comment: reviewComment
            });
            onReviewed(action === 'ACCEPT');
            onClose();
        } catch (error) {
            console.error("Review failed:", error);
            alert("리뷰 처리에 실패했습니다.");
        } finally {
            setIsSubmitting(false);
        }
    };

    const getTagStyle = (type: CommitType) => {
        switch (type) {
            case 'INFO': return { bg: 'bg-[#1f6feb]/20', border: 'border-[#58a6ff]', text: 'text-[#58a6ff]', icon: <Info size={12} /> };
            case 'OPINION': return { bg: 'bg-[#238636]/20', border: 'border-[#3fb950]', text: 'text-[#3fb950]', icon: <MessageSquare size={12} /> };
            case 'QUESTION': return { bg: 'bg-[#d29922]/20', border: 'border-[#d29922]', text: 'text-[#d29922]', icon: <HelpCircle size={12} /> };
            case 'ANSWER': return { bg: 'bg-[#a371f7]/20', border: 'border-[#a371f7]', text: 'text-[#a371f7]', icon: <MessageSquare size={12} /> };
            case 'TODO': return { bg: 'bg-[#bd561d]/20', border: 'border-[#f78166]', text: 'text-[#f78166]', icon: <CheckSquare size={12} /> };
            default: return { bg: 'bg-gray-500/20', border: 'border-gray-500', text: 'text-gray-500', icon: <GitCommit size={12} /> };
        }
    };

    if (!isOpen) return null;

    return (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50 backdrop-blur-sm animate-in fade-in duration-200">
            <div className="bg-[#161b22] border border-[#30363d] w-full max-w-6xl h-[85vh] rounded-2xl shadow-2xl flex flex-col overflow-hidden animate-in zoom-in-95 duration-200">

                {/* Header */}
                <div className="px-6 py-4 border-b border-[#30363d] flex items-center justify-between bg-[#0d1117]">
                    <div className="flex items-center gap-3">
                        <div className="bg-[#a371f7] p-2 rounded-lg text-white">
                            <GitPullRequest size={20} />
                        </div>
                        <div>
                            <h2 className="text-lg font-bold text-white">결정 제안 검토 {proposalId ? `#${proposalId}` : ''}</h2>
                            <p className="text-xs text-[#8b949e]">제안 내용을 검토하고 의사결정하세요</p>
                        </div>
                    </div>
                    <button onClick={onClose} className="p-2 text-[#8b949e] hover:text-white rounded-lg hover:bg-[#30363d] transition-colors">
                        <X size={20} />
                    </button>
                </div>

                {isLoading ? (
                    <div className="flex-1 flex items-center justify-center">
                        <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-[#58a6ff]"></div>
                    </div>
                ) : (
                    <div className="flex-1 flex overflow-hidden">
                        {/* Left: Content Review (50%) */}
                        <div className="w-1/2 flex flex-col border-r border-[#30363d] overflow-hidden">
                            <div className="flex-1 overflow-y-auto p-6 space-y-8">

                                {/* 0. Target Issue */}
                                <section>
                                    <h3 className="text-sm font-bold text-[#c9d1d9] flex items-center gap-2 mb-3">
                                        대상 안건
                                    </h3>
                                    <div className="p-3 bg-[#0d1117] border border-[#30363d] rounded-lg text-[#c9d1d9] font-medium flex items-center gap-2">
                                        <span className="text-[#8b949e]">#{issueId}</span>
                                        {issueName}
                                    </div>
                                </section>

                                {/* 1. Reasons */}
                                <section>
                                    <h3 className="text-sm font-bold text-[#c9d1d9] flex items-center gap-2 mb-3">
                                        <FileText size={16} className="text-[#f78166]" /> 제안근거
                                    </h3>
                                    {proposalDetail?.prReason && proposalDetail.prReason.length > 0 ? (
                                        <ul className="space-y-2">
                                            {proposalDetail.prReason.map((reason, idx) => (
                                                <li key={idx} className="bg-[#0d1117] border border-[#30363d] rounded-lg p-3 text-sm text-[#c9d1d9] flex items-start gap-3">
                                                    <span className="bg-[#30363d] text-[#8b949e] w-5 h-5 rounded-full flex items-center justify-center text-xs font-bold shrink-0 mt-0.5">{idx + 1}</span>
                                                    {reason}
                                                </li>
                                            ))}
                                        </ul>
                                    ) : (
                                        <p className="text-sm text-[#8b949e] italic">제안 이유가 없습니다.</p>
                                    )}
                                </section>

                                {/* 2. Commits */}
                                <section>
                                    <h3 className="text-sm font-bold text-[#c9d1d9] flex items-center gap-2 mb-3">
                                        <GitCommit size={16} className="text-[#3fb950]" /> 핵심 발언 기록
                                    </h3>
                                    <div className="space-y-4">
                                        {proposalDetail?.branches.map(branchId => {
                                            const branch = branches.find(b => b.id === branchId);
                                            const commits = branchCommits.find(bc => bc.branchId === branchId)?.commits || [];

                                            return (
                                                <div key={branchId} className="bg-[#0d1117] border border-[#30363d] rounded-xl overflow-hidden">
                                                    <div className="px-4 py-2 bg-[#21262d] border-b border-[#30363d] flex justify-between items-center">
                                                        <span className="font-bold text-sm text-[#c9d1d9]">{branch?.name || `의견 #${branchId}`}</span>
                                                        <span className="text-xs text-[#8b949e]">핵심 발언 {commits.length}개</span>
                                                    </div>
                                                    <div className="divide-y divide-[#30363d]">
                                                        {commits.map((commit, idx) => {
                                                            const style = getTagStyle(commit.chatType as CommitType || 'NONE');
                                                            return (
                                                                <div key={idx} className="p-3 hover:bg-[#161b22] transition-colors flex gap-3 text-sm">
                                                                    <div className={`mt-0.5 w-max px-2 py-0.5 rounded text-[10px] font-bold border flex items-center gap-1 h-fit ${style.bg} ${style.border} ${style.text}`}>
                                                                        {style.icon} {commit.chatType === 'INFO' ? '정보' : commit.chatType === 'OPINION' ? '입장' : commit.chatType === 'QUESTION' ? '질문' : commit.chatType === 'ANSWER' ? '답변' : commit.chatType === 'TODO' ? '할 일' : commit.chatType}
                                                                    </div>
                                                                    <div className="flex-1 min-w-0">
                                                                        <div className="text-[#c9d1d9] break-words leading-relaxed">{commit.content}</div>
                                                                        <div className="text-xs text-[#8b949e] mt-1 flex items-center gap-2">
                                                                            <span className="font-medium text-[#c9d1d9]">{commit.userName || `사용자 ${commit.userId}`}</span>
                                                                            <span>•</span>
                                                                            <span>{commit.sendAt ? new Date(commit.sendAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }) : '방금'}</span>
                                                                        </div>
                                                                    </div>
                                                                </div>
                                                            );
                                                        })}
                                                    </div>
                                                </div>
                                            );
                                        })}
                                    </div>
                                </section>
                            </div>
                        </div>

                        {/* Right: Decision Panel (50%) */}
                        <div className="w-1/2 bg-[#161b22] flex flex-col p-6">
                            <h3 className="text-lg font-bold text-white mb-6">의사결정</h3>

                            <div className="flex-1 space-y-4">
                                <div>
                                    <label className="block text-xs font-bold text-[#8b949e] uppercase mb-2">검토 코멘트</label>
                                    <textarea
                                        value={reviewComment}
                                        onChange={(e) => setReviewComment(e.target.value)}
                                        placeholder="검토 코멘트를 입력하세요... (예: 승인 - 작업이 충분함 / 반려 - 사유 기재)"
                                        className="w-full h-40 bg-[#0d1117] border border-[#30363d] rounded-lg p-4 text-sm text-[#c9d1d9] focus:outline-none focus:border-[#58a6ff] focus:ring-1 focus:ring-[#58a6ff] resize-none"
                                    />
                                </div>

                                <div className="grid grid-cols-2 gap-4 mt-6">
                                    <button
                                        onClick={() => setAction('REJECT')}
                                        className={`p-4 rounded-xl border-2 flex flex-col items-center gap-2 transition-all ${action === 'REJECT' ? 'bg-[#da3633]/20 border-[#da3633] text-[#ff7b72]' : 'border-[#30363d] hover:border-[#da3633] text-[#8b949e] hover:text-[#ff7b72]'}`}
                                    >
                                        <XCircle size={24} />
                                        <span className="font-bold">반려</span>
                                    </button>
                                    <button
                                        onClick={() => setAction('ACCEPT')}
                                        className={`p-4 rounded-xl border-2 flex flex-col items-center gap-2 transition-all ${action === 'ACCEPT' ? 'bg-[#238636]/20 border-[#238636] text-[#3fb950]' : 'border-[#30363d] hover:border-[#238636] text-[#8b949e] hover:text-[#3fb950]'}`}
                                    >
                                        <CheckCircle2 size={24} />
                                        <span className="font-bold">승인</span>
                                    </button>
                                </div>
                            </div>

                            <button
                                onClick={handleReview}
                                disabled={!action || isSubmitting}
                                className={`mt-auto w-full py-3 rounded-lg font-bold text-white transition-all shadow-lg flex items-center justify-center gap-2
                                    ${!action ? 'bg-[#30363d] opacity-50 cursor-not-allowed' :
                                        action === 'ACCEPT' ? 'bg-[#238636] hover:bg-[#2ea043] shadow-green-900/20' :
                                            'bg-[#da3633] hover:bg-[#f85149] shadow-red-900/20'}`}
                            >
                                {isSubmitting ? (
                                    <div className="animate-spin rounded-full h-4 w-4 border-b-2 border-white"></div>
                                ) : (
                                    <>
                                        {action === 'ACCEPT' ? '결정 제안 확정' : action === 'REJECT' ? '결정 제안 닫기' : '결정선택'}
                                    </>
                                )}
                            </button>
                        </div>
                    </div>
                )}
            </div>
        </div>
    );
};
