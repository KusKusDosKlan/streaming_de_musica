#requires -Version 5.1
# Uso local. Nao cria recursos Azure, nao abre portas e nao instala programas.
# No PowerShell, execute .\Streaming-Windows.ps1 -Acao Menu
[CmdletBinding()]
param(
    [ValidateSet('Menu','Conferir','Preparar','Testar','Iniciar')]
    [string]$Acao = 'Menu',
    [ValidateRange(1,65535)][int]$Porta = 3306,
    [string]$Projeto = (Get-Location).Path,
    [string]$Cliente = ''
)
$ErrorActionPreference = 'Stop'

function Testar-PortaLocal([int]$Numero) {
    $tcp = New-Object System.Net.Sockets.TcpClient
    try { return ($tcp.ConnectAsync('127.0.0.1',$Numero).Wait(2000) -and $tcp.Connected) }
    catch { return $false }
    finally { $tcp.Dispose() }
}

if ($Acao -eq 'Menu') {
    Write-Host 'MySQL local no Windows | Projeto de streaming'
    Write-Host '0  Conferir servico e portas deste Windows'
    Write-Host '1  Preparar uma base nova e um usuario local'
    Write-Host '2  Testar uma base ja preparada'
    Write-Host '3  Executar o Spring local a partir do repositorio'
    $resposta = Read-Host 'Escolha 0, 1, 2 ou 3. Enter cancela'
    switch ($resposta) {
        '0' { $Acao = 'Conferir' }
        '1' { $Acao = 'Preparar' }
        '2' { $Acao = 'Testar' }
        '3' { $Acao = 'Iniciar' }
        default { return }
    }
}
if ($env:OS -eq 'Windows_NT') {
    $servicos = @(Get-CimInstance Win32_Service -Filter "Name LIKE 'MySQL%'" | Where-Object { $_.PathName -match 'mysqld\.exe' })
    if (!$servicos.Count) { throw 'Servico MySQL nao localizado. Confira a instalacao pelo MySQL Configurator.' }
    if ($Acao -eq 'Conferir') {
        $servicos | Format-List Name,State,StartMode | Out-Host
    }
    $escuta = @(Get-NetTCPConnection -State Listen | Where-Object { $_.LocalPort -in @($Porta,33060) })
    $escuta | Format-Table LocalAddress,LocalPort,OwningProcess -AutoSize | Out-Host
    if (@($escuta | Where-Object { $_.LocalAddress -notin @('127.0.0.1','::1') }).Count -gt 0) {
        throw 'Ha uma porta fora do loopback. Confira bind-address e mysqlx-bind-address no my.ini do servico e reinicie o MySQL antes de prosseguir.'
    }
    if (!@($escuta | Where-Object { $_.LocalPort -eq $Porta -and $_.LocalAddress -eq '127.0.0.1' -and $_.OwningProcess -in $servicos.ProcessId }).Count) {
        throw 'O servico MySQL nao foi identificado em 127.0.0.1 na porta escolhida. Verifique services.msc.'
    }
} else { throw 'A verificacao do servico requer Windows.' }
if (!(Testar-PortaLocal $Porta)) {
    throw "Nenhuma resposta em 127.0.0.1 na porta $Porta. Confira o servico MySQL em services.msc ou use -Porta com a porta do Workbench."
}
if ($Acao -eq 'Conferir') { Write-Host 'Escuta local OK nas portas verificadas.'; return }
if ($Acao -ne 'Iniciar') {
    if (!$Cliente) {
        $bin = Get-Command mysql.exe -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1
        if ($bin) { $Cliente = $bin.Source }
        elseif ($env:ProgramFiles) {
            $bin = Get-ChildItem -Path "$env:ProgramFiles\MySQL\MySQL Server 8*\bin\mysql.exe" -ErrorAction SilentlyContinue | Sort-Object FullName -Descending | Select-Object -First 1
            if ($bin) { $Cliente = $bin.FullName }
        }
    }
    if (!$Cliente -or !(Test-Path -LiteralPath $Cliente -PathType Leaf)) {
        throw 'Indique o caminho do cliente oficial com -Cliente "C:\Program Files\MySQL\MySQL Server 8.4\bin\mysql.exe".'
    }
    if ($env:MYSQL_PWD) { throw 'Remova MYSQL_PWD desta sessao. Use o prompt privado do cliente.' }
    $opcoes = @('--no-defaults','--protocol=TCP','--host=127.0.0.1',"--port=$Porta",'--connect-timeout=5','--ssl-mode=REQUIRED','--password')
    if ($Acao -eq 'Preparar') {
        Write-Host 'Apenas para MySQL 8.4 em uma instalacao local de desenvolvimento.'
        Write-Host 'Cria streaming_app e streaming_dev@127.0.0.1. Se a base ja existir, a criacao para. Nao apaga nem redefine senhas.'
        Write-Host 'Digite a senha do administrador do MySQL somente no prompt do cliente. Guarde a senha gerada em um gerenciador privado. Nao envie a tela.'
        if ((Read-Host 'Digite CRIAR para preparar esta instalacao') -cne 'CRIAR') { return }
        $sql = @'
CREATE DATABASE streaming_app CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'streaming_dev'@'127.0.0.1' IDENTIFIED BY RANDOM PASSWORD REQUIRE SSL;
SET @schema_name = IF(@@GLOBAL.partial_revokes, 'streaming_app', CONCAT('streaming', CHAR(92), '_app'));
SET @grant_local = CONCAT('GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES ON `', @schema_name, '`.* TO ''streaming_dev''@''127.0.0.1''');
PREPARE grant_stmt FROM @grant_local;
EXECUTE grant_stmt;
DEALLOCATE PREPARE grant_stmt;
'@
        & $Cliente @opcoes '--user=root' '--batch' '--raw' "--execute=$sql"
        if ($LASTEXITCODE -ne 0) { throw 'Criacao interrompida. Confira o erro local e os objetos que ja existem. Nao exclua dados. Se a base e o usuario ja estiverem prontos use Testar.' }
        Write-Host 'Senha gerada acima para uso local. Guarde-a e rode Testar.'
        return
    }
    Write-Host 'Digite a senha local de streaming_dev no cliente MySQL.'
    $sql = "SELECT 1 AS teste, DATABASE() AS banco, CURRENT_USER() AS conta, VERSION() AS versao; SHOW SESSION STATUS LIKE 'Ssl_cipher'; SELECT COUNT(*) AS historico_flyway FROM information_schema.tables WHERE table_schema=DATABASE() AND table_name='flyway_schema_history';"
    & $Cliente @opcoes '--user=streaming_dev' '--database=streaming_app' "--execute=$sql"
    if ($LASTEXITCODE -ne 0) { throw 'Falha de conexao. Confira a porta, a conta local, as permissoes e o TLS do MySQL.' }
    Write-Host 'Conexao local OK. Historico Flyway igual a 0 e normal antes de iniciar o Spring pela primeira vez.'
    return
}

$api = Join-Path $Projeto 'api-java-backend'
if (!(Test-Path -LiteralPath (Join-Path $api 'pom.xml') -PathType Leaf)) {
    throw 'Informe a raiz do repositorio em -Projeto "C:\caminho\streaming_de_musica".'
}
if (!(Get-Command mvn -ErrorAction SilentlyContinue)) { throw 'Instale Maven e confira mvn -version com JDK 17.' }
if (Testar-PortaLocal 8080) { throw 'A porta 8080 ja esta ocupada. Confira se o Spring esta rodando.' }
if (!(Testar-PortaLocal 1025)) { Write-Warning 'Mailpit nao detectado em 1025. O teste de email e a saude do Spring podem falhar.' }
Write-Host 'O Flyway pode aplicar migrations na base local streaming_app. Use uma copia de desenvolvimento com dados ficticios.'
if ((Read-Host 'Digite INICIAR para executar a API deste projeto') -cne 'INICIAR') { return }
$segredo = Read-Host 'Senha de streaming_dev' -AsSecureString
if (!$segredo.Length) { throw 'A senha e obrigatoria.' }
$chave = New-Object byte[] 64
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
try { $rng.GetBytes($chave) } finally { $rng.Dispose() }
$vars = @{
    SPRING_PROFILES_ACTIVE='dev'
    SERVER_ADDRESS='127.0.0.1'
    SERVER_PORT='8080'
    DB_URL="jdbc:mysql://127.0.0.1:$Porta/streaming_app?sslMode=REQUIRED&serverTimezone=UTC"
    DB_USERNAME='streaming_dev'
    DB_PASSWORD=([System.Net.NetworkCredential]::new('', $segredo)).Password
    MAIL_HOST='127.0.0.1'
    MAIL_PORT='1025'
    MAIL_SMTP_AUTH='false'
    MAIL_SMTP_STARTTLS='false'
    APP_PUBLIC_BASE_URL='http://localhost:8080'
    JWT_SECRET=[Convert]::ToBase64String($chave)
}
$antes = @{}
Push-Location -LiteralPath $api
try {
    foreach ($nome in $vars.Keys) {
        $antes[$nome] = [Environment]::GetEnvironmentVariable($nome,'Process')
        [Environment]::SetEnvironmentVariable($nome,$vars[$nome],'Process')
    }
    & mvn clean verify
    if ($LASTEXITCODE -ne 0) { throw 'Build falhou. O servidor nao foi iniciado.' }
    Write-Host 'Depois de iniciar, abra http://127.0.0.1:8080/actuator/health e procure UP. Ctrl+C encerra.'
    & mvn spring-boot:run
    if ($LASTEXITCODE -ne 0) { throw 'O Spring foi interrompido ou apresentou erro.' }
} finally {
    foreach ($nome in $antes.Keys) { [Environment]::SetEnvironmentVariable($nome,$antes[$nome],'Process') }
    $vars.Clear()
    $segredo.Dispose()
    Pop-Location
}
