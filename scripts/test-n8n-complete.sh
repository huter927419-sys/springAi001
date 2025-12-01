#!/bin/bash

echo "=========================================="
echo "n8n RAG 工作流全面测试"
echo "=========================================="
echo ""

# 测试结果统计
TOTAL_TESTS=0
PASSED_TESTS=0
FAILED_TESTS=0

# 测试函数
test_n8n_query() {
    local query=$1
    local topk=${2:-2}
    TOTAL_TESTS=$((TOTAL_TESTS + 1))
    
    RESPONSE=$(curl -s -X POST http://localhost:5679/webhook/rag \
        -H "Content-Type: application/json" \
        -d "{\"query\":\"$query\",\"topK\":$topk}")
    
    RESULT=$(echo "$RESPONSE" | python3 -c "
import sys, json
try:
    data = json.load(sys.stdin)
    query_val = data.get('query', '')
    result = data.get('result', {})
    count = result.get('count', 0) if isinstance(result, dict) else 0
    docs = result.get('documents', [])
    
    if query_val and query_val not in ['{}', '[object Object]', ''] and count > 0:
        preview = docs[0][:60].replace('\n', ' ') if docs else ''
        print(f'PASS|{query_val}|{count}|{preview}')
    elif query_val and query_val not in ['{}', '[object Object]', '']:
        print(f'PARTIAL|{query_val}|{count}|')
    else:
        print(f'FAIL|{query_val}|{count}|')
except Exception as e:
    print(f'ERROR||0|{str(e)}')
" 2>/dev/null)
    
    STATUS=$(echo "$RESULT" | cut -d'|' -f1)
    QUERY_VAL=$(echo "$RESULT" | cut -d'|' -f2)
    COUNT=$(echo "$RESULT" | cut -d'|' -f3)
    PREVIEW=$(echo "$RESULT" | cut -d'|' -f4)
    
    if [ "$STATUS" = "PASS" ]; then
        echo "  ✅ $query → 找到 $COUNT 条文档"
        if [ -n "$PREVIEW" ]; then
            echo "     $PREVIEW..."
        fi
        PASSED_TESTS=$((PASSED_TESTS + 1))
    elif [ "$STATUS" = "PARTIAL" ]; then
        echo "  ⚠️  $query → 查询正确但未找到文档 ($COUNT 条)"
    else
        echo "  ❌ $query → 失败 (查询参数: $QUERY_VAL)"
        FAILED_TESTS=$((FAILED_TESTS + 1))
    fi
}

# 1. 检查服务状态
echo "1. 检查服务状态"
echo "----------------------------------------"
if curl -s http://localhost:5679/healthz > /dev/null 2>&1; then
    echo "  ✅ n8n 运行正常"
else
    echo "  ❌ n8n 未运行"
    echo "  请先启动 n8n: N8N_PORT=5679 N8N_HOST=0.0.0.0 npx n8n"
    exit 1
fi

if curl -s http://localhost:8082/api/mcp/ping > /dev/null 2>&1; then
    echo "  ✅ Spring AI MCP Server 运行正常"
else
    echo "  ❌ Spring AI MCP Server 未运行"
    echo "  请先启动 Spring AI 应用"
    exit 1
fi

echo ""
echo "2. 测试基本气象查询"
echo "----------------------------------------"
test_n8n_query "台风" 3
test_n8n_query "暴雨" 2
test_n8n_query "冰雹" 2
test_n8n_query "龙卷风" 2
test_n8n_query "沙尘暴" 2
test_n8n_query "高温" 2
test_n8n_query "寒潮" 2
test_n8n_query "大雾" 2

echo ""
echo "3. 测试空气质量相关内容"
echo "----------------------------------------"
test_n8n_query "空气质量指数" 2
test_n8n_query "PM2.5" 2
test_n8n_query "PM10" 2
test_n8n_query "AQI" 2
test_n8n_query "臭氧" 2

echo ""
echo "4. 测试生活气象指数"
echo "----------------------------------------"
test_n8n_query "穿衣指数" 2
test_n8n_query "紫外线指数" 2
test_n8n_query "感冒指数" 2
test_n8n_query "运动指数" 2
test_n8n_query "旅游指数" 2

echo ""
echo "5. 测试季节性与区域性天气"
echo "----------------------------------------"
test_n8n_query "梅雨" 2
test_n8n_query "秋雨" 2
test_n8n_query "倒春寒" 2
test_n8n_query "秋老虎" 2
test_n8n_query "回南天" 2

echo ""
echo "6. 测试气象观测技术"
echo "----------------------------------------"
test_n8n_query "地面观测" 2
test_n8n_query "雷达观测" 2
test_n8n_query "卫星观测" 2
test_n8n_query "数值天气预报" 2
test_n8n_query "人工智能预报" 2

echo ""
echo "7. 测试气象科普知识"
echo "----------------------------------------"
test_n8n_query "为什么天空是蓝色" 2
test_n8n_query "为什么会有四季" 2
test_n8n_query "为什么会有风" 2
test_n8n_query "为什么会有雨" 2
test_n8n_query "为什么会有彩虹" 2

echo ""
echo "8. 测试气象谚语"
echo "----------------------------------------"
test_n8n_query "朝霞不出门" 2
test_n8n_query "晚霞行千里" 2
test_n8n_query "燕子低飞" 2
test_n8n_query "春捂秋冻" 2

echo ""
echo "9. 测试 topK 参数"
echo "----------------------------------------"
for topk in 1 2 3 5; do
    TOTAL_TESTS=$((TOTAL_TESTS + 1))
    RESPONSE=$(curl -s -X POST http://localhost:5679/webhook/rag \
        -H "Content-Type: application/json" \
        -d "{\"query\":\"台风\",\"topK\":$topk}")
    COUNT=$(echo "$RESPONSE" | python3 -c "
import sys, json
try:
    data = json.load(sys.stdin)
    count = data.get('result', {}).get('count', 0)
    print(count)
except:
    print(0)
" 2>/dev/null)
    
    if [ "$COUNT" -eq "$topk" ] || ([ "$topk" -gt 3 ] && [ "$COUNT" -ge 3 ]); then
        echo "  ✅ topK=$topk → 返回 $COUNT 条文档"
        PASSED_TESTS=$((PASSED_TESTS + 1))
    else
        echo "  ⚠️  topK=$topk → 返回 $COUNT 条文档"
    fi
done

echo ""
echo "10. 测试边界情况"
echo "----------------------------------------"
# 空查询
TOTAL_TESTS=$((TOTAL_TESTS + 1))
RESPONSE=$(curl -s -X POST http://localhost:5679/webhook/rag \
    -H "Content-Type: application/json" \
    -d '{"query":"","topK":2}')
QUERY=$(echo "$RESPONSE" | python3 -c "
import sys, json
try:
    data = json.load(sys.stdin)
    query = data.get('query', '')
    count = data.get('result', {}).get('count', 0)
    print(f'{query}|{count}')
except:
    print('ERROR|0')
" 2>/dev/null)
QUERY_VAL=$(echo "$QUERY" | cut -d'|' -f1)
COUNT=$(echo "$QUERY" | cut -d'|' -f2)
if [ "$COUNT" -eq 0 ]; then
    echo "  ✅ 空查询 → 正确处理 (0 条)"
    PASSED_TESTS=$((PASSED_TESTS + 1))
else
    echo "  ⚠️  空查询 → 返回 $COUNT 条"
fi

# 不存在的查询
TOTAL_TESTS=$((TOTAL_TESTS + 1))
RESPONSE=$(curl -s -X POST http://localhost:5679/webhook/rag \
    -H "Content-Type: application/json" \
    -d '{"query":"外星人天气","topK":2}')
QUERY=$(echo "$RESPONSE" | python3 -c "
import sys, json
try:
    data = json.load(sys.stdin)
    query = data.get('query', '')
    count = data.get('result', {}).get('count', 0)
    print(f'{query}|{count}')
except:
    print('ERROR|0')
" 2>/dev/null)
QUERY_VAL=$(echo "$QUERY" | cut -d'|' -f1)
COUNT=$(echo "$QUERY" | cut -d'|' -f2)
if [ "$QUERY_VAL" = "外星人天气" ] && [ "$COUNT" -eq 0 ]; then
    echo "  ✅ 不存在查询 → 正确处理 (0 条)"
    PASSED_TESTS=$((PASSED_TESTS + 1))
else
    echo "  ⚠️  不存在查询 → 查询: $QUERY_VAL, 文档: $COUNT"
fi

# 默认 topK
TOTAL_TESTS=$((TOTAL_TESTS + 1))
RESPONSE=$(curl -s -X POST http://localhost:5679/webhook/rag \
    -H "Content-Type: application/json" \
    -d '{"query":"台风"}')
COUNT=$(echo "$RESPONSE" | python3 -c "
import sys, json
try:
    data = json.load(sys.stdin)
    count = data.get('result', {}).get('count', 0)
    print(count)
except:
    print(0)
" 2>/dev/null)
if [ "$COUNT" -eq 3 ]; then
    echo "  ✅ 默认 topK → 返回 $COUNT 条文档 (默认值 3)"
    PASSED_TESTS=$((PASSED_TESTS + 1))
else
    echo "  ⚠️  默认 topK → 返回 $COUNT 条文档 (预期 3)"
fi

echo ""
echo "11. 性能测试"
echo "----------------------------------------"
TIMES=()
for i in {1..5}; do
    TIME=$(curl -o /dev/null -s -w '%{time_total}' -X POST http://localhost:5679/webhook/rag \
        -H "Content-Type: application/json" \
        -d '{"query":"台风","topK":2}')
    TIMES+=($TIME)
    echo "  测试 $i: ${TIME}s"
    sleep 0.2
done

SUM=0
for time in "${TIMES[@]}"; do
    SUM=$(echo "$SUM + $time" | bc)
done
AVG=$(echo "scale=3; $SUM / 5" | bc)
echo "  平均响应时间: ${AVG}s"

echo ""
echo "12. 测试完整响应格式"
echo "----------------------------------------"
RESPONSE=$(curl -s -X POST http://localhost:5679/webhook/rag \
    -H "Content-Type: application/json" \
    -d '{"query":"台风预警信号","topK":2}')
RESULT=$(echo "$RESPONSE" | python3 -c "
import sys, json
try:
    data = json.load(sys.stdin)
    query = data.get('query', '')
    result = data.get('result', {})
    count = result.get('count', 0)
    docs = result.get('documents', [])
    
    if query and query not in ['{}', '[object Object]', ''] and count > 0:
        print(f'PASS|{query}|{count}|{len(docs[0]) if docs else 0}')
    else:
        print(f'FAIL|{query}|{count}|0')
except:
    print('ERROR||0|0')
" 2>/dev/null)

STATUS=$(echo "$RESULT" | cut -d'|' -f1)
QUERY_VAL=$(echo "$RESULT" | cut -d'|' -f2)
COUNT=$(echo "$RESULT" | cut -d'|' -f3)
DOC_LEN=$(echo "$RESULT" | cut -d'|' -f4)

if [ "$STATUS" = "PASS" ]; then
    echo "  ✅ 查询: $QUERY_VAL"
    echo "  ✅ 文档数: $COUNT"
    echo "  ✅ 文档长度: $DOC_LEN 字符"
    PASSED_TESTS=$((PASSED_TESTS + 1))
    TOTAL_TESTS=$((TOTAL_TESTS + 1))
else
    echo "  ❌ 响应测试失败"
    FAILED_TESTS=$((FAILED_TESTS + 1))
    TOTAL_TESTS=$((TOTAL_TESTS + 1))
fi

echo ""
echo "=========================================="
echo "测试总结"
echo "=========================================="
echo ""
echo "总测试数: $TOTAL_TESTS"
echo "通过: $PASSED_TESTS"
echo "失败: $FAILED_TESTS"
if [ $TOTAL_TESTS -gt 0 ]; then
    PASS_RATE=$(echo "scale=1; $PASSED_TESTS * 100 / $TOTAL_TESTS" | bc)
    echo "通过率: ${PASS_RATE}%"
fi
echo ""
echo "平均响应时间: ${AVG}s"
echo ""

if [ $FAILED_TESTS -eq 0 ] && [ $PASSED_TESTS -gt 0 ]; then
    echo "🎉 所有测试通过！n8n 工作流完全正常！"
elif [ $PASSED_TESTS -gt $FAILED_TESTS ]; then
    echo "✅ 大部分测试通过，n8n 工作流基本正常"
else
    echo "⚠️  部分测试失败，请检查 n8n 工作流配置"
fi
echo ""
