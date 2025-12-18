#!/bin/bash
set -e
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m'

log_info() { echo -e "${GREEN}[INFO]${NC} $1"; }
log_error() { echo -e "${RED}[ERROR]${NC} $1"; }
log_step() { echo -e "${BLUE}[STEP]${NC} $1"; }

check_docker() {
    if ! docker info > /dev/null 2>&1; then
        log_error "Docker não está rodando."
        exit 1
    fi
}

case "${1:-help}" in
    start)
        log_step "Iniciando build e execução..."
        check_docker
        docker compose up --build -d
        log_info "Containers iniciados!"
        ;;
    stop)
        docker compose down
        log_info "Containers parados!"
        ;;
    logs)
        docker compose logs -f ${2:-}
        ;;
    status)
        docker compose ps
        ;;
    clean)
        docker compose down -v
        log_info "Limpeza completa!"
        ;;
    *)
        echo "Uso: ./run.sh [start|stop|logs|status|clean]"
        ;;
esac
