@echo off
set JAVA_HOME=C:\Users\xiamu\.jdks\corretto-23.0.2
set PATH=%JAVA_HOME%\bin;%PATH%
cd /d D:\???????\?????????\demo
call .\mvnw.cmd -q -DskipTests -Dmaven.repo.local=.m2repo spring-boot:run > backend.log 2>&1
