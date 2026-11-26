@echo off
setlocal
echo ==============================================================
echo   CANTEEN PRE-ORDER SYSTEM - LAUNCHER
echo ==============================================================

:: Ensure JDK 17 is on PATH if not present
where java >nul 2>nul
if %errorlevel% neq 0 (
    if exist "C:\Users\sharj\.jdks\jdk-17.0.21.1+2\bin\java.exe" (
        set "PATH=C:\Users\sharj\.jdks\jdk-17.0.21.1+2\bin;%PATH%"
        set "JAVA_HOME=C:\Users\sharj\.jdks\jdk-17.0.21.1+2"
    )
)

if not exist "target\canteen-preorder-system-1.0.0.jar" (
    echo [INFO] JAR not found. Running build.bat first...
    call build.bat
)

echo [INFO] Starting Canteen Pre-Order Desktop Application...
java -jar target\canteen-preorder-system-1.0.0.jar

if %errorlevel% neq 0 (
    echo.
    echo [NOTICE] Application closed or exited with code %errorlevel%.
)
endlocal

