package com.example.springai.service;

import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * RAG (Retrieval Augmented Generation) 服务
 * RAG (Retrieval Augmented Generation) Service
 * 
 * 提供文档检索和搜索功能，支持中文和英文关键词匹配
 * Provides document retrieval and search functionality, supports Chinese and English keyword matching
 * 
 * 当前实现 / Current Implementation:
 * - 使用关键词匹配算法（简化版实现）
 *   Uses keyword matching algorithm (simplified implementation)
 * - 支持中英文混合查询
 *   Supports mixed Chinese and English queries
 * - 基于文档内容相关性评分排序
 *   Sorts results based on document content relevance scoring
 * 
 * 升级计划 / Upgrade Plan:
 * - Spring AI 1.1.0 的 vector-store 核心接口已可用
 *   Spring AI 1.1.0 vector-store core interface is available
 * - 但 simple-vector-store 和 embedding 的 1.1.0 版本还在同步中
 *   But simple-vector-store and embedding 1.1.0 versions are still being synchronized
 * - 等待所有依赖同步后，将升级到真正的向量数据库实现
 *   Will upgrade to real vector database implementation after all dependencies are synchronized
 * 
 * 升级后的实现将使用 / Future Implementation Will Use:
 * - VectorStore 接口：标准化的向量存储接口
 *   VectorStore Interface: Standardized vector storage interface
 * - EmbeddingClient：进行文本向量化
 *   EmbeddingClient: For text vectorization
 * - SimpleVectorStore 或 Chroma/Pinecone 等向量数据库
 *   SimpleVectorStore or Chroma/Pinecone vector databases
 * 
 * @author Spring AI Team
 * @version 1.0.0
 * @since 2024-11-15
 */
@Service
public class RagService {

    /**
     * 文档存储列表
     * Document storage list
     * 
     * 存储所有加载的气象知识库文档
     * Stores all loaded weather knowledge base documents
     */
    private final List<Document> documents;

    /**
     * 构造函数
     * Constructor
     * 
     * 初始化文档存储并加载文档
     * Initializes document storage and loads documents
     */
    public RagService() {
        this.documents = new ArrayList<>();
        initializeDocuments();
    }
    
    /**
     * 内部文档类
     * Internal Document Class
     * 
     * 表示一个文档实体，包含内容和唯一标识符
     * Represents a document entity with content and unique identifier
     */
    private static class Document {
        /**
         * 文档内容
         * Document content
         */
        private final String content;
        
        /**
         * 文档唯一标识符
         * Document unique identifier
         */
        private final String id;
        
        /**
         * 构造函数
         * Constructor
         * 
         * @param content 文档内容 / Document content
         */
        public Document(String content) {
            this.content = content;
            this.id = UUID.randomUUID().toString();
        }
        
        /**
         * 获取文档内容
         * Get document content
         * 
         * @return 文档内容 / Document content
         */
        public String getContent() {
            return content;
        }
        
        /**
         * 获取文档 ID
         * Get document ID
         * 
         * @return 文档唯一标识符 / Document unique identifier
         */
        public String getId() {
            return id;
        }
    }

    /**
     * 初始化文档
     * Initialize Documents
     * 
     * 注意：气象文档会通过 WeatherDocumentLoader 自动加载
     * Note: Weather documents are automatically loaded via WeatherDocumentLoader
     * 
     * 此方法为空实现，实际文档加载由 WeatherDocumentLoader 在应用启动时完成
     * This method is empty, actual document loading is done by WeatherDocumentLoader at application startup
     */
    private void initializeDocuments() {
        // 文档通过 WeatherDocumentLoader 自动加载，此处不添加默认文档
        // Documents are automatically loaded via WeatherDocumentLoader, no default documents here
    }

    /**
     * 添加文档到存储
     * Add Document to Storage
     * 
     * 将单个文档添加到知识库中
     * Adds a single document to the knowledge base
     * 
     * @param content 文档内容 / Document content
     */
    public void addDocument(String content) {
        documents.add(new Document(content));
    }

    /**
     * 添加多个文档
     * Add Multiple Documents
     * 
     * 批量添加文档到知识库中
     * Batch adds documents to the knowledge base
     * 
     * @param contents 文档内容列表 / List of document contents
     */
    public void addDocuments(List<String> contents) {
        contents.forEach(this::addDocument);
    }

    /**
     * 搜索相关文档
     * Search Relevant Documents
     * 
     * 根据查询字符串搜索最相关的文档
     * Searches for the most relevant documents based on query string
     * 
     * 当前实现：使用关键词匹配算法
     * Current Implementation: Uses keyword matching algorithm
     * 升级后：将使用向量相似度搜索（待 Spring AI 1.1.0 完全同步后）
     * Future: Will use vector similarity search (after Spring AI 1.1.0 full synchronization)
     * 
     * 算法流程 / Algorithm Flow:
     * 1. 提取查询关键词（支持中英文）
     *    Extract query keywords (supports Chinese and English)
     * 2. 计算每个文档的相关性得分
     *    Calculate relevance score for each document
     * 3. 按得分降序排序
     *    Sort by score in descending order
     * 4. 返回前 topK 个文档
     *    Return top K documents
     * 
     * @param query 搜索查询字符串 / Search query string
     * @param topK 返回文档数量 / Number of documents to return
     * @return 相关文档列表，按相关性排序 / List of relevant documents, sorted by relevance
     */
    public List<Document> search(String query, int topK) {
        // 改进的查询词提取：支持中文和英文
        // Improved query word extraction: supports Chinese and English
        List<String> queryWords = extractQueryWords(query);
        String lowerQuery = query.toLowerCase();
        
        return documents.stream()
                .map(doc -> {
                    String content = doc.getContent();
                    String lowerContent = content.toLowerCase();
                    long score = calculateScore(lowerContent, queryWords, lowerQuery);
                    return new AbstractMap.SimpleEntry<>(doc, score);
                })
                .filter(entry -> entry.getValue() > 0)  // 只保留得分大于0的文档 / Only keep documents with score > 0
                .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))  // 按得分降序排序 / Sort by score descending
                .limit(topK)  // 限制返回数量 / Limit return count
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }
    
    /**
     * 提取查询词
     * Extract Query Words
     * 
     * 从查询字符串中提取关键词，支持中英文混合
     * Extracts keywords from query string, supports mixed Chinese and English
     * 
     * 处理策略 / Processing Strategy:
     * - 中文：提取完整词组、单个字符、2-3字常见词组
     *   Chinese: Extract complete phrases, single characters, 2-3 character common phrases
     * - 英文：按空格分割，保留原大小写和小写形式
     *   English: Split by spaces, keep original case and lowercase
     * 
     * @param query 查询字符串 / Query string
     * @return 提取的关键词列表 / List of extracted keywords
     */
    private List<String> extractQueryWords(String query) {
        List<String> words = new ArrayList<>();
        String trimmed = query.trim();
        
        if (trimmed.isEmpty()) {
            return words;
        }
        
        // 先按空格分割（英文单词）
        // First split by spaces (for English words)
        String[] parts = trimmed.split("\\s+");
        for (String part : parts) {
            if (!part.isEmpty()) {
                // 对于中文，尝试提取每个字符和常见词组
                // For Chinese, extract each character and common phrases
                if (containsChinese(part)) {
                    // 添加完整词组（保持原大小写）
                    // Add complete phrase (keep original case)
                    words.add(part);
                    words.add(part.toLowerCase());
                    // 添加每个字符（支持部分匹配）
                    // Add each character (supports partial matching)
                    for (char c : part.toCharArray()) {
                        if (c >= 0x4e00 && c <= 0x9fff) { // 中文字符范围 / Chinese character range
                            words.add(String.valueOf(c));
                        }
                    }
                    // 添加2-3字的常见词组
                    // Add 2-3 character common phrases
                    if (part.length() >= 2) {
                        for (int i = 0; i <= part.length() - 2; i++) {
                            String sub = part.substring(i, Math.min(i + 3, part.length()));
                            if (sub.length() >= 2) {
                                words.add(sub);
                                words.add(sub.toLowerCase());
                            }
                        }
                    }
                } else {
                    // 英文单词直接添加（原大小写和小写）
                    // English words directly added (original case and lowercase)
                    words.add(part);
                    words.add(part.toLowerCase());
                }
            }
        }
        return words;
    }
    
    /**
     * 判断是否包含中文字符
     * Check if String Contains Chinese Characters
     * 
     * 检查字符串中是否包含中文字符（Unicode 范围：0x4e00-0x9fff）
     * Checks if string contains Chinese characters (Unicode range: 0x4e00-0x9fff)
     * 
     * @param str 待检查的字符串 / String to check
     * @return 如果包含中文字符返回 true，否则返回 false
     *         Returns true if contains Chinese characters, false otherwise
     */
    private boolean containsChinese(String str) {
        return str.chars().anyMatch(c -> c >= 0x4e00 && c <= 0x9fff);
    }
    
    /**
     * 计算文档相关性得分
     * Calculate Document Relevance Score
     * 
     * 根据查询字符串和关键词计算文档的相关性得分
     * Calculates document relevance score based on query string and keywords
     * 
     * 评分规则 / Scoring Rules:
     * - 完整查询匹配：100 分（最高优先级）
     *   Full query match: 100 points (highest priority)
     * - 长关键词匹配（≥3字符）：10 分
     *   Long keyword match (≥3 characters): 10 points
     * - 中等关键词匹配（2字符）：5 分
     *   Medium keyword match (2 characters): 5 points
     * - 短关键词匹配（1字符）：1 分
     *   Short keyword match (1 character): 1 point
     * 
     * @param lowerContent 文档内容（小写） / Document content (lowercase)
     * @param queryWords 查询关键词列表 / List of query keywords
     * @param lowerQuery 完整查询字符串（小写） / Complete query string (lowercase)
     * @return 相关性得分，分数越高表示相关性越高
     *         Relevance score, higher score indicates higher relevance
     */
    private long calculateScore(String lowerContent, List<String> queryWords, String lowerQuery) {
        long score = 0;
        
        // 完整查询匹配（最高分）
        // Full query match (highest score)
        if (lowerContent.contains(lowerQuery)) {
            score += 100;
        }
        
        // 查询词匹配
        // Query word matching
        for (String word : queryWords) {
            String lowerWord = word.toLowerCase();
            if (lowerContent.contains(lowerWord)) {
                // 长词匹配得分更高
                // Longer words get higher scores
                if (word.length() >= 3) {
                    score += 10;
                } else if (word.length() >= 2) {
                    score += 5;
                } else {
                    score += 1;
                }
            }
        }
        
        return score;
    }

    /**
     * 搜索并返回文本内容
     * Search and Return Text Content
     * 
     * 搜索相关文档并返回文档的文本内容列表
     * Searches for relevant documents and returns list of document text contents
     * 
     * @param query 搜索查询字符串 / Search query string
     * @param topK 返回文档数量 / Number of documents to return
     * @return 文档文本内容列表 / List of document text contents
     */
    public List<String> searchText(String query, int topK) {
        return search(query, topK).stream()
                .map(Document::getContent)
                .collect(Collectors.toList());
    }

    /**
     * 搜索并格式化为上下文
     * Search and Format as Context
     * 
     * 搜索相关文档并将结果格式化为上下文字符串，用于 AI 生成
     * Searches for relevant documents and formats results as context string for AI generation
     * 
     * @param query 搜索查询字符串 / Search query string
     * @param topK 返回文档数量 / Number of documents to return
     * @return 格式化的上下文字符串，多个文档用双换行符分隔
     *         Formatted context string, multiple documents separated by double newlines
     */
    public String searchAsContext(String query, int topK) {
        List<String> results = searchText(query, topK);
        if (results.isEmpty()) {
            return "未找到相关文档";  // No relevant documents found
        }
        return String.join("\n\n", results);
    }

    /**
     * 获取向量存储统计信息
     * Get Vector Store Statistics
     * 
     * 返回当前 RAG 系统的统计信息，包括存储类型、文档数量等
     * Returns current RAG system statistics, including storage type, document count, etc.
     * 
     * @return 统计信息映射，包含类型、文档数量、升级状态等
     *         Statistics map containing type, document count, upgrade status, etc.
     */
    public Map<String, Object> getStats() {
        return Map.of(
                "type", "KeywordMatch (简化实现)",  // KeywordMatch (Simplified Implementation)
                "documentCount", documents.size(),
                "note", "当前使用关键词匹配。等待 1.1.0 完全同步后，将升级到真正的向量数据库。",  // Currently using keyword matching. Will upgrade to real vector database after 1.1.0 full synchronization.
                "upgradeStatus", Map.of(
                        "vector-store-core", "1.1.0 已可用 ✅",  // 1.1.0 Available ✅
                        "simple-vector-store", "1.1.0 同步中 ⏳",  // 1.1.0 Syncing ⏳
                        "openai-embedding", "1.1.0 同步中 ⏳"  // 1.1.0 Syncing ⏳
                )
        );
    }
}
