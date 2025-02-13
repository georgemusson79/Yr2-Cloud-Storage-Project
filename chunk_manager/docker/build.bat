mvn -f ../pom.xml clean package && ^
docker-compose up --build user-portal -d && ^
docker cp "../target/client-uber.jar" user-portal:/home/ntu-user/NetBeansProjects/ && ^
docker cp "../target/filemgr-container-conn-uber.jar" user-portal:/home/ntu-user/NetBeansProjects/ && ^
docker cp "../target/load-balancer-uber.jar" user-portal:/home/ntu-user/NetBeansProjects/ && ^
docker cp "./storage/client.sh" user-portal:/home/ntu-user/NetBeansProjects/ && ^
docker cp "./storage/fileServer.sh" user-portal:/home/ntu-user/NetBeansProjects/ && ^
docker cp "./storage/load-balancer.sh" user-portal:/home/ntu-user/NetBeansProjects/ && ^
docker-compose down user-portal && ^
cmd /k

