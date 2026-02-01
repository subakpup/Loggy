package com.c208.loggy.dto.response;

import com.c208.loggy.entity.User;
import com.c208.loggy.entity.friend.FriendRequest;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

/** 친구 요청 정보 응답 DTO (발신자/수신자 정보 및 요청 상태 포함) */
@Getter
@Builder
public class FriendRequestResponse {

    private Long id;
    private Long senderId;
    private String senderDisplayName;
    private String senderEmail;
    private Long receiverId;
    private String receiverDisplayName;
    private String receiverEmail;
    private String status;
    private LocalDateTime createdAt;

    public static FriendRequestResponse from(FriendRequest request, User sender, User receiver) {
        return FriendRequestResponse.builder()
                .id(request.getId())
                .senderId(sender.getId())
                .senderDisplayName(sender.getDisplayName())
                .senderEmail(sender.getEmail())
                .receiverId(receiver.getId())
                .receiverDisplayName(receiver.getDisplayName())
                .receiverEmail(receiver.getEmail())
                .status(request.getStatus().name())
                .createdAt(request.getCreatedAt())
                .build();
    }
}
