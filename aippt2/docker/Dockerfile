FROM openjdk:8-jdk
RUN cp /usr/share/zoneinfo/Asia/Shanghai /etc/localtime && echo 'Asia/Shanghai' > /etc/timezone
ENV LANG=C.UTF-8 LC_ALL=C.UTF-8
WORKDIR /app
ADD *.jar /app/app.jar
CMD exec java $JAVA_OPTS -jar /app/app.jar $APP_ENV