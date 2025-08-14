#!/bin/bash

OUTPUT="$(date) 停止容器"
echo "$OUTPUT"
echo "$OUTPUT" > output.txt
docker stop caih-aippt 2>&1 | tee -a output.txt

echo ""
echo "" >> output.txt
OUTPUT="$(date) 删除容器"
echo "$OUTPUT"
echo "$OUTPUT" >> output.txt
docker rm caih-aippt 2>&1 | tee -a output.txt

echo ""
echo "" >> output.txt
OUTPUT="$(date) 删除镜像"
echo "$OUTPUT"
echo "$OUTPUT" >> output.txt
docker rmi caih/caih-aippt:1.0.0 2>&1 | tee -a output.txt

echo ""
echo "" >> output.txt
OUTPUT="$(date) 构建镜像"
echo "$OUTPUT"
echo "$OUTPUT" >> output.txt
docker build \
  -f Dockerfile \
  -t caih/caih-aippt:1.0.0 . 2>&1 | tee -a output.txt

echo ""
echo "" >> output.txt
OUTPUT="$(date) 运行容器"
echo "$OUTPUT"
echo "$OUTPUT" >> output.txt
docker run \
  -id \
  -e JAVA_OPTS="-Xms1024m -Xmx1024m" \
  -e APP_ENV="--spring.profiles.active=dev" \
  --log-opt max-size=10m \
  --log-opt max-file=1 \
  -v /mnt/caih/caih-aippt/data:/app/data \
  -v /mnt/caih/caih-aippt/log:/app/log \
  -p 58082:58080 \
  --name caih-aippt \
  -t caih/caih-aippt:1.0.0  2>&1 | tee -a output.txt

docker logs -f caih-aippt
