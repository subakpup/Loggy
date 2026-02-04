import { useState, useEffect, useCallback, useMemo } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import {
    ReactFlow,
    Background,
    Controls,
    useNodesState,
    useEdgesState,
    type Node,
    type Edge,
    MarkerType,
} from '@xyflow/react';
import '@xyflow/react/dist/style.css';
import { ChevronRight, GitGraph, RefreshCw } from 'lucide-react';
import {
    getGitGraph,
    getHistoryIssueDetail,
    getHistoryBranchDetail,
    type GitGraphResponse,
    type HistoryIssue,
    type IssueDetailResponse,
    type BranchDetailResponse,
} from '../api/history';
import { getMeetingDetail, type MeetingDetailResponse } from '../api/meeting';
import { Sidebar } from '../components/layout';
import {
    MeetingNode,
    IssueNode,
    BranchNode,
    DetailPanel,
    type MeetingNodeData,
    type IssueNodeData,
    type BranchNodeData,
} from '../components/history';
import { useTeams } from '../contexts/TeamContext';

const nodeTypes = {
    meeting: MeetingNode,
    issue: IssueNode,
    branch: BranchNode,
};

const NODE_WIDTH = 220;
const NODE_HEIGHT = 80;
const BRANCH_NODE_WIDTH = 160;
const HORIZONTAL_SPACING = 280;
const VERTICAL_SPACING = 120;
const BRANCH_OFFSET_X = 180;
const BRANCH_SPACING_Y = 60;

const HistoryPage = () => {
    const navigate = useNavigate();
    const { teamId, meetingId } = useParams();
    const numericMeetingId = Number(meetingId);
    const { teams } = useTeams();
    const teamName = teams.find((t) => t.id === Number(teamId))?.name || 'Team';

    // State
    const [graphData, setGraphData] = useState<GitGraphResponse | null>(null);
    const [meetingDetail, setMeetingDetail] = useState<MeetingDetailResponse | null>(null);
    const [expandedIssues, setExpandedIssues] = useState<Set<number>>(new Set());
    const [detail, setDetail] = useState<{
        type: 'issue' | 'branch';
        id: number;
        name: string;
        data: IssueDetailResponse | BranchDetailResponse | null;
    } | null>(null);
    const [isDetailLoading, setIsDetailLoading] = useState(false);
    const [isLoading, setIsLoading] = useState(true);

    const [nodes, setNodes, onNodesChange] = useNodesState([]);
    const [edges, setEdges, onEdgesChange] = useEdgesState([]);

    // Fetch initial data
    useEffect(() => {
        if (!numericMeetingId) return;

        const fetchData = async () => {
            setIsLoading(true);
            try {
                const [graphResponse, meetingResponse] = await Promise.all([
                    getGitGraph(numericMeetingId),
                    getMeetingDetail(numericMeetingId),
                ]);
                setGraphData(graphResponse);
                setMeetingDetail(meetingResponse);

                // Initially expand all issues
                const allIssueIds = new Set<number>();
                const collectIds = (issues: HistoryIssue[]) => {
                    issues.forEach((issue) => {
                        allIssueIds.add(issue.id);
                        if (issue.children.length > 0) {
                            collectIds(issue.children);
                        }
                    });
                };
                collectIds(graphResponse.issues);
                setExpandedIssues(allIssueIds);
            } catch (error) {
                console.error('Failed to fetch history data:', error);
            } finally {
                setIsLoading(false);
            }
        };

        fetchData();
    }, [numericMeetingId]);

    // Toggle issue expansion
    const handleToggleIssue = useCallback((issueId: number) => {
        setExpandedIssues((prev) => {
            const next = new Set(prev);
            if (next.has(issueId)) {
                next.delete(issueId);
            } else {
                next.add(issueId);
            }
            return next;
        });
    }, []);

    // Handle issue click - load detail
    const handleIssueClick = useCallback(async (issueId: number) => {
        const issue = findIssueById(graphData?.issues || [], issueId);
        if (!issue) return;

        setDetail({
            type: 'issue',
            id: issueId,
            name: issue.name,
            data: null,
        });
        setIsDetailLoading(true);

        try {
            const detailData = await getHistoryIssueDetail(issueId);
            setDetail((prev) =>
                prev && prev.type === 'issue' && prev.id === issueId
                    ? { ...prev, data: detailData }
                    : prev
            );
        } catch (error) {
            console.error('Failed to fetch issue detail:', error);
        } finally {
            setIsDetailLoading(false);
        }
    }, [graphData]);

    // Handle branch click - load detail
    const handleBranchClick = useCallback(async (branchId: number) => {
        // Find branch name from graph data
        let branchName = '';
        const findBranch = (issues: HistoryIssue[]): boolean => {
            for (const issue of issues) {
                const branch = issue.branches.find((b) => b.id === branchId);
                if (branch) {
                    branchName = branch.name;
                    return true;
                }
                if (issue.children.length > 0 && findBranch(issue.children)) {
                    return true;
                }
            }
            return false;
        };
        findBranch(graphData?.issues || []);

        setDetail({
            type: 'branch',
            id: branchId,
            name: branchName,
            data: null,
        });
        setIsDetailLoading(true);

        try {
            const detailData = await getHistoryBranchDetail(branchId);
            setDetail((prev) =>
                prev && prev.type === 'branch' && prev.id === branchId
                    ? { ...prev, data: detailData }
                    : prev
            );
        } catch (error) {
            console.error('Failed to fetch branch detail:', error);
        } finally {
            setIsDetailLoading(false);
        }
    }, [graphData]);

    // Close detail panel
    const handleCloseDetail = useCallback(() => {
        setDetail(null);
    }, []);

    // Helper function to find issue by ID
    const findIssueById = (issues: HistoryIssue[], id: number): HistoryIssue | null => {
        for (const issue of issues) {
            if (issue.id === id) return issue;
            if (issue.children.length > 0) {
                const found = findIssueById(issue.children, id);
                if (found) return found;
            }
        }
        return null;
    };

    // Build nodes and edges from graph data
    const { builtNodes, builtEdges } = useMemo(() => {
        if (!graphData) return { builtNodes: [], builtEdges: [] };

        const newNodes: Node[] = [];
        const newEdges: Edge[] = [];

        // Meeting node at root
        const meetingNode: Node<MeetingNodeData> = {
            id: 'meeting',
            type: 'meeting',
            position: { x: 0, y: 0 },
            data: {
                label: graphData.meeting.name,
                meetingId: graphData.meeting.id,
            },
        };
        newNodes.push(meetingNode);

        // Process issues recursively
        let currentY = VERTICAL_SPACING;

        const processIssues = (
            issues: HistoryIssue[],
            parentId: string,
            depth: number,
            startY: number
        ): number => {
            let y = startY;

            issues.forEach((issue, index) => {
                const issueId = `issue-${issue.id}`;
                const x = depth * HORIZONTAL_SPACING;
                const isExpanded = expandedIssues.has(issue.id);

                // Issue node
                const issueNode: Node<IssueNodeData> = {
                    id: issueId,
                    type: 'issue',
                    position: { x, y },
                    data: {
                        label: issue.name,
                        issueId: issue.id,
                        status: issue.status,
                        isExpanded,
                        hasChildren: issue.children.length > 0,
                        hasBranches: issue.branches.length > 0,
                        onToggle: handleToggleIssue,
                        onClick: handleIssueClick,
                    },
                };
                newNodes.push(issueNode);

                // Edge from parent to this issue
                newEdges.push({
                    id: `${parentId}-${issueId}`,
                    source: parentId,
                    target: issueId,
                    type: 'smoothstep',
                    style: { stroke: '#30363d', strokeWidth: 2 },
                    markerEnd: {
                        type: MarkerType.ArrowClosed,
                        color: '#30363d',
                    },
                });

                // Branch nodes (positioned to the right)
                issue.branches.forEach((branch, branchIndex) => {
                    const branchId = `branch-${branch.id}`;
                    const branchX = x + NODE_WIDTH + BRANCH_OFFSET_X;
                    const branchY = y + branchIndex * BRANCH_SPACING_Y;

                    const branchNode: Node<BranchNodeData> = {
                        id: branchId,
                        type: 'branch',
                        position: { x: branchX, y: branchY },
                        data: {
                            label: branch.name,
                            branchId: branch.id,
                            status: branch.status,
                            onClick: handleBranchClick,
                        },
                    };
                    newNodes.push(branchNode);

                    // Edge from issue to branch
                    newEdges.push({
                        id: `${issueId}-${branchId}`,
                        source: issueId,
                        sourceHandle: 'branch',
                        target: branchId,
                        type: 'smoothstep',
                        style: { stroke: '#d29922', strokeWidth: 2 },
                        markerEnd: {
                            type: MarkerType.ArrowClosed,
                            color: '#d29922',
                        },
                    });
                });

                // Calculate next Y position
                const branchHeight = Math.max(0, (issue.branches.length - 1) * BRANCH_SPACING_Y);
                const baseHeight = Math.max(NODE_HEIGHT, branchHeight + NODE_HEIGHT);

                // Process children if expanded
                if (isExpanded && issue.children.length > 0) {
                    const childStartY = y + baseHeight + VERTICAL_SPACING / 2;
                    const childEndY = processIssues(issue.children, issueId, depth + 1, childStartY);
                    y = Math.max(y + baseHeight + VERTICAL_SPACING, childEndY);
                } else {
                    y += baseHeight + VERTICAL_SPACING;
                }
            });

            return y;
        };

        // Process top-level issues
        processIssues(graphData.issues, 'meeting', 0, currentY);

        return { builtNodes: newNodes, builtEdges: newEdges };
    }, [graphData, expandedIssues, handleToggleIssue, handleIssueClick, handleBranchClick]);

    // Update nodes and edges when built data changes
    useEffect(() => {
        setNodes(builtNodes);
        setEdges(builtEdges);
    }, [builtNodes, builtEdges, setNodes, setEdges]);

    // Refresh data
    const handleRefresh = async () => {
        if (!numericMeetingId) return;
        setIsLoading(true);
        try {
            const graphResponse = await getGitGraph(numericMeetingId);
            setGraphData(graphResponse);
        } catch (error) {
            console.error('Failed to refresh:', error);
        } finally {
            setIsLoading(false);
        }
    };

    return (
        <div className="flex h-screen bg-[#0d1117] text-[#c9d1d9] font-sans selection:bg-[#58a6ff] selection:text-white overflow-hidden relative">
            {/* Ambient Background */}
            <div className="absolute top-0 left-0 w-[500px] h-[500px] bg-blue-500/10 rounded-full blur-[120px] pointer-events-none z-0"></div>
            <div className="absolute bottom-0 right-0 w-[500px] h-[500px] bg-purple-500/10 rounded-full blur-[120px] pointer-events-none z-0"></div>

            {/* Global Sidebar */}
            <Sidebar />

            {/* Main Content */}
            <main className="flex-1 flex flex-col min-w-0 z-10 relative">
                {/* Header */}
                <header className="h-16 px-8 flex items-center justify-between backdrop-blur-sm bg-transparent border-b border-[#30363d]/30 relative z-50">
                    <nav className="flex items-center text-sm text-[#8b949e]">
                        <span
                            onClick={() => navigate('/main')}
                            className="hover:text-white cursor-pointer transition-colors"
                        >
                            Main
                        </span>
                        <ChevronRight size={16} className="mx-2" />
                        <span
                            onClick={() => navigate(`/team/${teamId}`)}
                            className="hover:text-white cursor-pointer transition-colors"
                        >
                            {teamName}
                        </span>
                        <ChevronRight size={16} className="mx-2" />
                        <span
                            onClick={() => navigate(`/team/${teamId}/meeting/${meetingId}`)}
                            className="hover:text-white cursor-pointer transition-colors"
                        >
                            {meetingDetail?.name || 'Meeting'}
                        </span>
                        <ChevronRight size={16} className="mx-2" />
                        <span className="font-bold text-white flex items-center gap-2">
                            <GitGraph size={16} className="text-[#a371f7]" />
                            History
                        </span>
                    </nav>

                    <button
                        onClick={handleRefresh}
                        disabled={isLoading}
                        className="px-3 py-1.5 text-xs font-bold text-[#c9d1d9] bg-[#21262d] border border-[#30363d] rounded-md hover:bg-[#30363d] flex items-center gap-2 transition-colors disabled:opacity-50"
                    >
                        <RefreshCw size={14} className={isLoading ? 'animate-spin' : ''} />
                        Refresh
                    </button>
                </header>

                {/* Graph Content */}
                <div className="flex-1 flex overflow-hidden">
                    <div className="flex-1 relative">
                        {isLoading && !graphData ? (
                            <div className="flex items-center justify-center h-full">
                                <div className="flex flex-col items-center gap-4">
                                    <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-[#58a6ff]"></div>
                                    <p className="text-sm text-[#8b949e]">Loading history...</p>
                                </div>
                            </div>
                        ) : graphData && graphData.issues.length === 0 ? (
                            <div className="flex items-center justify-center h-full">
                                <div className="text-center">
                                    <GitGraph size={48} className="text-[#30363d] mx-auto mb-4" />
                                    <h2 className="text-xl font-bold text-white mb-2">No Issues Yet</h2>
                                    <p className="text-[#8b949e] text-sm">
                                        Create issues in the meeting to see them here.
                                    </p>
                                </div>
                            </div>
                        ) : (
                            <ReactFlow
                                nodes={nodes}
                                edges={edges}
                                onNodesChange={onNodesChange}
                                onEdgesChange={onEdgesChange}
                                nodeTypes={nodeTypes}
                                fitView
                                fitViewOptions={{ padding: 0.2 }}
                                minZoom={0.1}
                                maxZoom={1.5}
                                defaultViewport={{ x: 50, y: 50, zoom: 0.8 }}
                                proOptions={{ hideAttribution: true }}
                            >
                                <Background color="#30363d" gap={20} size={1} />
                                <Controls
                                    className="!bg-[#161b22] !border-[#30363d] !rounded-lg overflow-hidden"
                                    showInteractive={false}
                                />
                            </ReactFlow>
                        )}
                    </div>

                    {/* Detail Panel */}
                    {detail && (
                        <DetailPanel
                            type={detail.type}
                            id={detail.id}
                            name={detail.name}
                            data={detail.data}
                            isLoading={isDetailLoading}
                            onClose={handleCloseDetail}
                        />
                    )}
                </div>
            </main>
        </div>
    );
};

export default HistoryPage;
