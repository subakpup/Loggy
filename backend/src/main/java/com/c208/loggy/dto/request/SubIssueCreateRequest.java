package com.c208.loggy.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SubIssueCreateRequest {

    @NotBlank(message = "하위 안건 이름은 필수입니다")
    @Size(max = 200, message = "안건 이름은 200자 이하여야 합니다")
    private String name;

    @Size(max = 200, message = "안건 상세 내용은 200자 이하여야 합니다")
    private String detail;
}
