# =============================================================================
# 生成本地演示素材：8 张模板封面（1200x800 PNG）+ 2 张演示上传图（1600x1200 JPG）
# 仅依赖 Windows PowerShell 5.1 自带的 System.Drawing，不访问外部服务。
# 用法：powershell -ExecutionPolicy Bypass -File scripts/make-demo-assets.ps1
# =============================================================================

[CmdletBinding()]
param(
    [string]$Root = ''
)

$ErrorActionPreference = 'Stop'

Add-Type -AssemblyName System.Drawing

if ([string]::IsNullOrWhiteSpace($Root)) {
    $Root = Split-Path -Parent $PSScriptRoot
}

$templateDir = Join-Path $Root 'assets\templates'
$sampleDir = Join-Path $Root 'assets\samples'

New-Item -ItemType Directory -Force -Path $templateDir, $sampleDir | Out-Null

$templates = @(
    @{ File = 'demo-postcard.png';          Title = '夏日明信片'; Category = '创意图片'; Required = 2; From = '#7BA300'; To = '#173300' },
    @{ File = 'demo-cover.png';             Title = '杂志封面';   Category = '创意图片'; Required = 1; From = '#3A7BD5'; To = '#101B33' },
    @{ File = 'demo-wedding-classic.png';   Title = '经典婚纱';   Category = '婚纱写真'; Required = 2; From = '#C98A9A'; To = '#3A1E2A' },
    @{ File = 'demo-wedding-retro.png';     Title = '复古婚纱照'; Category = '婚纱写真'; Required = 3; From = '#B07A4A'; To = '#2B1A10' },
    @{ File = 'demo-pet-star.png';          Title = '萌宠明星';   Category = '萌宠';     Required = 1; From = '#E0A526'; To = '#3D2A05' },
    @{ File = 'demo-pet-festival.png';      Title = '萌宠贺卡';   Category = '萌宠';     Required = 2; From = '#5FA85F'; To = '#12301B' },
    @{ File = 'demo-festival-spring.png';   Title = '新春祝福';   Category = '节日祝福'; Required = 3; From = '#C8342F'; To = '#3D0B0A' },
    @{ File = 'demo-festival-autumn.png';   Title = '中秋团圆';   Category = '节日祝福'; Required = 1; From = '#8A6BB5'; To = '#1D1430' }
)

$samples = @(
    @{ File = 'sample-01.jpg'; Title = '演示素材 01'; Subtitle = '1600 × 1200 · 上传演示用图'; From = '#F5A524'; To = '#7B2D00' },
    @{ File = 'sample-02.jpg'; Title = '演示素材 02'; Subtitle = '1600 × 1200 · 上传演示用图'; From = '#2BB3A3'; To = '#0B3D5C' }
)

function New-RoundedPath {
    param(
        [float]$X,
        [float]$Y,
        [float]$Width,
        [float]$Height,
        [float]$Radius
    )

    $diameter = $Radius * 2
    $path = [System.Drawing.Drawing2D.GraphicsPath]::new()
    $path.AddArc($X, $Y, $diameter, $diameter, 180, 90)
    $path.AddArc($X + $Width - $diameter, $Y, $diameter, $diameter, 270, 90)
    $path.AddArc($X + $Width - $diameter, $Y + $Height - $diameter, $diameter, $diameter, 0, 90)
    $path.AddArc($X, $Y + $Height - $diameter, $diameter, $diameter, 90, 90)
    $path.CloseFigure()
    return $path
}

function New-TemplateCover {
    param(
        [hashtable]$Template,
        [string]$Directory
    )

    $width = 1200
    $height = 800
    $bitmap = [System.Drawing.Bitmap]::new($width, $height)
    $graphics = [System.Drawing.Graphics]::FromImage($bitmap)
    $graphics.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    $graphics.TextRenderingHint = [System.Drawing.Text.TextRenderingHint]::AntiAliasGridFit

    try {
        $rect = [System.Drawing.Rectangle]::new(0, 0, $width, $height)
        $fromColor = [System.Drawing.ColorTranslator]::FromHtml($Template.From)
        $toColor = [System.Drawing.ColorTranslator]::FromHtml($Template.To)
        $gradient = [System.Drawing.Drawing2D.LinearGradientBrush]::new($rect, $fromColor, $toColor, 35.0)
        $graphics.FillRectangle($gradient, $rect)
        $gradient.Dispose()

        # 背景装饰：半透明圆形与描边圆环
        $softWhite = [System.Drawing.SolidBrush]::new([System.Drawing.Color]::FromArgb(30, 255, 255, 255))
        $graphics.FillEllipse($softWhite, 760, -180, 620, 620)
        $graphics.FillEllipse($softWhite, 880, 420, 420, 420)
        $softWhite.Dispose()

        $ringPen = [System.Drawing.Pen]::new([System.Drawing.Color]::FromArgb(70, 255, 255, 255), 3.0)
        $graphics.DrawEllipse($ringPen, 700, 120, 520, 520)
        $graphics.DrawEllipse($ringPen, -160, 520, 480, 480)
        $ringPen.Dispose()

        # 左侧强调条
        $accent = [System.Drawing.SolidBrush]::new([System.Drawing.Color]::FromArgb(200, 255, 255, 255))
        $graphics.FillRectangle($accent, 90, 300, 8, 250)
        $accent.Dispose()

        $brandFont = [System.Drawing.Font]::new('Microsoft YaHei', [float]26, [System.Drawing.FontStyle]::Bold, [System.Drawing.GraphicsUnit]::Pixel)
        $brandBrush = [System.Drawing.SolidBrush]::new([System.Drawing.Color]::FromArgb(190, 255, 255, 255))
        $graphics.DrawString('QUVIDEO STUDIO', $brandFont, $brandBrush, [float]90, [float]90)

        $titleFont = [System.Drawing.Font]::new('Microsoft YaHei', [float]92, [System.Drawing.FontStyle]::Bold, [System.Drawing.GraphicsUnit]::Pixel)
        $titleBrush = [System.Drawing.SolidBrush]::new([System.Drawing.Color]::White)
        $graphics.DrawString($Template.Title, $titleFont, $titleBrush, [float]130, [float]290)

        $subFont = [System.Drawing.Font]::new('Microsoft YaHei', [float]34, [System.Drawing.FontStyle]::Regular, [System.Drawing.GraphicsUnit]::Pixel)
        $subBrush = [System.Drawing.SolidBrush]::new([System.Drawing.Color]::FromArgb(225, 255, 255, 255))
        $graphics.DrawString(('素材要求：{0} 张照片' -f $Template.Required), $subFont, $subBrush, [float]130, [float]430)

        # 分类标签
        $tagText = $Template.Category
        $tagFont = [System.Drawing.Font]::new('Microsoft YaHei', [float]30, [System.Drawing.FontStyle]::Bold, [System.Drawing.GraphicsUnit]::Pixel)
        $tagSize = $graphics.MeasureString($tagText, $tagFont)
        $tagWidth = [float]($tagSize.Width + 56)
        $tagHeight = [float]64
        $tagX = [float]130
        $tagY = [float]510

        $tagPath = New-RoundedPath -X $tagX -Y $tagY -Width $tagWidth -Height $tagHeight -Radius 32
        $tagFill = [System.Drawing.SolidBrush]::new([System.Drawing.Color]::FromArgb(46, 255, 255, 255))
        $graphics.FillPath($tagFill, $tagPath)
        $tagPen = [System.Drawing.Pen]::new([System.Drawing.Color]::FromArgb(120, 255, 255, 255), 2.0)
        $graphics.DrawPath($tagPen, $tagPath)
        $graphics.DrawString($tagText, $tagFont, $titleBrush, [float]($tagX + 28), [float]($tagY + 14))

        $tagFill.Dispose()
        $tagPen.Dispose()
        $tagPath.Dispose()

        $footFont = [System.Drawing.Font]::new('Microsoft YaHei', [float]24, [System.Drawing.FontStyle]::Regular, [System.Drawing.GraphicsUnit]::Pixel)
        $footBrush = [System.Drawing.SolidBrush]::new([System.Drawing.Color]::FromArgb(170, 255, 255, 255))
        $graphics.DrawString(('模板 ID：{0}' -f [System.IO.Path]::GetFileNameWithoutExtension($Template.File)), $footFont, $footBrush, [float]130, [float]660)

        $path = Join-Path $Directory $Template.File
        $bitmap.Save($path, [System.Drawing.Imaging.ImageFormat]::Png)

        $brandFont.Dispose()
        $brandBrush.Dispose()
        $titleFont.Dispose()
        $titleBrush.Dispose()
        $subFont.Dispose()
        $subBrush.Dispose()
        $tagFont.Dispose()
        $footFont.Dispose()
        $footBrush.Dispose()
    }
    finally {
        $graphics.Dispose()
        $bitmap.Dispose()
    }
}

function New-SampleImage {
    param(
        [hashtable]$Sample,
        [string]$Directory
    )

    $width = 1600
    $height = 1200
    $bitmap = [System.Drawing.Bitmap]::new($width, $height)
    $graphics = [System.Drawing.Graphics]::FromImage($bitmap)
    $graphics.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    $graphics.TextRenderingHint = [System.Drawing.Text.TextRenderingHint]::AntiAliasGridFit

    try {
        $rect = [System.Drawing.Rectangle]::new(0, 0, $width, $height)
        $fromColor = [System.Drawing.ColorTranslator]::FromHtml($Sample.From)
        $toColor = [System.Drawing.ColorTranslator]::FromHtml($Sample.To)
        $gradient = [System.Drawing.Drawing2D.LinearGradientBrush]::new($rect, $fromColor, $toColor, 60.0)
        $graphics.FillRectangle($gradient, $rect)
        $gradient.Dispose()

        $softWhite = [System.Drawing.SolidBrush]::new([System.Drawing.Color]::FromArgb(26, 255, 255, 255))
        $graphics.FillEllipse($softWhite, 980, -240, 900, 900)
        $graphics.FillEllipse($softWhite, -220, 700, 760, 760)
        $softWhite.Dispose()

        $framePen = [System.Drawing.Pen]::new([System.Drawing.Color]::FromArgb(90, 255, 255, 255), 4.0)
        $graphics.DrawRectangle($framePen, 80, 80, $width - 160, $height - 160)
        $framePen.Dispose()

        $ringPen = [System.Drawing.Pen]::new([System.Drawing.Color]::FromArgb(80, 255, 255, 255), 6.0)
        $graphics.DrawEllipse($ringPen, 1050, 640, 380, 380)
        $ringPen.Dispose()

        $format = [System.Drawing.StringFormat]::new()
        $format.Alignment = [System.Drawing.StringAlignment]::Center
        $format.LineAlignment = [System.Drawing.StringAlignment]::Center

        $titleFont = [System.Drawing.Font]::new('Microsoft YaHei', [float]120, [System.Drawing.FontStyle]::Bold, [System.Drawing.GraphicsUnit]::Pixel)
        $titleBrush = [System.Drawing.SolidBrush]::new([System.Drawing.Color]::White)
        $titleRect = [System.Drawing.RectangleF]::new(0, 420, $width, 180)
        $graphics.DrawString($Sample.Title, $titleFont, $titleBrush, $titleRect, $format)

        $subFont = [System.Drawing.Font]::new('Microsoft YaHei', [float]44, [System.Drawing.FontStyle]::Regular, [System.Drawing.GraphicsUnit]::Pixel)
        $subBrush = [System.Drawing.SolidBrush]::new([System.Drawing.Color]::FromArgb(220, 255, 255, 255))
        $subRect = [System.Drawing.RectangleF]::new(0, 600, $width, 100)
        $graphics.DrawString($Sample.Subtitle, $subFont, $subBrush, $subRect, $format)

        $footFont = [System.Drawing.Font]::new('Microsoft YaHei', [float]30, [System.Drawing.FontStyle]::Bold, [System.Drawing.GraphicsUnit]::Pixel)
        $footBrush = [System.Drawing.SolidBrush]::new([System.Drawing.Color]::FromArgb(190, 255, 255, 255))
        $graphics.DrawString('QUVIDEO STUDIO · SAMPLE', $footFont, $footBrush, [float]120, [float]120)

        $path = Join-Path $Directory $Sample.File
        $bitmap.Save($path, [System.Drawing.Imaging.ImageFormat]::Jpeg)

        $format.Dispose()
        $titleFont.Dispose()
        $titleBrush.Dispose()
        $subFont.Dispose()
        $subBrush.Dispose()
        $footFont.Dispose()
        $footBrush.Dispose()
    }
    finally {
        $graphics.Dispose()
        $bitmap.Dispose()
    }
}

Write-Host '生成模板封面...'
foreach ($template in $templates) {
    New-TemplateCover -Template $template -Directory $templateDir
    Write-Host ('  写入 {0}' -f $template.File)
}

Write-Host '生成演示上传图...'
foreach ($sample in $samples) {
    New-SampleImage -Sample $sample -Directory $sampleDir
    Write-Host ('  写入 {0}' -f $sample.File)
}

# 读回校验：数量与尺寸
$checks = @()
foreach ($template in $templates) {
    $checks += @{ Path = (Join-Path $templateDir $template.File); Width = 1200; Height = 800 }
}
foreach ($sample in $samples) {
    $checks += @{ Path = (Join-Path $sampleDir $sample.File); Width = 1600; Height = 1200 }
}

Write-Host '读回校验：'
$failed = $false
foreach ($check in $checks) {
    if (-not (Test-Path $check.Path)) {
        Write-Host ('  MISSING {0}' -f $check.Path)
        $failed = $true
        continue
    }

    $image = [System.Drawing.Image]::FromFile($check.Path)
    try {
        $actualWidth = $image.Width
        $actualHeight = $image.Height
        $sizeBytes = (Get-Item $check.Path).Length
    }
    finally {
        $image.Dispose()
    }

    $ok = ($actualWidth -eq $check.Width) -and ($actualHeight -eq $check.Height)
    if (-not $ok) {
        $failed = $true
    }

    Write-Host ('  {0}  {1}  {2}x{3}  {4} bytes' -f ($(if ($ok) { 'OK     ' } else { 'INVALID' })), (Split-Path -Leaf $check.Path), $actualWidth, $actualHeight, $sizeBytes)
}

$templateCount = (Get-ChildItem -Path $templateDir -Filter '*.png' -File).Count
$sampleCount = (Get-ChildItem -Path $sampleDir -Filter '*.jpg' -File).Count
Write-Host ('文件数量：templates={0}，samples={1}' -f $templateCount, $sampleCount)

if ($failed -or $templateCount -ne $templates.Count -or $sampleCount -ne $samples.Count) {
    throw '演示素材生成校验失败'
}

Write-Host '全部素材生成并校验通过。'
