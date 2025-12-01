#!/bin/bash
# 启动气象 RAG 服务

cd "$(dirname "$0")/.." || exit 1

echo "启动气象 RAG 服务..."
mvn spring-boot:run
