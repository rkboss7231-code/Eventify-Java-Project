# ---- Build stage: compile and package the WAR with Maven ----
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -B clean package

# ---- Run stage: Tomcat 10.1 (Jakarta Servlet 6) ----
FROM tomcat:10.1-jdk17
# Serve the app at the root path (/) instead of /eventify
RUN rm -rf /usr/local/tomcat/webapps/*
COPY --from=build /app/target/eventify.war /usr/local/tomcat/webapps/ROOT.war

# Render provides the port in $PORT (default 8080 locally).
# Rewrite Tomcat's connector port at container start, then run Tomcat.
CMD ["sh", "-c", "sed -i \"s/port=\\\"8080\\\"/port=\\\"${PORT:-8080}\\\"/\" /usr/local/tomcat/conf/server.xml && exec catalina.sh run"]
