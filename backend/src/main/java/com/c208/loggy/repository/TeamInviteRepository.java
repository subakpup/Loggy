package com.c208.loggy.repository;

import com.c208.loggy.entity.team.TeamInvite;
import com.c208.loggy.type.InviteStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TeamInviteRepository extends JpaRepository<TeamInvite, Long> {

    List<TeamInvite> findByTeamIdAndStatus(Long teamId, InviteStatus status);
    List<TeamInvite> findByTargetUserIdAndStatus(Long targetUserId, InviteStatus status);
    Optional<TeamInvite> findByTeamIdAndTargetUserIdAndStatus(Long teamId, Long targetUserId, InviteStatus status);
    boolean existsByTeamIdAndTargetUserIdAndStatus(Long teamId, Long targetUserId, InviteStatus status);

    @Modifying(clearAutomatically = true)
    @Query("UPDATE TeamInvite t Set t.status = 'EXPIRED' WHERE t.status = 'PENDING' AND t.expiresAt < :now")
    int expireOldInvites(@Param("now") LocalDateTime now);
}
