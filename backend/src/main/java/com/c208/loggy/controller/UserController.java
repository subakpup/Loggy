package com.c208.loggy.controller;

import com.c208.loggy.config.util.SecurityUtil;
import com.c208.loggy.dto.ApiResponseDto;
import com.c208.loggy.dto.response.CursorResponse;
import com.c208.loggy.dto.response.UserSearchResponse;
import com.c208.loggy.entity.User;
import com.c208.loggy.repository.UserRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 사용자 관련 REST 컨트롤러
 * 친구 추가를 위한 사용자 검색 기능을 제공한다.
 */
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(name = "User", description = "사용자 API")
public class UserController {

    private final UserRepository userRepository;
    private final SecurityUtil securityUtil;

    /**
     * 커서 기반 사용자 검색
     * 이메일 또는 닉네임(displayName)에 키워드가 포함된 사용자를 검색한다.
     * size + 1개를 조회하여 다음 페이지 존재 여부(hasNext)를 판단하는 커서 기반 페이징을 사용한다.
     *
     * @param q      검색 키워드 (이메일 또는 닉네임에 포함된 문자열)
     * @param lastId 이전 페이지의 마지막 사용자 ID (첫 페이지는 0)
     * @param size   한 페이지당 조회할 사용자 수 (기본값 20)
     */
    @GetMapping("/search")
    @Operation(summary = "사용자 검색", description = "이메일 또는 닉네임으로 사용자를 검색합니다.")
    public ResponseEntity<ApiResponseDto<CursorResponse<UserSearchResponse>>> searchUsers(
            @RequestParam String q,
            @RequestParam(required = false, defaultValue = "0") Long lastId,
            @RequestParam(defaultValue = "20") int size) {
        List<User> users = userRepository.searchByKeywordWithCursor(q, lastId, PageRequest.of(0, size + 1));

        boolean hasNext = users.size() > size;
        List<UserSearchResponse> content = users.stream()
                .limit(size)
                .map(UserSearchResponse::from)
                .collect(Collectors.toList());

        return ResponseEntity.ok(ApiResponseDto.success(CursorResponse.of(content, hasNext)));
    }
}
