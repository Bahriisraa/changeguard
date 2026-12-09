# Teste approval-service (SOAP) avec curl.exe, sans Postman.
# 1) Lancer le service :
#    mvn -f approval-service\pom.xml spring-boot:run "-Dspring-boot.run.profiles=local"
# 2) Lancer ce script : powershell -ExecutionPolicy Bypass -File postman\scripts\approval-tests.ps1
# Option -Freeze : teste seulement la periode de gel (service lance avec FREEZE_START et FREEZE_END).
param(
    [string]$BaseUrl = "http://localhost:8083",
    [switch]$Freeze
)

$ns = "http://changeguard.example.com/approval/v1"

function Send-Soap([string]$bodyXml) {
    $envelope = @"
<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:ap="$ns">
  <soapenv:Header/>
  <soapenv:Body>$bodyXml</soapenv:Body>
</soapenv:Envelope>
"@
    $tmp = [System.IO.Path]::GetTempFileName()
    [System.IO.File]::WriteAllText($tmp, $envelope, (New-Object System.Text.UTF8Encoding($false)))
    $out = curl.exe -s -w "`nHTTP:%{http_code}" -X POST "$BaseUrl/ws" -H "Content-Type: text/xml; charset=utf-8" --data-binary "@$tmp" | Out-String
    Remove-Item $tmp
    return $out
}

function RequestApproval([string]$changeId, [string]$requestedBy = "alice") {
    Send-Soap "<ap:RequestApprovalRequest><ap:changeId>$changeId</ap:changeId><ap:targetService>target-app</ap:targetService><ap:requestedBy>$requestedBy</ap:requestedBy></ap:RequestApprovalRequest>"
}

function GetChangeStatus([string]$changeId) {
    Send-Soap "<ap:GetChangeStatusRequest><ap:changeId>$changeId</ap:changeId></ap:GetChangeStatusRequest>"
}

$script:echecs = 0
function Check([string]$name, [string]$out, [string[]]$attendu) {
    $manque = @($attendu | Where-Object { $out -cnotmatch [regex]::Escape($_) })
    if ($manque.Count -eq 0) {
        Write-Host "OK     $name" -ForegroundColor Green
    } else {
        $script:echecs++
        Write-Host "ECHEC  $name (manque : $($manque -join ', '))" -ForegroundColor Red
        Write-Host $out
    }
}

$health = curl.exe -s -o NUL -w "%{http_code}" "$BaseUrl/actuator/health"
if ($health -ne "200") {
    Write-Host "approval-service ne repond pas sur $BaseUrl : lance-le d'abord." -ForegroundColor Red
    exit 1
}

$id = [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds()

if ($Freeze) {
    Check "5. RequestApproval (periode de gel)" (RequestApproval "freeze-$id") @("HTTP:500", "ChangeFreezeFault")
} else {
    Check "1. RequestApproval (APPROVED)"        (RequestApproval $id) @("HTTP:200", "APPROVED")
    Check "2. RequestApproval (deja approuve)"   (RequestApproval $id) @("HTTP:200", "REJECTED", "deja approuve")
    Check "3. GetChangeStatus (APPROVED)"        (GetChangeStatus $id) @("HTTP:200", "APPROVED")
    Check "4. Requete invalide (validation XSD)" (RequestApproval "xsd-$id" "") @("HTTP:500", "Client", "Validation error")
    Write-Host "5. Periode de gel : non testee (relancer avec -Freeze)" -ForegroundColor Yellow
}

if ($script:echecs -eq 0) {
    Write-Host "Tout est OK" -ForegroundColor Green
} else {
    Write-Host "$($script:echecs) echec(s)" -ForegroundColor Red
    exit 1
}