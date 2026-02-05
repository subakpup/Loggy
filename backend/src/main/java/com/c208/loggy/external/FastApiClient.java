package com.c208.loggy.external;

import com.c208.loggy.dto.request.AiDecisionRequest;
import com.c208.loggy.dto.response.AiDecisionResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;

@Component
@RequiredArgsConstructor
public class FastApiClient {

    private final WebClient webClient;

    @Value("${ai.server.timeout-seconds:120}")
    private long timeoutSeconds;

    public String generateDecision(AiDecisionRequest request) {
        AiDecisionResponse response = webClient.post()
                .uri("/api/v1/decision-records/generate")
                .bodyValue(request)
                .retrieve()
                .bodyToMono(AiDecisionResponse.class)
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .onErrorResume(e -> Mono.error(new RuntimeException("FastAPI call failed: " + e.getMessage(), e)))
                .block(); // @Async 워커에서 호출하므로 OK

        if (response == null || response.getAiCommitSummary() == null) {
            throw new RuntimeException("FastAPI returned empty response");
        }
        return response.getAiCommitSummary();
    }
}
