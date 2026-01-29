package com.c208.loggy.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class TeamUpdateRequest {

    @NotBlank(message = "팀 이름은 필수입니다.")
    @Size(max = 80, message = "팀 이름은 80 이항야 합니다.")
    private String name;
}
