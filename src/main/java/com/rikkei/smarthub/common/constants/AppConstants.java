package com.rikkei.smarthub.common.constants;

public final class AppConstants {

    public static final String API_V1_PREFIX = "/api/v1";

    public static final String RAG_BASE_PATH = API_V1_PREFIX + "/rag";
    public static final String OPERATIONS_BASE_PATH = API_V1_PREFIX + "/operations";
    public static final String MCP_BASE_PATH = API_V1_PREFIX + "/mcp";

    public static final int DEFAULT_RAG_CHUNK_SIZE = 500;
    public static final int DEFAULT_RAG_CHUNK_OVERLAP = 100;
    public static final double DEFAULT_SIMILARITY_THRESHOLD = 0.7;
    public static final int DEFAULT_MAX_RESULTS = 5;

    public static final int DEFAULT_MAX_ITERATIONS = 6;
    public static final int DEFAULT_MCP_SQL_LIMIT = 100;

    public static final String OPENAI_EMBEDDING_MODEL = "text-embedding-3-small";
    public static final int EMBEDDING_DIMENSIONS = 1536;

    private AppConstants() {}
}