@echo off
setlocal
set "LOCAL_JDK=%USERPROFILE%\.tools\jdk-21.0.13.1+2"
set "LOCAL_MVN=%USERPROFILE%\.tools\apache-maven-3.9.9\bin\mvn.cmd"

if exist "%LOCAL_JDK%\bin\java.exe" (
    set "JAVA_HOME=%LOCAL_JDK%"
    set "PATH=%LOCAL_JDK%\bin;%PATH%"
)

if exist "target\student-management-system-1.0.0.jar" (
    java -jar "target\student-management-system-1.0.0.jar"
    exit /b %ERRORLEVEL%
)

if exist "%LOCAL_MVN%" (
    call "%LOCAL_MVN%" package -DskipTests && java -jar "target\student-management-system-1.0.0.jar"
) else (
    mvn package -DskipTests && java -jar "target\student-management-system-1.0.0.jar"
)
