package com.c208.loggy.service;

import com.c208.loggy.repository.TeamInviteRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class InviteExpirationScheduler {

    private final TeamInviteRepository teamInviteRepository;

    /**
     * 매일 자정에 만료된 초대를 EXPIRED 상태로 변경
     */
    @Scheduled(cron = "0 0 0 * * *")
    @Transactional
    public void expireOldInvites() {
        int expiredCount = teamInviteRepository.expireOldInvites(LocalDateTime.now());
        if (expiredCount > 0) {
            log.info("만료된 초대 {}건 처리 완료", expiredCount);
        }
    }
}
