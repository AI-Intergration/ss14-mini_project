package com.rikkei.smarthub.delivery.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "vector_store", indexes = {
    @Index(name = "idx_vector_store_metadata", columnList = "metadata")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VectorStore {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "content", columnDefinition = "TEXT", nullable = false)
    private String content;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "metadata", columnDefinition = "JSONB")
    @Builder.Default
    private Map<String, Object> metadata = Map.of();

    @Column(name = "embedding", columnDefinition = "vector(1536)", nullable = false)
    private float[] embedding;
}