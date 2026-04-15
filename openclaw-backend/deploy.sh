#!/usr/bin/env bash

set -eo pipefail

APP_NAME="openclaw-backend"
CONTAINER_NAME="openclaw-backend"
LOCAL_REGISTRY_NAME="local-registry"
LOCAL_REGISTRY_IMAGE="registry:2"
REMOTE_APP_DIR_NAME="openclaw-backend"
IMAGE_NAME="localhost:5000/${APP_NAME}:latest"
HOST_PORT="${HOST_PORT:-8080}"
CONTAINER_PORT="8080"
REDIS_PORT="${REDIS_PORT:-6379}"
MYSQL_PORT="${MYSQL_PORT:-3306}"
MYSQL_DATABASE="${MYSQL_DATABASE:-openclaw_backend}"
MYSQL_USERNAME="${MYSQL_USERNAME:-root}"
BACKEND_NETWORK_MODE="${BACKEND_NETWORK_MODE:-host}"

if [ -n "${BASH_VERSION:-}" ]; then
  SCRIPT_SOURCE="${BASH_SOURCE[0]}"
else
  SCRIPT_SOURCE="$0"
fi

SCRIPT_DIR="$(cd "$(dirname "${SCRIPT_SOURCE}")" && pwd)"

log() {
  echo "[deploy] $1"
}

fail() {
  echo "[deploy] 错误: $1" >&2
  exit 1
}

require_env() {
  local name="$1"
  local value="${2:-}"
  if [[ -z "${value}" ]]; then
    fail "缺少环境变量 ${name}"
  fi
}

upload_with_progress() {
  local source_path="$1"
  local target_path="$2"

  if command -v rsync >/dev/null 2>&1 && sshpass -p "${REMOTE_PASSWORD}" ssh -o StrictHostKeyChecking=no "${REMOTE_HOST_TARGET}" "command -v rsync >/dev/null 2>&1"; then
    log "检测到本机和远端都已安装 rsync，使用带进度条的方式上传"
    sshpass -p "${REMOTE_PASSWORD}" \
      rsync -av --partial --progress \
      -e "ssh -o StrictHostKeyChecking=no" \
      "${source_path}" "${REMOTE_HOST_TARGET}:${target_path}"
  else
    log "未检测到 rsync，回退为 scp 上传"
    sshpass -p "${REMOTE_PASSWORD}" \
      scp -o StrictHostKeyChecking=no "${source_path}" "${REMOTE_HOST_TARGET}:${target_path}"
  fi
}

find_jar() {
  local jar
  jar="$(find "${SCRIPT_DIR}/target" -maxdepth 1 -type f -name '*.jar' ! -name '*original*.jar' | sort | tail -n 1)"
  if [[ -z "${jar}" ]]; then
    fail "没有找到可部署的 jar，请先在 backend 目录执行 Maven 打包，例如: mvn clean package -DskipTests"
  fi
  echo "${jar}"
}

require_env "REMOTE_USER" "${REMOTE_USER:-}"
require_env "REMOTE_HOST" "${REMOTE_HOST:-}"
require_env "REMOTE_PASSWORD" "${REMOTE_PASSWORD:-}"
require_env "MYSQL_PASSWORD" "${MYSQL_PASSWORD:-}"

JAR_PATH="$(find_jar)"
REMOTE_TARGET_DIR="/home/projects/${REMOTE_APP_DIR_NAME}"
REMOTE_JAR_PATH="${REMOTE_TARGET_DIR}/${APP_NAME}.jar"
REMOTE_DOCKERFILE_PATH="${REMOTE_TARGET_DIR}/Dockerfile"
REMOTE_TMP_DIR="/tmp/${REMOTE_APP_DIR_NAME}"
REMOTE_TMP_JAR_PATH="${REMOTE_TMP_DIR}/${APP_NAME}.jar"
REMOTE_TMP_DOCKERFILE_PATH="${REMOTE_TMP_DIR}/Dockerfile"
REMOTE_HOST_TARGET="${REMOTE_USER}@${REMOTE_HOST}"

log "开始部署 ${APP_NAME}"
log "脚本目录: ${SCRIPT_DIR}"
log "本地 jar 路径: ${JAR_PATH}"
log "远端目录: ${REMOTE_TARGET_DIR}"
log "远端临时目录: ${REMOTE_TMP_DIR}"
log "Redis 使用宿主机地址，端口: ${REDIS_PORT}"
log "MySQL 使用宿主机地址，端口: ${MYSQL_PORT}，库: ${MYSQL_DATABASE}，用户: ${MYSQL_USERNAME}"
log "后端容器网络模式: ${BACKEND_NETWORK_MODE}"
if [[ "${BACKEND_NETWORK_MODE}" == "bridge" ]]; then
  log "端口映射: ${HOST_PORT}:${CONTAINER_PORT}"
else
  log "host 网络模式下不使用 -p 端口映射，服务直接监听宿主机网络"
fi

if ! command -v ssh >/dev/null 2>&1; then
  fail "当前环境缺少 ssh 命令"
fi

if ! command -v scp >/dev/null 2>&1; then
  fail "当前环境缺少 scp 命令"
fi

if ! command -v sshpass >/dev/null 2>&1; then
  fail "当前环境缺少 sshpass，请先安装，例如: brew install hudochenkov/sshpass/sshpass"
fi

if [[ ! -f "${SCRIPT_DIR}/Dockerfile" ]]; then
  fail "缺少 Dockerfile: ${SCRIPT_DIR}/Dockerfile"
fi

log "检查远端目录并创建部署目录"
sshpass -p "${REMOTE_PASSWORD}" \
  ssh -o StrictHostKeyChecking=no "${REMOTE_HOST_TARGET}" "mkdir -p '${REMOTE_TMP_DIR}'"

log "上传 Dockerfile 到远端临时目录"
upload_with_progress "${SCRIPT_DIR}/Dockerfile" "${REMOTE_TMP_DOCKERFILE_PATH}"

log "上传 jar 到远端临时目录并统一命名为 ${APP_NAME}.jar"
upload_with_progress "${JAR_PATH}" "${REMOTE_TMP_JAR_PATH}"

log "开始在远端构建和发布容器"
sshpass -p "${REMOTE_PASSWORD}" \
  ssh -o StrictHostKeyChecking=no "${REMOTE_HOST_TARGET}" \
  "REMOTE_PASSWORD='${REMOTE_PASSWORD}' REMOTE_TARGET_DIR='${REMOTE_TARGET_DIR}' REMOTE_JAR_PATH='${REMOTE_JAR_PATH}' REMOTE_DOCKERFILE_PATH='${REMOTE_DOCKERFILE_PATH}' REMOTE_TMP_DIR='${REMOTE_TMP_DIR}' REMOTE_TMP_JAR_PATH='${REMOTE_TMP_JAR_PATH}' REMOTE_TMP_DOCKERFILE_PATH='${REMOTE_TMP_DOCKERFILE_PATH}' IMAGE_NAME='${IMAGE_NAME}' CONTAINER_NAME='${CONTAINER_NAME}' LOCAL_REGISTRY_NAME='${LOCAL_REGISTRY_NAME}' LOCAL_REGISTRY_IMAGE='${LOCAL_REGISTRY_IMAGE}' HOST_PORT='${HOST_PORT}' CONTAINER_PORT='${CONTAINER_PORT}' APP_NAME='${APP_NAME}' REDIS_PORT='${REDIS_PORT}' MYSQL_PORT='${MYSQL_PORT}' MYSQL_DATABASE='${MYSQL_DATABASE}' MYSQL_USERNAME='${MYSQL_USERNAME}' MYSQL_PASSWORD='${MYSQL_PASSWORD}' BACKEND_NETWORK_MODE='${BACKEND_NETWORK_MODE}' bash -s" <<'REMOTE_SCRIPT'
set -euo pipefail

log() {
  echo "[remote-deploy] $1"
}

fail() {
  echo "[remote-deploy] 错误: $1" >&2
  exit 1
}

if ! command -v docker >/dev/null 2>&1; then
  fail "远端服务器未安装 Docker"
fi

sudo_exec() {
  printf '%s\n' "${REMOTE_PASSWORD}" | sudo -S "$@"
}

detect_host_gateway_ip() {
  local gateway_ip
  gateway_ip="$(sudo_exec docker network inspect bridge --format '{{range .IPAM.Config}}{{.Gateway}}{{end}}' 2>/dev/null || true)"
  if [[ -z "${gateway_ip}" ]]; then
    gateway_ip="$(ip route | awk '/default/ {print $3; exit}')"
  fi
  if [[ -z "${gateway_ip}" ]]; then
    fail "未能自动识别宿主机网关 IP，无法为容器配置 Redis/MySQL 地址"
  fi
  echo "${gateway_ip}"
}

if [[ "${BACKEND_NETWORK_MODE}" != "host" && "${BACKEND_NETWORK_MODE}" != "bridge" ]]; then
  fail "BACKEND_NETWORK_MODE 仅支持 host 或 bridge，当前值: ${BACKEND_NETWORK_MODE}"
fi

log "使用 sudo 创建正式部署目录"
sudo_exec mkdir -p "${REMOTE_TARGET_DIR}"

log "使用 sudo 移动 Dockerfile 到正式部署目录"
sudo_exec mv "${REMOTE_TMP_DOCKERFILE_PATH}" "${REMOTE_DOCKERFILE_PATH}"

log "使用 sudo 移动 jar 到正式部署目录"
sudo_exec mv "${REMOTE_TMP_JAR_PATH}" "${REMOTE_JAR_PATH}"

log "清理远端临时目录"
rm -rf "${REMOTE_TMP_DIR}" || true

HOST_GATEWAY_IP="$(detect_host_gateway_ip)"
log "检测到宿主机网关 IP: ${HOST_GATEWAY_IP}"

if [[ "${BACKEND_NETWORK_MODE}" == "host" ]]; then
  DB_HOST="127.0.0.1"
  REDIS_HOST="127.0.0.1"
  RUN_NETWORK_ARGS=(--network host)
  RUN_PORT_ARGS=()
  log "使用 host 网络模式，容器将通过 127.0.0.1 访问宿主机 MySQL/Redis"
else
  DB_HOST="${HOST_GATEWAY_IP}"
  REDIS_HOST="${HOST_GATEWAY_IP}"
  RUN_NETWORK_ARGS=()
  RUN_PORT_ARGS=(-p "${HOST_PORT}:${CONTAINER_PORT}")
  log "使用 bridge 网络模式，容器将通过 ${HOST_GATEWAY_IP} 访问宿主机 MySQL/Redis"
fi

if sudo_exec docker ps --format '{{.Names}}' | grep -Fxq "${LOCAL_REGISTRY_NAME}"; then
  log "本地 Docker 仓库已运行: ${LOCAL_REGISTRY_NAME}"
elif sudo_exec docker ps -a --format '{{.Names}}' | grep -Fxq "${LOCAL_REGISTRY_NAME}"; then
  log "启动已有的本地 Docker 仓库容器: ${LOCAL_REGISTRY_NAME}"
  sudo_exec docker start "${LOCAL_REGISTRY_NAME}" >/dev/null
else
  log "创建并启动本地 Docker 仓库: ${LOCAL_REGISTRY_NAME}"
  sudo_exec docker run -d \
    -p 5000:5000 \
    --restart unless-stopped \
    --name "${LOCAL_REGISTRY_NAME}" \
    "${LOCAL_REGISTRY_IMAGE}" >/dev/null
fi

if sudo_exec docker ps --format '{{.Names}}' | grep -Fxq "${CONTAINER_NAME}"; then
  log "检测到运行中的旧容器，准备停止: ${CONTAINER_NAME}"
  sudo_exec docker stop "${CONTAINER_NAME}" >/dev/null
fi

if sudo_exec docker ps -a --format '{{.Names}}' | grep -Fxq "${CONTAINER_NAME}"; then
  log "删除旧容器: ${CONTAINER_NAME}"
  sudo_exec docker rm "${CONTAINER_NAME}" >/dev/null
fi

log "基于远端目录构建镜像: ${IMAGE_NAME}"
sudo_exec docker build \
  --build-arg JAR_FILE="${APP_NAME}.jar" \
  -t "${IMAGE_NAME}" \
  "${REMOTE_TARGET_DIR}"

SPRING_DATASOURCE_URL="jdbc:mysql://${DB_HOST}:${MYSQL_PORT}/${MYSQL_DATABASE}?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai"

if [[ "${BACKEND_NETWORK_MODE}" == "bridge" ]]; then
  log "启动新容器，端口映射 ${HOST_PORT}:${CONTAINER_PORT}"
else
  log "启动新容器，host 网络模式"
fi
sudo_exec docker run -d \
  --name "${CONTAINER_NAME}" \
  --restart unless-stopped \
  "${RUN_NETWORK_ARGS[@]}" \
  "${RUN_PORT_ARGS[@]}" \
  -e "SPRING_REDIS_HOST=${REDIS_HOST}" \
  -e "SPRING_REDIS_PORT=${REDIS_PORT}" \
  -e "SPRING_DATASOURCE_URL=${SPRING_DATASOURCE_URL}" \
  -e "SPRING_DATASOURCE_USERNAME=${MYSQL_USERNAME}" \
  -e "SPRING_DATASOURCE_PASSWORD=${MYSQL_PASSWORD}" \
  -e "MYSQL_PASSWORD=${MYSQL_PASSWORD}" \
  "${IMAGE_NAME}" >/dev/null

log "当前容器状态:"
sudo_exec docker ps --filter "name=${CONTAINER_NAME}" --format 'table {{.Names}}\t{{.Image}}\t{{.Status}}\t{{.Ports}}'

log "最近 20 行容器日志:"
sudo_exec docker logs --tail 20 "${CONTAINER_NAME}" || true

log "部署完成"
REMOTE_SCRIPT

log "部署流程执行完毕"
