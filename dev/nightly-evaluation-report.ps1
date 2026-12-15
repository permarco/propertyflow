# Jede Testklasse belegt nur ihren eigenen Teil des Nachtlaufs.
function Get-NightlyChecks([switch] $SkipClosure, [switch] $SkipRetrieval) {
    [pscustomobject]@{
        Name = 'KnowledgeRetrievalLiveTest'
        Label = 'Wissenssuche'
        Skip = $SkipRetrieval
        Corpora = @{}
    }
    [pscustomobject]@{
        Name = 'ClosureModelEvaluationTest'
        Label = 'Abschlussbewertung'
        Skip = $SkipClosure
        Corpora = [ordered]@{
            'Abschlussgründe' = 'closure-model-evaluation.json'
            'Abschlussgründe, Zusatzfälle' = 'closure-additional-evaluation.json'
            'Abschlussregeln' = 'closure-rule-evaluation.json'
        }
    }
    [pscustomobject]@{
        Name = 'ClosureMessageModelEvaluationTest'
        Label = 'Abschlussmitteilungen'
        Skip = $SkipClosure
        Corpora = @{ 'Abschlussmitteilungen' = 'closure-message-evaluation.json' }
    }
}

function Get-NightlyResult($Checks, [string] $TargetDir, [datetime] $Started, [int] $MavenExit) {
    $summary = @()
    $testRows = @()
    $corpusRows = @()
    $files = @()
    $success = $MavenExit -eq 0

    foreach ($check in $Checks) {
        if ($check.Skip) {
            $summary += "$($check.Label) nicht ausgeführt."
            continue
        }

        $name = $check.Name
        $xml = Get-ChildItem (Join-Path $TargetDir 'surefire-reports') -Filter "TEST-*.$name.xml" -ErrorAction SilentlyContinue |
            Where-Object LastWriteTime -ge $Started | Select-Object -First 1
        $suite = $null
        if ($xml) {
            $files += $xml.FullName
            try {
                $suite = ([xml](Get-Content -LiteralPath $xml.FullName -Raw)).testsuite
            } catch {
                $suite = $null
            }
        }
        $failed = $false
        $complete = $false
        if ($suite -and $suite.tests -match '^\d+$' -and $suite.skipped -match '^\d+$' -and
                $suite.failures -match '^\d+$' -and $suite.errors -match '^\d+$') {
            $testRows += "| $name | $($suite.tests) | $($suite.failures) | $($suite.errors) | $($suite.skipped) |"
            $failed = [int]$suite.failures -gt 0 -or [int]$suite.errors -gt 0
            # Surefire zählt auch übersprungene Tests in "tests".
            $complete = [int]$suite.skipped -eq 0 -and [int]$suite.tests -ge [Math]::Max(1, $check.Corpora.Count)
        } else {
            $testRows += "| $name | – | – | – | kein gültiger Bericht |"
        }

        foreach ($entry in $check.Corpora.GetEnumerator()) {
            $file = Get-Item -LiteralPath (Join-Path $TargetDir $entry.Value) -ErrorAction SilentlyContinue
            if (-not $file -or $file.LastWriteTime -lt $Started) {
                $corpusRows += "| $($entry.Key) | – | kein aktueller Bericht | |"
                $complete = $false
                continue
            }
            $files += $file.FullName
            try {
                $report = Get-Content -LiteralPath $file.FullName -Raw | ConvertFrom-Json
            } catch {
                $report = $null
            }
            if (-not $report -or $report.expectedCases -notmatch '^[1-9]\d*$' -or $report.cases -isnot [array]) {
                $corpusRows += "| $($entry.Key) | – | ungültiger Bericht | |"
                $complete = $false
                continue
            }

            $misses = @($report.cases | Where-Object { $false.Equals($_.passed) })
            $passed = @($report.cases | Where-Object { $true.Equals($_.passed) }).Count
            $score = "$passed/$($report.expectedCases)"
            $failed = $failed -or $misses.Count -gt 0
            # Beide Korpustests schreiben nach jedem Fall einen Zwischenstand mit passed=false.
            $allCasesPresent = $report.cases.Count -eq $report.expectedCases -and $passed + $misses.Count -eq $report.expectedCases
            $finalPass = $true.Equals($report.passed)
            if (-not $allCasesPresent -or ($misses.Count -eq 0 -and -not $finalPass)) {
                $score += ' (unvollständig)'
                $complete = $false
            }
            $corpusRows += "| $($entry.Key) | $($report.corpusVersion) | $score | $($misses.id -join ', ') |"
        }

        $status = if ($failed) { 'fehlgeschlagen' } elseif ($complete) { 'bestanden' } else { 'unvollständig' }
        $summary += "$($check.Label) $status."
        if ($failed -or -not $complete) { $success = $false }
    }

    if ($MavenExit -ne 0) { $summary += "Maven-Lauf fehlgeschlagen (Exit $MavenExit)." }
    [pscustomobject]@{
        Summary = $summary -join ' '
        TestRows = $testRows
        CorpusRows = $corpusRows
        Files = $files
        ExitCode = if ($success -and $testRows.Count -gt 0) { 0 } else { 1 }
    }
}
