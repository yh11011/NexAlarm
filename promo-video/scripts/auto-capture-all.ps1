param(
    [string]$Locale = "zh-TW"
)

$ErrorActionPreference = "Continue"
$ADB = "C:\Users\user\AppData\Local\Android\Sdk\platform-tools\adb.exe"
$S = "emulator-5554"
$OutDir = Join-Path $PSScriptRoot "..\public\screenshots\$Locale"
New-Item -ItemType Directory -Force -Path $OutDir | Out-Null

function Run-Adb {
    param([string[]]$AdbArgs)
    & $ADB -s $S @AdbArgs
}

function Take-Shot {
    param([string]$FileName)
    $dest = Join-Path $OutDir $FileName
    Run-Adb @("shell", "screencap", "-p", "/sdcard/nex_shot.png") | Out-Null
    Run-Adb @("pull", "/sdcard/nex_shot.png", $dest) | Out-Null
    Run-Adb @("shell", "rm", "-f", "/sdcard/nex_shot.png") | Out-Null
    $len = if (Test-Path $dest) { (Get-Item $dest).Length } else { 0 }
    Write-Host "[OK] $FileName ($len bytes)" -ForegroundColor Green
}

function Set-ThemeAndRestart {
    param([string]$ThemeId, [bool]$IsDark)
    $darkStr = if ($IsDark) { "true" } else { "false" }
    $xml = "<?xml version=`"1.0`" encoding=`"utf-8`" standalone=`"yes`" ?><map><string name=`"theme_id`">$ThemeId</string><boolean name=`"dark_mode`" value=`"$darkStr`" /><boolean name=`"is_english`" value=`"false`" /></map>"
    Run-Adb @("shell", "am", "force-stop", "com.nexalarm.app") | Out-Null
    Start-Sleep -Seconds 1
    Run-Adb @("shell", "run-as", "com.nexalarm.app", "mkdir", "-p", "shared_prefs") | Out-Null
    $xml | & $ADB -s $S shell "run-as com.nexalarm.app sh -c 'cat > shared_prefs/nexalarm_settings.xml'"
    Start-Sleep -Milliseconds 600
    Run-Adb @("shell", "am", "start", "-n", "com.nexalarm.app/.MainActivity") | Out-Null
    Start-Sleep -Seconds 5
}

Write-Host "Waiting for emulator $S ..." -ForegroundColor Cyan
& $ADB -s $S wait-for-device
for ($i = 0; $i -lt 60; $i++) {
    $b = (& $ADB -s $S shell getprop sys.boot_completed 2>$null | Out-String).Trim()
    if ($b -eq "1") { break }
    Start-Sleep -Seconds 2
}
Write-Host "Emulator booted (BOOT=$b)." -ForegroundColor Cyan
Start-Sleep -Seconds 3

# 乾淨系統設定與 Demo Mode 狀態列
Run-Adb @("shell", "settings", "put", "global", "hide_error_dialogs", "1") | Out-Null
Run-Adb @("shell", "settings", "put", "system", "screen_off_timeout", "1800000") | Out-Null
Run-Adb @("shell", "svc", "power", "stayon", "true") | Out-Null
Run-Adb @("shell", "input", "keyevent", "KEYCODE_WAKEUP") | Out-Null
Run-Adb @("shell", "wm", "dismiss-keyguard") | Out-Null
Run-Adb @("shell", "settings", "put", "global", "sysui_demo_allowed", "1") | Out-Null
Run-Adb @("shell", "am", "broadcast", "-a", "com.android.systemui.demo", "-e", "command", "enter") | Out-Null
Run-Adb @("shell", "am", "broadcast", "-a", "com.android.systemui.demo", "-e", "command", "clock", "-e", "hhmm", "0900") | Out-Null
Run-Adb @("shell", "am", "broadcast", "-a", "com.android.systemui.demo", "-e", "command", "battery", "-e", "level", "100", "-e", "plugged", "false") | Out-Null
Run-Adb @("shell", "am", "broadcast", "-a", "com.android.systemui.demo", "-e", "command", "network", "-e", "wifi", "show", "-e", "level", "4", "-e", "mobile", "show", "-e", "datatype", "5g") | Out-Null
Run-Adb @("shell", "am", "broadcast", "-a", "com.android.systemui.demo", "-e", "command", "notifications", "-e", "visible", "false") | Out-Null

# 確保套用「光影建築紀實 (pack_arch_photo)」
Set-ThemeAndRestart -ThemeId "pack_arch_photo" -IsDark $true

# 1. 重複鬧鐘清單 (08_theme_dark.png)
Run-Adb @("shell", "input", "tap", "780", "355") | Out-Null
Start-Sleep -Seconds 2
Take-Shot "08_theme_dark.png"

# 2. 行程群組總覽 (01_folders_overview.png)
Run-Adb @("shell", "input", "tap", "405", "2250") | Out-Null
Start-Sleep -Seconds 2
Take-Shot "01_folders_overview.png"

# 3. 點擊第一個群組黃銅開關關閉 (02_folders_toggled.png)
Run-Adb @("shell", "input", "tap", "805", "505") | Out-Null
Start-Sleep -Seconds 2
Take-Shot "02_folders_toggled.png"

# 4. 再開回並點進第一個群組明細 (03_folder_detail.png)
Run-Adb @("shell", "input", "tap", "805", "505") | Out-Null
Start-Sleep -Seconds 2
Run-Adb @("shell", "input", "tap", "380", "505") | Out-Null
Start-Sleep -Seconds 2
Take-Shot "03_folder_detail.png"

# 5. 返回 -> 抽屜 -> 首頁可靠性卡片 (04_reliability_card.png)
Run-Adb @("shell", "input", "keyevent", "4") | Out-Null
Start-Sleep -Seconds 2
Run-Adb @("shell", "input", "tap", "80", "210") | Out-Null
Start-Sleep -Seconds 2
Run-Adb @("shell", "input", "tap", "320", "520") | Out-Null
Start-Sleep -Seconds 2
Take-Shot "04_reliability_card.png"

# 6. 抽屜 -> 設定 -> 會議／專注模式 (05_meeting_mode.png)
Run-Adb @("shell", "input", "tap", "80", "210") | Out-Null
Start-Sleep -Seconds 2
Run-Adb @("shell", "input", "tap", "320", "1250") | Out-Null
Start-Sleep -Seconds 2
Take-Shot "05_meeting_mode.png"

# 7. 往下捲動設定頁 -> AI / MCP 卡片 (07_ai_mcp_settings.png)
Run-Adb @("shell", "input", "swipe", "540", "1900", "540", "550", "400") | Out-Null
Start-Sleep -Seconds 2
Take-Shot "07_ai_mcp_settings.png"

# 8. 抽屜 -> 計時 -> 點 10 分並啟動計時 (06_timer_live_update.png)
Run-Adb @("shell", "input", "tap", "80", "210") | Out-Null
Start-Sleep -Seconds 2
Run-Adb @("shell", "input", "tap", "320", "1050") | Out-Null
Start-Sleep -Seconds 2
Run-Adb @("shell", "input", "tap", "820", "1450") | Out-Null
Start-Sleep -Seconds 1
Run-Adb @("shell", "input", "tap", "820", "2000") | Out-Null
Start-Sleep -Seconds 2
Take-Shot "06_timer_live_update.png"

# 9. 其他兩款旗艦主題包（橘貓肉球日記 & 破曉雲海）供第 6 場主題蒙太奇
Set-ThemeAndRestart -ThemeId "pack_cat_paw" -IsDark $false
Run-Adb @("shell", "input", "tap", "780", "355") | Out-Null
Start-Sleep -Seconds 2
Take-Shot "09_theme_alt1.png"

Set-ThemeAndRestart -ThemeId "living_dawn_horizon" -IsDark $false
Run-Adb @("shell", "input", "tap", "780", "355") | Out-Null
Start-Sleep -Seconds 2
Take-Shot "10_theme_alt2.png"

# 10. 切回光影建築紀實 + 碼錶/總覽或桌面小工具 (11_home_widget.png)
Set-ThemeAndRestart -ThemeId "pack_arch_photo" -IsDark $true
Run-Adb @("shell", "input", "tap", "675", "2250") | Out-Null
Start-Sleep -Seconds 2
Take-Shot "11_home_widget.png"

Write-Host "ALL_11_SCREENSHOTS_COMPLETE" -ForegroundColor Cyan
