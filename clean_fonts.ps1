$files = Get-ChildItem 'F:/Trà Sưaz/app/src/main/res/layout' -Filter '*.xml'
foreach ($file in $files) {
    $path = $file.FullName
    $content = [System.IO.File]::ReadAllText($path)
    $newContent = [System.Text.RegularExpressions.Regex]::Replace($content, 'android:fontFamily="Inter"', '')
    if ($content -ne $newContent) {
        [System.IO.File]::WriteAllText($path, $newContent)
        Write-Host "Updated: $($file.Name)"
    }
}
