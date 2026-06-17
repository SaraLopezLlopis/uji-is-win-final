[void][System.Reflection.Assembly]::LoadWithPartialName('System.Drawing')
Get-ChildItem "app\src\main\assets\images\*.png" | ForEach-Object {
    $img = [System.Drawing.Image]::FromFile($_.FullName)
    $color = $img.GetPixel($img.Width / 2, $img.Height / 2)
    Write-Host $_.Name ':' $img.Width 'x' $img.Height 'Color:' $color.R $color.G $color.B
}
