package com.example.product.search;

import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductSearchRepository extends ElasticsearchRepository<ProductDocument, String> {

    /**
     * Full-text search across name and description fields.
     * Spring Data ES generates the query automatically from the method name.
     */
    List<ProductDocument> findByNameContainingOrDescriptionContaining(String name, String description);
}
