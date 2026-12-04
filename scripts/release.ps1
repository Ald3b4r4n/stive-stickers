<#
.SYNOPSIS
  Gera e publica uma release do Stive Stickers no GitHub.

.DESCRIPTION
  1. (Opcional) Incrementa a versão em version.properties (SemVer).
  2. Confere se o CHANGELOG.md tem a seção da versão.
  3. Roda os testes e gera o APK de release assinado via Gradle.
  4. Copia o APK para dist/ e calcula o SHA-256.
  5. Faz commit, cria a tag vX.Y.Z, envia ao GitHub e publica a release com o APK.

.EXAMPLE
  .\scripts\release.ps1 -Bump patch
  .\scripts\release.ps1 -Bump none -SkipGit   # só gera o APK localmente
#>
param(
    [ValidateSet('none', 'patch', 'minor', 'major')]
    [string]$Bump = 'none',
    [switch]$SkipGit,
    [switch]$Draft
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

# ---------- Versão ----------
$propsFile = Join-Path $root 'version.properties'
$props = @{}
Get-Content $propsFile | Where-Object { $_ -match '^\s*([A-Z_]+)\s*=\s*(\d+)\s*$' } | ForEach-Object {
    $null = $_ -match '^\s*([A-Z_]+)\s*=\s*(\d+)\s*$'
    $props[$Matches[1]] = [int]$Matches[2]
}
$major = $props['VERSION_MAJOR']; $minor = $props['VERSION_MINOR']; $patch = $props['VERSION_PATCH']
switch ($Bump) {
    'major' { $major++; $minor = 0; $patch = 0 }
    'minor' { $minor++; $patch = 0 }
    'patch' { $patch++ }
}
$version = "$major.$minor.$patch"
$tag = "v$version"
if ($Bump -ne 'none') {
    (Get-Content $propsFile) `
        -replace '^VERSION_MAJOR=.*', "VERSION_MAJOR=$major" `
        -replace '^VERSION_MINOR=.*', "VERSION_MINOR=$minor" `
        -replace '^VERSION_PATCH=.*', "VERSION_PATCH=$patch" |
        Set-Content $propsFile -Encoding utf8
}
Write-Host "==> Versão $version" -ForegroundColor Magenta

# ---------- Changelog ----------
$changelog = Get-Content (Join-Path $root 'CHANGELOG.md') -Raw -Encoding utf8
$pattern = "(?ms)^## \[$([regex]::Escape($version))\][^\n]*\n(.*?)(?=^## \[|\z)"
$m = [regex]::Match($changelog, $pattern)
if (-not $m.Success) { throw "CHANGELOG.md não tem a seção '## [$version]'. Adicione as notas antes de publicar." }
$notes = $m.Groups[1].Value.Trim()

# ---------- Build ----------
# Pasta temporária curta evita o erro 'Unable to establish loopback connection' do Java no Windows.
$shortTmp = Join-Path ([System.IO.Path]::GetPathRoot($root)) 'tmp\gradle-tmp'
New-Item -ItemType Directory -Force $shortTmp | Out-Null
$env:TMP = $shortTmp; $env:TEMP = $shortTmp

& "$root\gradlew.bat" clean testDebugUnitTest assembleRelease --console=plain
if ($LASTEXITCODE -ne 0) { throw 'Falha no build Gradle.' }

$apk = Get-ChildItem "$root\app\build\outputs\apk\release\*.apk" | Select-Object -First 1
if (-not $apk) { throw 'APK de release não encontrado.' }
if (-not (Test-Path "$root\keystore.properties")) {
    Write-Warning 'keystore.properties ausente: o APK foi assinado com a chave de DEBUG.'
}

$dist = Join-Path $root 'dist'
New-Item -ItemType Directory -Force $dist | Out-Null
$outApk = Join-Path $dist "StiveStickers-$tag.apk"
Copy-Item $apk.FullName $outApk -Force
$sha = (Get-FileHash $outApk -Algorithm SHA256).Hash.ToLower()
"$sha  StiveStickers-$tag.apk" | Set-Content "$outApk.sha256" -Encoding ascii
Write-Host "==> APK: $outApk" -ForegroundColor Green
Write-Host "==> SHA-256: $sha"

if ($SkipGit) { return }

# ---------- Git + GitHub Release ----------
git add -A
git diff --cached --quiet
if ($LASTEXITCODE -ne 0) { git commit -m "chore(release): $tag" }
git tag -a $tag -m "Stive Stickers $tag"
git push origin HEAD
git push origin $tag

$body = @"
$notes

---
### 📥 Instalação / Install
Baixe **StiveStickers-$tag.apk** abaixo e abra no celular (Android 8.0+).
Download **StiveStickers-$tag.apk** below and open it on your phone (Android 8.0+).

**SHA-256:** ``$sha``
"@
$notesFile = Join-Path $dist "notes-$tag.md"
$body | Set-Content $notesFile -Encoding utf8

$ghArgs = @('release', 'create', $tag, $outApk, "$outApk.sha256", '--title', "Stive Stickers $tag", '--notes-file', $notesFile, '--latest')
if ($Draft) { $ghArgs += '--draft' }
gh @ghArgs
if ($LASTEXITCODE -ne 0) { throw 'Falha ao publicar a release no GitHub.' }
Write-Host "==> Release $tag publicada!" -ForegroundColor Green
