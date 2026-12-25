<#
.SYNOPSIS
NexAlarm 宣傳片 ADB 截圖工具（支援模擬器自動注入示範資料截圖，或實機嚴格唯讀單張補截）。
.EXAMPLE
.\scripts\capture-screenshots.ps1 -Single "01_folders_overview.png"
#>
param(
    [string]$Locale = "zh-TW",
    [string]$Serial = "",
    [string]$Single = ""
)

$ErrorActionPreference = "Stop"
$OutDir = Join-Path $PSScriptRoot "..\public\screenshots\$Locale"
New-Item -ItemType Directory -Force -Path $OutDir | Out-Null

function Get-TargetSerial {
    if ($Serial) { return $Serial }
    $lines = (adb devices) | Select-String "\tdevice$"
    if ($lines.Count -eq 0) {
        throw "未偵測到已連線的 ADB 裝置或模擬器。"
    }
    # 優先選擇 emulator-* 以保護實體手機
    foreach ($line in $lines) {
        $id = ($line.ToString() -split "\s+")[0]
        if ($id -like "emulator-*") { return $id }
    }
    return (($lines[0].ToString() -split "\s+")[0])
}

$target = Get-TargetSerial
Write-Host "Target ADB device: $target" -ForegroundColor Cyan

if ($Single) {
    $dest = Join-Path $OutDir $Single
    # 嚴格唯讀：僅擷取當前畫面
    adb -s $target shell screencap -p /sdcard/nexalarm_shot.png | Out-Null
    adb -s $target pull /sdcard/nexalarm_shot.png $dest | Out-Null
    adb -s $target shell rm -f /sdcard/nexalarm_shot.png | Out-Null
    if (-not (Test-Path $dest) -or (Get-Item $dest).Length -lt 1024) {
        throw "截圖失敗或檔案過小：$dest"
    }
    Write-Host "Captured (read-only): $dest" -ForegroundColor Green
    exit 0
}

if ($target -notlike "emulator-*") {
    throw "為遵守實機資料保護規範，批次自動建立示範資料僅允許在模擬器（emulator-*）上執行。若需實機補截，請使用 -Single <檔名> 進行唯讀截圖。"
}

Write-Host "Seeding clean demo schedule groups on emulator $target ..." -ForegroundColor Yellow

$demoDeepLinks = @(
    "nexalarm://add?time=0700&title=早起出門&folder=工作日&repeat=1,2,3,4,5",
    "nexalarm://add?time=0730&title=通勤出發&folder=工作日&repeat=1,2,3,4,5",
    "nexalarm://add?time=0850&title=每日晨會&folder=工作日&repeat=1,2,3,4,5",
    "nexalarm://add?time=0930&title=自然醒&folder=週末放鬆&repeat=6,7",
    "nexalarm://add?time=1100&title=早午餐約會&folder=週末放鬆&repeat=6,7",
    "nexalarm://add?time=1900&title=重訓課表&folder=健身課表&repeat=1,3,5",
    "nexalarm://add?time=2030&title=伸展收操&folder=健身課表&repeat=1,3,5"
)

foreach ($uri in $demoDeepLinks) {
    adb -s $target shell am start -a android.intent.action.VIEW -d "`"$uri`"" | Out-Null
    Start-Sleep -Milliseconds 700
}

Write-Host "Demo alarms seeded! You can now navigate screens and capture with -Single <filename>." -ForegroundColor Green
