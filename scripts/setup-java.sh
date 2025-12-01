#!/bin/bash

# Spring AI Demo - Java 环境设置脚本

echo "========================================="
echo "Spring AI Demo - Java 环境配置"
echo "========================================="
echo ""

# 检查已安装的 Java 版本
echo "检查已安装的 Java 版本..."
/usr/libexec/java_home -V 2>&1 | grep -E "^[[:space:]]+[0-9]"
echo ""

# 推荐使用 Java 21（已安装，向后兼容 Java 17）
JAVA_21_HOME="/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home"

if [ -d "$JAVA_21_HOME" ]; then
    echo "✅ 找到 Java 21，设置为默认 Java 环境..."
    export JAVA_HOME=$JAVA_21_HOME
    export PATH=$JAVA_HOME/bin:$PATH
    
    echo ""
    echo "当前 Java 版本："
    java -version
    
    echo ""
    echo "JAVA_HOME: $JAVA_HOME"
    
    echo ""
    echo "Maven 使用的 Java 版本："
    mvn -version | grep "Java version"
    
    echo ""
    echo "========================================="
    echo "✅ Java 环境配置完成！"
    echo "========================================="
    echo ""
    echo "⚠️  注意：当前设置仅在当前终端会话中有效"
    echo ""
    echo "要永久设置，请运行以下命令："
    echo ""
    echo "  echo 'export JAVA_HOME=$JAVA_21_HOME' >> ~/.zshrc"
    echo "  echo 'export PATH=\$JAVA_HOME/bin:\$PATH' >> ~/.zshrc"
    echo "  source ~/.zshrc"
    echo ""
    
    # 询问是否要永久设置
    read -p "是否要将此配置添加到 ~/.zshrc 使其永久生效？(y/n) " -n 1 -r
    echo
    if [[ $REPLY =~ ^[Yy]$ ]]; then
        if ! grep -q "JAVA_HOME=$JAVA_21_HOME" ~/.zshrc 2>/dev/null; then
            echo "" >> ~/.zshrc
            echo "# Spring AI Demo - Java 21 Configuration" >> ~/.zshrc
            echo "export JAVA_HOME=$JAVA_21_HOME" >> ~/.zshrc
            echo "export PATH=\$JAVA_HOME/bin:\$PATH" >> ~/.zshrc
            echo "✅ 已添加到 ~/.zshrc"
            echo "请运行 'source ~/.zshrc' 或重新打开终端使配置生效"
        else
            echo "⚠️  配置已存在于 ~/.zshrc 中"
        fi
    fi
else
    echo "❌ 未找到 Java 21"
    echo ""
    echo "请选择："
    echo "1. 使用 Java 22（如果已安装）"
    echo "2. 安装 Java 17"
    echo ""
    read -p "请输入选项 (1/2): " choice
    
    case $choice in
        1)
            JAVA_22_HOME="/Users/wanglei/Library/Java/JavaVirtualMachines/openjdk-22/Contents/Home"
            if [ -d "$JAVA_22_HOME" ]; then
                export JAVA_HOME=$JAVA_22_HOME
                export PATH=$JAVA_HOME/bin:$PATH
                echo "✅ 已设置 Java 22"
                java -version
            else
                echo "❌ Java 22 未找到"
            fi
            ;;
        2)
            echo "正在使用 Homebrew 安装 Java 17..."
            brew install openjdk@17
            echo "安装完成后，请运行此脚本 again"
            ;;
        *)
            echo "无效选项"
            ;;
    esac
fi

echo ""
echo "========================================="
echo "测试项目编译..."
echo "========================================="
cd "$(dirname "$0")"
mvn clean compile

