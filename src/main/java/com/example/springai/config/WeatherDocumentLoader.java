package com.example.springai.config;

import com.example.springai.service.RagService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * 气象文档加载器
 * Weather Document Loader
 * 
 * 在应用启动时自动加载气象现象知识库到 RAG 系统
 * Automatically loads weather phenomena knowledge base into RAG system at application startup
 * 
 * 功能特性 / Features:
 * - 从 classpath 读取 weather-knowledge.txt 文件
 *   Reads weather-knowledge.txt file from classpath
 * - 解析文档内容，按段落分割
 *   Parses document content and splits by paragraphs
 * - 自动将文档添加到 RAG 服务
 *   Automatically adds documents to RAG service
 * 
 * 文档格式 / Document Format:
 * - 以空行或 # 开头的行作为文档分隔符
 *   Empty lines or lines starting with # are used as document separators
 * - 以数字开头的行（如 "1."）作为新文档的开始
 *   Lines starting with numbers (e.g., "1.") mark the start of a new document
 * - 最小文档长度为 50 个字符
 *   Minimum document length is 50 characters
 * 
 * @author Spring AI Team
 * @version 1.0.0
 * @since 2024-11-15
 */
@Component
public class WeatherDocumentLoader implements CommandLineRunner {

    /**
     * RAG 服务实例
     * RAG Service Instance
     * 
     * 用于添加加载的文档到知识库
     * Used for adding loaded documents to knowledge base
     */
    private final RagService ragService;

    /**
     * 构造函数
     * Constructor
     * 
     * @param ragService RAG 服务实例，由 Spring 自动注入
     *                   RAG service instance, automatically injected by Spring
     */
    @Autowired
    public WeatherDocumentLoader(RagService ragService) {
        this.ragService = ragService;
    }

    /**
     * 应用启动时执行
     * Execute on Application Startup
     * 
     * 实现 CommandLineRunner 接口，在 Spring Boot 应用启动完成后自动执行
     * Implements CommandLineRunner interface, automatically executes after Spring Boot application startup
     * 
     * 执行流程 / Execution Flow:
     * 1. 从 classpath 读取 weather-knowledge.txt 文件
     *    Read weather-knowledge.txt file from classpath
     * 2. 按行解析，识别文档边界
     *    Parse line by line, identify document boundaries
     * 3. 将解析的文档添加到 RAG 服务
     *    Add parsed documents to RAG service
     * 4. 输出加载结果
     *    Output loading results
     * 
     * @param args 命令行参数（未使用）
     *             Command line arguments (unused)
     */
    @Override
    public void run(String... args) {
        try {
            // 加载气象知识库文档
            // Load weather knowledge base documents
            ClassPathResource resource = new ClassPathResource("weather-knowledge.txt");
            
            List<String> documents = new ArrayList<>();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
                
                StringBuilder currentDoc = new StringBuilder();
                String line;
                
                while ((line = reader.readLine()) != null) {
                    line = line.trim();
                    
                    // 跳过空行和纯注释行
                    // Skip empty lines and pure comment lines
                    if (line.isEmpty() || line.equals("#")) {
                        // 如果当前文档有内容，保存它
                        // If current document has content, save it
                        if (currentDoc.length() > 50) { // 至少50个字符才保存 / At least 50 characters to save
                            documents.add(currentDoc.toString().trim());
                            currentDoc = new StringBuilder();
                        }
                        continue;
                    }
                    
                    // 跳过标题行（以#开头）
                    // Skip header lines (starting with #)
                    if (line.startsWith("#")) {
                        continue;
                    }
                    
                    // 如果是新的小节标题（以数字开头），开始新文档
                    // If it's a new section header (starting with number), start new document
                    if (line.matches("^\\d+\\..*") || line.matches("^###.*")) {
                        if (currentDoc.length() > 50) {
                            documents.add(currentDoc.toString().trim());
                            currentDoc = new StringBuilder();
                        }
                        // 将标题也加入文档
                        // Add header to document as well
                        currentDoc.append(line).append("。");
                        continue;
                    }
                    
                    // 添加内容到当前文档
                    // Add content to current document
                    if (currentDoc.length() > 0) {
                        currentDoc.append(" ");
                    }
                    currentDoc.append(line);
                }
                
                // 添加最后一个文档
                // Add the last document
                if (currentDoc.length() > 50) {
                    documents.add(currentDoc.toString().trim());
                }
            }
            
            // 将文档添加到 RAG 系统
            // Add documents to RAG system
            if (!documents.isEmpty()) {
                ragService.addDocuments(documents);
                System.out.println("✅ 已加载 " + documents.size() + " 条气象现象文档到 RAG 系统");
                // ✅ Loaded {count} weather phenomenon documents into RAG system
            } else {
                System.out.println("⚠️  未找到气象文档，使用默认文档");
                // ⚠️  No weather documents found, using default documents
            }
            
        } catch (Exception e) {
            System.err.println("❌ 加载气象文档失败: " + e.getMessage());
            // ❌ Failed to load weather documents: {error message}
            // 不阻止应用启动，使用默认文档
            // Don't prevent application startup, use default documents
        }
    }
}

