import React from 'react';
import { useNavigate, useLocation } from 'react-router-dom';
import { useTeams } from '../../contexts/TeamContext';

export const SidebarTeamList: React.FC = () => {
    const navigate = useNavigate();
    const location = useLocation();
    const { teams } = useTeams();

    return (
        <div className="mt-6">
            <div className="px-3 py-2 text-xs font-bold text-[#8b949e] uppercase tracking-wider mb-1">My Teams</div>
            <div className="space-y-1">
                {teams.length > 0 ? (
                    teams.map((team) => {
                        const isActive = location.pathname.startsWith(`/team/${team.id}`);
                        return (
                            <div
                                key={team.id}
                                onClick={() => navigate(`/team/${team.id}`)}
                                className={`flex items-center gap-3 px-3 py-2 rounded-md transition-all cursor-pointer group ${isActive
                                    ? 'bg-[#1f6feb]/10 text-white font-medium border border-[#1f6feb]/20 shadow-[0_0_10px_rgba(31,111,235,0.2)] hover:bg-[#1f6feb]/20'
                                    : 'hover:bg-[#30363d]/50 text-[#c9d1d9] hover:text-white border border-transparent'
                                    }`}
                            >
                                <div className={`w-6 h-6 rounded flex items-center justify-center text-xs font-bold transition-colors ${isActive
                                    ? 'bg-[#58a6ff] text-[#0d1117] shadow-[0_0_8px_rgba(88,166,255,0.4)]'
                                    : 'bg-[#30363d] text-[#8b949e] group-hover:text-white'
                                    }`}>
                                    {team.name.substring(0, 1)}
                                </div>
                                <span className="text-sm font-medium truncate">
                                    {team.name}
                                </span>
                            </div>
                        );
                    })
                ) : (
                    <div className="px-3 py-4 text-center border border-dashed border-[#30363d] rounded-md">
                        <p className="text-xs text-[#8b949e]">No teams yet</p>
                    </div>
                )}
            </div>
        </div>
    );
};
