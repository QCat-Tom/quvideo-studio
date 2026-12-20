# =============================================================================
# 启动后端开发服务：加载 backend/.env 到进程环境变量，打包后以 java -jar 启动
# 说明：仓库路径含中文时 mvn spring-boot:run 的 fork JVM 会解析类路径失败，
#       因此统一改为先 package 再运行可执行 jar。
# 前置：JAVA_HOME 指向 JDK 17，且 backend/.env 已按 backend/.env.example 创建
# 用法：powershell -ExecutionPolicy Bypass -File scripts/dev-backend.ps1
# =============================================================================

$ErrorActionPreference = 'Stop'

$root = Split-Path -Parent $PSScriptRoot
$backendDir = Join-Path $root 'backend'
$envFile = Join-Path $backendDir '.env'

if (-not (Test-Path $envFile)) {
    throw '未找到 backend/.env，请参照 backend/.env.example 创建后重试。'
}

Get-Content $envFile | ForEach-Object {
    $line = $_.Trim()
    if ($line -eq '' -or $line.StartsWith('#')) { return }
    $pair = $line -split '=', 2
    if ($pair.Count -eq 2) {
        Set-Item -Path ('Env:' + $pair[0].Trim()) -Value $pair[1].Trim()
    }
}

if ([string]::IsNullOrWhiteSpace($env:JAVA_HOME) -or -not (Test-Path (Join-Path $env:JAVA_HOME 'bin\java.exe'))) {
    throw 'JAVA_HOME 未指向可用的 JDK 17，请先设置后再运行本脚本。'
}

Push-Location $backendDir
try {
    mvn -B -DskipTests package
    if ($LASTEXITCODE -ne 0) {
        throw '后端打包失败，请检查 Maven 输出。'
    }
    & (Join-Path $env:JAVA_HOME 'bin\java.exe') -jar 'target\studio-backend-0.1.0-SNAPSHOT.jar'
}
finally {
    Pop-Location
}
