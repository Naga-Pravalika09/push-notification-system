param(
    [long]$UserId = 42,

    [ValidateSet("USER", "OPS", "SUPPORT", "SERVICE")]
    [string[]]$Roles = @("USER"),

    [int]$ExpiryMinutes = 60
)

# Require the same development secret used by Spring Boot
if ([string]::IsNullOrWhiteSpace($env:JWT_SECRET)) {
    throw "JWT_SECRET environment variable is missing."
}

if ($UserId -le 0) {
    throw "UserId must be positive."
}

$key = [Convert]::FromBase64String($env:JWT_SECRET)

if ($key.Length -lt 32) {
    throw "JWT secret must contain at least 32 bytes."
}

# Encode JWT components using Base64 URL format
function ConvertTo-Base64Url {
    param([byte[]]$Bytes)

    return [Convert]::ToBase64String($Bytes).
        TrimEnd('=').
        Replace('+', '-').
        Replace('/', '_')
}

$now = [DateTimeOffset]::UtcNow.ToUnixTimeSeconds()

$header = @{
    alg = "HS256"
    typ = "JWT"
} | ConvertTo-Json -Compress

# Build development identity and authorization claims
$payload = @{
    sub   = "$UserId"
    iss   = "push-notification-system"
    aud   = "push-notification-api"
    roles = @($Roles)
    iat   = $now
    exp   = $now + ($ExpiryMinutes * 60)
    jti   = [Guid]::NewGuid().ToString()
} | ConvertTo-Json -Compress

$encodedHeader = ConvertTo-Base64Url (
    [Text.Encoding]::UTF8.GetBytes($header)
)

$encodedPayload = ConvertTo-Base64Url (
    [Text.Encoding]::UTF8.GetBytes($payload)
)

$unsignedToken = "$encodedHeader.$encodedPayload"

# Sign the token with the local development key
$hmac = [System.Security.Cryptography.HMACSHA256]::new($key)

try {
    $signature = $hmac.ComputeHash(
        [Text.Encoding]::UTF8.GetBytes($unsignedToken)
    )

    $encodedSignature = ConvertTo-Base64Url $signature

    Write-Output "$unsignedToken.$encodedSignature"
}
finally {
    $hmac.Dispose()
}