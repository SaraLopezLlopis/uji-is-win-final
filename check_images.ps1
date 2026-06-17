[void][System.Reflection.Assembly]::LoadWithPartialName('System.Drawing')
Get-ChildItem "app\src\main\assets\images\*.png" | ForEach-Object {
    $img = [System.Drawing.Image]::FromFile($_.FullName)
    Write-Host $_.Name ':' $img.Width 'x' $img.Height
}
