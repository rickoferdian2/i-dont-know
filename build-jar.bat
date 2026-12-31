@echo off
setlocal
cd /d "%~dp0"
echo === Build DomainMod Fabric 1.21.11 ===
where javac >nul 2>nul
if errorlevel 1 (
    echo [ERROR] JDK 21 (javac) belum terpasang atau belum ada di PATH.
    echo Pasang Eclipse Temurin JDK 21 dari https://adoptium.net lalu coba lagi.
    pause
    exit /b 1
)
if exist "gradlew.bat" (
    call gradlew.bat build --no-daemon
) else (
    where gradle >nul 2>nul
    if errorlevel 1 (
        echo [ERROR] gradle dan gradlew.bat tidak ditemukan.
        echo Gunakan GitHub Actions (.github\workflows\build.yml) atau pasang Gradle 8.14+.
        pause
        exit /b 1
    )
    call gradle build --no-daemon
)
if errorlevel 1 (
    echo.
    echo [GAGAL] Build error. Salin pesan error di atas jika perlu diperbaiki.
    pause
    exit /b 1
)
echo.
echo [BERHASIL] Cek file .jar di folder: build\libs\
dir /b build\libs\*.jar
pause
