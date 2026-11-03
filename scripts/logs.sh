#!/usr/bin/env bash
# =============================================================================
# 日志管理小工具（在服务器宿主机执行，直接操作 docker 挂载出来的 ./logs 目录）
#
# 用法: ./scripts/logs.sh <命令> [参数]
#
#   list                          查看日志目录结构、大小、最后写入时间（默认）
#   tail app|cas|error [行数]     实时跟踪某个日志（默认 app，100 行）
#   grep <关键字> [app|cas|all]   搜索日志（自动包含已归档的 .gz）
#   pack [app|cas|all] [天数]     把最近 N 天日志打包到 log-export/，方便下载
#   clean <天数> [--yes]          清理 N 天前的归档日志（默认只预览不删除）
#   disk                          查看日志占用空间
#
# 例：
#   ./scripts/logs.sh list
#   ./scripts/logs.sh tail cas 200
#   ./scripts/logs.sh grep "CAS validation raw XML" cas
#   ./scripts/logs.sh pack cas 3
#   ./scripts/logs.sh clean 30 --yes
# =============================================================================
set -uo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
LOG_DIR="${LOG_DIR:-$SCRIPT_DIR/../logs}"
APP_NAME="${APP_NAME:-graduation-system}"

resolve() { [ -d "$1" ] && (cd "$1" && pwd) || printf '%s' "$1"; }
LOG_DIR="$(resolve "$LOG_DIR")"

APP_FILE="$LOG_DIR/app/$APP_NAME.log"
ERR_FILE="$LOG_DIR/app/error.log"
CAS_FILE="$LOG_DIR/cas/cas.log"

usage() {
  sed -n '2,25p' "${BASH_SOURCE[0]}" | sed 's/^# \{0,1\}//'
  exit 0
}

require_dir() {
  if [ ! -d "$LOG_DIR" ]; then
    echo "日志目录不存在: $LOG_DIR"
    echo "（服务未启动过，或挂载目录不是 $LOG_DIR，可用 LOG_DIR=/path/to/logs 指定）"
    exit 1
  fi
}

cmd_list() {
  require_dir
  echo "日志目录: $LOG_DIR"
  echo "总占用  : $(du -sh "$LOG_DIR" 2>/dev/null | cut -f1)"
  echo
  for sub in app cas; do
    echo "== $sub/ =="
    if [ -d "$LOG_DIR/$sub" ] && [ -n "$(ls -A "$LOG_DIR/$sub" 2>/dev/null)" ]; then
      ls -lh --time-style='+%Y-%m-%d %H:%M' "$LOG_DIR/$sub" 2>/dev/null | tail -n +2 |
        awk '{printf "  %-6s %s %s  %s\n", $5, $6, $7, $8}'
    else
      echo "  （空）"
    fi
    echo
  done
  echo "提示: app/$APP_NAME.log 为当前运行日志；app/error.log 只收 ERROR；cas/cas.log 为统一认证日志。"
}

cmd_tail() {
  local kind="${1:-app}" lines="${2:-100}" file
  case "$kind" in
    app)   file="$APP_FILE" ;;
    cas)   file="$CAS_FILE" ;;
    error) file="$ERR_FILE" ;;
    *)     echo "未知日志类型: $kind（可选 app|cas|error）"; exit 1 ;;
  esac
  [ -f "$file" ] || { echo "文件不存在: $file"; exit 1; }
  echo "==> $file（Ctrl+C 退出）"
  tail -n "$lines" -f "$file"
}

cmd_grep() {
  local pattern="${1:-}" scope="${2:-all}"
  [ -n "$pattern" ] || { echo "用法: ./scripts/logs.sh grep <关键字> [app|cas|all]"; exit 1; }
  require_dir

  local files=()
  case "$scope" in
    app) for f in "$LOG_DIR"/app/*; do [ -f "$f" ] && files+=("$f"); done ;;
    cas) for f in "$LOG_DIR"/cas/*; do [ -f "$f" ] && files+=("$f"); done ;;
    all) for f in "$LOG_DIR"/app/* "$LOG_DIR"/cas/*; do [ -f "$f" ] && files+=("$f"); done ;;
    *)   echo "范围只能是 app|cas|all"; exit 1 ;;
  esac

  if [ ${#files[@]} -eq 0 ]; then
    echo "没有可搜索的日志文件: $LOG_DIR/$scope"
    exit 1
  fi

  # zgrep 对普通文本和 .gz 都能处理
  zgrep -i -n -- "$pattern" "${files[@]}" | tail -n 200
  echo
  echo "（最多显示最近 200 条匹配）"
}

cmd_pack() {
  local kind="${1:-cas}" days="${2:-7}" out_dir ts target
  require_dir
  [ -d "$LOG_DIR/$kind" ] || { echo "目录不存在: $LOG_DIR/$kind"; exit 1; }

  out_dir="$(cd "$SCRIPT_DIR/.." && pwd)/log-export"
  mkdir -p "$out_dir"
  ts="$(date +%Y%m%d-%H%M%S)"
  target="$out_dir/logs-$kind-$ts.tar.gz"

  ( cd "$LOG_DIR" && find "$kind" -type f -mtime -"$days" -print0 | tar -czf "$target" --null -T - ) 2>/dev/null
  if [ -f "$target" ]; then
    echo "已打包最近 $days 天的 $kind 日志:"
    echo "  $target（$(du -sh "$target" | cut -f1)）"
    echo "下载示例: scp <用户>@<服务器>:$target ."
  else
    echo "打包失败或最近 $days 天没有日志文件"
    exit 1
  fi
}

cmd_clean() {
  local days="${1:-}" confirm="${2:-}"
  [ -n "$days" ] || { echo "用法: ./scripts/logs.sh clean <天数> [--yes]"; exit 1; }
  require_dir

  local list
  list="$(find "$LOG_DIR" -type f -name '*.log.gz' -mtime +"$days" 2>/dev/null)"
  if [ -z "$list" ]; then
    echo "$days 天前没有归档日志需要清理。"
    return 0
  fi
  echo "以下为 $days 天前的归档日志（$(printf '%s\n' "$list" | wc -l | tr -d ' ') 个）："
  printf '%s\n' "$list" | sed 's/^/  /'

  if [ "$confirm" = "--yes" ]; then
    printf '%s\n' "$list" | while read -r f; do rm -f -- "$f"; done
    echo "已删除。当前占用: $(du -sh "$LOG_DIR" | cut -f1)"
  else
    echo
    echo "以上仅为预览，未删除任何文件。确认删除请执行："
    echo "  ./scripts/logs.sh clean $days --yes"
  fi
}

cmd_disk() {
  require_dir
  echo "日志目录: $LOG_DIR"
  du -sh "$LOG_DIR"/* 2>/dev/null
  echo "----"
  echo "合计: $(du -sh "$LOG_DIR" | cut -f1)"
  echo "所在分区剩余:"
  df -h "$LOG_DIR" | tail -n 1
}

case "${1:-list}" in
  list|ls)   cmd_list ;;
  tail)      cmd_tail "${2:-app}" "${3:-100}" ;;
  grep)      cmd_grep "${2:-}" "${3:-all}" ;;
  pack)      cmd_pack "${2:-cas}" "${3:-7}" ;;
  clean)     cmd_clean "${2:-}" "${3:-}" ;;
  disk|du)   cmd_disk ;;
  -h|--help|help) usage ;;
  *) echo "未知命令: $1"; echo; usage ;;
esac
