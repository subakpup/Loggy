import { memo } from 'react';
import { Handle, Position, type NodeProps } from '@xyflow/react';
import { ChevronRight, ChevronDown, CircleDot } from 'lucide-react';
import type { IssueStatus } from '../../../api/history';

export interface IssueNodeData {
    label: string;
    issueId: number;
    status: IssueStatus;
    isExpanded: boolean;
    hasChildren: boolean;
    hasBranches: boolean;
    onToggle: (issueId: number) => void;
    onClick: (issueId: number) => void;
}

const getStatusStyle = (status: IssueStatus) => {
    switch (status) {
        case 'OPEN':
            return {
                border: 'border-[#3fb950]',
                bg: 'bg-[#238636]/20',
                text: 'text-[#3fb950]',
                shadow: 'shadow-[#3fb950]/20',
            };
        case 'IN_REVIEW':
            return {
                border: 'border-[#d29922]',
                bg: 'bg-[#d29922]/20',
                text: 'text-[#d29922]',
                shadow: 'shadow-[#d29922]/20',
            };
        case 'CLOSED':
            return {
                border: 'border-[#8b949e]',
                bg: 'bg-[#30363d]/20',
                text: 'text-[#8b949e]',
                shadow: 'shadow-[#8b949e]/10',
            };
        case 'REOPENED':
            return {
                border: 'border-[#58a6ff]',
                bg: 'bg-[#1f6feb]/20',
                text: 'text-[#58a6ff]',
                shadow: 'shadow-[#58a6ff]/20',
            };
        default:
            return {
                border: 'border-[#30363d]',
                bg: 'bg-[#161b22]',
                text: 'text-[#8b949e]',
                shadow: '',
            };
    }
};

const IssueNode = ({ data }: NodeProps) => {
    const nodeData = data as unknown as IssueNodeData;
    const style = getStatusStyle(nodeData.status);

    const handleToggle = (e: React.MouseEvent) => {
        e.stopPropagation();
        if (nodeData.hasChildren) {
            nodeData.onToggle(nodeData.issueId);
        }
    };

    const handleClick = () => {
        nodeData.onClick(nodeData.issueId);
    };

    return (
        <div
            className={`bg-[#161b22] border-2 ${style.border} rounded-xl px-4 py-3 min-w-[200px] shadow-lg ${style.shadow} cursor-pointer hover:brightness-110 transition-all`}
            onClick={handleClick}
        >
            <Handle
                type="target"
                position={Position.Top}
                className={`!w-3 !h-3 ${style.bg} !border-2 !border-[#161b22]`}
                style={{ background: style.border.replace('border-', '') }}
            />

            <div className="flex items-center gap-2">
                {nodeData.hasChildren && (
                    <button
                        onClick={handleToggle}
                        className={`w-6 h-6 rounded flex items-center justify-center hover:bg-[#30363d] transition-colors ${style.text}`}
                    >
                        {nodeData.isExpanded ? (
                            <ChevronDown size={16} />
                        ) : (
                            <ChevronRight size={16} />
                        )}
                    </button>
                )}
                {!nodeData.hasChildren && (
                    <div className={`w-6 h-6 rounded flex items-center justify-center ${style.bg}`}>
                        <CircleDot size={14} className={style.text} />
                    </div>
                )}
                <div className="flex-1 min-w-0">
                    <div className="flex items-center gap-2 mb-0.5">
                        <span className={`text-[10px] font-bold uppercase px-1.5 py-0.5 rounded ${style.bg} ${style.text}`}>
                            {nodeData.status}
                        </span>
                    </div>
                    <div className="text-sm font-semibold text-white truncate">
                        #{nodeData.issueId} {nodeData.label}
                    </div>
                </div>
            </div>

            {(nodeData.hasChildren || nodeData.hasBranches) && (
                <Handle
                    type="source"
                    position={Position.Bottom}
                    className={`!w-3 !h-3 ${style.bg} !border-2 !border-[#161b22]`}
                    style={{ background: style.border.replace('border-', '') }}
                />
            )}

            {nodeData.hasBranches && (
                <Handle
                    type="source"
                    position={Position.Right}
                    id="branch"
                    className="!w-3 !h-3 !bg-[#d29922] !border-2 !border-[#161b22]"
                />
            )}
        </div>
    );
};

export default memo(IssueNode);
