package com.c208.loggy.event;

import com.c208.loggy.service.DecisionGenerateWorker;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class DecisionGenerateEventhandler {

    private final DecisionGenerateWorker worker;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handle(DecisionGenerateRequestedEvent event) {
        worker.generate(event.decisionRecordId());
    }
}
