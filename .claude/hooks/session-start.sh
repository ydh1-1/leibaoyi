#!/usr/bin/env bash
# ============================================================
# 会话启动钩子：自动激活项目内的便携 Java/Maven 工具链
# 由 .claude/settings.json 的 SessionStart 钩子在每次会话开始时调用
# ============================================================

# 定位项目根目录（本脚本在 .claude/hooks/ 下，向上两级即项目根）
PROJECT_ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
SETENV="${PROJECT_ROOT}/.tools/setenv.sh"

if [ -f "${SETENV}" ]; then
  # shellcheck disable=SC1090
  source "${SETENV}"

  # 输出环境变量，Claude Code (v1.0.60+) 会读取并注入到会话环境
  echo "JAVA_HOME=${JAVA_HOME}"
  echo "MAVEN_HOME=${MAVEN_HOME}"
  echo "M2_HOME=${M2_HOME}"
  echo "M2_REPO=${M2_REPO}"
  echo "PATH=${PATH}"
  echo "✅ 工具链已自动激活: JDK17 + Maven3.9.9"
else
  echo "⚠️ 未找到工具链激活脚本 ${SETENV}"
  echo "提示: 项目 .tools 目录缺失便携工具链"
fi
