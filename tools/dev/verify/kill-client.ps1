# Kills the test client of ONE checkout and game directory: the java process whose command line mentions screenshotTestRunProgramArgs (written
# by ModDevGradle under the checkout's build directory) or the game directory, and this checkout's path. Other java processes are untouched.
param([Parameter(Mandatory = $true)][string]$Root, [Parameter(Mandatory = $true)][string]$GameDir)
$root = $Root.Replace('/', '\')
# with the separator: run-verify-client\a must not match the client of run-verify-client\a-2
$gd = $GameDir.Replace('/', '\').TrimEnd('\') + '\'
# A client started directly (tools/dev/quick-shots.sh LAUNCH_FILE) names its own game directory (<dir>\.lc-launch\...): it is this game's client
# only when that directory is this one, so other clients of the checkout running at the same time (VERIFY_CLIENT_JOBS) stay up, also once this
# game's own client has exited already. A Gradle-started client names only the checkout's shared program-arguments file.
$mine = @(Get-CimInstance Win32_Process -Filter "Name='java.exe'" | Where-Object {
    $c = $_.CommandLine
    if (-not $c) { return $false }
    $n = $c.Replace('/', '\')
    ($n -like ('*' + $root + '*')) -and (($n -like ('*' + $gd + '*')) -or (($n -like '*screenshotTestRunProgramArgs*') -and -not ($n -like '*\.lc-launch\*')))
})
$mine | ForEach-Object {
    Write-Host "killing client pid $($_.ProcessId)"
    Stop-Process -Id $_.ProcessId -Force
}
