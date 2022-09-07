ARG DOCKER_REGISTRY
ARG VERSION
FROM ev/config-tools:$VERSION as config-tools
FROM $DOCKER_REGISTRY/ev/java:17.0.3

#Application Configuration
COPY ./src/main/resources/certificateProperties/ /home/evote/sdm/sdmConfig/certificateProperties
COPY ./src/main/resources/langs/ /home/evote/sdm/langs
COPY ./src/main/resources/plugin.xml /home/evote/sdm/plugin.xml
COPY ./target/sdm-backend-runnable.jar /home/evote/sdm-backend.jar
COPY --from=config-tools /home/evote/file-converter.jar /home/evote/sdm/integration/file_converter_tool/

#eeAlias
COPY ./src/main/resources/testdata/sdm/electionEvents/ /home/evote/sdm/integration/electionEvents
COPY ./src/main/resources/testdata/tools/file-converter/Post_E2E_DEV/output/ /home/evote/sdm/integration/electionEvents/Post_E2E_DEV/output
COPY ./src/main/resources/testdata/tools/file-converter/Post_E2E_DEV_1000/output/ /home/evote/sdm/integration/electionEvents/Post_E2E_DEV_1000/output
COPY ./src/main/resources/testdata/tools/file-converter/Post_E2E_DEV_10000/output/ /home/evote/sdm/integration/electionEvents/Post_E2E_DEV_10000/output
COPY ./src/main/resources/testdata/tools/DIS/Post_E2E_DEV/output/batch/ /home/evote/sdm/integration/electionEvents/Post_E2E_DEV/input
COPY ./src/main/resources/testdata/tools/DIS/Post_E2E_DEV_1000/output/batch/ /home/evote/sdm/integration/electionEvents/Post_E2E_DEV_1000/input
COPY ./src/main/resources/testdata/tools/DIS/Post_E2E_DEV_10000/output/batch/ /home/evote/sdm/integration/electionEvents/Post_E2E_DEV_10000/input

ENV HTTP_PORT=8090 \
 APP_CONTEXT=sdm-backend

RUN chown -R evote:evote /home/evote/

WORKDIR /home/evote

USER evote
CMD java -jar sdm-backend.jar
HEALTHCHECK --timeout=3s --retries=4 CMD curl --noproxy localhost -fk http://localhost:${HTTP_PORT}/${APP_CONTEXT}/status || exit 1
