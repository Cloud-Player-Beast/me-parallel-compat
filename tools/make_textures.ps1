param([string]$OutDir = '.')
Add-Type -AssemblyName System.Drawing

function New-Canvas {
    $bmp = New-Object System.Drawing.Bitmap 16, 16
    for ($y = 0; $y -lt 16; $y++) { for ($x = 0; $x -lt 16; $x++) { $bmp.SetPixel($x, $y, [System.Drawing.Color]::FromArgb(0, 0, 0, 0)) } }
    return $bmp
}
function Set-Px {
    param([System.Drawing.Bitmap]$Bmp, [int]$X, [int]$Y, [string]$Hex)
    $Bmp.SetPixel($X, $Y, [System.Drawing.Color]::FromArgb(
        255,
        [Convert]::ToInt32($Hex.Substring(0, 2), 16),
        [Convert]::ToInt32($Hex.Substring(2, 2), 16),
        [Convert]::ToInt32($Hex.Substring(4, 2), 16)))
}
function Save-Preview {
    param([System.Drawing.Bitmap]$Bmp, [string]$Path, [int]$Scale = 16)
    $size = 16 * $Scale
    $big = New-Object System.Drawing.Bitmap $size, $size
    $g = [System.Drawing.Graphics]::FromImage($big)
    $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::NearestNeighbor
    $g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::Half
    $c1 = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(255, 52, 52, 52))
    $c2 = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(255, 78, 78, 78))
    for ($y = 0; $y -lt 16; $y++) {
        for ($x = 0; $x -lt 16; $x++) {
            $g.FillRectangle($(if ((($x + $y) % 2) -eq 0) { $c1 } else { $c2 }), $x * $Scale, $y * $Scale, $Scale, $Scale)
        }
    }
    $g.DrawImage($Bmp, 0, 0, $size, $size)
    $g.Dispose(); $c1.Dispose(); $c2.Dispose()
    $big.Save($Path, [System.Drawing.Imaging.ImageFormat]::Png); $big.Dispose()
}

# --------------------------------------------------------------- 方块皮肤
# 统一骨架：外围石墨环 / 钢白内框 / 深底 / 四角钢括号 / 中央左右对称双竖条（中间 2px 缝 = 镜像缝）
# 各档只换竖条颜色；扩展高级档左青右琥珀，一眼看出是“两档合体”。
$dark = '202B39'
$steel = '73889E'
$light = 'C9D6E3'

function New-BlockFace {
    param([string]$LeftMid, [string]$LeftHi, [string]$RightMid, [string]$RightHi)
    $bmp = New-Canvas
    for ($i = 0; $i -lt 16; $i++) {
        Set-Px $bmp $i 0 $dark; Set-Px $bmp $i 15 $dark; Set-Px $bmp 0 $i $dark; Set-Px $bmp 15 $i $dark
    }
    for ($i = 1; $i -lt 15; $i++) {
        Set-Px $bmp $i 1 $light; Set-Px $bmp $i 14 $light; Set-Px $bmp 1 $i $light; Set-Px $bmp 14 $i $light
    }
    for ($y = 2; $y -lt 14; $y++) { for ($x = 2; $x -lt 14; $x++) { Set-Px $bmp $x $y $dark } }
    foreach ($p in @(@(3,3), @(4,3), @(3,4), @(12,3), @(11,3), @(12,4), @(3,12), @(4,12), @(3,11), @(12,12), @(11,12), @(12,11))) {
        Set-Px $bmp $p[0] $p[1] $steel
    }
    for ($y = 5; $y -le 10; $y++) {
        $isCap = ($y -eq 5 -or $y -eq 10)
        $leftHex = if ($isCap) { $LeftMid } else { $LeftHi }
        $rightHex = if ($isCap) { $RightMid } else { $RightHi }
        foreach ($x in @(5, 6)) { Set-Px $bmp $x $y $leftHex }
        foreach ($x in @(9, 10)) { Set-Px $bmp $x $y $rightHex }
    }
    return $bmp
}

$amberMid = 'D9A93F'; $amberHi = 'EFBA49'
$cyanMid = '2E8CA0'; $cyanHi = '5BC8DE'
$violetMid = '7A4FA8'; $violetHi = 'B07CE0'

$faces = @(
    @{ name = 'mirror_mi_pattern_provider';           lm = $amberMid;  lh = $amberHi;  rm = $amberMid;  rh = $amberHi }
    @{ name = 'mirror_extended_mi_pattern_provider';  lm = $cyanMid;   lh = $cyanHi;   rm = $cyanMid;   rh = $cyanHi }
    @{ name = 'mirror_advanced_mi_pattern_provider';  lm = $violetMid; lh = $violetHi; rm = $violetMid; rh = $violetHi }
    @{ name = 'mirror_combined_mi_pattern_provider';  lm = $cyanMid;   lh = $cyanHi;   rm = $amberMid;  rh = $amberHi }
)

foreach ($f in $faces) {
    $bmp = New-BlockFace -LeftMid $f.lm -LeftHi $f.lh -RightMid $f.rm -RightHi $f.rh
    $bmp.Save((Join-Path $OutDir ($f.name + '.png')), [System.Drawing.Imaging.ImageFormat]::Png)
    Save-Preview -Bmp $bmp -Path (Join-Path $OutDir ('preview_' + $f.name + '.png'))
    $bmp.Dispose()
}

# ------------------------------------------------------------ 工具图标（旧版）
# 钢白描边 + 深底 + 青色斜向高光
$tool = New-Canvas
$borderCol = @(178, 196, 214)
$fillCol = @(54, 66, 80)
$cyanCol = @(86, 200, 222)
for ($y = 0; $y -lt 16; $y++) {
    for ($x = 0; $x -lt 16; $x++) {
        $inside = ($x -ge 4 -and $x -le 10 -and $y -ge 3 -and $y -le 11)
        $frame = ($x -ge 3 -and $x -le 12 -and $y -ge 2 -and $y -le 13)
        if ($inside) { $tool.SetPixel($x, $y, [System.Drawing.Color]::FromArgb(255, $fillCol[0], $fillCol[1], $fillCol[2])) }
        elseif ($frame) { $tool.SetPixel($x, $y, [System.Drawing.Color]::FromArgb(255, $borderCol[0], $borderCol[1], $borderCol[2])) }
    }
}
for ($i = 0; $i -lt 5; $i++) {
    for ($dy = 0; $dy -lt 2; $dy++) {
        for ($dx = 0; $dx -lt 2; $dx++) {
            $tool.SetPixel(5 + $i + $dx, 10 - $i + $dy, [System.Drawing.Color]::FromArgb(255, $cyanCol[0], $cyanCol[1], $cyanCol[2]))
        }
    }
}
$tool.Save((Join-Path $OutDir 'mirror_mi_binding_tool.png'), [System.Drawing.Imaging.ImageFormat]::Png)
Save-Preview -Bmp $tool -Path (Join-Path $OutDir 'preview_tool.png')
$tool.Dispose()

Get-ChildItem -LiteralPath $OutDir -Filter '*.png' | Where-Object { $_.Name -notlike 'preview_*' -and $_.Name -notlike 'ref_*' -and $_.Name -notlike 'src_*' -and $_.Name -notlike 'block_*' -and $_.Name -notlike 'tool_*' } |
    ForEach-Object { '{0}`t{1} B' -f $_.Name, $_.Length }
