-- V2__pgvector_extension.sql
-- Enable pgvector extension and create vector_store table

-- Enable pgvector extension
CREATE EXTENSION IF NOT EXISTS vector;

-- vector_store table for RAG
CREATE TABLE vector_store (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    content TEXT NOT NULL,
    metadata JSONB DEFAULT '{}',
    embedding vector(1536) NOT NULL
);

-- Index for vector similarity search (HNSW for better performance)
CREATE INDEX idx_vector_store_embedding ON vector_store USING hnsw (embedding vector_cosine_ops);

-- Index for metadata queries
CREATE INDEX idx_vector_store_metadata ON vector_store USING gin (metadata);