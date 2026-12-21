---
name: Dependenator
description: Vurder en Dependabot-oppdatering, rett nødvendige endringer og rapporter hva som er kontrollert.
engine: copilot
model: claude-opus-5.5

on:
  schedule:
    - cron: "23 3,5 * * 1-5"
      timezone: Europe/Oslo
  slash_command:
    name: dependenator
    events: [pull_request_comment]
  workflow_dispatch:
    inputs:
      pr-number:
        description: Nummer på Dependabot-PR-en.
        required: false
        type: string
      instruction:
        description: Valgfri instruks til denne vurderingen.
        required: false
        type: string
      retry:
        description: Reservert for nattkjøringen. La feltet stå tomt.
        required: false
        type: string
  # The selector checks comment authors. Self-dispatch uses the Actions bot.
  roles: all
  reaction: none
  status-comment: false
  permissions:
    actions: write
    checks: read
    contents: read
    pull-requests: write
    statuses: read
  steps:
    - name: Velg Dependabot-PR
      id: select
      uses: navikt/dependenator/actions/automerge/selector@c075eb9caea13232eeae5088117743b18edfed99
      with:
        pr-number: ${{ github.event.inputs.pr-number }}
        instruction: ${{ github.event.inputs.instruction }}
        allow-queue: 'true'

if: github.event_name == 'workflow_dispatch' && github.ref == format('refs/heads/{0}', github.event.repository.default_branch) && github.run_attempt == '1' && needs.pre_activation.outputs.pr_number != ''

concurrency:
  group: dependenator${{ github.event_name == 'issue_comment' && format('-comment-{0}', github.event.comment.id) || '' }}
  cancel-in-progress: false
  queue: max
  job-discriminator: ${{ github.run_id }}

max-ai-credits: 300
max-daily-ai-credits: 1000
max-turns: 80
timeout-minutes: 45

permissions:
  actions: read
  checks: read
  contents: read
  pull-requests: read
  copilot-requests: write

runtimes:
  java:
    version: "25"
network:
  allowed:
    - defaults
    - github
    - java
    - packages.confluent.io
    - github-package-registry-mirror.gc.nav.no

imports:
  - uses: navikt/dependenator/.github/workflows/shared/dependenator.md@c075eb9caea13232eeae5088117743b18edfed99
    with:
      ci-start: automatic
      allow-nais: disabled
---

## Bygg og verifiser

Kjør `SPRING_PROFILES_ACTIVE=unittest ./gradlew build` før og etter rettelsen.

- Kjør `SPRING_PROFILES_ACTIVE=unittest ./gradlew build`. Testcontainers krever
  Docker. Feiler tester fordi Docker mangler, kjør
  `./gradlew ktlintCheck compileKotlin compileTestKotlin` i stedet.
- Bruk reserven bare hvis bygget feiler fordi Docker mangler. Brukte du
  reserven, skriv i kommentaren at verifiseringen er delvis: testene som krever
  Docker, er ikke kjørt.
