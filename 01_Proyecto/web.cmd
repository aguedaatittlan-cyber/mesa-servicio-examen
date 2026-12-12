@echo off
setlocal
cd /d "%~dp0" || exit /b 1
if not defined JAVA_HOME if exist "C:\Program Files\Java\jdk-22\bin\javac.exe" set "JAVA_HOME=C:\Program Files\Java\jdk-22"
if defined JAVA_HOME set "PATH=%JAVA_HOME%\bin;%PATH%"
where.exe /q javac.exe
if errorlevel 1 (
    echo Instala un JDK 17 o superior o configura JAVA_HOME.
    exit /b 1
)
set "MAVEN=mvn.cmd"
where.exe /q mvn.cmd
if errorlevel 1 set "MAVEN=C:\Program Files\NetBeans-24\netbeans\java\maven\bin\mvn.cmd"
if not exist "%MAVEN%" (
    where.exe /q mvn.cmd
    if errorlevel 1 (
        echo Instala Maven o agrega su carpeta bin a PATH.
        exit /b 1
    )
)
if not exist "target\pg-tmp" mkdir "target\pg-tmp"
set JAVA_TOOL_OPTIONS=-Djava.io.tmpdir="%CD%\target\pg-tmp" %JAVA_TOOL_OPTIONS%
if defined MAVEN_REPO set MAVEN_OPTS=%MAVEN_OPTS% -Dmaven.repo.local="%MAVEN_REPO%"
if /i "%~1"=="pruebas" (
    call "%MAVEN%" -B test
) else (
    call "%MAVEN%" -B spring-boot:test-run -Dspring-boot.run.main-class=ejercicio3.Ejercicio3Local
)
exit /b %errorlevel%