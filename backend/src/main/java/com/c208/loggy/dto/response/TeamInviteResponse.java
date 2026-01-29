package com.c208.loggy.dto.response;

import com.c208.loggy.entity.team.TeamInvite;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class TeamInviteResponse {

    private Long id;
    private Long teamId;
    private String teamName;
    private Long inviterUserId;
    private String inviterName;
    private Long targetUserId;
    private String targetUserName;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime expiresAt;

    public static TeamInviteResponse from(TeamInvite invite, String teamName, String inviterName, String targetUserName) {
        return TeamInviteResponse.builder()
                .id(invite.getId())
                .teamId(invite.getTeamId())
                .teamName(teamName)
                .inviterUserId(invite.getInviterUserId())
                .inviterName(inviterName)
                .targetUserId(invite.getTargetUserId())
                .targetUserName(targetUserName)
                .status(invite.getStatus().name())
                .createdAt(invite.getCreatedAt())
                .expiresAt(invite.getExpiresAt())
                .build();
    }
}
