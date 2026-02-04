import { memo } from 'react';
import { Handle, Position, type NodeProps } from '@xyflow/react';
import { FileText } from 'lucide-react';

export interface MeetingNodeData {
    label: string;
    meetingId: number;
}

const MeetingNode = ({ data }: NodeProps) => {
    const nodeData = data as unknown as MeetingNodeData;

    return (
        <div className="bg-[#161b22] border-2 border-[#a371f7] rounded-xl px-4 py-3 min-w-[180px] shadow-lg shadow-[#a371f7]/20">
            <div className="flex items-center gap-2">
                <div className="w-8 h-8 rounded-lg bg-[#a371f7]/20 flex items-center justify-center">
                    <FileText size={16} className="text-[#a371f7]" />
                </div>
                <div className="flex-1 min-w-0">
                    <div className="text-xs text-[#a371f7] font-bold uppercase tracking-wider mb-0.5">
                        Meeting
                    </div>
                    <div className="text-sm font-semibold text-white truncate">
                        {nodeData.label}
                    </div>
                </div>
            </div>
            <Handle
                type="source"
                position={Position.Bottom}
                className="!w-3 !h-3 !bg-[#a371f7] !border-2 !border-[#161b22]"
            />
        </div>
    );
};

export default memo(MeetingNode);
