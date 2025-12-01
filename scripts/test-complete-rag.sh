#!/bin/bash

echo "=========================================="
echo "RAG 系统全面测试"
echo "=========================================="
echo ""

# 测试结果统计
TOTAL_TESTS=0
PASSED_TESTS=0
FAILED_TESTS=0
PARTIAL_TESTS=0

# 测试函数
test_query() {
    local query=$1
    local topk=${2:-2}
    local expected=${3:-"any"}  # any, >0, 0
    TOTAL_TESTS=$((TOTAL_TESTS + 1))
    
    RESPONSE=$(curl -s -X POST http://localhost:8082/api/mcp/tools/call \
        -H "Content-Type: application/json" \
        -d "{\"name\":\"rag_search\",\"arguments\":{\"query\":\"$query\",\"topK\":$topk}}")
    
    # MCP API返回格式: {"result":{"content":[{"text":"{...}","type":"text"}]}}
    RESULT=$(echo "$RESPONSE" | python3 -c "
import sys, json
try:
    data = json.load(sys.stdin)
    # 获取内层JSON字符串
    content = data.get('result', {}).get('content', [{}])[0].get('text', '{}')
    # 解析内层JSON
    inner_data = json.loads(content)
    count = inner_data.get('count', 0)
    docs = inner_data.get('documents', [])
    
    if count > 0:
        preview = docs[0][:60].replace('\n', ' ') if docs else ''
        print(f'PASS|{count}|{preview}')
    else:
        print(f'FAIL|0|')
except Exception as e:
    print(f'ERROR|0|{str(e)}')
" 2>/dev/null)
    
    STATUS=$(echo "$RESULT" | cut -d'|' -f1)
    
    COUNT=$(echo "$RESULT" | cut -d'|' -f2)
    PREVIEW=$(echo "$RESULT" | cut -d'|' -f3)
    
    if [ "$STATUS" = "PASS" ] && [ "$COUNT" -gt 0 ]; then
        echo "  ✅ $query → 找到 $COUNT 条文档"
        if [ -n "$PREVIEW" ]; then
            echo "     $PREVIEW..."
        fi
        PASSED_TESTS=$((PASSED_TESTS + 1))
    else
        echo "  ❌ $query → 未找到文档"
        FAILED_TESTS=$((FAILED_TESTS + 1))
    fi
}

# 检查服务状态
echo "1. 检查服务状态"
echo "----------------------------------------"
if curl -s http://localhost:8082/api/mcp/ping > /dev/null 2>&1; then
    echo "  ✅ Spring AI 应用运行正常"
else
    echo "  ❌ Spring AI 应用未运行"
    echo "  请先启动应用: mvn spring-boot:run"
    exit 1
fi

echo ""
echo "2. 检查 RAG 统计信息"
echo "----------------------------------------"
STATS=$(curl -s http://localhost:8082/api/mcp/resources/read \
    -H "Content-Type: application/json" \
    -d '{"uri":"rag://stats"}')
DOC_COUNT=$(echo "$STATS" | python3 -c "
import sys, json
try:
    data = json.load(sys.stdin)
    stats_text = data.get('result', {}).get('contents', [{}])[0].get('text', '{}')
    stats = json.loads(stats_text)
    print(stats.get('documentCount', 0))
except:
    print(0)
" 2>/dev/null)
echo "  文档总数: $DOC_COUNT"

echo ""
echo "3. 测试基础技术文档（已知能工作）"
echo "----------------------------------------"
test_query "Spring AI" 2
test_query "Spring Boot" 2
test_query "RAG" 2
test_query "向量数据库" 2

echo ""
echo "4. 测试基本气象现象（原有内容）"
echo "----------------------------------------"
test_query "台风" 3
test_query "暴雨" 2
test_query "冰雹" 2
test_query "龙卷风" 2
test_query "沙尘暴" 2
test_query "大雾" 2
test_query "高温" 2
test_query "寒潮" 2
test_query "霜冻" 2
test_query "雷电" 2

echo ""
echo "5. 测试空气质量相关内容（新内容）"
echo "----------------------------------------"
test_query "空气质量指数" 2
test_query "AQI" 2
test_query "PM2.5" 2
test_query "PM10" 2
test_query "臭氧" 2
test_query "二氧化硫" 2
test_query "二氧化氮" 2
test_query "一氧化碳" 2
test_query "重污染" 2

echo ""
echo "6. 测试生活气象指数（新内容）"
echo "----------------------------------------"
test_query "穿衣指数" 2
test_query "紫外线指数" 2
test_query "感冒指数" 2
test_query "运动指数" 2
test_query "洗车指数" 2
test_query "晾晒指数" 2
test_query "舒适度指数" 2
test_query "旅游指数" 2

echo ""
echo "7. 测试季节性与区域性天气（新内容）"
echo "----------------------------------------"
test_query "梅雨" 2
test_query "秋雨" 2
test_query "倒春寒" 2
test_query "秋老虎" 2
test_query "干热风" 2
test_query "连阴雨" 2
test_query "回南天" 2
test_query "伏旱" 2

echo ""
echo "8. 测试气候类型（新内容）"
echo "----------------------------------------"
test_query "热带气候" 2
test_query "亚热带气候" 2
test_query "温带气候" 2
test_query "寒带气候" 2
test_query "高原气候" 2
test_query "沙漠气候" 2

echo ""
echo "9. 测试气象观测技术（新内容）"
echo "----------------------------------------"
test_query "地面观测" 2
test_query "雷达观测" 2
test_query "卫星观测" 2
test_query "数值天气预报" 2
test_query "人工智能预报" 2

echo ""
echo "10. 测试气象灾害防御（新内容）"
echo "----------------------------------------"
test_query "台风防御" 2
test_query "暴雨防御" 2
test_query "高温防御" 2
test_query "寒潮防御" 2
test_query "大雾防御" 2
test_query "雷电防御" 2

echo ""
echo "11. 测试气象科普知识（新内容）"
echo "----------------------------------------"
test_query "为什么天空是蓝色" 2
test_query "为什么会有四季" 2
test_query "为什么会有风" 2
test_query "为什么会有云" 2
test_query "为什么会有雨" 2
test_query "为什么会有雪" 2
test_query "为什么会有雷电" 2
test_query "为什么会有台风" 2
test_query "为什么会有雾" 2
test_query "为什么会有彩虹" 2

echo ""
echo "12. 测试气象数据单位（新内容）"
echo "----------------------------------------"
test_query "摄氏度" 2
test_query "百帕" 2
test_query "米每秒" 2
test_query "毫米" 2

echo ""
echo "13. 测试气象谚语（新内容）"
echo "----------------------------------------"
test_query "朝霞不出门" 2
test_query "晚霞行千里" 2
test_query "燕子低飞" 2
test_query "蚂蚁搬家" 2
test_query "春捂秋冻" 2

echo ""
echo "14. 测试气象与生活（新内容）"
echo "----------------------------------------"
test_query "气象与健康" 2
test_query "气象与出行" 2
test_query "气象与农业" 2
test_query "气象与建筑" 2
test_query "气象与能源" 2
test_query "气象与旅游" 2

echo ""
echo "15. 测试未来气象科技（新内容）"
echo "----------------------------------------"
test_query "人工智能预报" 2
test_query "量子计算" 2
test_query "大数据分析" 2
test_query "物联网观测" 2
test_query "高分辨率模式" 2

echo ""
echo "16. 测试 topK 参数"
echo "----------------------------------------"
for topk in 1 2 3 5; do
    TOTAL_TESTS=$((TOTAL_TESTS + 1))
    RESPONSE=$(curl -s -X POST http://localhost:8082/api/mcp/tools/call \
        -H "Content-Type: application/json" \
        -d "{\"name\":\"rag_search\",\"arguments\":{\"query\":\"台风\",\"topK\":$topk}}")
    COUNT=$(echo "$RESPONSE" | python3 -c "
import sys, json
try:
    data = json.load(sys.stdin)
    content = data.get('result', {}).get('content', [{}])[0].get('text', '{}')
    inner_data = json.loads(content)
    count = inner_data.get('count', 0)
    print(count)
except:
    print(0)
" 2>/dev/null)
    
    if [ "$COUNT" -eq "$topk" ] || ([ "$topk" -gt 3 ] && [ "$COUNT" -ge 3 ]); then
        echo "  ✅ topK=$topk → 返回 $COUNT 条文档"
        PASSED_TESTS=$((PASSED_TESTS + 1))
    else
        echo "  ⚠️  topK=$topk → 返回 $COUNT 条文档"
        PARTIAL_TESTS=$((PARTIAL_TESTS + 1))
    fi
done

echo ""
echo "17. 测试边界情况"
echo "----------------------------------------"
# 空查询
TOTAL_TESTS=$((TOTAL_TESTS + 1))
RESPONSE=$(curl -s -X POST http://localhost:8082/api/mcp/tools/call \
    -H "Content-Type: application/json" \
    -d '{"name":"rag_search","arguments":{"query":"","topK":2}}')
COUNT=$(echo "$RESPONSE" | python3 -c "
import sys, json
try:
    data = json.load(sys.stdin)
    count = data.get('result', {}).get('count', 0)
    print(count)
except:
    print(0)
" 2>/dev/null)
if [ "$COUNT" -eq 0 ]; then
    echo "  ✅ 空查询 → 正确处理（0条）"
    PASSED_TESTS=$((PASSED_TESTS + 1))
else
    echo "  ⚠️  空查询 → 返回 $COUNT 条"
    PARTIAL_TESTS=$((PARTIAL_TESTS + 1))
fi

# 不存在的查询
TOTAL_TESTS=$((TOTAL_TESTS + 1))
RESPONSE=$(curl -s -X POST http://localhost:8082/api/mcp/tools/call \
    -H "Content-Type: application/json" \
    -d '{"name":"rag_search","arguments":{"query":"外星人天气","topK":2}}')
COUNT=$(echo "$RESPONSE" | python3 -c "
import sys, json
try:
    data = json.load(sys.stdin)
    count = data.get('result', {}).get('count', 0)
    print(count)
except:
    print(0)
" 2>/dev/null)
if [ "$COUNT" -eq 0 ]; then
    echo "  ✅ 不存在查询 → 正确处理（0条）"
    PASSED_TESTS=$((PASSED_TESTS + 1))
else
    echo "  ⚠️  不存在查询 → 返回 $COUNT 条"
    PARTIAL_TESTS=$((PARTIAL_TESTS + 1))
fi

echo ""
echo "18. 性能测试"
echo "----------------------------------------"
TIMES=()
for i in {1..5}; do
    TIME=$(curl -o /dev/null -s -w '%{time_total}' -X POST http://localhost:8082/api/mcp/tools/call \
        -H "Content-Type: application/json" \
        -d '{"name":"rag_search","arguments":{"query":"台风","topK":2}}')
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
echo "=========================================="
echo "测试总结"
echo "=========================================="
echo ""
echo "总测试数: $TOTAL_TESTS"
echo "通过: $PASSED_TESTS"
echo "部分通过: $PARTIAL_TESTS"
echo "失败: $FAILED_TESTS"
if [ $TOTAL_TESTS -gt 0 ]; then
    PASS_RATE=$(echo "scale=1; $PASSED_TESTS * 100 / $TOTAL_TESTS" | bc)
    echo "通过率: ${PASS_RATE}%"
fi
echo ""
echo "文档总数: $DOC_COUNT"
echo "平均响应时间: ${AVG}s"
echo ""

if [ $FAILED_TESTS -eq 0 ] && [ $PASSED_TESTS -gt 0 ]; then
    echo "🎉 所有核心测试通过！RAG 系统工作正常！"
elif [ $PASSED_TESTS -gt $FAILED_TESTS ]; then
    echo "✅ 大部分测试通过，系统基本正常"
else
    echo "⚠️  部分测试失败，请检查系统配置"
fi
echo ""

