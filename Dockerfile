# ---- Build stage: compile and package the WAR with Ant ----
FROM tomcat:10.1-jdk17-temurin AS build
RUN apt-get update \
    && apt-get install -y --no-install-recommends ant \
    && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY FinalProject/ ./
RUN ant -Dtomcat.home=$CATALINA_HOME clean war

# ---- Runtime stage: Tomcat 10.1 serving the WAR at / ----
FROM tomcat:10.1-jdk17-temurin
RUN rm -rf /usr/local/tomcat/webapps/*
COPY --from=build /app/dist/msmepulse.war /usr/local/tomcat/webapps/ROOT.war
EXPOSE 8080
# Bind Tomcat's HTTP connector to Railway's $PORT (default 8080)
CMD ["sh", "-c", "sed -i \"s/port=\\\"8080\\\"/port=\\\"${PORT:-8080}\\\"/\" /usr/local/tomcat/conf/server.xml && exec catalina.sh run"]
