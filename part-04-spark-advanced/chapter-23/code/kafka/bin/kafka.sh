#!/bin/bash
# Run one of Kafka's command-line tools, e.g.  bin/kafka.sh topics --list
#   topics          -> kafka-topics.sh            consumer-groups -> kafka-consumer-groups.sh
#   console-consumer -> kafka-console-consumer.sh  get-offsets     -> kafka-get-offsets.sh
cd "$(dirname "$0")/.."
tool=$1; shift
case $tool in
  topics)           cls=org.apache.kafka.tools.TopicCommand ;;
  consumer-groups)  cls=org.apache.kafka.tools.consumer.group.ConsumerGroupCommand ;;
  console-consumer) cls=org.apache.kafka.tools.consumer.ConsoleConsumer ;;
  get-offsets)      cls=org.apache.kafka.tools.GetOffsetShell ;;
  *) echo "unknown tool $tool"; exit 1 ;;
esac
exec java -Xmx256m -Dlog4j2.configurationFile=config/log4j2.properties -cp "$(bin/cp.sh)" $cls --bootstrap-server localhost:9092 "$@"
