package com.example.springai.mcp;

import com.example.springai.service.RagService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * MCP (Model Context Protocol) Server 实现
 * MCP (Model Context Protocol) Server Implementation
 * 
 * MCP 是一个开放标准，用于标准化 AI 系统与外部工具、系统和数据源的集成。
 * MCP is an open standard for standardizing the integration of AI systems with external tools, systems, and data sources.
 * 
 * 本实现提供 / This Implementation Provides:
 * 1. Tools - 将 RAG 搜索暴露为 MCP 工具
 *    Tools - Exposes RAG search as MCP tools
 * 2. Resources - 将气象知识库等暴露为 MCP 资源
 *    Resources - Exposes weather knowledge base as MCP resources
 * 3. JSON-RPC 2.0 协议支持
 *    JSON-RPC 2.0 Protocol Support
 * 
 * 支持的 MCP 方法 / Supported MCP Methods:
 * - initialize: 初始化 MCP 服务器
 *   initialize: Initialize MCP server
 * - tools/list: 列出所有可用工具
 *   tools/list: List all available tools
 * - tools/call: 调用工具（rag_search, rag_add_document）
 *   tools/call: Call tools (rag_search, rag_add_document)
 * - resources/list: 列出所有可用资源
 *   resources/list: List all available resources
 * - resources/read: 读取资源内容
 *   resources/read: Read resource content
 * - ping: 健康检查
 *   ping: Health check
 * 
 * @author Spring AI Team
 * @version 1.0.0
 * @since 2024-11-15
 */
@Service
public class McpServer {

    /**
     * JSON 对象映射器
     * JSON Object Mapper
     * 
     * 用于序列化和反序列化 JSON 数据
     * Used for serializing and deserializing JSON data
     */
    private final ObjectMapper objectMapper;
    
    /**
     * RAG 服务实例
     * RAG Service Instance
     * 
     * 用于执行文档搜索和添加操作
     * Used for executing document search and add operations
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
    public McpServer(RagService ragService) {
        this.objectMapper = new ObjectMapper();
        this.ragService = ragService;
    }

    /**
     * 处理 MCP 请求
     * Handle MCP Request
     * 
     * 处理 JSON-RPC 2.0 格式的 MCP 协议请求
     * Handles MCP protocol requests in JSON-RPC 2.0 format
     * 
     * 请求格式 / Request Format:
     * {
     *   "jsonrpc": "2.0",
     *   "id": 1,
     *   "method": "tools/list",
     *   "params": {}
     * }
     * 
     * 响应格式 / Response Format:
     * {
     *   "jsonrpc": "2.0",
     *   "id": 1,
     *   "result": {...} 或 "error": {...}
     * }
     * 
     * @param request MCP 请求映射，包含 method、id、params 等字段
     *                MCP request map containing method, id, params, etc.
     * @return MCP 响应映射，包含 jsonrpc、id、result 或 error
     *         MCP response map containing jsonrpc, id, result or error
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> handleRequest(Map<String, Object> request) {
        String method = (String) request.get("method");
        Object id = request.get("id");
        Map<String, Object> params = (Map<String, Object>) request.getOrDefault("params", new HashMap<>());

        Map<String, Object> response = new HashMap<>();
        response.put("jsonrpc", "2.0");
        response.put("id", id);

        try {
            Object result = switch (method) {
                case "initialize" -> handleInitialize(params);
                case "tools/list" -> handleToolsList();
                case "tools/call" -> handleToolsCall(params);
                case "resources/list" -> handleResourcesList();
                case "resources/read" -> handleResourcesRead(params);
                case "ping" -> Map.of("status", "pong");
                default -> throw new IllegalArgumentException("Unknown method: " + method);
            };
            response.put("result", result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("code", -32603);
            error.put("message", e.getMessage());
            response.put("error", error);
        }

        return response;
    }

    /**
     * 初始化 MCP 服务器
     * Initialize MCP Server
     * 
     * 返回服务器的协议版本、能力和服务器信息
     * Returns server protocol version, capabilities, and server information
     * 
     * @param params 初始化参数（当前未使用）
     *                Initialization parameters (currently unused)
     * @return 初始化结果，包含协议版本、能力和服务器信息
     *         Initialization result containing protocol version, capabilities, and server info
     */
    private Map<String, Object> handleInitialize(Map<String, Object> params) {
        Map<String, Object> result = new HashMap<>();
        result.put("protocolVersion", "2024-11-05");
        result.put("capabilities", Map.of(
                "tools", Map.of(),
                "resources", Map.of()
        ));
        result.put("serverInfo", Map.of(
                "name", "weather-rag-mcp-server",
                "version", "1.0.0"
        ));
        return result;
    }

    /**
     * 列出所有可用的工具
     * List All Available Tools
     * 
     * 返回所有已注册的 MCP 工具列表，包括工具名称、描述和参数定义
     * Returns list of all registered MCP tools, including tool name, description, and parameter definitions
     * 
     * 当前可用工具 / Currently Available Tools:
     * - rag_search: 气象知识库搜索工具
     *   rag_search: Weather knowledge base search tool
     * - rag_add_document: 添加文档到知识库工具
     *   rag_add_document: Add document to knowledge base tool
     * 
     * @return 工具列表响应，包含 tools 数组
     *         Tools list response containing tools array
     */
    private Map<String, Object> handleToolsList() {
        List<Map<String, Object>> tools = new ArrayList<>();

        // RAG 搜索工具
        tools.add(createTool(
                "rag_search",
                "气象知识库搜索",
                "在气象知识库中搜索相关文档，支持中文和英文查询",
                List.of(
                        createParameter("query", "string", "搜索查询（支持中文关键词）"),
                        createParameter("topK", "integer", "返回文档数量（默认 3）")
                )
        ));
        tools.add(createTool(
                "rag_add_document",
                "添加文档到知识库",
                "向气象知识库添加新文档",
                List.of(createParameter("content", "string", "文档内容"))
        ));

        Map<String, Object> result = new HashMap<>();
        result.put("tools", tools);
        return result;
    }

    /**
     * 调用工具
     * Call Tool
     * 
     * 执行指定的 MCP 工具并返回结果
     * Executes the specified MCP tool and returns the result
     * 
     * 支持的工具 / Supported Tools:
     * - rag_search: 在气象知识库中搜索相关文档
     *   rag_search: Search for relevant documents in weather knowledge base
     *   参数 / Parameters:
     *     - query (string): 搜索查询字符串
     *       query (string): Search query string
     *     - topK (integer): 返回文档数量，默认 3
     *       topK (integer): Number of documents to return, default 3
     * 
     * - rag_add_document: 添加新文档到知识库
     *   rag_add_document: Add new document to knowledge base
     *   参数 / Parameters:
     *     - content (string): 文档内容
     *       content (string): Document content
     * 
     * @param params 工具调用参数，包含 name 和 arguments
     *               Tool call parameters containing name and arguments
     * @return 工具执行结果，格式化为 MCP 响应格式
     *         Tool execution result formatted as MCP response format
     * @throws IllegalArgumentException 如果工具名称未知
     *                                  If tool name is unknown
     */
    @SuppressWarnings("unchecked")
    private Map<String, Object> handleToolsCall(Map<String, Object> params) {
        String name = (String) params.get("name");
        Map<String, Object> arguments = (Map<String, Object>) params.getOrDefault("arguments", new HashMap<>());

        Object result = switch (name) {
            // RAG 搜索工具
            case "rag_search" -> {
                String query = (String) arguments.get("query");
                int topK = arguments.containsKey("topK") 
                    ? ((Number) arguments.get("topK")).intValue() 
                    : 3;
                List<String> docs = ragService.searchText(query, topK);
                Map<String, Object> ragResult = new HashMap<>();
                ragResult.put("query", query);
                ragResult.put("count", docs.size());
                ragResult.put("documents", docs);
                yield ragResult;
            }
            case "rag_add_document" -> {
                String content = (String) arguments.get("content");
                ragService.addDocument(content);
                Map<String, Object> addResult = new HashMap<>();
                addResult.put("success", true);
                addResult.put("message", "文档已添加到气象知识库");
                yield addResult;
            }

            default -> throw new IllegalArgumentException("Unknown tool: " + name);
        };

        Map<String, Object> response = new HashMap<>();
        response.put("content", List.of(
                Map.of(
                        "type", "text",
                        "text", objectMapper.valueToTree(result).toString()
                )
        ));
        return response;
    }

    /**
     * 列出所有可用的资源
     * List All Available Resources
     * 
     * 返回所有已注册的 MCP 资源列表，包括资源 URI、名称和描述
     * Returns list of all registered MCP resources, including resource URI, name, and description
     * 
     * 当前可用资源 / Currently Available Resources:
     * - rag://stats: 气象知识库统计信息（JSON 格式）
     *   rag://stats: Weather knowledge base statistics (JSON format)
     * - weather://knowledge: 气象知识库描述信息（文本格式）
     *   weather://knowledge: Weather knowledge base description (text format)
     * 
     * @return 资源列表响应，包含 resources 数组
     *         Resources list response containing resources array
     */
    private Map<String, Object> handleResourcesList() {
        List<Map<String, Object>> resources = new ArrayList<>();

        // 气象知识库统计信息
        resources.add(createResource(
                "rag://stats",
                "气象知识库统计信息",
                "气象知识库的统计信息，包括文档数量、类型等",
                "application/json"
        ));

        // 气象知识库
        resources.add(createResource(
                "weather://knowledge",
                "气象知识库",
                "包含各种气象现象的知识库文档",
                "text/plain"
        ));

        Map<String, Object> result = new HashMap<>();
        result.put("resources", resources);
        return result;
    }

    /**
     * 读取资源
     * Read Resource
     * 
     * 根据资源 URI 读取资源内容
     * Reads resource content based on resource URI
     * 
     * 支持的资源 URI / Supported Resource URIs:
     * - rag://stats: 返回 RAG 系统统计信息
     *   rag://stats: Returns RAG system statistics
     * - weather://knowledge: 返回气象知识库描述信息
     *   weather://knowledge: Returns weather knowledge base description
     * 
     * @param params 资源读取参数，包含 uri 字段
     *               Resource read parameters containing uri field
     * @return 资源内容响应，包含 contents 数组
     *         Resource content response containing contents array
     * @throws IllegalArgumentException 如果资源 URI 未知
     *                                  If resource URI is unknown
     */
    private Map<String, Object> handleResourcesRead(Map<String, Object> params) {
        String uri = (String) params.get("uri");

        Map<String, Object> result = new HashMap<>();

        if (uri.startsWith("rag://stats")) {
            Map<String, Object> stats = ragService.getStats();
            result.put("contents", List.of(
                    Map.of(
                            "uri", uri,
                            "mimeType", "application/json",
                            "text", objectMapper.valueToTree(stats).toString()
                    )
            ));
        } else if (uri.startsWith("weather://knowledge")) {
            // 返回气象知识库的简要信息
            String info = String.format(
                    "气象知识库包含各种气象现象的详细说明，包括台风、暴雨、冰雹、大雾等。\n" +
                    "可通过 RAG 搜索工具查询具体信息。"
            );
            result.put("contents", List.of(
                    Map.of(
                            "uri", uri,
                            "mimeType", "text/plain",
                            "text", info
                    )
            ));
        } else {
            throw new IllegalArgumentException("Unknown resource: " + uri);
        }

        return result;
    }

    /**
     * 创建工具定义
     * Create Tool Definition
     * 
     * 根据提供的参数创建符合 MCP 规范的工具定义对象
     * Creates a tool definition object conforming to MCP specification based on provided parameters
     * 
     * @param name 工具名称（唯一标识符）
     *             Tool name (unique identifier)
     * @param displayName 工具显示名称（可选，当前未使用）
     *                    Tool display name (optional, currently unused)
     * @param description 工具描述
     *                    Tool description
     * @param parameters 工具参数列表
     *                   List of tool parameters
     * @return 工具定义映射，包含 name、description 和 inputSchema
     *         Tool definition map containing name, description, and inputSchema
     */
    private Map<String, Object> createTool(String name, String displayName, String description, List<Map<String, Object>> parameters) {
        Map<String, Object> tool = new HashMap<>();
        tool.put("name", name);
        tool.put("description", description);
        
        Map<String, Object> inputSchema = new HashMap<>();
        inputSchema.put("type", "object");
        inputSchema.put("properties", parameters.stream()
                .collect(Collectors.toMap(
                        p -> (String) p.get("name"),
                        p -> Map.of(
                                "type", p.get("type"),
                                "description", p.get("description")
                        )
                )));
        
        List<String> required = parameters.stream()
                .map(p -> (String) p.get("name"))
                .collect(Collectors.toList());
        inputSchema.put("required", required);
        
        tool.put("inputSchema", inputSchema);
        return tool;
    }

    /**
     * 创建参数定义
     * Create Parameter Definition
     * 
     * 创建工具参数的标准化定义
     * Creates standardized definition for tool parameters
     * 
     * @param name 参数名称
     *             Parameter name
     * @param type 参数类型（string、integer、number、boolean 等）
     *             Parameter type (string, integer, number, boolean, etc.)
     * @param description 参数描述
     *                     Parameter description
     * @return 参数定义映射，包含 name、type 和 description
     *         Parameter definition map containing name, type, and description
     */
    private Map<String, Object> createParameter(String name, String type, String description) {
        Map<String, Object> param = new HashMap<>();
        param.put("name", name);
        param.put("type", type);
        param.put("description", description);
        return param;
    }

    /**
     * 创建资源定义
     * Create Resource Definition
     * 
     * 创建 MCP 资源的标准化定义
     * Creates standardized definition for MCP resources
     * 
     * @param uri 资源 URI（唯一标识符）
     *            Resource URI (unique identifier)
     * @param name 资源名称
     *              Resource name
     * @param description 资源描述
     *                    Resource description
     * @param mimeType 资源 MIME 类型（如 application/json、text/plain）
     *                 Resource MIME type (e.g., application/json, text/plain)
     * @return 资源定义映射，包含 uri、name、description 和 mimeType
     *         Resource definition map containing uri, name, description, and mimeType
     */
    private Map<String, Object> createResource(String uri, String name, String description, String mimeType) {
        Map<String, Object> resource = new HashMap<>();
        resource.put("uri", uri);
        resource.put("name", name);
        resource.put("description", description);
        resource.put("mimeType", mimeType);
        return resource;
    }
}

