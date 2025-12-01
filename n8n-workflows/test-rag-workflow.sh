#!/bin/bash

# RAG 工作流测试脚本

N8N_URL="http://localhost:5679"
MCP_URL="http://localhost:8082"

echo "=========================================="
echo "RAG 工作流测试"
echo "=========================================="
echo ""

# 检查 MCP Server
echo "1. 检查 MCP Server..."
if curl -s "$MCP_URL/api/mcp/ping" > /dev/null; then
    echo "   ✅ MCP Server 运行正常"
else
    echo "   ❌ MCP Server 未运行"
    exit 1
fi

# 检查 n8n
echo ""
echo "2. 检查 n8n..."
if curl -s "$N8N_URL/healthz" > /dev/null 2>&1 || lsof -ti :5679 > /dev/null; then
    echo "   ✅ n8n 运行正常"
else
    echo "   ❌ n8n 未运行"
    exit 1
fi

# 测试简单 RAG 搜索
echo ""
echo "3. 测试简单 RAG 搜索工作流..."
echo "   查询: 台风预警信号"
RESULT=$(curl -s -X POST "$N8N_URL/webhook/rag" \
  -H "Content-Type: application/json" \
  -d '{
    "query": "台风预警信号",
    "topK": 2
  }' 2>&1)

if echo "$RESULT" | grep -q "documents\|count"; then
    echo "   ✅ RAG 搜索成功"
    echo "$RESULT" | python3 -m json.tool 2>/dev/null | head -15 || echo "$RESULT"
else
    echo "   ⚠️  工作流可能未激活或路径不正确"
    echo "   响应: $RESULT"
    echo ""
    echo "   请确保："
    echo "   1. 工作流已导入并激活"
    echo "   2. Webhook 路径是 'rag'"
fi

# 测试完整 RAG + AI 工作流
echo ""
echo "4. 测试完整 RAG + AI 工作流..."
echo "   查询: 什么是暴雨预警？"
RESULT2=$(curl -s -X POST "$N8N_URL/webhook/rag-search" \
  -H "Content-Type: application/json" \
  -d '{
    "query": "什么是暴雨预警？",
    "topK": 2
  }' 2>&1)

if echo "$RESULT2" | grep -q "answer\|sources"; then
    echo "   ✅ RAG + AI 工作流成功"
    echo "$RESULT2" | python3 -m json.tool 2>/dev/null | head -20 || echo "$RESULT2"
else
    echo "   ⚠️  工作流可能未激活或路径不正确"
    echo "   响应: $RESULT2"
fi

echo ""
echo "=========================================="
echo "测试完成"
echo "=========================================="
echo ""
echo "如果工作流未激活，请："
echo "1. 访问 http://localhost:5679"
echo "2. 导入工作流: n8n-workflows/rag-simple-workflow.json"
echo "3. 激活工作流"
echo "4. 重新运行此测试脚本"
echo ""

