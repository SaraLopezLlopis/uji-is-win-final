[void][System.Reflection.Assembly]::LoadWithPartialName('System.Drawing')
$img = [System.Drawing.Image]::FromFile("app\src\main\assets\images\alice.png")
Write-Host "Alice Corners:"
Write-Host $img.GetPixel(0,0)
Write-Host $img.GetPixel($img.Width-1,0)
Write-Host $img.GetPixel(0,$img.Height-1)
Write-Host $img.GetPixel($img.Width-1,$img.Height-1)
