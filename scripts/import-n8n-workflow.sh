#!/bin/bash
# 导入 n8n 工作流脚本

echo "=========================================="
echo "导入 n8n 工作流"
echo "=========================================="
echo ""

WORKFLOW_FILE="n8n-workflows/weather-rag-workflow.json"
N8N_URL="http://localhost:5679"

if [ ! -f "$WORKFLOW_FILE" ]; then
    echo "❌ 工作流文件不存在: $WORKFLOW_FILE"
    exit 1
fi

echo "工作流文件: $WORKFLOW_FILE"
echo "n8n 地址: $N8N_URL"
echo ""
echo "由于 n8n 需要通过 UI 导入工作流，请按以下步骤操作："
echo ""
echo "1. 访问 n8n Web UI:"
echo "   $N8N_URL"
echo ""
echo "2. 导入工作流:"
echo "   - 点击左侧菜单 'Workflows'"
echo "   - 点击右上角 '...' → 'Import from File'"
echo "   - 选择文件: $WORKFLOW_FILE"
echo "   - 点击 'Import'"
echo ""
echo "3. 激活工作流:"
echo "   - 打开导入的工作流"
echo "   - 点击右上角的开关，切换为 'Active'（绿色）"
echo ""
echo "4. 验证工作流:"
echo "   curl -X POST $N8N_URL/webhook/rag \\"
echo "     -H 'Content-Type: application/json' \\"
echo "     -d '{\"query\":\"台风\",\"topK\":2}'"
echo ""
echo "或者运行测试脚本:"
echo "   ./scripts/test-n8n-complete.sh"
echo ""

