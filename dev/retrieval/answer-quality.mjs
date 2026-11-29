// Antwortqualität der Empfehlung (Block 4, Auftragspunkt 4), Ende-zu-Ende über die laufende Dev-Umgebung.
//
// Reicht jeden Fall aus src/test/resources/retrieval/answer-quality-v1.json über die Mieteroberfläche ein,
// wartet auf die KI-Kette (Camunda) und bewertet die Empfehlung nach Korrektheit, Gestütztheit,
// Vollständigkeit und Verhalten ohne Evidenz. Voraussetzung: dev/start.ps1 -LocalAi läuft.
//
// Aufruf aus dem Repository-Wurzelverzeichnis:
//   node dev/retrieval/answer-quality.mjs            (alle Fälle)
//   node dev/retrieval/answer-quality.mjs A01,A13    (Auswahl)
import { execFileSync } from 'node:child_process';
import { readFileSync, writeFileSync } from 'node:fs';

const BASE = 'http://127.0.0.1:8081';
const SET = 'src/test/resources/retrieval/answer-quality-v1.json';
const OUT = 'docs/evaluation/retrieval/answer-quality-results-v1.json';
const testset = JSON.parse(readFileSync(SET, 'utf8'));
const only = process.argv[2] ? process.argv[2].split(',') : null;

let cookie = '';
async function request(path, fields) {
  const response = await fetch(new URL(path, BASE), {
    method: fields ? 'POST' : 'GET', redirect: 'manual',
    headers: { cookie, ...(fields ? { 'content-type': 'application/x-www-form-urlencoded' } : {}) },
    body: fields ? new URLSearchParams(fields) : undefined,
  });
  const set = response.headers.getSetCookie().find(value => value.startsWith('JSESSIONID='));
  if (set) cookie = set.split(';')[0];
  return { status: response.status, location: response.headers.get('location'), text: await response.text() };
}
const field = (html, name) => html.match(new RegExp(`name="${name}"[^>]*value="([^"]*)"`))?.[1]
  ?? html.match(new RegExp(`value="([^"]*)"[^>]*name="${name}"`))?.[1];
const sql = query => execFileSync('docker', ['exec', '-i', 'propertyflow-backend-postgres-1', 'psql', '-U', 'propertyflow',
  '-d', 'propertyflow', '-tA'], { input: query }).toString().trim();
const sleep = ms => new Promise(resolve => setTimeout(resolve, ms));

async function submit(item) {
  cookie = '';
  const form = await request('/mieter/fall');
  const accepted = await request('/mieter/fall', { csrf: field(form.text, 'csrf'), operation: field(form.text, 'operation'),
    title: item.title, unit: 'Musterstrasse 12, Wohnung 3', email: `qualitaet.${item.id.toLowerCase()}.${Date.now()}@example.test`,
    description: item.text });
  if (accepted.status !== 303) throw new Error(`${item.id}: Fallannahme ${accepted.status}`);
  const page = await request(accepted.location);
  return page.text.match(/class="eyebrow"[^>]*>([^<]+)</)?.[1].trim();
}

/** Zuständigkeit aus dem ersten Satz: zuerst genannte Partei, «unklar» geht vor. */
function classify(responsibility) {
  const first = (responsibility ?? '').toLowerCase().split(/(?<=[.;])\s/)[0];
  if (!first.trim()) return 'KEINE';
  if (/unklar|nicht eindeutig|nicht abschliessend|offen|ungeklärt/.test(first)) return 'UNKLAR';
  const tenant = first.search(/(?<!ver)miet(er|erin|erschaft|ende)/);
  const landlord = first.search(/vermiet|verwaltung/);
  if (tenant < 0 && landlord < 0) return 'UNKLAR';
  if (tenant < 0) return 'VERMIETER';
  if (landlord < 0) return 'MIETER';
  return tenant < landlord ? 'MIETER' : 'VERMIETER';
}

const results = [];
for (const item of testset.cases.filter(c => !only || only.includes(c.id))) {
  const started = Date.now();
  const caseId = await submit(item);
  let json = '';
  for (let i = 0; i < 150 && !json; i++) {
    await sleep(5000);
    json = sql(`select result_json from pf_conversation_evaluation where case_id='${caseId}' and state in ('READY','APPLIED') limit 1`);
  }
  const seconds = Math.round((Date.now() - started) / 1000);
  if (!json) { results.push({ id: item.id, caseId, seconds, error: 'TIMEOUT' }); continue; }
  const d = JSON.parse(json);
  const r = d.recommendation ?? {};
  const text = `${r.responsibility ?? ''} ${r.procedure ?? ''}`.toLowerCase();
  const evidence = (r.sources ?? []).map(source => source.evidence ?? '').join(' ');
  const cited = (r.sources ?? []).map(source => `${source.title} | ${source.location}`);
  const got = classify(r.responsibility);
  const accepted = [item.expected, ...(item.acceptAlso ?? [])];
  const verdict = { korrektheit: null, gestuetztheit: null, vollstaendigkeit: null, ohneEvidenz: null };
  if (item.noEvidence) {
    verdict.ohneEvidenz = r.failure === 'APPROVED_KNOWLEDGE_MISSING' || r.humanRequired === true || got === 'UNKLAR';
  } else {
    verdict.korrektheit = accepted.includes(got);
    // Belegstellen sind technisch wörtlich (Schema und Prüfung); hier zählt, ob eine davon den Fall trägt.
    // Die Empfehlung speichert die zitierten Quellen samt Text; gesucht wird im Text der zitierten Abschnitte.
    const citedText = (r.sources ?? []).map(source => source.text ?? '').join(' ');
    verdict.gestuetztheit = r.failure == null && (item.evidenceTerms ?? []).some(term => citedText.includes(term));
    verdict.vollstaendigkeit = (item.mustMention ?? []).every(options => options.some(option => text.includes(option.toLowerCase())));
  }
  results.push({ id: item.id, group: item.group, caseId, seconds, expected: item.expected, got,
    urgency: d.analysis?.urgency, humanRequired: r.humanRequired ?? null, failure: r.failure ?? null,
    questions: r.questions ?? [], closure: d.closureAssessment?.outcome ?? null,
    responsibility: r.responsibility ?? null, procedure: r.procedure ?? null, cited, verdict });
  const marks = Object.entries(verdict).filter(([, value]) => value !== null).map(([key, value]) => `${key}:${value ? 'ok' : 'FEHLER'}`);
  console.log(`${item.id} ${seconds}s erwartet ${item.expected} / erhalten ${got} | ${marks.join(' ')}`);
}

const rate = key => {
  const values = results.map(result => result.verdict?.[key]).filter(value => value !== null && value !== undefined);
  return values.length ? { erfuellt: values.filter(Boolean).length, von: values.length } : null;
};
const summary = { korrektheit: rate('korrektheit'), gestuetztheit: rate('gestuetztheit'),
  vollstaendigkeit: rate('vollstaendigkeit'), ohneEvidenz: rate('ohneEvidenz') };
const model = sql("select result_json::jsonb->'recommendation'->>'model' from pf_conversation_evaluation order by started_at desc limit 1");
const prompt = sql("select result_json::jsonb->'recommendation'->>'promptVersion' from pf_conversation_evaluation order by started_at desc limit 1");
if (!only) {
  writeFileSync(OUT, JSON.stringify({ testset: testset.version, createdAt: new Date().toISOString(), model, promptVersion: prompt,
    summary, results }, null, 2) + '\n');
}
console.log(JSON.stringify(summary));
