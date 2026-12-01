<# Local helper: SpendWise - Vanilla + Spring REST 5.3
   -Action env     : set JAVA_HOME for this session only
   -Action build   : mvn clean package
   -Action deploy  : build + copy WAR into Tomcat webapps (default)
#>
param([ValidateSet('env', 'build', 'deploy')][string]$Action = 'deploy')

$env:JAVA_HOME = 'C:\Program Files\Java\jdk-17.0.4.1'
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
java -version
if ($Action -eq 'env') { return }

mvn clean package -DskipTests
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

if ($Action -eq 'deploy') {
    Copy-Item 'target\spendwise-rest5.war' 'C:\softwaredistribution\apache-tomcat-9.0.113\webapps\spendwise-rest5.war' -Force
    Write-Host 'Deployed to C:\softwaredistribution\apache-tomcat-9.0.113\webapps\spendwise-rest5.war' -ForegroundColor Green
    Write-Host "Start Tomcat: & 'C:\softwaredistribution\apache-tomcat-9.0.113\bin\startup.bat'" -ForegroundColor Yellow
    Write-Host 'Open: http://localhost:8080/spendwise-rest5/' -ForegroundColor Cyan
}
