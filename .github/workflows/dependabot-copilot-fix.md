---
name: Dependabot Copilot-fiks
description: Retter kode og tester i Dependabot-PR-er som automerge v2 har overlatt til et menneske, og pusher rettelsen til PR-branchen.
intent: Spare utviklere for manuelt migreringsarbeid på major-oppdateringer. Et menneske reviewer diffen og starter CI før merge.
labels: [dependabot, copilot-fix]
engine: copilot
model: claude-opus-5.5

on:
  schedule:
    # Tre ganger om dagen, 08:15, 11:15 og 14:15 norsk tid, et kvarter etter
    # automerge v2. Neste PR i køen starter når en kjøring er ferdig, så den
    # første kjøringen tar vanligvis alle nye PR-er.
    - cron: "15 8,11,14 * * 1-5"
      timezone: "Europe/Oslo"
  # /copilot-fix <instruks> i en PR-kommentar. Velgeren sjekker skrivetilgang.
  slash_command:
    name: copilot-fix
    events: [pull_request_comment]
  workflow_dispatch:
    inputs:
      instruction:
        description: Ekstra instruks fra /copilot-fix eller en manuell start. Virker bare sammen med pr-number.
        required: false
        type: string
      pr-number:
        description: Nummeret til én Dependabot-PR. Tom verdi velger den eldste PR-en som kvalifiserer, og starter workflowen på nytt for den.
        required: false
        type: string
  # Selvstartet kjøring har actor github-actions[bot] uten repo-rolle.
  # GitHub krever skrivetilgang for workflow_dispatch, så rollesjekken er overflødig.
  roles: all
  reaction: none
  status-comment: false
  permissions:
    actions: write
    checks: read
    contents: read
    pull-requests: read
  steps:
    - name: Velg Dependabot-PR
      # Den delte delen leser outputs fra steget med id select.
      id: select
      uses: navikt/teamesyfo-github-actions-workflows/actions/dependabot-automerge/copilot-fix@10a643af89fc240533e05d9c828f617a187b88ca # v1.3.0
      with:
        pr-number: ${{ github.event.inputs.pr-number }}
        instruction: ${{ github.event.inputs.instruction }}

if: github.event_name == 'workflow_dispatch' && github.run_attempt == '1' && needs.pre_activation.outputs.pr_number != ''

concurrency:
  # Én kjøring om gangen per repo. queue: max holder alle ventende kjøringer i
  # kø i stedet for å erstatte dem, opptil 100. En /copilot-fix-instruks går
  # da ikke tapt så lenge køen ikke er full.
  # En kommentar starter bare velgeren og har egen gruppe, så den ikke venter
  # bak en agentkjøring.
  group: dependabot-copilot-fix${{ github.event_name == 'issue_comment' && format('-kommentar-{0}', github.event.comment.id) || '' }}
  cancel-in-progress: false
  queue: max
  job-discriminator: ${{ github.run_id }}

max-ai-credits: 1000
max-daily-ai-credits: 5000
max-turns: 80
timeout-minutes: 45

permissions:
  actions: read
  contents: read
  pull-requests: read
  copilot-requests: write

runtimes:
  java:
    version: "25"

network:
  allowed:
    - defaults
    - java
    - github
    - packages.confluent.io
    - github-package-registry-mirror.gc.nav.no

# Velgeren, jobbene, verktøyene, safe-outputs og den felles prompten.
imports:
  - uses: navikt/teamesyfo-github-actions-workflows/.github/workflows/shared/dependabot-copilot-fix.md@10a643af89fc240533e05d9c828f617a187b88ca # v1.3.0
    with:
      ci-start: ready-for-review
---

## Bygg og verifiser

- Kjør `SPRING_PROFILES_ACTIVE=unittest ./gradlew build`. Testcontainers krever
  Docker. Feiler tester fordi Docker mangler, kjør
  `./gradlew ktlintCheck compileKotlin compileTestKotlin` i stedet.
- Bruk reserven bare hvis bygget feiler fordi Docker mangler. Brukte du
  reserven, skriv i kommentaren at verifiseringen er delvis: testene som krever
  Docker, er ikke kjørt.
