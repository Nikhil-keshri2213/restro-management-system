docker compose --env-file .env -f infrastructure/docker/docker-compose.yml ps     # kafka should be healthy
./scripts/create-topics.ps1
docker exec restro-kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --list
docker exec restro-kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --describe --topic restro.order.placed


set "DB_USERNAME=restro"
set "DB_PASSWORD=admin"
set "JAVA_TOOL_OPTIONS=-Duser.timezone=Asia/Kolkata"
mvn spring-boot:run