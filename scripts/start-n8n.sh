#!/bin/bash
# 启动 n8n 服务

export N8N_PORT=${N8N_PORT:-5679}
export N8N_HOST=${N8N_HOST:-0.0.0.0}

echo "启动 n8n 服务 (端口: $N8N_PORT)..."
npx n8n
