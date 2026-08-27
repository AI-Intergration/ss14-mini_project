package com.rikkei.smarthub.config;

import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.pgvector.PgVectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

@Configuration
public class DatabaseConfig {

    @Value("${spring.ai.vectorstore.pgvector.dimensions:1536}")
    private int dimensions;

    @Value("${spring.ai.vectorstore.pgvector.schema-name:public}")
    private String schemaName;

    @Value("${spring.ai.vectorstore.pgvector.table-name:vector_store}")
    private String tableName;

    @Bean
    public VectorStore vectorStore(DataSource dataSource, JdbcTemplate jdbcTemplate) {
        return PgVectorStore.builder(jdbcTemplate, dimensions)
                .schemaName(schemaName)
                .tableName(tableName)
                .initializeSchema(false) // Schema managed by Flyway
                .build();
    }

    @Bean
    public org.springframework.ai.vectorstore.pgvector.PgVectorStore pgVectorStore(JdbcTemplate jdbcTemplate) {
        return PgVectorStore.builder(jdbcTemplate, dimensions)
                .schemaName(schemaName)
                .tableName(tableName)
                .initializeSchema(false)
                .build();
    }
}