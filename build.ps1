# Tests, then builds build\dist\MasterlineHunter\MasterlineHunter.exe. Publishing is a separate, manual step.
$ErrorActionPreference = "Stop"
New-Item -ItemType Directory -Force (Join-Path $PSScriptRoot "build") | Out-Null
Set-Location $PSScriptRoot
& .venv\Scripts\python.exe -W ignore -m unittest discover -s tests
if ($LASTEXITCODE -ne 0) { throw "Tests fehlgeschlagen" }
$version = (Select-String -Path hunter.py -Pattern '^VERSION = "(.+)"').Matches[0].Groups[1].Value
# Name, version and origin in the file's properties; programs without them look suspicious to virus scanners.
$n = ($version -replace '-.*').Split('.') -join ', '
@"
VSVersionInfo(ffi=FixedFileInfo(filevers=($n, 0), prodvers=($n, 0)), kids=[
  StringFileInfo([StringTable('040704B0', [StringStruct('FileDescription', 'Masterline Hunter'), StringStruct('ProductName', 'Masterline Hunter'),
    StringStruct('CompanyName', 'Lunar0710'), StringStruct('ProductVersion', '$version'), StringStruct('FileVersion', '$version'),
    StringStruct('LegalCopyright', 'https://lunar0710.github.io/Blossom-client-Main/hunter.html')])]),
  VarFileInfo([VarStruct('Translation', [1031, 1200])])])
"@ | Out-File -Encoding utf8 build\version_info.txt
& .venv\Scripts\pyinstaller.exe --noconfirm --clean --windowed --noupx --version-file "$PSScriptRoot\build\version_info.txt" --log-level WARN --name MasterlineHunter --add-data "$PSScriptRoot\data.json;." --add-data "$PSScriptRoot\german.json;." --add-data "$PSScriptRoot\mastery.json;." --add-data "$PSScriptRoot\masterline.png;." --add-data "$PSScriptRoot\masterline_bar.png;." --add-data "$PSScriptRoot\icon.png;." --icon "$PSScriptRoot\icon.ico" `
    --collect-submodules winrt --distpath build\dist --workpath build\work --specpath build hunter.py
if ($LASTEXITCODE -ne 0) { throw "Build fehlgeschlagen" }
# Part of Windows 10 and later; PyInstaller only picks them up from whatever program is on the PATH.
Remove-Item build\dist\MasterlineHunter\_internal\api-ms-win-*.dll, build\dist\MasterlineHunter\_internal\ucrtbase.dll -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force build\release | Out-Null
$zip = "build\release\MasterlineHunter-$version.zip"
if (Test-Path $zip) { Remove-Item -LiteralPath $zip }
Compress-Archive -Path "build\dist\MasterlineHunter\*" -DestinationPath $zip
$sha = (Get-FileHash $zip -Algorithm SHA256).Hash.ToLower()
@{ version = $version; file = "MasterlineHunter-$version.zip"; sha256 = $sha } | ConvertTo-Json |
    ForEach-Object { [IO.File]::WriteAllText((Join-Path $PSScriptRoot "build\release\version.json"), $_) }
# The installer for the website; NSIS comes with electron-builder's cache.
$nsis = @("${env:ProgramFiles(x86)}\NSIS\makensis.exe") + @(Get-ChildItem "$env:LOCALAPPDATA\electron-builder\Cache\nsis" -Recurse -Filter makensis.exe -ErrorAction SilentlyContinue | % FullName) |
    Where-Object { Test-Path $_ } | Select-Object -First 1
& $nsis /V2 "/DVERSION=$version" installer.nsi
if ($LASTEXITCODE -ne 0) { throw "Installer fehlgeschlagen" }
Write-Host "Fertig: $zip und build\release\MasterlineHunter-Setup.exe"
