# Run in PowerShell on Windows. Values never go on the command line or into the repository.
[CmdletBinding()]
param([switch]$CheckOnly)
$ErrorActionPreference = 'Stop'
$names = 'DB_USERNAME','DB_PASSWORD','JWT_SECRET','CLOUDINARY_CLOUD_NAME','CLOUDINARY_API_KEY','CLOUDINARY_API_SECRET','JINA_API_KEY'
$missing = @($names | Where-Object {
    ![Environment]::GetEnvironmentVariable($_,'User') -and ![Environment]::GetEnvironmentVariable($_,'Machine')
})
if (!$missing.Count) { Write-Output 'All FindIt settings are present at user or machine scope.'; return }
Write-Output ("Missing persistent settings: " + ($missing -join ', '))
if ($CheckOnly) { return }

Add-Type -AssemblyName System.Windows.Forms
Add-Type -AssemblyName System.Drawing
$form = New-Object Windows.Forms.Form
$form.Text = 'FindIt - Windows user settings'
$form.StartPosition = 'CenterScreen'
$form.AutoScaleMode = 'Dpi'
$form.TopMost = $true
$form.ClientSize = New-Object Drawing.Size(550,(180 + 40 * $missing.Count))
$intro = New-Object Windows.Forms.Label
$intro.SetBounds(18,16,516,70)
$intro.Text = "Save only missing settings for this Windows user. Existing settings are preserved. Values are masked here but stored as user environment variables, accessible to programs you run. Leave Jina blank for traditional matching."
$form.Controls.Add($intro)
$fields = @{}
$y = 88
foreach ($name in $missing) {
    $label = New-Object Windows.Forms.Label
    $label.SetBounds(18,$y,202,25)
    $label.Text = $name
    $box = New-Object Windows.Forms.TextBox
    $box.SetBounds(222,$y,305,25)
    $box.UseSystemPasswordChar = $true
    $box.Text = [Environment]::GetEnvironmentVariable($name,'Process')
    $fields[$name] = $box
    $form.Controls.AddRange(@($label,$box))
    $y += 40
}
$save = New-Object Windows.Forms.Button
$save.Text = 'Save settings'
$save.SetBounds(285,$y,125,32)
$cancel = New-Object Windows.Forms.Button
$cancel.Text = 'Cancel'
$cancel.SetBounds(420,$y,107,32)
$cancel.DialogResult = 'Cancel'
$form.CancelButton = $cancel
$form.Controls.AddRange(@($save,$cancel))
$save.Add_Click({
    foreach ($name in $missing) {
        $value = $fields[$name].Text
        if ($name -eq 'JINA_API_KEY' -and !$value) { continue }
        $valid = ![string]::IsNullOrWhiteSpace($value) -and $value -notmatch '[\x00-\x1F\x7F]'
        if ($name -eq 'JINA_API_KEY') {
            $valid = $valid -and $value -cmatch '\Ajina_[a-zA-Z0-9._~+/-]{12,}=*\z'
        }
        if ($name -eq 'JWT_SECRET') {
            try { $valid = $valid -and [Convert]::FromBase64String($value).Length -ge 32 }
            catch { $valid = $false }
        }
        if (!$valid) {
            [void][Windows.Forms.MessageBox]::Show($form,"Check $name. Enter the full value without quotes or hidden characters.")
            return
        }
    }
    $form.DialogResult = 'OK'
})
try {
    if ($form.ShowDialog() -ne 'OK') { Write-Output 'Cancelled. Nothing saved.'; return }
    foreach ($name in $missing) {
        $value = $fields[$name].Text
        if (!$value) { continue }
        if ([Environment]::GetEnvironmentVariable($name,'User') -or [Environment]::GetEnvironmentVariable($name,'Machine')) { continue }
        [Environment]::SetEnvironmentVariable($name,$value,'User')
        [Environment]::SetEnvironmentVariable($name,$value,'Process')
        if ([Environment]::GetEnvironmentVariable($name,'User') -cne $value) { throw "Could not save $name" }
        Write-Output "Verified persistence of $name"
    }
} finally {
    $form.Dispose()
    Remove-Variable value,fields,box -ErrorAction SilentlyContinue
}
