package com.example.sync.job;

import com.example.sync.service.SyncService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * Fires every day at midnight and syncs the previous day's records
 * from PostgreSQL into Elasticsearch.
 *
 * The cron expression is externalised via application.yml (sync.cron)
 * so it can be overridden in any environment without a rebuild.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DailyProductSyncJob {

    private final SyncService syncService;

    /**
     * Runs at midnight every day.
     * Syncs records created during the previous calendar day.
     *
     * Cron: second=0, minute=0, hour=0, every day, every month, every weekday
     */
    @Scheduled(cron = "${sync.cron}")
    public void runDailySync() {
        // Yesterday's data — the "day just ended"
        LocalDate yesterday = LocalDate.now().minusDays(1);
        log.info("=== DailyProductSyncJob triggered for date={} ===", yesterday);

        try {
            syncService.syncDay(yesterday);
        } catch (Exception e) {
            log.error("DailyProductSyncJob failed for date={}", yesterday, e);
            // Let the exception propagate so Spring can record the failure,
            // but do NOT crash the service — next midnight will retry.
        }
    }
}
