import React, { createContext, useContext, useState, useEffect, useCallback } from 'react';
import { getMyTeams, createTeam as createTeamApi, type TeamListResponse, type TeamCreateRequest } from '../api/team';
import { useAuth } from './AuthContext';

interface TeamContextType {
    teams: TeamListResponse[];
    loading: boolean;
    refreshTeams: () => Promise<void>;
    addTeam: (data: TeamCreateRequest) => Promise<TeamListResponse>;
}

const TeamContext = createContext<TeamContextType | undefined>(undefined);

export const TeamProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
    const [teams, setTeams] = useState<TeamListResponse[]>([]);
    const [loading, setLoading] = useState(true);
    const { isAuthenticated } = useAuth();

    const refreshTeams = useCallback(async () => {
        try {
            setLoading(true);
            const data = await getMyTeams();
            setTeams(data);
        } catch (error) {
            console.error("Failed to fetch teams:", error);
        } finally {
            setLoading(false);
        }
    }, []);

    const addTeam = useCallback(async (data: TeamCreateRequest): Promise<TeamListResponse> => {
        const response = await createTeamApi(data);
        // 팀 생성 API는 TeamResponse (id, name, createdAt)만 반환
        // 생성자는 항상 LEADER이고 멤버는 1명(자신)이므로 기본값 설정
        const newTeam: TeamListResponse = {
            id: response.id,
            name: response.name,
            createdAt: response.createdAt,
            myRole: 'LEADER',
            memberCount: 1,
        };
        setTeams(prev => [newTeam, ...prev]);
        return newTeam;
    }, []);

    useEffect(() => {
        if (isAuthenticated) {
            refreshTeams();
        } else {
            setTeams([]);
            setLoading(false);
        }
    }, [isAuthenticated, refreshTeams]);

    return (
        <TeamContext.Provider value={{ teams, loading, refreshTeams, addTeam }}>
            {children}
        </TeamContext.Provider>
    );
};

export const useTeams = () => {
    const context = useContext(TeamContext);
    if (context === undefined) {
        throw new Error('useTeams must be used within a TeamProvider');
    }
    return context;
};
