<#
.SYNOPSIS
    Nächtlicher lokaler Lauf der KI-Evaluationen, die in der GitHub-CI nicht laufen können.

.DESCRIPTION
    Führt gegen das lokale Ollama und die Testdatenbank (5434) aus:
      - ClosureModelEvaluationTest        (Abschlussgründe, Zusatzfälle, Regeln)
      - ClosureMessageModelEvaluationTest (Abschlussmitteilungen)
      - KnowledgeRetrievalLiveTest        (Wissenssuche gegen den lokalen Korpus)
    Rohberichte landen in target/nachtlauf/<Datum>, die Zusammenfassung in
    docs/evaluation/nachtlauf/<Datum>.md. Es wird nichts committet.

.EXAMPLE
    pwsh -File dev/nightly-evaluation.ps1
    pwsh -File dev/nightly-evaluation.ps1 -Model qwen3.5:35b-a3b -SkipRetrieval
#>
param(
    [string] $Model = $(if ($env:PROPERTYFLOW_LOCAL_CHAT_MODEL) { $env:PROPERTYFLOW_LOCAL_CHAT_MODEL } else { 'qwen3.5:35b-a3b' }),
    [string] $DatabaseUrl = 'jdbc:postgresql://127.0.0.1:5434/propertyflow_test',
    [string] $OllamaUrl = 'http://127.0.0.1:11434',
    [switch] $SkipClosure,
    [switch] $SkipRetrieval
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

$stamp = Get-Date -Format 'yyyy-MM-dd'
$started = Get-Date
$rawDir = Join-Path $root "target/nachtlauf/$stamp"
$reportDir = Join-Path $root 'docs/evaluation/nachtlauf'
$reportFile = Join-Path $reportDir "$stamp.md"
New-Item -ItemType Directory -Force $rawDir, $reportDir | Out-Null

function Write-Report([string[]] $lines) {
    $lines | Set-Content -Path $reportFile -Encoding utf8
    Write-Host "Bericht: $reportFile"
}

# --- Voraussetzungen ------------------------------------------------------------------------
$problems = @()
try {
    $tags = Invoke-RestMethod "$OllamaUrl/api/tags" -TimeoutSec 5
    $chat = $tags.models | Where-Object name -eq $Model | Select-Object -First 1
    if (-not $chat) { $problems += "Modell $Model ist in Ollama nicht vorhanden." }
    if (-not ($tags.models | Where-Object name -eq 'embeddinggemma:300m')) { $problems += 'embeddinggemma:300m fehlt in Ollama.' }
} catch {
    $problems += "Ollama unter $OllamaUrl nicht erreichbar."
}
$dbPort = ([uri]($DatabaseUrl -replace '^jdbc:', '')).Port
function Test-Database { Test-NetConnection 127.0.0.1 -Port $dbPort -InformationLevel Quiet -WarningAction SilentlyContinue }
if (-not (Test-Database)) {
    # Die Testdatenbank ist kurzlebig (tmpfs) und darf deshalb selbst gestartet werden.
    # Docker Desktop selbst wird nicht gestartet: das bleibt eine Einstellung des Rechners.
    docker info *> $null
    if ($LASTEXITCODE -ne 0) {
        $problems += 'Docker läuft nicht; die Testdatenbank kann nicht gestartet werden (Docker Desktop starten oder «Beim Anmelden starten» aktivieren).'
    } else {
        docker compose -f (Join-Path $root 'dev/compose.backend-test.yaml') up -d --wait *> $null
        if (-not (Test-Database)) {
            $problems += "Testdatenbank auf Port $dbPort trotz Start über dev/compose.backend-test.yaml nicht erreichbar."
        }
    }
}
if (-not $SkipRetrieval -and -not (Get-ChildItem src/test/resources/retrieval/corpus -Filter *.pdf -ErrorAction SilentlyContinue)) {
    $problems += 'Lokaler Retrieval-Korpus fehlt (src/test/resources/retrieval/corpus).'
}
if ($problems) {
    Write-Report (@("# Nachtlauf KI-Evaluation $stamp", '', '**Nicht ausgeführt** – Voraussetzungen fehlen:', '') + ($problems | ForEach-Object { "- $_" }))
    exit 2
}

# --- Lauf -----------------------------------------------------------------------------------
$tests = @()
if (-not $SkipClosure) { $tests += 'ClosureModelEvaluationTest', 'ClosureMessageModelEvaluationTest' }
if (-not $SkipRetrieval) { $tests += 'KnowledgeRetrievalLiveTest' }

$env:PROPERTYFLOW_TEST_DATABASE_URL = $DatabaseUrl
$env:PROPERTYFLOW_RUN_CLOSURE_EVALUATION = 'true'
$env:PROPERTYFLOW_EVALUATION_BASE_URL = "$OllamaUrl/v1"
$env:PROPERTYFLOW_EVALUATION_MODEL = $Model
$env:PROPERTYFLOW_EVALUATION_MODEL_REVISION = $chat.digest
$env:JAVA_TOOL_OPTIONS = "-Djdk.net.unixdomain.tmpdir=$(Join-Path $root 'target') -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8"
# Ausgabe von Maven/JVM als UTF-8 lesen, damit Umlaute im Bericht erhalten bleiben.
[Console]::OutputEncoding = [System.Text.UTF8Encoding]::new($false)

foreach ($name in $tests) {
    Get-ChildItem target/surefire-reports -Filter "TEST-*.$name.xml" -ErrorAction SilentlyContinue | Remove-Item -Force
}
$log = Join-Path $rawDir 'maven.log'
& ./mvnw.cmd -B -ntp "-Dtest=$($tests -join ',')" '-Dknowledge.live=true' '-Dsurefire.failIfNoSpecifiedTests=false' test *> $log
$mavenExit = $LASTEXITCODE

# --- Auswertung -----------------------------------------------------------------------------
$lines = @(
    "# Nachtlauf KI-Evaluation $stamp", '',
    "- Modell: ``$Model`` (Revision ``$($chat.digest.Substring(0, 12))``)",
    "- Commit: ``$(git rev-parse --short HEAD)`` auf ``$(git branch --show-current)``",
    "- Dauer: $([int]((Get-Date) - $started).TotalMinutes) min, Maven-Exit $mavenExit",
    "- Rohdaten: ``target/nachtlauf/$stamp``", '',
    '## Testklassen', '', '| Klasse | Tests | Fehlgeschlagen | Fehler | Übersprungen |', '|---|---|---|---|---|'
)
$suiteTotal = 0
foreach ($name in $tests) {
    $xml = Get-ChildItem target/surefire-reports -Filter "TEST-*.$name.xml" -ErrorAction SilentlyContinue | Select-Object -First 1
    if (-not $xml) { $lines += "| $name | – | – | – | kein Bericht |"; continue }
    $suite = ([xml](Get-Content $xml.FullName -Raw)).testsuite
    $suiteTotal += [int]$suite.tests
    $lines += "| $name | $($suite.tests) | $($suite.failures) | $($suite.errors) | $($suite.skipped) |"
    Copy-Item $xml.FullName $rawDir
}

$corpora = [ordered]@{
    'Abschlussgründe' = 'target/closure-model-evaluation.json'
    'Abschlussgründe, Zusatzfälle' = 'target/closure-additional-evaluation.json'
    'Abschlussregeln' = 'target/closure-rule-evaluation.json'
    'Abschlussmitteilungen' = 'target/closure-message-evaluation.json'
}
$lines += '', '## Evaluationskorpora', '', '| Korpus | Version | Bestanden | Fehlgeschlagene Fälle |', '|---|---|---|---|'
foreach ($entry in $corpora.GetEnumerator()) {
    $file = Join-Path $root $entry.Value
    if (-not (Test-Path $file) -or (Get-Item $file).LastWriteTime -lt $started) {
        $lines += "| $($entry.Key) | – | nicht gelaufen | |"; continue
    }
    $report = Get-Content $file -Raw | ConvertFrom-Json
    $failed = @($report.cases | Where-Object { -not $_.passed } | ForEach-Object id)
    $passed = @($report.cases).Count - $failed.Count
    $lines += "| $($entry.Key) | $($report.corpusVersion) | $passed/$(@($report.cases).Count) | $($failed -join ', ') |"
    Copy-Item $file $rawDir
}

$retrieval = Select-String -Path $log -Pattern 'Hit@5' | ForEach-Object { $_.Line.Trim() } | Select-Object -Unique
if ($retrieval) { $lines += '', '## Wissenssuche', '', '```'; $lines += $retrieval; $lines += '```' }

$failures = Select-String -Path $log -Pattern '^\[ERROR\]\s+\S+Test\.\S+:\d+' | ForEach-Object { $_.Line -replace '^\[ERROR\]\s+', '' }
if ($failures) { $lines += '', '## Fehlgeschlagene Prüfungen', ''; $lines += ($failures | ForEach-Object { "- ``$_``" }) }

$verdict = if ($mavenExit -eq 0 -and $suiteTotal -gt 0) { 'Alle Evaluationen bestanden.' } else { 'Mindestens eine Evaluation ist fehlgeschlagen oder nicht gelaufen.' }
$lines = $lines[0..1] + "**Ergebnis:** $verdict" + '' + $lines[2..($lines.Count - 1)]
Write-Report $lines
exit $(if ($mavenExit -eq 0 -and $suiteTotal -gt 0) { 0 } else { 1 })
