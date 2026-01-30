package com.c208.loggy.repository;

import com.c208.loggy.entity.MeetingRecords;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MeetingRecordRepository extends JpaRepository<MeetingRecords,Long> {

    //meeting id로 회의록 찾는 메서드
    Optional<MeetingRecords> findByMeetingId(Long meetingId);

    //meeting id로 된 회의록이 이미 있는지 확인
    boolean existsByMeetingId(Long meetingId);
}
