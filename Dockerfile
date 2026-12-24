# 웹을 빌드해 백엔드에 넣고, 서버 하나로 만든다. 시험은 여기서 돌리지 않는다(README.md의 시험 절)
FROM node:22-alpine AS web
WORKDIR /web
COPY web/package.json web/package-lock.json ./
RUN npm ci
COPY web/ ./
RUN npm run build

FROM maven:3.9-eclipse-temurin-21-alpine AS backend
WORKDIR /backend
COPY backend/pom.xml ./
RUN mvn -B -q dependency:go-offline
COPY backend/src ./src
COPY --from=web /web/dist ./src/main/resources/static
RUN mvn -B -q package -DskipTests

FROM eclipse-temurin:21-jre-alpine
# 관리자 권한 없이 돌린다. 방 윤곽 파일을 두는 /data에만 쓸 수 있다
RUN adduser -D detecam && mkdir /data && chown detecam /data
USER detecam
COPY --from=backend /backend/target/detecam-server.jar /server.jar
ENV DETECAM_STORAGE_FOLDER=/data
VOLUME /data
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/server.jar"]
