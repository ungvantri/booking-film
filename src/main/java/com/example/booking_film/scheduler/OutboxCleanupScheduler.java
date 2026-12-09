package com.example.booking_film.scheduler;

import com.example.booking_film.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class OutboxCleanupScheduler {

    private final OutboxEventRepository outboxEventRepository;

    @Value("${app.outbox.retention-days:7}")
    private int retentionDays;

    @Scheduled(cron = "0 0 3 * * *")
    public void cleanupOldOutboxEvents() {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(retentionDays);
        outboxEventRepository.deleteByCreatedAtBefore(cutoff);
    }
}
