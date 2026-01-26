package com.c208.loggy.repository.meeting;

import com.c208.loggy.entity.meeting.MeetingMember;
import com.c208.loggy.entity.meeting.MeetingMemberId;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface MeetingMemberRepository extends JpaRepository<MeetingMember, MeetingMemberId> {

    List<MeetingMember> findByMeetingId(Long meetingId);
    Optional<MeetingMember> findByMeetingIdAndUserId(Long meetingId, Long userId);
    boolean existsByMeetingIdAndUserId(Long meetingId, Long userId);
    int countByMeetingId(Long meetingId);
}
