#!/bin/bash
# Stop the broker cleanly (SIGTERM: it flushes and closes its logs).
cd "$(dirname "$0")/.."
[ -f logs/kafka.pid ] && kill "$(cat logs/kafka.pid)" 2>/dev/null && while kill -0 "$(cat logs/kafka.pid)" 2>/dev/null; do sleep 1; done
rm -f logs/kafka.pid; echo "Kafka broker stopped"
