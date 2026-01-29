package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * 이메일 발송 서비스
 * - 회원가입 시 인증 코드 발송 담당
 * - 비동기 처리로 API 응답 지연 방지
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromEmail;

    // 프론트엔드가 개발 후 프론트 서버가 구동해야함
    @Value("${app.frontend-url}")
    private String frontendUrl;

    /**
     * 인증 코드 이메일 발송
     * - 비동기(@Async)로 처리되어 호출 즉시 반환
     * - 발송 실패 시 AUTH_EMAIL_SEND_FAILED 예외 발생
     *
     * @param to   수신자 이메일
     * @param code 6자리 인증 코드
     */
    @Async
    public void sendVerificationCode(String to, String code) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(to);
            helper.setSubject("[Loggy] 이메일 인증 코드");
            helper.setText(buildHtmlEmailContent(code), true);

            mailSender.send(message);
            log.info("인증 코드 이메일 발송 완료: {}", to);
        } catch (MessagingException e) {
            log.error("이메일 발송 실패: {}", to, e);
        }
    }

    /**
     * 비밀번호 재설정 링크 이메일 발송
     * - 비동기(@Async)로 처리
     */
    @Async
    public void sendPasswordResetLink(String to, String token) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(to);
            helper.setSubject("[Loggy] 비밀번호 재설정");
            helper.setText(buildPasswordResetHtml(token), true);

            mailSender.send(message);
            log.info("비밀번호 재설정 이메일 발송 완료: {}", to);
        } catch (MessagingException e) {
            log.error("비밀번호 재설정 이메일 발송 실패: {}", to, e);
        }
    }

    /**
     * HTML 형식의 이메일 본문 생성
     * - 인증 코드를 강조 표시하는 스타일 적용
     */
    private String buildHtmlEmailContent(String code) {
        return """
                <!DOCTYPE html>
                <html>
                <head>
                    <meta charset="UTF-8">
                </head>
                <body style="font-family: 'Apple SD Gothic Neo', 'Malgun Gothic', sans-serif; padding: 20px;">
                    <div style="max-width: 500px; margin: 0 auto; padding: 30px; border: 1px solid #e0e0e0; border-radius: 10px;">
                        <h2 style="color: #333; margin-bottom: 20px;">Loggy 이메일 인증</h2>
                        <p style="color: #666; font-size: 14px;">안녕하세요, Loggy 회원가입을 위한 인증 코드입니다.</p>
                        <div style="background-color: #f5f5f5; padding: 20px; border-radius: 8px; text-align: center; margin: 20px 0;">
                            <span style="font-size: 32px; font-weight: bold; letter-spacing: 8px; color: #333;">%s</span>
                        </div>
                        <p style="color: #999; font-size: 12px;">이 코드는 5분간 유효합니다.</p>
                        <p style="color: #999; font-size: 12px;">본인이 요청하지 않은 경우, 이 이메일을 무시해주세요.</p>
                    </div>
                </body>
                </html>
                """.formatted(code);
    }

    private String buildPasswordResetHtml(String token) {
        String resetLink = frontendUrl + "/reset-password?token=" + token;
        return """
                <!DOCTYPE html>
                <html>
                <head>
                    <meta charset="UTF-8">
                </head>
                <body style="font-family: 'Apple SD Gothic Neo', 'Malgun Gothic', sans-serif; padding: 20px;">
                    <div style="max-width: 500px; margin: 0 auto; padding: 30px; border: 1px solid #e0e0e0; border-radius: 10px;">
                        <h2 style="color: #333; margin-bottom: 20px;">Loggy 비밀번호 재설정</h2>
                        <p style="color: #666; font-size: 14px;">비밀번호 재설정을 요청하셨습니다. 아래 버튼을 클릭하여 새 비밀번호를 설정해주세요.</p>
                        <div style="text-align: center; margin: 30px 0;">
                            <a href="%s" style="display: inline-block; padding: 12px 32px; background-color: #4A90D9; color: #ffffff; text-decoration: none; border-radius: 6px; font-size: 16px; font-weight: bold;">비밀번호 재설정</a>
                        </div>
                        <p style="color: #999; font-size: 12px;">이 링크는 30분간 유효합니다.</p>
                        <p style="color: #999; font-size: 12px;">본인이 요청하지 않은 경우, 이 이메일을 무시해주세요.</p>
                    </div>
                </body>
                </html>
                """.formatted(resetLink);
    }
}
