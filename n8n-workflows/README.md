# n8n 工作流示例

本目录包含与 Spring AI MCP Server 集成的 n8n 工作流示例。

## 工作流文件

### 1. `simple-mcp-call.json`
**最简单的 MCP Server 调用示例**

功能：
- 接收 Webhook 请求
- 调用 MCP Server 工具
- 返回格式化结果

使用方法：
```bash
curl -X POST http://localhost:5679/webhook/mcp-call \
  -H "Content-Type: application/json" \
  -d '{
    "tool_name": "rag_search",
    "arguments": {
      "query": "台风",
      "topK": 2
    }
  }'
```

### 2. `weather-query-workflow.json`
**气象查询工作流**

功能：
- 根据查询类型自动选择 RAG 搜索或数据库查询
- 支持条件分支
- 格式化响应

## 导入工作流

### 方法 1: 通过 n8n UI 导入

1. 打开 n8n（通常是 http://localhost:5679）
2. 点击左侧菜单的 **"Workflows"**
3. 点击右上角的 **"Import from File"** 或 **"Import from URL"**
4. 选择对应的 JSON 文件
5. 工作流将自动导入

### 方法 2: 通过 API 导入

```bash
# 获取 n8n API Key（在 n8n 设置中生成）
export N8N_API_KEY="your-api-key"

# 导入工作流
curl -X POST http://localhost:5679/api/v1/workflows \
  -H "X-N8N-API-KEY: $N8N_API_KEY" \
  -H "Content-Type: application/json" \
  -d @simple-mcp-call.json
```

## 配置说明

### 修改 MCP Server URL

如果您的 Spring AI 应用运行在不同的地址或端口，需要修改工作流中的 URL：

1. 打开工作流
2. 找到 "HTTP Request" 节点
3. 修改 URL 为您的实际地址：
   - 默认: `http://localhost:8082/api/mcp/tools/call`
   - 自定义: `http://your-server:port/api/mcp/tools/call`

### 环境变量配置

在 n8n 中设置环境变量（推荐）：

1. 进入 n8n 设置
2. 找到 "Environment Variables"
3. 添加：
   - `MCP_SERVER_URL`: `http://localhost:8082`
   - `MCP_API_BASE`: `http://localhost:8082/api/mcp`

4. 在工作流中使用：
   - URL: `{{ $env.MCP_SERVER_URL }}/api/mcp/tools/call`

## 可用工具列表

### 数据库工具
- `database_get_all_users` - 获取所有用户
- `database_search_users` - 搜索用户（参数: `name`）
- `database_get_user_by_email` - 根据邮箱查询（参数: `email`）
- `database_create_user` - 创建用户（参数: `name`, `email`, `age`）
- `database_get_users_by_age` - 根据年龄查询（参数: `minAge`）

### API 工具
- `api_get_github_user` - 获取 GitHub 用户（参数: `username`）
- `api_get_weather` - 获取天气（参数: `city`）
- `api_call_http` - 调用 HTTP API（参数: `url`）

### RAG 工具
- `rag_search` - 搜索文档（参数: `query`, `topK`）
- `rag_add_document` - 添加文档（参数: `content`）

## 测试示例

### 测试 RAG 搜索

```bash
curl -X POST http://localhost:5679/webhook/mcp-call \
  -H "Content-Type: application/json" \
  -d '{
    "tool_name": "rag_search",
    "arguments": {
      "query": "台风预警信号",
      "topK": 3
    }
  }'
```

### 测试数据库查询

```bash
curl -X POST http://localhost:5679/webhook/mcp-call \
  -H "Content-Type: application/json" \
  -d '{
    "tool_name": "database_get_all_users",
    "arguments": {}
  }'
```

### 测试创建用户

```bash
curl -X POST http://localhost:5679/webhook/mcp-call \
  -H "Content-Type: application/json" \
  -d '{
    "tool_name": "database_create_user",
    "arguments": {
      "name": "测试用户",
      "email": "test@example.com",
      "age": 25
    }
  }'
```

## 扩展工作流

### 添加错误处理

在工作流中添加 Try-Catch 节点：

1. 拖拽 "Try-Catch" 节点
2. 将 HTTP Request 节点放在 Try 分支中
3. 在 Catch 分支中添加错误处理逻辑

### 添加数据转换

使用 "Set" 节点转换数据格式：

```javascript
// 提取 MCP 响应中的实际数据
{{ JSON.parse($json.result.content[0].text) }}
```

### 添加条件分支

使用 "IF" 节点根据条件选择不同的工具：

```javascript
// 判断是否有查询参数
{{ $json.query }} is not empty
```

## 更多资源

- [n8n 集成指南](../n8n-workflows/mcp-integration-guide.md) - 详细的集成说明
- [MCP Server 文档](../MCP_SERVER.md) - MCP Server API 文档
- [n8n 官方文档](https://docs.n8n.io/) - n8n 使用指南

## 贡献

欢迎提交更多工作流示例！

