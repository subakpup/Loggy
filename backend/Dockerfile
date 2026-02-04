# 1. Base Image: Java 17 (런타임이면 jre도 가능하지만 일단 jdk로 유지)
FROM eclipse-temurin:17-jdk

# 타임존 설정
ENV TZ=Asia/Seoul

# 2. 작업 디렉토리
WORKDIR /app

# 3. Jenkins가 EC2 buildctx/backend/artifacts/backend/app.jar 로 복사해둘 예정
COPY artifacts/backend/app.jar app.jar

# 4. 포트
EXPOSE 8080

# 5. 실행
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
