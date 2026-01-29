package com.c208.loggy.repository;

import com.c208.loggy.entity.meeting.Meeting;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface MeetingRepository extends JpaRepository<Meeting, Long> {

    List<Meeting> findByTeamIdOrderByCreatedAtDesc(Long teamId);

    @Query("SELECT m FROM Meeting m LEFT JOIN FETCH m.members WHERE m.id = :meetingId")
    Optional<Meeting> findByIdWithMembers(@Param("meetingId") Long meetingId);

    Optional<Meeting> findById(Long meetingId);

    boolean existsById(Long meetingId);

}
