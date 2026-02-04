package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.request.UserProfileUpdateRequest;
import com.c208.loggy.dto.request.UserStatusChangeRequestDto;
import com.c208.loggy.dto.response.CursorResponse;
import com.c208.loggy.dto.response.UserProfileResponse;
import com.c208.loggy.dto.response.UserSearchResponse;
import com.c208.loggy.dto.response.UserStatusResponseDto;
import com.c208.loggy.entity.User;
import com.c208.loggy.repository.UserRepository;
import com.c208.loggy.type.UserStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @InjectMocks
    private UserService userService;

    @Mock
    private UserRepository userRepository;

    // 내 프로필 조회: 사용자 미존재면 USER_NOT_FOUND
    @Test
    void getMyProfile_UserNotFound_ThrowsException() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getMyProfile(1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.USER_NOT_FOUND);
    }

    // 프로필 수정: 사용자 미존재면 USER_NOT_FOUND
    @Test
    void updateMyProfile_UserNotFound_ThrowsException() {
        UserProfileUpdateRequest request = mock(UserProfileUpdateRequest.class);
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.updateMyProfile(1L, request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.USER_NOT_FOUND);
    }

    // 상태 변경: 사용자 미존재면 USER_NOT_FOUND
    @Test
    void changeStatus_UserNotFound_ThrowsException() {
        UserStatusChangeRequestDto request = mock(UserStatusChangeRequestDto.class);
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.changeStatus(1L, request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.USER_NOT_FOUND);
    }

    // 내 프로필 조회: 정상 반환
    @Test
    void getMyProfile_Success_ReturnsProfile() {
        User user = buildUser(1L, "user");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        UserProfileResponse response = userService.getMyProfile(1L);

        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getDisplayName()).isEqualTo("user");
    }

    // 프로필 수정: displayName 변경 반영
    @Test
    void updateMyProfile_Success_UpdatesDisplayName() {
        User user = buildUser(1L, "old");
        UserProfileUpdateRequest request = new UserProfileUpdateRequest();
        setField(request, "displayName", "new");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        UserProfileResponse response = userService.updateMyProfile(1L, request);

        assertThat(response.getDisplayName()).isEqualTo("new");
        assertThat(user.getDisplayName()).isEqualTo("new");
    }

    // 상태 변경: 사용자 상태 업데이트
    @Test
    void changeStatus_Success_UpdatesStatus() {
        User user = buildUser(1L, "user");
        UserStatusChangeRequestDto request = new UserStatusChangeRequestDto();
        setField(request, "status", UserStatus.ONLINE);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        UserStatusResponseDto response = userService.changeStatus(1L, request);

        assertThat(response.getStatus()).isEqualTo(UserStatus.ONLINE);
        assertThat(user.getStatus()).isEqualTo(UserStatus.ONLINE);
    }

    // 사용자 검색: 커서 기반 결과 반환
    @Test
    void searchUsers_Success_ReturnsCursor() {
        User user1 = buildUser(1L, "u1");
        User user2 = buildUser(2L, "u2");
        when(userRepository.searchByKeywordWithCursor("key", 0L, org.springframework.data.domain.PageRequest.of(0, 2)))
                .thenReturn(List.of(user1, user2));

        CursorResponse<UserSearchResponse> response = userService.searchUsers("key", 0L, 1);

        assertThat(response.getContent()).hasSize(1);
        assertThat(response.isHasNext()).isTrue();
    }

    private static User buildUser(Long id, String name) {
        User user = User.builder()
                .email("user" + id + "@example.com")
                .passwordHash("hash")
                .displayName(name)
                .build();
        setId(user, id);
        return user;
    }

    private static void setId(Object target, Long id) {
        try {
            Field field = target.getClass().getDeclaredField("id");
            field.setAccessible(true);
            field.set(target, id);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to set id via reflection", e);
        }
    }

    private static void setField(Object target, String name, Object value) {
        try {
            Field field = target.getClass().getDeclaredField(name);
            field.setAccessible(true);
            field.set(target, value);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to set field via reflection", e);
        }
    }
}
