# =============================================================================
# 启动前端开发服务（Next.js，端口 3000）
# 前置：frontend 已完成依赖安装（npm ci）
# 用法：powershell -ExecutionPolicy Bypass -File scripts/dev-frontend.ps1
# =============================================================================

$ErrorActionPreference = 'Stop'

$frontendDir = Join-Path (Split-Path -Parent $PSScriptRoot) 'frontend'

if (-not (Test-Path (Join-Path $frontendDir 'package.json'))) {
    throw 'frontend/package.json 不存在，前端工程尚未建立。'
}

Push-Location $frontendDir
try {
    npm run dev
}
finally {
    Pop-Location
}
