import { useState, useEffect, useMemo } from 'react';
import { X, FileText, ChevronDown, AlertCircle } from 'lucide-react';
import type { MeetingMemberResponse } from '../../api/meeting';
import type { IssueCreateRequest, IssueListResponse, SubIssueCreateRequest } from '../../api/issue';
import { getIssues } from '../../api/issue';
import { useAuth } from '../../contexts/AuthContext';

interface CreateIssueModalProps {
    isOpen: boolean;
    onClose: () => void;
    onCreate: (data: IssueCreateRequest) => Promise<void>;
    onCreateSubIssue: (parentId: number, data: SubIssueCreateRequest) => Promise<void>;
    isLoading: boolean;
    members: MeetingMemberResponse[];
    meetingId: number;
}

export const CreateIssueModal = ({
    isOpen,
    onClose,
    onCreate,
    onCreateSubIssue,
    isLoading,
    members,
    meetingId
}: CreateIssueModalProps) => {
    const { user } = useAuth();
    const currentUserId = user?.id ?? null;

    const [name, setName] = useState('');
    const [detail, setDetail] = useState('');
    const [maintainerId, setMaintainerId] = useState<number | null>(currentUserId);
    const [parentId, setParentId] = useState<number | null>(null);
    const [issues, setIssues] = useState<IssueListResponse[]>([]);
    const [_loadingIssues, setLoadingIssues] = useState(false);

    // 모달이 열릴 때 결정권자를 현재 사용자로 초기화
    useEffect(() => {
        if (isOpen) {
            setMaintainerId(currentUserId);
        }
    }, [isOpen, currentUserId]);

    useEffect(() => {
        if (isOpen && meetingId) {
            fetchIssues();
        }
    }, [isOpen, meetingId]);

    const fetchIssues = async () => {
        try {
            setLoadingIssues(true);
            const data = await getIssues(meetingId);
            setIssues(data);
        } catch (error) {
            console.error(error);
        } finally {
            setLoadingIssues(false);
        }
    };

    // Flatten issue tree to show all issues (including sub-issues) in dropdown
    const flattenedIssues = useMemo(() => {
        const result: { id: number; name: string; depth: number }[] = [];

        const flatten = (issueList: IssueListResponse[], depth: number) => {
            for (const issue of issueList) {
                // 종료된 안건은 상위 안건으로 선택 불가
                if (issue.status === 'CLOSED') continue;
                result.push({ id: issue.id, name: issue.name, depth });
                if (issue.subIssues && issue.subIssues.length > 0) {
                    flatten(issue.subIssues, depth + 1);
                }
            }
        };

        flatten(issues, 0);
        return result;
    }, [issues]);

    // depth 제한: 최상위(depth 0) ~ 최대 depth 4까지 허용 → 하위 생성 시 depth 5까지
    const MAX_DEPTH = 5;

    // 선택된 상위 안건의 하위 이슈 개수 계산
    const MAX_SUB_ISSUES = 5;

    const getSubIssueCount = (issueList: IssueListResponse[], targetId: number): number => {
        for (const issue of issueList) {
            if (issue.id === targetId) return issue.subIssues?.length ?? 0;
            if (issue.subIssues && issue.subIssues.length > 0) {
                const found = getSubIssueCount(issue.subIssues, targetId);
                if (found >= 0) return found;
            }
        }
        return -1;
    };

    const selectedParentSubIssueCount = parentId ? getSubIssueCount(issues, parentId) : 0;
    const isSubIssueLimitReached = parentId !== null && selectedParentSubIssueCount >= MAX_SUB_ISSUES;

    const selectedParentDepth = parentId ? (flattenedIssues.find(i => i.id === parentId)?.depth ?? 0) : -1;
    const isDepthLimitReached = parentId !== null && selectedParentDepth + 1 >= MAX_DEPTH;

    const handleSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        if (!name.trim() || !detail.trim()) return;
        if (isSubIssueLimitReached || isDepthLimitReached) return;

        if (parentId) {
            // 하위 안건 생성 (전용 엔드포인트 사용)
            await onCreateSubIssue(parentId, {
                name: name.trim(),
                detail: detail.trim()
            });
        } else {
            // 일반 안건 생성
            await onCreate({
                name: name.trim(),
                detail: detail.trim(),
                maintainerId: maintainerId
            });
        }

        // Reset form
        setName('');
        setDetail('');
        setMaintainerId(currentUserId);
        setParentId(null);
    };

    const handleClose = () => {
        setName('');
        setDetail('');
        setMaintainerId(currentUserId);
        setParentId(null);
        onClose();
    };

    if (!isOpen) return null;

    return (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4">
            {/* Backdrop */}
            <div
                className="absolute inset-0 bg-black/60 backdrop-blur-sm transition-opacity"
                onClick={handleClose}
            />

            {/* Modal Content */}
            <div className="relative w-full max-w-md bg-[#161b22] border border-[#30363d] rounded-2xl shadow-[0_0_50px_rgba(0,0,0,0.5)] overflow-hidden animate-fade-in-up">

                {/* Header */}
                <div className="px-6 py-4 border-b border-[#30363d] flex items-center justify-between bg-[#0d1117]/50">
                    <h3 className="text-lg font-bold text-white flex items-center gap-2">
                        <div className="p-1.5 rounded-lg bg-[#1f6feb]/20 text-[#58a6ff]">
                            <FileText size={18} />
                        </div>
                        새 안건 만들기
                    </h3>
                    <button
                        onClick={handleClose}
                        className="p-1 text-[#8b949e] hover:text-[#f78166] hover:bg-[#30363d]/50 rounded-md transition-colors"
                    >
                        <X size={18} />
                    </button>
                </div>

                {/* Body */}
                <form onSubmit={handleSubmit} className="p-6 space-y-6">
                    {/* Name Input */}
                    <div className="space-y-2">
                        <label className="text-sm font-bold text-[#c9d1d9] flex justify-between">
                            안건 이름
                            <span className={`text-xs ${name.length > 200 ? 'text-[#f78166]' : 'text-[#8b949e]'}`}>
                                {name.length}/200
                            </span>
                        </label>
                        <input
                            type="text"
                            value={name}
                            onChange={(e) => setName(e.target.value)}
                            maxLength={200}
                            placeholder="안건을 간단히 설명해 주세요"
                            className="w-full bg-[#0d1117] border border-[#30363d] rounded-lg px-3 py-2 text-[#c9d1d9] placeholder-[#8b949e] focus:outline-none focus:border-[#58a6ff] transition-colors"
                            autoFocus
                            required
                        />
                    </div>

                    {/* Detail Input */}
                    <div className="space-y-2">
                        <label className="text-sm font-bold text-[#c9d1d9] flex justify-between">
                            상세 내용
                            <span className={`text-xs ${detail.length > 200 ? 'text-[#f78166]' : 'text-[#8b949e]'}`}>
                                {detail.length}/200
                            </span>
                        </label>
                        <textarea
                            value={detail}
                            onChange={(e) => setDetail(e.target.value)}
                            maxLength={200}
                            placeholder="추가 설명을 입력하세요..."
                            rows={3}
                            className="w-full bg-[#0d1117] border border-[#30363d] rounded-lg px-3 py-2 text-[#c9d1d9] placeholder-[#8b949e] focus:outline-none focus:border-[#58a6ff] transition-colors resize-none"
                            required
                        />
                    </div>

                    <div className="grid grid-cols-2 gap-4">
                        {/* Parent Issue Select */}
                        <div className="space-y-2">
                            <label className="text-sm font-bold text-[#c9d1d9]">
                                상위 안건 <span className="text-[#8b949e] font-normal text-xs">(선택)</span>
                            </label>
                            <div className="relative">
                                <select
                                    value={parentId ?? ''}
                                    onChange={(e) => setParentId(e.target.value ? Number(e.target.value) : null)}
                                    className="w-full bg-[#0d1117] border border-[#30363d] rounded-lg px-3 py-2 text-[#c9d1d9] focus:outline-none focus:border-[#58a6ff] transition-colors appearance-none"
                                >
                                    <option value="">없음 (최상위)</option>
                                    {flattenedIssues.map((issue) => (
                                        <option key={issue.id} value={issue.id}>
                                            {'\u00A0\u00A0'.repeat(issue.depth)}{issue.depth > 0 ? '└ ' : ''}{issue.name}
                                        </option>
                                    ))}
                                </select>
                                <ChevronDown size={14} className="absolute right-3 top-3 text-[#8b949e] pointer-events-none" />
                            </div>
                            {isSubIssueLimitReached && (
                                <p className="text-xs text-[#f78166] flex items-center gap-1">
                                    <AlertCircle size={12} /> 하위 안건은 최대 {MAX_SUB_ISSUES}개까지 생성할 수 있습니다.
                                </p>
                            )}
                            {!isSubIssueLimitReached && isDepthLimitReached && (
                                <p className="text-xs text-[#f78166] flex items-center gap-1">
                                    <AlertCircle size={12} /> 안건 깊이는 최대 {MAX_DEPTH}단계까지 가능합니다.
                                </p>
                            )}
                        </div>

                        {/* Maintainer Select */}
                        <div className="space-y-2">
                            <label className="text-sm font-bold text-[#c9d1d9]">
                                결정권자
                            </label>
                            <div className="relative">
                                <select
                                    value={maintainerId ?? ''}
                                    onChange={(e) => setMaintainerId(e.target.value ? Number(e.target.value) : null)}
                                    className="w-full bg-[#0d1117] border border-[#30363d] rounded-lg px-3 py-2 text-[#c9d1d9] focus:outline-none focus:border-[#58a6ff] transition-colors appearance-none"
                                >
                                    {/* 생성자(나)를 최상단에 배치 */}
                                    {members.filter(m => m.userId === currentUserId).map((member) => (
                                        <option key={member.userId} value={member.userId}>
                                            {member.displayName} (나)
                                        </option>
                                    ))}
                                    {members.filter(m => m.userId !== currentUserId).map((member) => (
                                        <option key={member.userId} value={member.userId}>
                                            {member.displayName}
                                        </option>
                                    ))}
                                </select>
                                <ChevronDown size={14} className="absolute right-3 top-3 text-[#8b949e] pointer-events-none" />
                            </div>
                        </div>
                    </div>

                    {/* Actions */}
                    <div className="flex justify-end gap-3 pt-4 border-t border-[#30363d]/50">
                        <button
                            type="button"
                            onClick={handleClose}
                            className="px-4 py-2 text-sm font-medium text-[#c9d1d9] bg-[#21262d] border border-[#30363d] rounded-lg hover:bg-[#30363d] transition-colors"
                        >
                            취소
                        </button>
                        <button
                            type="submit"
                            disabled={isLoading || !name.trim() || !detail.trim() || isSubIssueLimitReached || isDepthLimitReached}
                            className="px-4 py-2 text-sm font-bold text-white bg-[#238636] border border-[#238636]/50 rounded-lg hover:bg-[#2ea043] transition-colors disabled:opacity-50 disabled:cursor-not-allowed flex items-center gap-2"
                        >
                            {isLoading ? '생성 중...' : '안건 만들기'}
                        </button>
                    </div>
                </form>
            </div>
        </div>
    );
};
