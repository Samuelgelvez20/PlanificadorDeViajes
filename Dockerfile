FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY . .
RUN mvn -B -DskipTests package && mkdir /jars && \
    for service in api-gateway auth-service trip-service external-provider-service; do \
      cp "$service"/target/*.jar "/jars/$service.jar" || exit 1; \
    done

FROM eclipse-temurin:21
COPY --from=build /jars /app
USER 10001
