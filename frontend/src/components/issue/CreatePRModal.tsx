
import { useState, useEffect } from 'react';
import { X, GitPullRequest, Plus, Trash2, GitCommit, CheckSquare, Info, MessageSquare, HelpCircle } from 'lucide-react';
import { getChatHistory } from '../../api/chat';
import { createProposal } from '../../api/issue';
import type { IssueDetailResponse, BranchResponse } from '../../api';
import type { ChatMessageDto } from '../../api/chat';
import type { CommitType } from '../../types';

interface CreatePRModalProps {
    isOpen: boolean;
    onClose: () => void;
    issueDetail: IssueDetailResponse;
    selectedBranchIds: number[];
    branches: BranchResponse[];
    onSuccess: (response: any) => void;
}

interface BranchCommits {
    branchId: number;
    commits: ChatMessageDto[];
}

export const CreatePRModal = ({
    isOpen,
    onClose,
    issueDetail,
    selectedBranchIds,
    branches,
    onSuccess
}: CreatePRModalProps) => {
    const [prReasons, setPrReasons] = useState<string[]>(['']);
    const [branchCommits, setBranchCommits] = useState<BranchCommits[]>([]);
    const [isLoadingCommits, setIsLoadingCommits] = useState(false);
    const [isSubmitting, setIsSubmitting] = useState(false);

    // Fetch commits for selected branches when modal opens
    useEffect(() => {
        if (isOpen && selectedBranchIds.length > 0) {
            const fetchCommits = async () => {
                setIsLoadingCommits(true);
                try {
                    const promises = selectedBranchIds.map(async (id) => {
                        // Fetch latest 50 messages from each branch to find commits
                        // Ideally backend should provide a way to just get commits, but for now we filter chat history
                        const history = await getChatHistory('BRANCH', id, 0, 50);
                        // Filter for commits (non-NONE type)
                        const commits = history.filter(msg =>
                            msg.chatType && (msg.chatType as string) !== 'NONE' && (msg.chatType as string) !== 'SYSTEM'
                        );
                        return { branchId: id, commits };
                    });

                    const results = await Promise.all(promises);
                    setBranchCommits(results);
                } catch (error) {
                    console.error("Failed to fetch branch commits", error);
                } finally {
                    setIsLoadingCommits(false);
                }
            };
            fetchCommits();
        }
    }, [isOpen, selectedBranchIds]);

    const handleReasonChange = (index: number, value: string) => {
        const newReasons = [...prReasons];
        newReasons[index] = value;
        setPrReasons(newReasons);
    };

    const addReasonField = () => {
        setPrReasons([...prReasons, '']);
    };

    const removeReasonField = (index: number) => {
        const newReasons = prReasons.filter((_, i) => i !== index);
        setPrReasons(newReasons.length ? newReasons : ['']);
    };

    const handleSubmit = async () => {
        // Filter out empty reasons
        const validReasons = prReasons.filter(r => r.trim() !== '');

        if (validReasons.length === 0) {
            alert('최소 하나의 제안 의견을 입력해주세요.');
            return;
        }

        setIsSubmitting(true);
        try {
            await createProposal(issueDetail.id, {
                branches: selectedBranchIds,
                prReason: validReasons
            });
            onSuccess({ message: '결정 제안 생성됨' });
            onClose();
            // Reset form
            setPrReasons(['']);
        } catch (error) {
            console.error("Failed to create PR:", error);
            alert("결정 제안 생성에 실패했습니다.");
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
            <div className="bg-[#161b22] border border-[#30363d] w-full max-w-5xl h-[80vh] rounded-2xl shadow-2xl flex flex-col overflow-hidden animate-in zoom-in-95 duration-200">
                {/* Header */}
                <div className="px-6 py-4 border-b border-[#30363d] flex items-center justify-between bg-[#0d1117]">
                    <div className="flex items-center gap-3">
                        <div className="bg-[#238636] p-2 rounded-lg text-white">
                            <GitPullRequest size={20} />
                        </div>
                        <div>
                            <h2 className="text-lg font-bold text-white">결정 제안 만들기</h2>
                            <p className="text-xs text-[#8b949e]">{selectedBranchIds.length}개의 의견을 검토하고 메인 토론에 반영합니다</p>
                        </div>
                    </div>
                    <button onClick={onClose} className="p-2 text-[#8b949e] hover:text-white rounded-lg hover:bg-[#30363d] transition-colors">
                        <X size={20} />
                    </button>
                </div>

                {/* Body - 2 Columns */}
                <div className="flex-1 flex overflow-hidden">
                    {/* Left Column: Issue Info & Proposal */}
                    <div className="w-1/2 p-6 overflow-y-auto border-r border-[#30363d]">
                        <div className="space-y-6">
                            <div>
                                <label className="block text-xs font-bold text-[#8b949e] uppercase mb-2">대상 안건</label>
                                <div className="p-3 bg-[#0d1117] border border-[#30363d] rounded-lg text-[#c9d1d9] font-medium flex items-center gap-2">
                                    <span className="text-[#8b949e]">#{issueDetail.id}</span>
                                    {issueDetail.name}
                                </div>
                            </div>

                            <div>
                                <label className="block text-xs font-bold text-[#8b949e] uppercase mb-2">
                                    제안 근거 <span className="text-[#f78166]">*</span>
                                </label>
                                <div className="space-y-3">
                                    {prReasons.map((reason, index) => (
                                        <div key={index} className="flex gap-2 group">
                                            <div className="flex-1 relative">
                                                <input
                                                    type="text"
                                                    value={reason}
                                                    onChange={(e) => handleReasonChange(index, e.target.value)}
                                                    placeholder="제안 의견을 입력하세요 (예: QA 테스트 완료, 성능 개선됨)"
                                                    className="w-full bg-[#0d1117] border border-[#30363d] rounded-lg px-4 py-2.5 text-sm text-[#c9d1d9] focus:outline-none focus:border-[#58a6ff] focus:ring-1 focus:ring-[#58a6ff] transition-all"
                                                />
                                            </div>
                                            {prReasons.length > 1 && (
                                                <button
                                                    onClick={() => removeReasonField(index)}
                                                    className="p-2.5 text-[#f78166] hover:bg-[#da3633]/20 hover:text-[#ff7b72] rounded-lg opacity-0 group-hover:opacity-100 transition-all border border-transparent hover:border-[#da3633]/50"
                                                    title="의견 제거"
                                                >
                                                    <Trash2 size={18} />
                                                </button>
                                            )}
                                        </div>
                                    ))}
                                    <button
                                        onClick={addReasonField}
                                        className="w-full py-2.5 border border-dashed border-[#30363d] rounded-lg text-sm text-[#8b949e] hover:text-[#58a6ff] hover:border-[#58a6ff] hover:bg-[#1f6feb]/10 transition-all flex items-center justify-center gap-2"
                                    >
                                        <Plus size={16} /> 근거 추가
                                    </button>
                                </div>
                            </div>
                        </div>
                    </div>

                    {/* Right Column: Selected Branches & Commits */}
                    <div className="w-1/2 bg-[#0d1117]/50 flex flex-col overflow-hidden">
                        <div className="p-4 border-b border-[#30363d] bg-[#161b22]/80 backdrop-blur-sm sticky top-0 z-10">
                            <h3 className="text-sm font-bold text-[#c9d1d9] flex items-center gap-2">
                                <GitPullRequest size={16} className="text-[#a371f7]" />
                                선택한 의견
                                <span className="bg-[#30363d] text-[#8b949e] text-xs px-2 py-0.5 rounded-full">{selectedBranchIds.length}</span>
                            </h3>
                        </div>

                        <div className="flex-1 overflow-y-auto p-4 space-y-6">
                            {isLoadingCommits ? (
                                <div className="flex justify-center items-center h-40">
                                    <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-[#58a6ff]"></div>
                                </div>
                            ) : (
                                selectedBranchIds.map(branchId => {
                                    const branch = branches.find(b => b.id === branchId);
                                    const commits = branchCommits.find(bc => bc.branchId === branchId)?.commits || [];

                                    return (
                                        <div key={branchId} className="bg-[#161b22] border border-[#30363d] rounded-xl overflow-hidden">
                                            <div className="px-4 py-3 bg-[#21262d] border-b border-[#30363d] flex justify-between items-center">
                                                <div className="flex items-center gap-2">
                                                    <GitCommit size={16} className="text-[#8b949e]" />
                                                    <span className="font-bold text-sm text-[#c9d1d9]">{branch?.name || `의견 #${branchId}`}</span>
                                                </div>
                                                <span className="text-xs text-[#8b949e]">{commits.length} 핵심 발언</span>
                                            </div>

                                            <div className="divide-y divide-[#30363d]">
                                                {commits.length > 0 ? (
                                                    commits.map((commit, idx) => {
                                                        const style = getTagStyle(commit.chatType as CommitType || 'NONE');
                                                        return (
                                                            <div key={idx} className="p-3 hover:bg-[#0d1117] transition-colors flex gap-3 text-sm">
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
                                                    })
                                                ) : (
                                                    <div className="p-8 text-center text-sm text-[#8b949e] italic">
                                                        이 의견에 핵심 발언이 없습니다
                                                    </div>
                                                )}
                                            </div>
                                        </div>
                                    );
                                })
                            )}
                        </div>
                    </div>
                </div>

                {/* Footer */}
                <div className="px-6 py-4 border-t border-[#30363d] bg-[#161b22] flex justify-end gap-3">
                    <button
                        onClick={onClose}
                        className="px-4 py-2 rounded-lg text-sm font-medium text-[#c9d1d9] hover:text-white hover:bg-[#30363d] transition-colors"
                        disabled={isSubmitting}
                    >
                        취소
                    </button>
                    <button
                        onClick={handleSubmit}
                        disabled={isSubmitting}
                        className="px-6 py-2 rounded-lg text-sm font-bold text-white bg-[#238636] hover:bg-[#2ea043] shadow-lg shadow-green-900/20 active:scale-95 transition-all flex items-center gap-2 disabled:opacity-50 disabled:cursor-not-allowed"
                    >
                        {isSubmitting ? (
                            <>
                                <div className="animate-spin rounded-full h-4 w-4 border-b-2 border-white"></div>
                                생성 중...
                            </>
                        ) : (
                            <>
                                <GitPullRequest size={16} />
                                결정 제안 만들기
                            </>
                        )}
                    </button>
                </div>
            </div>
        </div>
    );
};
