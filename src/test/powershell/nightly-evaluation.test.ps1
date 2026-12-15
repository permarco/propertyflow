# Regressionstests für die Auswertung mit lokalen Surefire- und Korpusbeispielen.
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot '../../../dev/nightly-evaluation-report.ps1')

function Write-TestSuite([string] $Name, [int] $Tests, [int] $Skipped = 0, [int] $Failures = 0, [int] $Errors = 0) {
    $path = Join-Path $reports "TEST-example.$Name.xml"
    '<testsuite tests="{0}" skipped="{1}" failures="{2}" errors="{3}"/>' -f $Tests, $Skipped, $Failures, $Errors |
        Set-Content -LiteralPath $path
}

function Assert-Result([string] $Label, [int] $Code, [string] $Summary, $Checks = $allChecks, [int] $MavenExit = 0) {
    $result = Get-NightlyResult -Checks $Checks -TargetDir $target -Started $started -MavenExit $MavenExit
    if ($result.ExitCode -ne $Code -or -not $result.Summary.Contains($Summary)) {
        throw "$Label – unerwarteter Exitcode $($result.ExitCode) oder falscher Bericht. $($result.Summary)"
    }
    Write-Host "OK – $Label"
}

$target = [System.IO.Directory]::CreateTempSubdirectory('propertyflow-eval-').FullName
try {
    $reports = New-Item -ItemType Directory -Path (Join-Path $target 'surefire-reports')
    $started = (Get-Date).AddMinutes(-1)
    $allChecks = Get-NightlyChecks
    $search = Get-NightlyChecks -SkipClosure
    $closure = Get-NightlyChecks -SkipRetrieval
    $passed = '{"corpusVersion":"v1","expectedCases":1,"passed":true,"cases":[{"id":"A","passed":true}]}'

    Write-TestSuite KnowledgeRetrievalLiveTest 1
    Assert-Result 'Nur Wissenssuche wie am 14.12.' 0 'Wissenssuche bestanden. Abschlussbewertung nicht ausgeführt. Abschlussmitteilungen nicht ausgeführt.' $search
    Assert-Result 'Angeforderte Abschlussprüfungen fehlen' 1 'Abschlussbewertung unvollständig.'
    $xml = Join-Path $reports 'TEST-example.KnowledgeRetrievalLiveTest.xml'
    (Get-Item -LiteralPath $xml).LastWriteTime = $started.AddDays(-1)
    Assert-Result 'Alter Surefire-Bericht' 1 'Wissenssuche unvollständig.' $search
    Set-Content -LiteralPath $xml -Value '<testsuite'
    Assert-Result 'Abgebrochene XML-Datei' 1 'Wissenssuche unvollständig.' $search
    Write-TestSuite KnowledgeRetrievalLiveTest 0
    Assert-Result 'Keine Tests' 1 'Wissenssuche unvollständig.' $search
    Write-TestSuite KnowledgeRetrievalLiveTest 1 -Skipped 1
    Assert-Result 'Alle Tests übersprungen' 1 'Wissenssuche unvollständig.' $search
    Write-TestSuite KnowledgeRetrievalLiveTest 1 -Errors 1
    Assert-Result 'Testfehler trotz Maven-Exit 0' 1 'Wissenssuche fehlgeschlagen.' $search
    Write-TestSuite KnowledgeRetrievalLiveTest 1
    Write-TestSuite ClosureModelEvaluationTest 3
    Write-TestSuite ClosureMessageModelEvaluationTest 1
    foreach ($file in 'closure-model-evaluation.json', 'closure-additional-evaluation.json',
            'closure-rule-evaluation.json', 'closure-message-evaluation.json') {
        Set-Content -LiteralPath (Join-Path $target $file) -Value $passed
    }
    Assert-Result 'Alle drei Prüfungen vollständig' 0 'Wissenssuche bestanden. Abschlussbewertung bestanden. Abschlussmitteilungen bestanden.'
    Assert-Result 'Nur Abschlussprüfungen' 0 'Wissenssuche nicht ausgeführt. Abschlussbewertung bestanden. Abschlussmitteilungen bestanden.' $closure
    Assert-Result 'Maven-Fehler trotz grüner Berichte' 1 'Maven-Lauf fehlgeschlagen' -MavenExit 1

    $rules = Join-Path $target 'closure-rule-evaluation.json'
    (Get-Item -LiteralPath $rules).LastWriteTime = $started.AddDays(-1)
    Assert-Result 'Veralteter Regelbericht' 1 'Abschlussbewertung unvollständig.'
    Set-Content -LiteralPath $rules -Value '{"expectedCases":'
    Assert-Result 'Abgebrochene Korpusdatei' 1 'Abschlussbewertung unvollständig.'
    Set-Content -LiteralPath $rules -Value '{"expectedCases":0,"passed":true,"cases":[]}'
    Assert-Result 'Leerer Korpus' 1 'Abschlussbewertung unvollständig.'
    Set-Content -LiteralPath $rules -Value '{"expectedCases":2,"passed":false,"cases":[{"id":"A","passed":true}]}'
    Assert-Result 'Abbruch nach erstem Fall' 1 'Abschlussbewertung unvollständig.'
    $partial = Get-NightlyResult $allChecks $target $started 0
    if (-not ($partial.CorpusRows -match '1/2')) { throw 'Falscher Nenner im Zwischenbericht' }
    Set-Content -LiteralPath $rules -Value '{"expectedCases":1,"passed":false,"cases":[{"id":"A","passed":true}]}'
    Assert-Result 'Noch keine abschliessende Bestätigung' 1 'Abschlussbewertung unvollständig.'
    Set-Content -LiteralPath $rules -Value '{"expectedCases":1,"passed":false,"cases":[{"id":"B","passed":false}]}'
    Assert-Result 'Fehlgeschlagener Regelfall' 1 'Abschlussbewertung fehlgeschlagen.'
    Write-TestSuite ClosureModelEvaluationTest 3 -Failures 1
    Assert-Result 'Gemischtes Ergebnis wie am 01.12.' 1 'Wissenssuche bestanden. Abschlussbewertung fehlgeschlagen. Abschlussmitteilungen bestanden.' -MavenExit 1
    Set-Content -LiteralPath $rules -Value $passed
    Write-TestSuite ClosureModelEvaluationTest 3 -Skipped 1
    Assert-Result 'Teilweise übersprungene Tests' 1 'Abschlussbewertung unvollständig.'
} finally {
    if ((Split-Path $target -Parent) -eq [System.IO.Path]::GetTempPath().TrimEnd('\', '/') -and
            (Split-Path $target -Leaf) -like 'propertyflow-eval-*') {
        Remove-Item -LiteralPath $target -Recurse -Force
    }
}
