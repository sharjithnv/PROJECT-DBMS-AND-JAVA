@echo off
setlocal
echo ==============================================================
echo   CANTEEN PRE-ORDER SYSTEM - BUILD SCRIPT
echo ==============================================================

:: Ensure JDK 17 is on PATH if not present
where javac >nul 2>nul
if %errorlevel% neq 0 (
    if exist "C:\Users\sharj\.jdks\jdk-17.0.21.1+2\bin\javac.exe" (
        set "PATH=C:\Users\sharj\.jdks\jdk-17.0.21.1+2\bin;%PATH%"
        set "JAVA_HOME=C:\Users\sharj\.jdks\jdk-17.0.21.1+2"
    )
)

:: Ensure Maven is on PATH if not present
where mvn >nul 2>nul
if %errorlevel% neq 0 (
    if exist "C:\Users\sharj\.maven\apache-maven-3.9.6\bin\mvn.cmd" (
        set "PATH=C:\Users\sharj\.maven\apache-maven-3.9.6\bin;%PATH%"
    )
)

echo [INFO] Using Java version:
javac -version
echo.
echo [INFO] Using Maven version:
call mvn -version
echo.

echo [INFO] Compiling and Packaging Executable JAR with Maven...
call mvn clean package -DskipTests
if %errorlevel% neq 0 (
    echo.
    echo [ERROR] Maven build failed. Check the errors above.
    pause
    exit /b %errorlevel%
)

echo.
echo ==============================================================
echo [SUCCESS] Build Complete!
echo Executable JAR created at: target\canteen-preorder-system-1.0.0.jar
echo You can run 'start.bat' to launch the application.
echo ==============================================================
endlocal
pause

