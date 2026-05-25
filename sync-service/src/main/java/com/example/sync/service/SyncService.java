package com.example.sync.service;

import com.example.sync.model.Product;
import com.example.sync.model.ProductDocument;
import com.example.sync.repository.ProductRepository;
import com.example.sync.repository.ProductSearchRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class SyncService {

    private final ProductRepository productRepository;
    private final ProductSearchRepository productSearchRepository;

    @Value("${sync.batch-size:500}")
    private int batchSize;

    /**
     * Reads all un-synced products created on {@code targetDate} from PostgreSQL
     * and bulk-indexes them into Elasticsearch in batches.
     *
     * @param targetDate the date whose records should be synced (defaults to yesterday
     *                   when called from the nightly cron, but accepts any date for
     *                   manual back-fills).
     */
    @Transactional
    public void syncDay(LocalDate targetDate) {
        LocalDateTime start = targetDate.atStartOfDay();
        LocalDateTime end = targetDate.plusDays(1).atStartOfDay();

        log.info("Starting sync for date={} window=[{} - {})", targetDate, start, end);

        int page = 0;
        int totalIndexed = 0;

        while (true) {
            Page<Product> batch = productRepository.findUnSyncedForDay(
                    start, end, PageRequest.of(page, batchSize));

            if (batch.isEmpty()) break;

            List<ProductDocument> docs = batch.stream()
                    .map(this::toDocument)
                    .toList();

            // Bulk save to Elasticsearch
            productSearchRepository.saveAll(docs);

            // Mark as synced in PostgreSQL
            List<Long> ids = batch.stream().map(Product::getId).toList();
            productRepository.markAsSynced(ids);

            totalIndexed += batch.getNumberOfElements();
            log.info("Batch page={} indexed={} of totalEstimated={}",
                    page, totalIndexed, batch.getTotalElements());

            if (!batch.hasNext()) break;
            page++;
        }

        log.info("Sync complete for date={} totalIndexed={}", targetDate, totalIndexed);
    }

    private ProductDocument toDocument(Product p) {
        return ProductDocument.builder()
                .id(String.valueOf(p.getId()))
                .name(p.getName())
                .description(p.getDescription())
                .category(p.getCategory())
                .price(p.getPrice())
                .stock(p.getStock())
                .createdAt(p.getCreatedAt())
                .build();
    }
}
