package com.c208.loggy.dto.response;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CreatorResponse {
    private Long id;
    private String displayName;
}
