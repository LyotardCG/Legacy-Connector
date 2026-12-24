# Holds a "system required" power request for as long as this script runs, WITHOUT keeping the display on: the screen still turns off on its
# idle timeout (OLED), but Windows is asked not to put the machine into (Modern) Standby while builds, servers and workers run.
# Start it in the background at the beginning of a long unattended run and stop it at the end:
#   powershell -NoProfile -ExecutionPolicy Bypass -File tools/dev/keep-awake.ps1
# Why: on 2026-12-20 the laptop entered Modern Standby ("Idle Timeout") every 3 minutes during a worker run and blue-screened with
# DRIVER_POWER_STATE_FAILURE (0x9F) five minutes after one such entry. No setting is changed; the request ends with the process.
Add-Type -Namespace LC -Name Power -MemberDefinition '[DllImport("kernel32.dll")] public static extern uint SetThreadExecutionState(uint esFlags);'
$ES_CONTINUOUS = [uint32]2147483648
$ES_SYSTEM_REQUIRED = [uint32]1
[void][LC.Power]::SetThreadExecutionState($ES_CONTINUOUS -bor $ES_SYSTEM_REQUIRED)
Write-Output "keep-awake: holding a system-required power request (display may still turn off); pid $PID"
try { while ($true) { Start-Sleep -Seconds 60 } }
finally { [void][LC.Power]::SetThreadExecutionState($ES_CONTINUOUS) }
