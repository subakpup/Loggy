package com.c208.loggy.dto.response;

import com.c208.loggy.type.ChatType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Builder
@AllArgsConstructor
@Getter
@Setter
public class CommitChatResponse {

    private Long id;
    private String userName;
    private ChatType chatType;
    private String content;
    private LocalDateTime sendAt;
}
