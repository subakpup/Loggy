package com.c208.loggy.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BranchCreateRequest {

    @NotBlank(message = "브랜치 이름은 필수입니다")
    @Size(max = 80, message = "브랜치 이름은 80자 이하여야 합니다")
    private String name;

    private String description;
}
