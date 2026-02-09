package com.c208.loggy.dto.response;

import com.c208.loggy.entity.team.Team;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
public class TeamDetailResponse {

    private Long id;
    private String name;
    private Long leaderId;
    private LocalDateTime createdAt;
    private List<TeamMemberResponse> members;

    public static TeamDetailResponse of(Team team, Long leaderId, List<TeamMemberResponse> members) {
        return TeamDetailResponse.builder()
                .id(team.getId())
                .name(team.getName())
                .leaderId(leaderId)
                .createdAt(team.getCreatedAt())
                .members(members)
                .build();
    }
}
