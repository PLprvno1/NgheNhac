param([string]$Serial = $env:ANDROID_SERIAL)

$ErrorActionPreference = 'Stop'
$adb = (Get-Command adb.exe -ErrorAction SilentlyContinue).Source
if (!$adb) {
    $sdk = $env:ANDROID_HOME
    if (!$sdk) { $sdk = $env:ANDROID_SDK_ROOT }
    if (!$sdk) {
        $properties = Join-Path $PSScriptRoot '..\..\local.properties'
        if (Test-Path -LiteralPath $properties) {
            $sdkLine = Get-Content -LiteralPath $properties | Where-Object { $_ -match '^sdk\.dir=' } | Select-Object -First 1
            if ($sdkLine) { $sdk = $sdkLine.Substring(8).Replace('\:', ':').Replace('\\', '\') }
        }
    }
    if ($sdk) { $adb = Join-Path $sdk 'platform-tools\adb.exe' }
}
if (!$adb -or !(Test-Path -LiteralPath $adb)) { throw 'ADB not found. Set ANDROID_HOME or add platform-tools to PATH.' }
if (!$Serial) {
    $devices = @(& $adb devices | ForEach-Object {
        if ($_ -match '^(emulator-\d+)\s+device\s*$') { $Matches[1] }
    })
    if ($devices.Count -ne 1) {
        throw ('Start one emulator or pass -Serial. Connected emulators: ' + ($devices -join ', '))
    }
    $Serial = $devices[0]
}
& $adb -s $Serial reverse tcp:8766 tcp:8766
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
& python (Join-Path $PSScriptRoot 'server.py')
exit $LASTEXITCODE
