package com.example.springai.controller;

import com.example.springai.mcp.McpServer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * MCP (Model Context Protocol) Controller
 * MCP (Model Context Protocol) Controller
 * 
 * 提供 HTTP RESTful 接口来访问 MCP Server
 * Provides HTTP RESTful interfaces to access MCP Server
 * 
 * 功能特性 / Features:
 * - 将 MCP 协议封装为 RESTful API
 *   Encapsulates MCP protocol as RESTful API
 * - 支持 JSON-RPC 2.0 协议
 *   Supports JSON-RPC 2.0 protocol
 * - 提供简化的 HTTP 端点，方便外部系统调用
 *   Provides simplified HTTP endpoints for easy external system integration
 * 
 * API 端点 / API Endpoints:
 * - POST /api/mcp/rpc: 通用 JSON-RPC 端点
 *   POST /api/mcp/rpc: Generic JSON-RPC endpoint
 * - POST /api/mcp/initialize: 初始化 MCP 服务器
 *   POST /api/mcp/initialize: Initialize MCP server
 * - GET /api/mcp/tools: 列出所有可用工具
 *   GET /api/mcp/tools: List all available tools
 * - POST /api/mcp/tools/call: 调用工具
 *   POST /api/mcp/tools/call: Call tool
 * - GET /api/mcp/resources: 列出所有可用资源
 *   GET /api/mcp/resources: List all available resources
 * - POST /api/mcp/resources/read: 读取资源
 *   POST /api/mcp/resources/read: Read resource
 * - GET /api/mcp/ping: 健康检查
 *   GET /api/mcp/ping: Health check
 * 
 * @author Spring AI Team
 * @version 1.0.0
 * @since 2024-11-15
 */
@RestController
@RequestMapping("/api/mcp")
public class McpController {

    /**
     * MCP 服务器实例
     * MCP Server Instance
     * 
     * 用于处理所有 MCP 协议请求
     * Used for handling all MCP protocol requests
     */
    private final McpServer mcpServer;

    /**
     * 构造函数
     * Constructor
     * 
     * @param mcpServer MCP 服务器实例，由 Spring 自动注入
     *                   MCP server instance, automatically injected by Spring
     */
    @Autowired
    public McpController(McpServer mcpServer) {
        this.mcpServer = mcpServer;
    }

    /**
     * MCP JSON-RPC 端点
     * MCP JSON-RPC Endpoint
     * 
     * 处理所有 MCP 协议请求的通用端点
     * Generic endpoint for handling all MCP protocol requests
     * 
     * 请求体应为完整的 JSON-RPC 2.0 格式：
     * Request body should be in complete JSON-RPC 2.0 format:
     * {
     *   "jsonrpc": "2.0",
     *   "id": 1,
     *   "method": "tools/list",
     *   "params": {}
     * }
     * 
     * @param request JSON-RPC 2.0 格式的请求映射
     *                Request map in JSON-RPC 2.0 format
     * @return JSON-RPC 2.0 格式的响应映射
     *         Response map in JSON-RPC 2.0 format
     */
    @PostMapping("/rpc")
    public Map<String, Object> handleRpc(@RequestBody Map<String, Object> request) {
        return mcpServer.handleRequest(request);
    }

    /**
     * 初始化 MCP 服务器
     * Initialize MCP Server
     * 
     * 初始化 MCP 服务器并返回服务器信息
     * Initializes MCP server and returns server information
     * 
     * @param params 初始化参数（可选）
     *               Initialization parameters (optional)
     * @return 初始化结果，包含协议版本、能力和服务器信息
     *         Initialization result containing protocol version, capabilities, and server info
     */
    @PostMapping("/initialize")
    public Map<String, Object> initialize(@RequestBody(required = false) Map<String, Object> params) {
        if (params == null) {
            params = Map.of();
        }
        Map<String, Object> request = Map.of(
                "jsonrpc", "2.0",
                "id", 1,
                "method", "initialize",
                "params", params
        );
        return mcpServer.handleRequest(request);
    }

    /**
     * 列出所有可用的工具
     * List All Available Tools
     * 
     * 返回所有已注册的 MCP 工具列表
     * Returns list of all registered MCP tools
     * 
     * @return 工具列表响应，包含 tools 数组
     *         Tools list response containing tools array
     */
    @GetMapping("/tools")
    public Map<String, Object> listTools() {
        Map<String, Object> request = Map.of(
                "jsonrpc", "2.0",
                "id", 1,
                "method", "tools/list",
                "params", Map.of()
        );
        return mcpServer.handleRequest(request);
    }

    /**
     * 调用工具
     * Call Tool
     * 
     * 执行指定的 MCP 工具
     * Executes the specified MCP tool
     * 
     * 请求格式 / Request Format:
     * {
     *   "name": "rag_search",
     *   "arguments": {
     *     "query": "台风",
     *     "topK": 2
     *   }
     * }
     * 
     * @param request 工具调用请求，包含 name 和 arguments
     *                Tool call request containing name and arguments
     * @return 工具执行结果，格式化为 MCP 响应格式
     *         Tool execution result formatted as MCP response format
     */
    @PostMapping("/tools/call")
    public Map<String, Object> callTool(@RequestBody Map<String, Object> request) {
        Map<String, Object> rpcRequest = Map.of(
                "jsonrpc", "2.0",
                "id", request.getOrDefault("id", 1),
                "method", "tools/call",
                "params", Map.of(
                        "name", request.get("name"),
                        "arguments", request.getOrDefault("arguments", Map.of())
                )
        );
        return mcpServer.handleRequest(rpcRequest);
    }

    /**
     * 列出所有可用的资源
     * List All Available Resources
     * 
     * 返回所有已注册的 MCP 资源列表
     * Returns list of all registered MCP resources
     * 
     * @return 资源列表响应，包含 resources 数组
     *         Resources list response containing resources array
     */
    @GetMapping("/resources")
    public Map<String, Object> listResources() {
        Map<String, Object> request = Map.of(
                "jsonrpc", "2.0",
                "id", 1,
                "method", "resources/list",
                "params", Map.of()
        );
        return mcpServer.handleRequest(request);
    }

    /**
     * 读取资源
     * Read Resource
     * 
     * 根据资源 URI 读取资源内容
     * Reads resource content based on resource URI
     * 
     * 请求格式 / Request Format:
     * {
     *   "uri": "rag://stats"
     * }
     * 
     * @param request 资源读取请求，包含 uri 字段
     *                Resource read request containing uri field
     * @return 资源内容响应，包含 contents 数组
     *         Resource content response containing contents array
     */
    @PostMapping("/resources/read")
    public Map<String, Object> readResource(@RequestBody Map<String, Object> request) {
        Map<String, Object> rpcRequest = Map.of(
                "jsonrpc", "2.0",
                "id", request.getOrDefault("id", 1),
                "method", "resources/read",
                "params", Map.of("uri", request.get("uri"))
        );
        return mcpServer.handleRequest(rpcRequest);
    }

    /**
     * Ping 端点 - 检查服务器状态
     * Ping Endpoint - Check Server Status
     * 
     * 用于健康检查和服务器状态验证
     * Used for health check and server status verification
     * 
     * @return 包含状态信息的响应映射
     *         Response map containing status information
     */
    @GetMapping("/ping")
    public Map<String, Object> ping() {
        Map<String, Object> request = Map.of(
                "jsonrpc", "2.0",
                "id", 1,
                "method", "ping",
                "params", Map.of()
        );
        return mcpServer.handleRequest(request);
    }
}

