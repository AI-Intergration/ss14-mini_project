package com.rikkei.smarthub.rag.service;

import com.rikkei.smarthub.delivery.entity.VectorStore;
import com.rikkei.smarthub.delivery.repository.VectorStoreRepository;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.reader.TextReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Transactional
public class DocumentIngestionService {

    private final VectorStore vectorStore;
    private final VectorStoreRepository vectorStoreRepository;
    private final EmbeddingModel embeddingModel;
    private final ResourceLoader resourceLoader;

    @Value("${rag.chunk-size:500}")
    private int chunkSize;

    @Value("${rag.chunk-overlap:100}")
    private int chunkOverlap;

    public DocumentIngestionService(VectorStore vectorStore,
                                     VectorStoreRepository vectorStoreRepository,
                                     EmbeddingModel embeddingModel,
                                     ResourceLoader resourceLoader) {
        this.vectorStore = vectorStore;
        this.vectorStoreRepository = vectorStoreRepository;
        this.embeddingModel = embeddingModel;
        this.resourceLoader = resourceLoader;
    }

    public int ingestDocument(String documentPath, String documentName) {
        try {
            Resource resource = resourceLoader.getResource("file:" + documentPath);
            String content = resource.getContentAsString(StandardCharsets.UTF_8);

            // Create text splitter
            TokenTextSplitter splitter = new TokenTextSplitter(chunkSize, chunkOverlap, 0, 100, true);
            List<Document> documents = splitter.apply(new TextReader(resource).get());

            int chunkCount = 0;
            for (int i = 0; i < documents.size(); i++) {
                Document doc = documents.get(i);
                float[] embedding = embeddingModel.embed(doc.getContent());

                VectorStore vectorStoreEntity = VectorStore.builder()
                        .id(UUID.randomUUID())
                        .content(doc.getContent())
                        .metadata(Map.of(
                                "documentName", documentName,
                                "chunkIndex", i,
                                "totalChunks", documents.size(),
                                "pageNumber", extractPageNumber(doc.getContent()),
                                "articleNumber", extractArticleNumber(doc.getContent())
                        ))
                        .embedding(embedding)
                        .build();

                vectorStoreRepository.save(vectorStoreEntity);
                chunkCount++;
            }

            return chunkCount;
        } catch (IOException e) {
            throw new RuntimeException("Failed to ingest document: " + documentPath, e);
        }
    }

    public int ingestTextContent(String content, String documentName) {
        // Create a temporary document from text content
        TokenTextSplitter splitter = new TokenTextSplitter(chunkSize, chunkOverlap, 0, 100, true);
        List<Document> documents = splitter.split(new Document(content));

        int chunkCount = 0;
        for (int i = 0; i < documents.size(); i++) {
            Document doc = documents.get(i);
            float[] embedding = embeddingModel.embed(doc.getContent());

            VectorStore vectorStoreEntity = VectorStore.builder()
                    .id(UUID.randomUUID())
                    .content(doc.getContent())
                    .metadata(Map.of(
                            "documentName", documentName,
                            "chunkIndex", i,
                            "totalChunks", documents.size(),
                            "pageNumber", extractPageNumber(doc.getContent()),
                            "articleNumber", extractArticleNumber(doc.getContent())
                    ))
                    .embedding(embedding)
                    .build();

            vectorStoreRepository.save(vectorStoreEntity);
            chunkCount++;
        }

        return chunkCount;
    }

    private String extractPageNumber(String content) {
        // Simple heuristic: look for "Trang" or "Page" patterns
        // In real implementation, this would come from PDF parser
        return "N/A";
    }

    private String extractArticleNumber(String content) {
        // Extract article number from content (e.g., "Điều 1:", "Điều 2:")
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("Điều\\s+(\\d+)");
        java.util.regex.Matcher matcher = pattern.matcher(content);
        if (matcher.find()) {
            return "Điều " + matcher.group(1);
        }
        return "N/A";
    }

    public void clearAllDocuments() {
        vectorStoreRepository.deleteAll();
    }
}