@echo off
setlocal
echo ==============================================================
echo   CAMPUS PAY - UPI PAYMENT SIMULATOR LAUNCHER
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

echo [INFO] Starting UPI Payment Simulator Application...
java -cp target\canteen-preorder-system-1.0.0.jar com.canteen.simulator.PaymentSimulatorApp

if %errorlevel% neq 0 (
    echo.
    echo [NOTICE] Payment Simulator closed or exited with code %errorlevel%.
)
endlocal
