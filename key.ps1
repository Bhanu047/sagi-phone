# Makes the owner's key for the Android app, once. The key stays on this computer and goes only where the owner pastes it.
$ErrorActionPreference = 'Stop'
$f = Join-Path $HOME 'sagi-key.p12'
if (!(Test-Path $f)) {
  $p = ConvertTo-SecureString 'sagi-android' -AsPlainText -Force
  $c = New-SelfSignedCertificate -Subject 'CN=Bhanu Vejendla' -FriendlyName 'sagi' -CertStoreLocation 'Cert:\CurrentUser\My' -KeyAlgorithm RSA -KeyLength 3072 -KeyExportPolicy Exportable -NotAfter (Get-Date).AddYears(30)
  Export-PfxCertificate -Cert $c -FilePath $f -Password $p | Out-Null
}
Set-Clipboard -Value ([Convert]::ToBase64String([IO.File]::ReadAllBytes($f)))
Start-Process 'https://github.com/Bhanu047/sagi-phone/settings/secrets/actions/ANDROID_KEY'
Write-Host ''
Write-Host '  THE KEY IS READY AND COPIED.' -ForegroundColor Green
Write-Host '  GitHub opens now. Click the big box, press Ctrl+V, then press Update secret.'
Write-Host "  Keep this file safe: $f"
Write-Host ''
