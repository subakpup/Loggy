package com.c208.loggy.repository;

import com.c208.loggy.entity.meeting.MeetingMember;
import com.c208.loggy.entity.meeting.MeetingMemberId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface MeetingMemberRepository extends JpaRepository<MeetingMember, MeetingMemberId> {

    List<MeetingMember> findByMeetingId(Long meetingId);
    List<MeetingMember> findByUserId(Long userId);
    Optional<MeetingMember> findByMeetingIdAndUserId(Long meetingId, Long userId);
    boolean existsByMeetingIdAndUserId(Long meetingId, Long userId);
    int countByMeetingId(Long meetingId);

    @Query("""
            select m.meetingId as meetingId, count(m) as memberCount
              from MeetingMember m
             where m.meetingId in :meetingIds
             group by m.meetingId
            """)
    List<MeetingMemberCountView> countByMeetingIdIn(@Param("meetingIds") List<Long> meetingIds);

    interface MeetingMemberCountView {
        Long getMeetingId();
        long getMemberCount();
    }
}
