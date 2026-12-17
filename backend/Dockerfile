# 阶段一：使用 Maven + JDK 25 构建多模块后端
FROM maven:3.9-eclipse-temurin-25 AS builder

WORKDIR /build

# 复制 Maven 配置与全部模块源码（本地 target 目录由 .dockerignore 排除）
COPY .mvn ./.mvn
COPY config ./config
COPY pom.xml ./
COPY fitcraft-domain ./fitcraft-domain
COPY fitcraft-application ./fitcraft-application
COPY fitcraft-infrastructure ./fitcraft-infrastructure
COPY fitcraft-interfaces ./fitcraft-interfaces
COPY fitcraft-bootstrap ./fitcraft-bootstrap

# 使用仓库内的阿里云 Maven Central 镜像加速云端构建；测试与风格机检在本地/CI 执行
RUN mvn -s .mvn/central-settings.xml -B -ntp clean package \
    -DskipTests \
    -Dcheckstyle.skip=true \
    -Dspotless.check.skip=true

# 阶段二：精简的 JRE 25 Alpine 运行时镜像
FROM eclipse-temurin:25-jre-alpine

WORKDIR /app

RUN addgroup -S fitcraft && adduser -S fitcraft -G fitcraft

COPY --from=builder --chown=fitcraft:fitcraft /build/fitcraft-bootstrap/target/fitcraft.jar /app/fitcraft.jar

USER fitcraft

# 默认以 prod profile 启动（关闭 Swagger 文档），可在云托管环境变量中覆盖
ENV TZ=Asia/Shanghai \
    SPRING_PROFILES_ACTIVE=prod \
    FITCRAFT_SERVER_PORT=8080 \
    JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=70.0 -Duser.timezone=Asia/Shanghai"

EXPOSE 8080

# exec 使 java 作为 PID 1 接收 SIGTERM，配合 Spring Boot graceful shutdown 优雅停机
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/fitcraft.jar"]
