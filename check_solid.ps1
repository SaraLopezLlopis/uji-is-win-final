[void][System.Reflection.Assembly]::LoadWithPartialName('System.Drawing')
$files = @("app\src\main\assets\images\alice.png", "app\src\main\assets\images\bob.png")
foreach ($f in $files) {
    $img = [System.Drawing.Image]::FromFile($f)
    $c = $img.GetPixel($img.Width/2, $img.Height/2)
    $isSolid = $true
    for ($x=0; $x -lt $img.Width; $x += 10) {
        for ($y=0; $y -lt $img.Height; $y += 10) {
            $px = $img.GetPixel($x, $y)
            if ($px.R -ne $c.R -or $px.G -ne $c.G -or $px.B -ne $c.B) {
                if ($px.A -ne 0) {
                    $isSolid = $false
                    break
                }
            }
        }
        if (-not $isSolid) { break }
    }
    Write-Host "$f is solid color: $isSolid"
}
