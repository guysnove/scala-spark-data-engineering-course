#!/bin/bash
# Start the single-node Kafka broker in the background. The first time, format its storage with a new cluster id.
set -e
cd "$(dirname "$0")/.."
CP=$(bin/cp.sh); mkdir -p logs
JAVA="java -Xmx512m -Dlog4j2.configurationFile=config/log4j2.properties -cp $CP"
if [ ! -f data/kafka-logs/meta.properties ]; then
  id=$($JAVA kafka.tools.StorageTool random-uuid)
  $JAVA kafka.tools.StorageTool format -t "$id" -c config/server.properties | tail -n 1
fi
nohup $JAVA kafka.Kafka config/server.properties > logs/stdout.log 2>&1 &
echo $! > logs/kafka.pid
for i in $(seq 1 60); do
  if grep -q "Kafka Server started\|started (kafka.server.KafkaRaftServer)\|Transitioning from RECOVERY to RUNNING\|BrokerServer id=1] Transition from STARTING to STARTED" logs/broker.log 2>/dev/null; then break; fi
  sleep 1
done
echo "Kafka broker started (pid $(cat logs/kafka.pid)), listening on localhost:9092"
