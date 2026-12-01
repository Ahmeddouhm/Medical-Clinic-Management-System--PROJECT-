$ErrorActionPreference = 'Stop'
if (-not $env:JAVA_HOME -or -not (Test-Path "$env:JAVA_HOME\bin\javac.exe")) {
    $env:JAVA_HOME = 'C:\Program Files\Java\jdk-21'
}
$mvn = 'D:\Programs\IntelliJ IDEA 2026.1\plugins\maven\lib\maven3\bin\mvn.cmd'
& $mvn test

