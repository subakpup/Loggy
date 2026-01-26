package com.c208.loggy.entity.meeting;

import com.c208.loggy.type.meeting.MeetingMemberRole;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "meeting_members")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@IdClass(MeetingMemberId.class)
public class MeetingMember {

    @Id
    @Column(name = "meeting_id")
    private Long meetingId;

    @Id
    @Column(name = "user_id")
    private Long userId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "meeting_id", insertable = false, updatable = false)
    private Meeting meeting;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false)
    private MeetingMemberRole role = MeetingMemberRole.MEMBER;

    @Builder
    public MeetingMember(Long meetingId, Long userId, MeetingMemberRole role) {
        this.meetingId = meetingId;
        this.userId = userId;
        this.role = role;
    }

    public boolean isOwner() {
        return this.role == MeetingMemberRole.OWNER;
    }
}
