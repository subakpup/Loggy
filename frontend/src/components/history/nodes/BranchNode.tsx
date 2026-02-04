import { memo } from 'react';
import { Handle, Position, type NodeProps } from '@xyflow/react';
import { GitBranch } from 'lucide-react';
import type { BranchStatus } from '../../../api/history';

export interface BranchNodeData {
    label: string;
    branchId: number;
    status: BranchStatus;
    onClick: (branchId: number) => void;
}

const getStatusStyle = (status: BranchStatus) => {
    switch (status) {
        case 'INPROGRESS':
            return {
                border: 'border-[#d29922]',
                bg: 'bg-[#d29922]/20',
                text: 'text-[#d29922]',
                shadow: 'shadow-[#d29922]/20',
            };
        case 'ACCEPTED':
            return {
                border: 'border-[#3fb950]',
                bg: 'bg-[#238636]/20',
                text: 'text-[#3fb950]',
                shadow: 'shadow-[#3fb950]/20',
            };
        case 'REJECTED':
            return {
                border: 'border-[#f85149]',
                bg: 'bg-[#da3633]/20',
                text: 'text-[#f85149]',
                shadow: 'shadow-[#f85149]/20',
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

const BranchNode = ({ data }: NodeProps) => {
    const nodeData = data as unknown as BranchNodeData;
    const style = getStatusStyle(nodeData.status);

    const handleClick = () => {
        nodeData.onClick(nodeData.branchId);
    };

    return (
        <div
            className={`bg-[#161b22] border-2 ${style.border} rounded-lg px-3 py-2 min-w-[140px] shadow-lg ${style.shadow} cursor-pointer hover:brightness-110 transition-all`}
            onClick={handleClick}
        >
            <Handle
                type="target"
                position={Position.Left}
                className={`!w-3 !h-3 ${style.bg} !border-2 !border-[#161b22]`}
                style={{ background: style.border.replace('border-', '') }}
            />

            <div className="flex items-center gap-2">
                <div className={`w-6 h-6 rounded flex items-center justify-center ${style.bg}`}>
                    <GitBranch size={14} className={style.text} />
                </div>
                <div className="flex-1 min-w-0">
                    <div className={`text-[10px] font-bold uppercase mb-0.5 ${style.text}`}>
                        {nodeData.status}
                    </div>
                    <div className="text-xs font-medium text-[#c9d1d9] truncate">
                        {nodeData.label}
                    </div>
                </div>
            </div>
        </div>
    );
};

export default memo(BranchNode);
