package com.example.sync.job;

import com.example.sync.service.SyncService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

/**
 * Provides a REST endpoint to trigger the sync manually.
 * Useful for:
 *  - Testing without waiting for midnight
 *  - Back-filling a specific day after an incident
 *
 * POST /api/v1/sync/trigger?date=2024-05-10
 * POST /api/v1/sync/trigger          (defaults to yesterday)
 */
@RestController
@RequestMapping("/api/v1/sync")
@RequiredArgsConstructor
@Slf4j
public class SyncTriggerController {

    private final SyncService syncService;

    @PostMapping("/trigger")
    public ResponseEntity<String> trigger(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date) {

        LocalDate target = date != null ? date : LocalDate.now().minusDays(1);
        log.info("Manual sync triggered for date={}", target);
        syncService.syncDay(target);
        return ResponseEntity.ok("Sync completed for date: " + target);
    }
}
