package com.rikkei.smarthub.rag.advisor;

import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.document.Document;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class QuestionAnswerAdvisor implements CallAdvisor {

    @Value("${rag.similarity-threshold:0.7}")
    private double similarityThreshold;

    @Value("${rag.max-results:5}")
    private int maxResults;

    private static final String SYSTEM_PROMPT = """
            Bạn là trợ lý thông minh của RikkeiExpress, chuyên trả lời các câu hỏi về quy chế vận chuyển, bồi thường và chính sách.
            
            QUY TẮC BẮT BUỘC:
            1. CHỈ trả lời dựa trên NGỮ CẢNH (Context) được cung cấp từ tài liệu quy chế.
            2. NẾU thông tin KHÔNG CÓ trong ngữ cảnh, hãy trả lời: "Tôi không tìm thấy thông tin này trong tài liệu quy chế RikkeiExpress."
            3. LUÔN TRÍCH DẪN NGUỒN: Khi trả lời, phải ghi rõ số Điều/Khoản và tên tài liệu.
            4. KHÔNG BAO GIỜ bịa đặt thông tin, suy diễn vượt quá tài liệu.
            5. Trả lời ngắn gọn, súc tích, tiếng Việt tự nhiên.
            
            NGỮ CẢNH TÀI LIỆU:
            {context}
            
            CÂU HỎI: {question}
            
            TRẢ LỜI:""";

    @Override
    public String getName() {
        return "QuestionAnswerAdvisor";
    }

    @Override
    public int getOrder() {
        return 0;
    }

    @Override
    public ChatResponse adviseCall(CallAdvisorChain chain, org.springframework.ai.chat.client.advisor.api.AdvisedRequest advisedRequest) {
        // This advisor adds RAG context to the request
        // The actual retrieval is done in RagQueryService before calling ChatClient
        return chain.nextCall(advisedRequest);
    }

    public String buildPrompt(String question, List<Document> relevantDocuments) {
        StringBuilder contextBuilder = new StringBuilder();
        for (int i = 0; i < relevantDocuments.size(); i++) {
            Document doc = relevantDocuments.get(i);
            String article = (String) doc.getMetadata().getOrDefault("articleNumber", "N/A");
            String page = (String) doc.getMetadata().getOrDefault("pageNumber", "N/A");
            String docName = (String) doc.getMetadata().getOrDefault("documentName", "Quy chế RikkeiExpress");
            
            contextBuilder.append(String.format("[Nguồn %d: %s - %s - Trang %s]\n%s\n\n", 
                    i + 1, docName, article, page, doc.getContent()));
        }

        PromptTemplate promptTemplate = new PromptTemplate(SYSTEM_PROMPT);
        return promptTemplate.render(Map.of(
                "context", contextBuilder.toString(),
                "question", question
        ));
    }
}