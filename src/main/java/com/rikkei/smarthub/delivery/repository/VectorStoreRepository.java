package com.rikkei.smarthub.delivery.repository;

import com.rikkei.smarthub.delivery.entity.VectorStore;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface VectorStoreRepository extends JpaRepository<VectorStore, UUID> {

    @Query(value = """
        SELECT v.*, (v.embedding <=> :embedding) as distance
        FROM vector_store v
        WHERE (v.embedding <=> :embedding) < :threshold
        ORDER BY v.embedding <=> :embedding
        LIMIT :limit
        """, nativeQuery = true)
    List<VectorStoreSimilarityResult> findSimilar(
            @Param("embedding") float[] embedding,
            @Param("threshold") double threshold,
            @Param("limit") int limit
    );

    @Query(value = """
        SELECT v.*, (v.embedding <=> :embedding) as distance
        FROM vector_store v
        ORDER BY v.embedding <=> :embedding
        LIMIT :limit
        """, nativeQuery = true)
    List<VectorStoreSimilarityResult> findTopSimilar(
            @Param("embedding") float[] embedding,
            @Param("limit") int limit
    );

    interface VectorStoreSimilarityResult {
        UUID getId();
        String getContent();
        java.util.Map<String, Object> getMetadata();
        double getDistance();
    }
}