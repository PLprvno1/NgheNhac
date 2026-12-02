param([switch]$Standard,[switch]$Install)
$ErrorActionPreference='Stop'
$projectRoot=Split-Path -Parent $PSScriptRoot
if(-not $env:JAVA_HOME){
    $jdkRoot=Join-Path $env:LOCALAPPDATA 'NgheNhacBuild\jdk-17'
    $jdk=Get-ChildItem -LiteralPath $jdkRoot -Directory -ErrorAction SilentlyContinue | Where-Object {Test-Path (Join-Path $_.FullName 'bin\java.exe')} | Select-Object -First 1
    if($jdk){$env:JAVA_HOME=$jdk.FullName}
}
Push-Location -LiteralPath $projectRoot
try{
    $buildArgs=@('--offline')
    if($Standard){$buildArgs+='-PdemoDownloads=false'}
    $buildArgs+=':app:assembleDebug'
    # Windows PowerShell wraps native stderr warnings as ErrorRecords. Keep them visible,
    # but determine build success from Gradle's exit code rather than warning text.
    $previousErrorPreference=$ErrorActionPreference
    try {
        $ErrorActionPreference='Continue'
        & .\gradlew.bat @buildArgs
        $gradleExit=$LASTEXITCODE
    } finally { $ErrorActionPreference=$previousErrorPreference }
    if($gradleExit -ne 0){throw "Debug build failed (exit $gradleExit)."}
    if($Install){
        $sdkLine=Get-Content -LiteralPath local.properties | Where-Object {$_ -match '^sdk.dir='} | Select-Object -First 1
        $sdkRoot=($sdkLine -replace '^sdk.dir=','').Replace('\\','\').Replace('\:',':')
        $apk=if($Standard){'app/build-standard/outputs/apk/debug/app-debug.apk'}else{'app/build-demo/outputs/apk/debug/app-debug.apk'}
        & (Join-Path $sdkRoot 'platform-tools\adb.exe') install -r $apk
        if($LASTEXITCODE -ne 0){throw 'Debug install failed.'}
    }
}finally{Pop-Location}
