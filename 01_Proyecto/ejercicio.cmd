@echo off
setlocal
cd /d "%~dp0" || exit /b 1
if not defined JAVA_HOME if exist "C:\Program Files\Java\jdk-22\bin\javac.exe" set "JAVA_HOME=C:\Program Files\Java\jdk-22"
if defined JAVA_HOME set "PATH=%JAVA_HOME%\bin;%PATH%"
where.exe /q javac.exe
if errorlevel 1 (
    echo Se requiere un JDK 17 o superior. Configura JAVA_HOME o agrega el JDK a PATH.
    exit /b 1
)
if not exist target\classes mkdir target\classes
javac --release 17 -encoding UTF-8 -d target\classes src\main\java\ejercicio1\*.java src\main\java\ejercicio2\*.java
if errorlevel 1 exit /b 1
if /i "%~1"=="pruebas" goto pruebas
if /i "%~1"=="demo" goto demo
if /i "%~1"=="flujo" goto flujo
if /i "%~1"=="pruebas2" goto pruebas
java -cp target\classes ejercicio1.Consola
exit /b %errorlevel%

:demo
java -cp target\classes ejercicio1.Demo
exit /b %errorlevel%

:flujo
java -cp target\classes ejercicio2.DemoAtencion
exit /b %errorlevel%

:pruebas
if not defined JUNIT_LIB set "JUNIT_LIB=C:\Program Files\NetBeans-24\netbeans\platform\modules\ext"
if not exist "%JUNIT_LIB%\junit-4.13.2.jar" goto maven
if not exist "%JUNIT_LIB%\hamcrest-core-1.3.jar" goto maven
set "CP=target\classes;target\test-classes;%JUNIT_LIB%\junit-4.13.2.jar;%JUNIT_LIB%\hamcrest-core-1.3.jar"
if not exist target\test-classes mkdir target\test-classes
javac --release 17 -encoding UTF-8 -cp "%CP%" -d target\test-classes src\test\java\ejercicio1\*.java src\test\java\ejercicio2\*.java
if errorlevel 1 exit /b 1
set "PRUEBAS=ejercicio1.CalculadoraTest ejercicio2.FlujoAtencionTest"
if /i "%~1"=="pruebas2" set "PRUEBAS=ejercicio2.FlujoAtencionTest"
java -cp "%CP%" org.junit.runner.JUnitCore %PRUEBAS%
exit /b %errorlevel%

:maven
where.exe /q mvn.cmd
if errorlevel 1 (
    echo Para las pruebas configura JUNIT_LIB con los JAR de JUnit y Hamcrest o agrega Maven a PATH.
    exit /b 1
)
if /i "%~1"=="pruebas2" (
    call mvn -Dtest=FlujoAtencionTest test
) else (
    call mvn test
)
exit /b %errorlevel%

