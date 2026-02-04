import { X, Info, MessageSquare, HelpCircle, CheckSquare, FileText, GitBranch } from 'lucide-react';
import ReactMarkdown from 'react-markdown';
import remarkGfm from 'remark-gfm';
import type { CommitChat, ChatType, IssueDetailResponse, BranchDetailResponse } from '../../api/history';

interface DetailPanelProps {
    type: 'issue' | 'branch';
    id: number;
    name: string;
    data: IssueDetailResponse | BranchDetailResponse | null;
    isLoading: boolean;
    onClose: () => void;
}

const getChatTypeStyle = (chatType: ChatType) => {
    switch (chatType) {
        case 'INFO':
            return {
                bg: 'bg-[#1f6feb]/20',
                border: 'border-[#58a6ff]',
                text: 'text-[#58a6ff]',
                icon: <Info size={12} />,
            };
        case 'OPINION':
            return {
                bg: 'bg-[#238636]/20',
                border: 'border-[#3fb950]',
                text: 'text-[#3fb950]',
                icon: <MessageSquare size={12} />,
            };
        case 'QUESTION':
            return {
                bg: 'bg-[#d29922]/20',
                border: 'border-[#d29922]',
                text: 'text-[#d29922]',
                icon: <HelpCircle size={12} />,
            };
        case 'ANSWER':
            return {
                bg: 'bg-[#a371f7]/20',
                border: 'border-[#a371f7]',
                text: 'text-[#a371f7]',
                icon: <MessageSquare size={12} />,
            };
        case 'TODO':
            return {
                bg: 'bg-[#bd561d]/20',
                border: 'border-[#f78166]',
                text: 'text-[#f78166]',
                icon: <CheckSquare size={12} />,
            };
        case 'SYSTEM':
            return {
                bg: 'bg-[#30363d]/20',
                border: 'border-[#8b949e]',
                text: 'text-[#8b949e]',
                icon: null,
            };
        default:
            return {
                bg: 'bg-[#30363d]/20',
                border: 'border-[#30363d]',
                text: 'text-[#8b949e]',
                icon: null,
            };
    }
};

const markdownComponents = {
    h1: ({ ...props }) => <h1 className="text-xl font-bold text-white border-b border-[#30363d] pb-2 mb-3 mt-4" {...props} />,
    h2: ({ ...props }) => <h2 className="text-lg font-bold text-white border-b border-[#30363d] pb-2 mb-2 mt-3" {...props} />,
    h3: ({ ...props }) => <h3 className="text-base font-bold text-[#c9d1d9] mb-2 mt-3" {...props} />,
    p: ({ ...props }) => <p className="text-[#c9d1d9] leading-relaxed mb-2 text-sm" {...props} />,
    ul: ({ ...props }) => <ul className="list-disc list-outside pl-5 mb-2 space-y-1 text-[#c9d1d9] text-sm" {...props} />,
    ol: ({ ...props }) => <ol className="list-decimal list-outside pl-5 mb-2 space-y-1 text-[#c9d1d9] text-sm" {...props} />,
    li: ({ ...props }) => <li className="leading-relaxed" {...props} />,
    blockquote: ({ ...props }) => <blockquote className="border-l-4 border-[#30363d] pl-3 py-1 text-[#8b949e] italic mb-3 text-sm" {...props} />,
    a: ({ ...props }) => <a className="text-[#58a6ff] hover:underline cursor-pointer" {...props} />,
    code: ({ inline, children, ...props }: { inline?: boolean; children?: React.ReactNode }) => {
        return inline ? (
            <code className="bg-[rgba(110,118,129,0.4)] text-[85%] rounded px-1.5 py-0.5 font-mono text-[#c9d1d9]" {...props}>{children}</code>
        ) : (
            <div className="bg-[#0d1117] rounded-md p-3 mb-3 overflow-x-auto border border-[#30363d]">
                <code className="font-mono text-xs text-[#c9d1d9] block" {...props}>{children}</code>
            </div>
        );
    },
};

const ChatItem = ({ chat }: { chat: CommitChat }) => {
    const style = getChatTypeStyle(chat.chatType);

    return (
        <div className={`rounded-lg border ${style.border} bg-[#0d1117]/80 overflow-hidden`}>
            <div className={`flex items-center gap-2 px-3 py-1.5 text-[10px] font-bold ${style.bg} ${style.text} border-b ${style.border}`}>
                {style.icon}
                <span>{chat.chatType}</span>
                <span className="ml-auto font-normal opacity-70">{chat.userName}</span>
            </div>
            <div className="px-3 py-2 text-sm text-[#c9d1d9]">
                {chat.content}
            </div>
            <div className="px-3 py-1 text-[10px] text-[#8b949e] border-t border-[#30363d]/50">
                {new Date(chat.sendAt).toLocaleString()}
            </div>
        </div>
    );
};

const DetailPanel = ({ type, id, name, data, isLoading, onClose }: DetailPanelProps) => {
    const isIssue = type === 'issue';
    const issueData = isIssue ? (data as IssueDetailResponse) : null;
    const branchData = !isIssue ? (data as BranchDetailResponse) : null;
    const commitChats = isIssue ? issueData?.commitChats : branchData?.commitChats;

    return (
        <aside className="w-[400px] shrink-0 bg-[#161b22]/95 backdrop-blur-xl border-l border-[#30363d]/50 flex flex-col z-20 shadow-[-10px_0_30px_rgba(0,0,0,0.3)]">
            {/* Header */}
            <div className="h-16 border-b border-[#30363d]/50 flex items-center px-4 justify-between bg-[#161b22]/80">
                <div className="flex items-center gap-3 min-w-0">
                    <div className={`w-8 h-8 rounded-lg flex items-center justify-center ${isIssue ? 'bg-[#1f6feb]/20' : 'bg-[#d29922]/20'}`}>
                        {isIssue ? (
                            <FileText size={16} className="text-[#58a6ff]" />
                        ) : (
                            <GitBranch size={16} className="text-[#d29922]" />
                        )}
                    </div>
                    <div className="min-w-0">
                        <div className="text-xs text-[#8b949e] font-medium uppercase">
                            {isIssue ? 'Issue' : 'Branch'} #{id}
                        </div>
                        <div className="text-sm font-bold text-white truncate">
                            {name}
                        </div>
                    </div>
                </div>
                <button
                    onClick={onClose}
                    className="p-2 rounded-md text-[#8b949e] hover:text-white hover:bg-[#30363d] transition-colors"
                >
                    <X size={18} />
                </button>
            </div>

            {/* Content */}
            <div className="flex-1 overflow-y-auto">
                {isLoading ? (
                    <div className="flex items-center justify-center h-full">
                        <div className="flex flex-col items-center gap-3">
                            <div className="animate-spin rounded-full h-6 w-6 border-b-2 border-[#58a6ff]"></div>
                            <p className="text-sm text-[#8b949e]">Loading...</p>
                        </div>
                    </div>
                ) : (
                    <div className="p-4 space-y-6">
                        {/* Decision Record (Issue only) */}
                        {isIssue && issueData?.decisionRecord && (
                            <section>
                                <h3 className="text-xs font-bold text-[#8b949e] uppercase tracking-wider mb-3 flex items-center gap-2">
                                    <FileText size={14} className="text-[#a371f7]" />
                                    Decision Record
                                </h3>
                                <div className="bg-[#0d1117] border border-[#30363d] rounded-lg p-4">
                                    <ReactMarkdown
                                        remarkPlugins={[remarkGfm]}
                                        components={markdownComponents}
                                    >
                                        {issueData.decisionRecord}
                                    </ReactMarkdown>
                                </div>
                            </section>
                        )}

                        {/* Commit Chats */}
                        <section>
                            <h3 className="text-xs font-bold text-[#8b949e] uppercase tracking-wider mb-3 flex items-center gap-2">
                                <MessageSquare size={14} className="text-[#58a6ff]" />
                                Commit Chats
                                {commitChats && commitChats.length > 0 && (
                                    <span className="bg-[#30363d] text-[#8b949e] text-[10px] px-1.5 py-0.5 rounded-full">
                                        {commitChats.length}
                                    </span>
                                )}
                            </h3>
                            {commitChats && commitChats.length > 0 ? (
                                <div className="space-y-3">
                                    {commitChats.map((chat) => (
                                        <ChatItem key={chat.id} chat={chat} />
                                    ))}
                                </div>
                            ) : (
                                <div className="text-center py-8 text-[#8b949e] text-sm">
                                    No commit chats found.
                                </div>
                            )}
                        </section>
                    </div>
                )}
            </div>
        </aside>
    );
};

export default DetailPanel;
