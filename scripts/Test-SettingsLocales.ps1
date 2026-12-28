# Run from PowerShell. Counts direct settings translations, excluding Android fallback.
$ErrorActionPreference = 'Stop'
$main = Join-Path $PSScriptRoot '../app/src/main'
$prefs = Join-Path $main 'kotlin/com/flxrs/dankchat/preferences'
$res = Join-Path $main 'res'

function Read-StringTable($folder) {
    $strings = @{}
    $xml = [xml](Get-Content (Join-Path $res "$folder/strings.xml") -Raw -Encoding UTF8)
    foreach ($item in $xml.resources.string) {
        if ($item.translatable -ne 'false') {
            $strings.Add($item.name, $item.InnerText)
        }
    }
    return $strings
}

function Get-FormatSignature([string]$value) {
    $index = 0
    $parts = foreach ($match in [regex]::Matches($value, '%(?:(\d+)\$)?[-+0-9.]*([dsf])')) {
        $position = $match.Groups[1].Value
        if (!$position) { $index++; $position = "$index" }
        "$position$($match.Groups[2].Value)"
    }
    return ($parts | Sort-Object) -join ','
}

$base = Read-StringTable 'values'
$keys = Get-ChildItem $prefs -Recurse -Filter '*.kt' | ForEach-Object {
    foreach ($match in [regex]::Matches((Get-Content $_.FullName -Raw -Encoding UTF8), 'R\.string\.(\w+)')) {
        if ($base.ContainsKey($match.Groups[1].Value)) { $match.Groups[1].Value }
    }
} | Sort-Object -Unique
$issues = @()
$folders = Get-ChildItem $res -Directory -Filter 'values*' | Where-Object {
    Test-Path (Join-Path $_.FullName 'strings.xml')
}
if (($folders.Name | Sort-Object) -join ',' -ne 'values,values-ru') { throw 'Expected only English and Russian strings' }

foreach ($locale in 'values','values-ru') {
    $labels = Read-StringTable $locale
    foreach ($key in $base.Keys) {
        if (!$labels.ContainsKey($key)) { $issues += "$locale missing $key"; continue }
        if ((Get-FormatSignature $labels[$key]) -ne (Get-FormatSignature $base[$key])) {
            $issues += "$locale format $key"
        }
    }
    $titles = @{}
    foreach ($key in $keys) {
        if ($key.EndsWith('_title') -and $labels.ContainsKey($key)) {
            $label = $labels[$key]
            if ($titles.ContainsKey($label)) { $issues += "$locale duplicate $key and $($titles[$label])" }
            $titles[$label] = $key
        }
    }
    $missing = @($keys | Where-Object { !$labels.ContainsKey($_) }).Count
    [pscustomobject]@{
        Language = if ($locale -eq 'values') { 'en' } else { 'ru' }
        Strings = $labels.Count
        Settings = $keys.Count
        MissingSettings = $missing
    }
}
if ($issues.Count) { throw ($issues -join [Environment]::NewLine) }
