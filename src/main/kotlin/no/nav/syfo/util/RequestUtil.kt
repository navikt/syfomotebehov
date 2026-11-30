package no.nav.syfo.util

import java.util.UUID

const val NAV_CONSUMER_ID_HEADER = "Nav-Consumer-Id"
const val APP_CONSUMER_ID = "syfomotebehov"
const val NAV_CALL_ID_HEADER = "Nav-Call-Id"

const val NAV_PERSONIDENT_HEADER = "Nav-Personident"

const val NAV_PERSONIDENTER_HEADER = "Nav-Personidenter"

const val NAV_CONSUMER_TOKEN_HEADER = "Nav-Consumer-Token"

// https://behandlingskatalog.intern.nav.no/process/purpose/SYFO/60868e2d-b151-47a3-a1a6-1d896fc3a88d
const val BEHANDLINGSNUMMER_MOTEBEHOV = "B426"
const val PDL_BEHANDLINGSNUMMER_HEADER = "behandlingsnummer"

fun createCallId(): String = UUID.randomUUID().toString()

fun getOrCreateCallId(callId: String?): String = callId ?: UUID.randomUUID().toString()
