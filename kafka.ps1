docker compose --env-file .env -f infrastructure/docker/docker-compose.yml ps     # kafka should be healthy
./scripts/create-topics.ps1
docker exec restro-kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --list
docker exec restro-kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --describe --topic restro.order.placed