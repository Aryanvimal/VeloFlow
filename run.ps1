# VeloFlow - Build & Run Script for Windows PowerShell
# This script compiles and runs the application without requiring a Maven installation.

$ErrorActionPreference = "Stop"

Clear-Host
Write-Host "==================================================" -ForegroundColor Cyan
Write-Host "             VELOFLOW BOOTSTRAPPER                " -ForegroundColor Cyan
Write-Host "==================================================" -ForegroundColor Cyan

# 1. Ensure output directories exist
Write-Host "[1/4] Preparing directories..." -ForegroundColor Yellow
$null = New-Item -ItemType Directory -Force -Path "lib"
$null = New-Item -ItemType Directory -Force -Path "target/classes"

# 2. Download Gson jar if missing
$jarPath = "lib/gson-2.10.1.jar"
if (-not (Test-Path $jarPath)) {
    Write-Host "[2/4] Downloading Gson dependency from Maven Central..." -ForegroundColor Yellow
    try {
        $uri = "https://repo1.maven.org/maven2/com/google/code/gson/gson/2.10.1/gson-2.10.1.jar"
        Invoke-WebRequest -Uri $uri -OutFile $jarPath -UseBasicParsing
        Write-Host " -> Successfully downloaded Gson." -ForegroundColor Green
    } catch {
        Write-Host " -> [ERROR] Failed to download Gson. Please check internet connection: $_" -ForegroundColor Red
        Exit 1
    }
} else {
    Write-Host "[2/4] Gson library already present in lib/." -ForegroundColor Green
}

# 3. Compile Java Source Files
Write-Host "[3/4] Compiling Java source files..." -ForegroundColor Yellow
$javaFiles = Get-ChildItem -Path "src/main/java/com/veloflow/*.java" | Select-Object -ExpandProperty FullName
if ($javaFiles.Count -eq 0) {
    Write-Host " -> [ERROR] No Java files found in src/main/java/com/veloflow/" -ForegroundColor Red
    Exit 1
}

# Compile command with classpath targeting the downloaded jar and outputting to target/classes
javac -cp $jarPath -d target/classes $javaFiles
Write-Host " -> Compilation successful." -ForegroundColor Green

# 4. Copy resource files (HTML, CSS, JS) into classpath output folder
Write-Host "[4/4] Syncing frontend web assets to build classpath..." -ForegroundColor Yellow
if (Test-Path "src/main/resources") {
    # Recursively copy resources folder contents to output directory
    Copy-Item -Path "src/main/resources/*" -Destination "target/classes" -Recurse -Force
    Write-Host " -> Resources synced." -ForegroundColor Green
} else {
    Write-Host " -> [ERROR] Resources directory not found." -ForegroundColor Red
    Exit 1
}

Write-Host "==================================================" -ForegroundColor Green
Write-Host " Launching VeloFlow Server..." -ForegroundColor Green
Write-Host "==================================================" -ForegroundColor Green

# Run compiled class using java command with output directory and gson jar on classpath
java -cp "target/classes;lib/gson-2.10.1.jar" com.veloflow.Main
