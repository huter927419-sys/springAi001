package com.example.springai;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 气象知识库 RAG 应用主类
 * Weather RAG Application Main Class
 * 
 * 提供基于 Spring AI 的气象知识库检索增强生成（RAG）服务
 * Provides Retrieval Augmented Generation (RAG) service for weather knowledge base based on Spring AI
 * 
 * 功能特性 / Features:
 * - 气象知识库检索：支持中文和英文关键词搜索
 *   Weather Knowledge Base Retrieval: Supports Chinese and English keyword search
 * - MCP 协议支持：通过 Model Context Protocol 暴露工具和资源
 *   MCP Protocol Support: Exposes tools and resources via Model Context Protocol
 * - n8n 工作流集成：支持通过 n8n 工作流调用 RAG 服务
 *   n8n Workflow Integration: Supports calling RAG service via n8n workflows
 * 
 * 技术栈 / Tech Stack:
 * - Spring Boot 3.2.0
 * - Spring AI 1.0.0-M6 (等待 1.1.0 完全同步后升级)
 *   Spring AI 1.0.0-M6 (Will upgrade to 1.1.0 after full synchronization)
 * - DeepSeek API (OpenAI 兼容接口)
 *   DeepSeek API (OpenAI compatible interface)
 * 
 * @author Spring AI Team
 * @version 1.0.0
 * @since 2024-11-15
 */
@SpringBootApplication
public class WeatherRagApplication {

    /**
     * 应用程序入口点
     * Application Entry Point
     * 
     * 启动 Spring Boot 应用，初始化所有组件和服务
     * Starts Spring Boot application and initializes all components and services
     * 
     * @param args 命令行参数 / Command line arguments
     */
    public static void main(String[] args) {
        SpringApplication.run(WeatherRagApplication.class, args);
    }
}

