# 气象知识库 RAG 服务

基于 Spring AI 的气象知识检索增强生成（RAG）系统，提供气象知识库搜索服务，支持通过 MCP 协议和 n8n 工作流访问。

## 功能特性

- ✅ **气象知识库** - 包含 563 行气象现象知识（155条文档）
- ✅ **RAG 搜索** - 支持中文关键词搜索
- ✅ **MCP 协议** - 标准化的 Model Context Protocol 支持
- ✅ **n8n 集成** - 通过 n8n 工作流自动化访问
- ✅ **RESTful API** - 提供 HTTP API 接口

## 技术栈

- **Spring Boot** 3.2.0
- **Spring AI** 1.0.0-M6
- **DeepSeek** API（OpenAI 兼容）
- **MCP** (Model Context Protocol)
- **n8n** 工作流自动化

## 项目结构

```
src/main/java/com/example/springai/
├── WeatherRagApplication.java      # 主应用类
├── config/
│   └── WeatherDocumentLoader.java  # 气象文档加载器
├── controller/
│   └── McpController.java          # MCP 协议控制器
├── mcp/
│   └── McpServer.java              # MCP 服务器实现
└── service/
    └── RagService.java             # RAG 服务

src/main/resources/
└── weather-knowledge.txt           # 气象知识库（563行）

n8n-workflows/
└── weather-rag-workflow.json       # n8n 工作流
```

## 快速开始

### 1. 环境要求

- Java 17+
- Maven 3.6+

### 2. 配置

编辑 `src/main/resources/application.yml`：

```yaml
spring:
  ai:
    openai:
      api-key: your-deepseek-api-key
      base-url: https://api.deepseek.com
      chat:
        options:
          model: deepseek-chat
          temperature: 0.7

server:
  port: 8082
```

### 3. 运行

```bash
mvn spring-boot:run
```

应用启动后会自动加载气象知识库。

## API 使用

### MCP 协议接口

#### 搜索气象知识

```bash
curl -X POST http://localhost:8082/api/mcp/tools/call \
  -H "Content-Type: application/json" \
  -d '{
    "name": "rag_search",
    "arguments": {
      "query": "台风预警信号",
      "topK": 2
    }
  }'
```

#### 获取工具列表

```bash
curl http://localhost:8082/api/mcp/tools
```

#### 获取资源列表

```bash
curl http://localhost:8082/api/mcp/resources
```

### n8n 工作流

#### 导入工作流

1. 访问 n8n: http://localhost:5679
2. 导入 `n8n-workflows/weather-rag-workflow.json`
3. 激活工作流

#### 使用 Webhook

```bash
curl -X POST http://localhost:5679/webhook/rag \
  -H "Content-Type: application/json" \
  -d '{
    "query": "台风预警信号",
    "topK": 2
  }'
```

## 气象知识库内容

知识库包含以下主题：

- 降水现象（雨、雪、冰雹等）
- 风现象（台风、龙卷风、沙尘暴等）
- 云现象
- 温度现象（高温、寒潮、霜冻等）
- 能见度现象（雾、霾等）
- 雷电现象
- 空气质量与污染（AQI、PM2.5等）
- 生活气象指数（穿衣、紫外线、感冒等）
- 季节性与区域性天气（梅雨、秋雨、倒春寒等）
- 气候类型与特征
- 气象观测技术
- 气象灾害防御
- 气象服务与应用
- 气候变化
- 气象科普知识
- 气象数据单位
- 气象谚语与经验
- 气象历史与人物
- 气象与生活
- 未来气象科技

## 测试

### 运行完整测试

```bash
# RAG 系统测试
scripts/test-complete-rag.sh

# n8n 工作流测试
scripts/test-n8n-complete.sh
```

## 配置说明

### 端口配置

- **应用端口**: 8082（可在 `application.yml` 中修改）
- **n8n 端口**: 5679（通过环境变量 `N8N_PORT` 配置）

### 环境变量

```bash
# n8n 配置
export N8N_PORT=5679
export N8N_HOST=0.0.0.0
```

## 文档

- [CLEANUP_SUMMARY.md](CLEANUP_SUMMARY.md) - 代码清理总结
- [RAG_TEST_REPORT.md](RAG_TEST_REPORT.md) - RAG 系统测试报告
- [N8N_TEST_REPORT.md](N8N_TEST_REPORT.md) - n8n 工作流测试报告
- [MCP_USAGE_GUIDE.md](MCP_USAGE_GUIDE.md) - MCP 使用指南

## 许可证

MIT License
