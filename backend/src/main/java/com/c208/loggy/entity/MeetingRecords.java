package com.c208.loggy.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;


@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Entity
@Table(
        name="meeting_records",
        uniqueConstraints = {
                @UniqueConstraint(columnNames = "meeting_id")
        })
public class MeetingRecords {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="id")
    private Long id;

    //TODO:나중에 meeting 만들어지면 그걸로 바꾸기
//    @OneToOne(fetch = FetchType.LAZY)
//    @JoinColumn(name = "meeting_id",nullable = false, unique=true)
//    private Meeting meeting;

    @Column(name="meeting_id",nullable = false)
    private Long meetingId;

    @Lob
    @Column(name="content",columnDefinition = "text")
    private String content; //markdown형식이여야

    @CreationTimestamp
    @Column(name = "created_at",nullable = false,updatable = false)
    private LocalDateTime createdAt;

    //(meetingId,content) 생성자
    public MeetingRecords(Long meetingId, String content) {
        this.meetingId = meetingId;
        this.content = content;
    }
}
