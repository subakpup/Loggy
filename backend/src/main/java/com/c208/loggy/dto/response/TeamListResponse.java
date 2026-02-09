package com.c208.loggy.dto.response;

import com.c208.loggy.entity.team.Team;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class TeamListResponse {

    private Long id;
    private String name;
    private int memberCount;
    private String myRole;
    private LocalDateTime createdAt;

    public static TeamListResponse of(Team team, int memberCount, String myRole) {
        return TeamListResponse.builder()
                .id(team.getId())
                .name(team.getName())
                .memberCount(memberCount)
                .myRole(myRole)
                .createdAt(team.getCreatedAt())
                .build();
    }

}
