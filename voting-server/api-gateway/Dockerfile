ARG DOCKER_REGISTRY
FROM $DOCKER_REGISTRY/ev/java:17.0.5
ENV TZ Europe/Zurich
ARG JAR_FILE=target/*.jar
COPY ${JAR_FILE} /data/appl/api-gateway.jar

WORKDIR /data/appl/
USER evote
CMD java -Dloader.path="libs" -jar api-gateway.jar

HEALTHCHECK --timeout=3s --retries=4 CMD curl -AF --noproxy localhost -fk http://localhost:${SERVER_PORT}/ag-ws-rest/actuator/health | grep UP || exit 1