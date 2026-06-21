$ErrorActionPreference = "Stop"

Add-Type -AssemblyName System.Drawing

$imageDir = Join-Path $PSScriptRoot "plugin\schfileclean\web\images"
New-Item -ItemType Directory -Force -Path $imageDir | Out-Null

function New-SfcIcon {
    param(
        [string] $Path,
        [System.Drawing.Imaging.ImageFormat] $Format
    )

    $bmp = New-Object System.Drawing.Bitmap 32, 32
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    $g.Clear([System.Drawing.Color]::Transparent)

    $bgBrush = New-Object System.Drawing.Drawing2D.LinearGradientBrush(
        (New-Object System.Drawing.Rectangle 0, 0, 32, 32),
        [System.Drawing.Color]::FromArgb(45, 120, 218),
        [System.Drawing.Color]::FromArgb(26, 155, 126),
        45
    )
    $g.FillEllipse($bgBrush, 2, 2, 28, 28)

    $paperBrush = New-Object System.Drawing.SolidBrush([System.Drawing.Color]::FromArgb(248, 252, 255))
    $paperPen = New-Object System.Drawing.Pen([System.Drawing.Color]::FromArgb(215, 230, 240), 1)
    $g.FillRectangle($paperBrush, 9, 7, 14, 17)
    $g.DrawRectangle($paperPen, 9, 7, 14, 17)

    $linePen = New-Object System.Drawing.Pen([System.Drawing.Color]::FromArgb(78, 116, 150), 1)
    $g.DrawLine($linePen, 12, 11, 20, 11)
    $g.DrawLine($linePen, 12, 15, 20, 15)
    $g.DrawLine($linePen, 12, 19, 17, 19)

    $binBrush = New-Object System.Drawing.SolidBrush([System.Drawing.Color]::FromArgb(245, 92, 72))
    $binPen = New-Object System.Drawing.Pen([System.Drawing.Color]::FromArgb(180, 60, 48), 1)
    $g.FillRectangle($binBrush, 18, 18, 8, 8)
    $g.DrawRectangle($binPen, 18, 18, 8, 8)
    $g.DrawLine($binPen, 17, 17, 27, 17)
    $g.DrawLine($binPen, 20, 20, 20, 24)
    $g.DrawLine($binPen, 24, 20, 24, 24)

    $bmp.Save($Path, $Format)

    $linePen.Dispose()
    $binPen.Dispose()
    $binBrush.Dispose()
    $paperPen.Dispose()
    $paperBrush.Dispose()
    $bgBrush.Dispose()
    $g.Dispose()
    $bmp.Dispose()
}

New-SfcIcon -Path (Join-Path $imageDir "menu_icon.png") -Format ([System.Drawing.Imaging.ImageFormat]::Png)
New-SfcIcon -Path (Join-Path $imageDir "menu_icon.gif") -Format ([System.Drawing.Imaging.ImageFormat]::Gif)

Write-Host "Generated icons in: $imageDir"
