
# 1. Base Image: Java 17 (SSAFY 공통 버전)
FROM openjdk:17-jdk-alpine

# 2. 작업 디렉토리 설정
WORKDIR /app

# 3. 빌드된 JAR 파일 변수 설정 (Gradle 기준)
# Maven 사용 시: target/*.jar 로 변경
ARG JAR_FILE=build/libs/*.jar

# 4. JAR 파일을 컨테이너 내부로 복사
COPY ${JAR_FILE} app.jar

# 5. 실행 명령어
ENTRYPOINT ["java", "-jar", "/app/app.jar"]

EXPOSE 8080
