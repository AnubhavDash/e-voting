ARG DOCKER_REGISTRY
FROM $DOCKER_REGISTRY/ev/java:17.0.5
ENV TZ Europe/Zurich
ARG JAR_FILE=target/*-runnable.jar
COPY ${JAR_FILE} /data/appl/vote-verification.jar

WORKDIR /data/appl/
USER evote
CMD java -Dloader.path="libs" -jar vote-verification.jar

HEALTHCHECK --timeout=3s --retries=4 CMD curl -AF --noproxy localhost -fk http://localhost:${SERVER_PORT}/vv-ws-rest/actuator/health | grep UP || exit 1