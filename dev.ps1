$ErrorActionPreference = 'Stop'

if (Test-Path '.env') {
    Get-Content '.env' | ForEach-Object {
        $line = $_.Trim()
        if ($line -and -not $line.StartsWith('#')) {
            $eq = $line.IndexOf('=')
            if ($eq -gt 0) {
                $k = $line.Substring(0, $eq).Trim()
                $v = $line.Substring($eq + 1).Trim().Trim('"').Trim("'")
                [Environment]::SetEnvironmentVariable($k, $v, 'Process')
            }
        }
    }
}

if (-not (Test-Path 'uploads')) {
    New-Item -ItemType Directory -Path 'uploads' | Out-Null
}

& .\mvnw.cmd spring-boot:run
