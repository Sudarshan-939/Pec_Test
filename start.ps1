$ErrorActionPreference='Stop'
Set-Location -LiteralPath $PSScriptRoot
$java=$null
if($env:JAVA_HOME -and (Test-Path "$env:JAVA_HOME\bin\java.exe")){$java="$env:JAVA_HOME\bin\java.exe"}
if(!$java){$java=(Get-ChildItem -LiteralPath (Join-Path $env:ProgramFiles 'Java') -Directory -ErrorAction SilentlyContinue | Where-Object { $_.Name -like 'jdk-21*' -and (Test-Path (Join-Path $_.FullName 'bin\java.exe')) } | Sort-Object Name -Descending | Select-Object -First 1 | ForEach-Object {Join-Path $_.FullName 'bin\java.exe'})}
if(!$java){$java=(Get-Command java.exe -ErrorAction SilentlyContinue).Source}
if(!$java -or !(Test-Path -LiteralPath $java)){throw 'Java 21 is required. Set JAVA_HOME.'}
if(!(Test-Path -LiteralPath 'target\college-aptitude-1.0.0.jar')){throw 'Build first using .\mvnw.cmd package.'}
& $java -jar 'target\college-aptitude-1.0.0.jar'