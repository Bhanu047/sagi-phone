# Makes the owner's key for the Android app, once. The key stays on this computer and goes only where the owner pastes it.
$ErrorActionPreference = 'Stop'
$f = Join-Path $HOME 'sagi-key.p12'
if (!(Test-Path $f)) {
  $p = ConvertTo-SecureString 'sagi-android' -AsPlainText -Force
  $c = New-SelfSignedCertificate -Subject 'CN=Bhanu Vejendla' -FriendlyName 'sagi' -CertStoreLocation 'Cert:\CurrentUser\My' -KeyAlgorithm RSA -KeyLength 3072 -KeyExportPolicy Exportable -NotAfter (Get-Date).AddYears(30)
  Export-PfxCertificate -Cert $c -FilePath $f -Password $p | Out-Null
}
$k = [Convert]::ToBase64String([IO.File]::ReadAllBytes($f))
Set-Clipboard -Value $k
Start-Process 'https://github.com/Bhanu047/sagi-phone/settings/secrets/actions/ANDROID_KEY'
Write-Host ''
Write-Host '  LEAVE THIS WINDOW OPEN.' -ForegroundColor Green
Write-Host '  On the GitHub page: click the big box, press Ctrl+V, press Update secret.' -ForegroundColor Green
Write-Host ''
# For three minutes the key stays copied, also when something else is copied in between.
$end = (Get-Date).AddMinutes(3)
while ((Get-Date) -lt $end) {
  try { if ((Get-Clipboard -Raw) -ne $k) { Set-Clipboard -Value $k } } catch { }
  Start-Sleep -Milliseconds 400
}
try { Set-Clipboard -Value ' ' } catch { }
Write-Host '  Finished. You can close this window.'
