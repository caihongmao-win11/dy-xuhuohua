$ErrorActionPreference = "Stop"

$windowsDir = $PSScriptRoot
$repoRoot = Split-Path -Parent $windowsDir
$proj = Join-Path $windowsDir "DyXuhuohua.Windows.csproj"
$version = ([regex]::Match((Get-Content -LiteralPath $proj -Raw -Encoding UTF8), "<Version>([^<]+)</Version>")).Groups[1].Value.Trim()
if ([string]::IsNullOrWhiteSpace($version)) { throw "无法从 csproj 读取 Version" }

$publishDir = Join-Path $windowsDir "publish"
if (Test-Path -LiteralPath $publishDir) { Remove-Item -LiteralPath $publishDir -Recurse -Force }

dotnet publish $proj -c Release -r win-x64 --self-contained true `
    -p:PublishSingleFile=true -p:DebugType=none -p:PublishReferencesDocumentationFiles=false `
    -o $publishDir
if ($LASTEXITCODE -ne 0) { throw "dotnet publish 失败" }

$exe = Join-Path $publishDir "dy-xuhuohua.exe"
if (-not (Test-Path -LiteralPath $exe)) { throw "未找到发布产物：$exe" }

$distDir = Join-Path $repoRoot "dist"
New-Item -ItemType Directory -Path $distDir -Force | Out-Null
$outFile = Join-Path $distDir ("dy-xuhuohua-v" + $version + "-windows-x64.exe")
Copy-Item -LiteralPath $exe -Destination $outFile -Force
Write-Host ("Windows 发布完成：" + $outFile)
Write-Host ("大小：" + [math]::Round((Get-Item -LiteralPath $outFile).Length / 1MB, 2) + " MB")