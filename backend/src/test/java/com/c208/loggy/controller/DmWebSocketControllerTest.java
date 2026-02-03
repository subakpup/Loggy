package com.c208.loggy.controller;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.request.DmSendRequest;
import com.c208.loggy.service.DmService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.security.Principal;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class DmWebSocketControllerTest {

    @Mock
    private DmService dmService;

    @InjectMocks
    private DmWebSocketController controller;

    @Test
    void handleDmMessage_success() {
        DmSendRequest request = new DmSendRequest(10L, "hello");
        Principal principal = () -> "1";

        controller.handleDmMessage(request, principal);

        verify(dmService).sendMessage(10L, 1L, "hello");
    }

    @Test
    void handleDmMessage_serviceError_propagates() {
        DmSendRequest request = new DmSendRequest(10L, "hello");
        Principal principal = () -> "1";
        doThrow(new CustomException(ErrorCode.DM_SESSION_NOT_FOUND))
                .when(dmService).sendMessage(10L, 1L, "hello");

        assertThrows(CustomException.class, () -> controller.handleDmMessage(request, principal));
    }
}
