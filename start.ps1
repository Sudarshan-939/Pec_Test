$ErrorActionPreference='Stop'
Set-Location -LiteralPath $PSScriptRoot
$jdk=$env:JAVA_HOME
$java=if($jdk -and (Test-Path "$jdk\bin\java.exe")) {"$jdk\bin\java.exe"} else {(Get-Command java.exe -ErrorAction SilentlyContinue).Source}
if(!$java -or !(Test-Path $java)){throw 'Java 21 is required. Set JAVA_HOME.'}
if(!(Test-Path 'target\college-aptitude-1.0.0.jar')){throw 'Build the app first with mvn package.'}
& $java -jar 'target\college-aptitude-1.0.0.jar'