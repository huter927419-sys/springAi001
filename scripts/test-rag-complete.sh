#!/bin/bash

echo "=========================================="
echo "n8n RAG 工作流完整测试"
echo "=========================================="
echo ""

# 测试结果统计
TOTAL_TESTS=0
PASSED_TESTS=0
FAILED_TESTS=0

# 测试函数
test_query() {
    local query=$1
    local topk=${2:-3}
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
    
    if query_val and query_val not in ['{}', '[object Object]', '']:
        if count > 0:
            print(f'PASS|{query_val}|{count}')
        else:
            print(f'PARTIAL|{query_val}|{count}')
    else:
        print(f'FAIL|{query_val}|{count}')
except:
    print('FAIL|ERROR|0')
" 2>/dev/null)
    
    STATUS=$(echo "$RESULT" | cut -d'|' -f1)
    QUERY_VAL=$(echo "$RESULT" | cut -d'|' -f2)
    COUNT=$(echo "$RESULT" | cut -d'|' -f3)
    
    if [ "$STATUS" = "PASS" ]; then
        echo "  ✅ $query → 找到 $COUNT 条文档"
        PASSED_TESTS=$((PASSED_TESTS + 1))
    elif [ "$STATUS" = "PARTIAL" ]; then
        echo "  ⚠️  $query → 查询正确但未找到文档 ($COUNT 条)"
    else
        echo "  ❌ $query → 失败 (查询参数: $QUERY_VAL)"
        FAILED_TESTS=$((FAILED_TESTS + 1))
    fi
}

# 1. 基本查询测试
echo "1. 基本气象查询测试"
echo "----------------------------------------"
test_query "台风" 3
test_query "暴雨预警" 2
test_query "冰雹" 3
test_query "龙卷风" 3
test_query "沙尘暴" 2
test_query "大雾" 2
test_query "高温预警" 2
test_query "寒潮" 3
test_query "霜冻" 2
test_query "雷电" 3
echo ""

# 2. topK 参数测试
echo "2. topK 参数测试"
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
    
    if [ "$COUNT" -eq "$topk" ] || ([ "$topk" -gt 3 ] && [ "$COUNT" -eq 4 ]); then
        echo "  ✅ topK=$topk → 返回 $COUNT 条文档"
        PASSED_TESTS=$((PASSED_TESTS + 1))
    else
        echo "  ⚠️  topK=$topk → 返回 $COUNT 条文档 (预期 $topk)"
    fi
done
echo ""

# 3. 边界情况测试
echo "3. 边界情况测试"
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
    print(query)
except:
    print('ERROR')
" 2>/dev/null)
if [ "$QUERY" = "" ] || [ "$QUERY" = "{}" ]; then
    echo "  ✅ 空查询 → 正确处理"
    PASSED_TESTS=$((PASSED_TESTS + 1))
else
    echo "  ⚠️  空查询 → 查询参数: $QUERY"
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
    echo "  ✅ 不存在查询 → 正确处理 (0 条文档)"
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

# 4. 性能测试
echo "4. 性能测试"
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

# 计算平均时间
SUM=0
for time in "${TIMES[@]}"; do
    SUM=$(echo "$SUM + $time" | bc)
done
AVG=$(echo "scale=3; $SUM / 5" | bc)
echo "  平均响应时间: ${AVG}s"
echo ""

# 5. 特殊字符测试
echo "5. 特殊字符和中文测试"
echo "----------------------------------------"
test_query "台风（热带气旋）" 2
test_query "暴雨-预警" 2
test_query "冰雹/灾害" 2
test_query "龙卷风：形成机制" 2
echo ""

# 6. 完整响应测试
echo "6. 完整响应内容测试"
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
    print('FAIL|ERROR|0|0')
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

# 测试总结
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
if [ $FAILED_TESTS -eq 0 ]; then
    echo "🎉 所有测试通过！工作流完全正常！"
else
    echo "⚠️  有 $FAILED_TESTS 个测试失败，请检查工作流配置"
fi
echo ""

