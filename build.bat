@echo off
echo Building AI Companion Mod...
echo.

if not exist gradlew.bat (
    echo Generating Gradle wrapper...
    gradle wrapper --gradle-version 8.5
)

call gradlew.bat build

if %errorlevel% equ 0 (
    echo.
    echo Build successful!
    echo JAR location: build\libs\ai-companion-mod-1.0.0.jar
) else (
    echo.
    echo Build failed!
)

pause