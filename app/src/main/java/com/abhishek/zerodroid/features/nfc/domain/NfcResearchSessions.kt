package com.abhishek.zerodroid.features.nfc.domain

import org.json.JSONArray
import org.json.JSONObject

/** Explicitly saved discovery summaries. Never stores tag identifiers or application data. */
internal object NfcResearchSessions {
    const val MAX_SESSIONS = 10
    const val MAX_OBSERVATIONS = 20
    private val families = listOf("NFC-A", "NFC-B", "NFC-F", "NFC-V")
    private val ndefLabels = setOf("NDEF technology reported", "Potentially formattable (not verified)", "NDEF not reported")
    data class Observation(val families: List<String>, val ndef: String, val isoDep: Boolean)
    data class Session(val observations: List<Observation> = emptyList())
    data class Difference(val added: List<String>, val removed: List<String>, val ndefChanged: Boolean, val transportChanged: Boolean)

    fun capture(techList: List<String>): Observation {
        val summary = NfcCapabilityAssessment.assess(techList)
        return Observation(summary.families, summary.ndef, summary.transport == "ISO-DEP reported")
    }

    fun compare(before: Observation, after: Observation): Difference =
        Difference(after.families - before.families.toSet(), before.families - after.families.toSet(),
            before.ndef != after.ndef, before.isoDep != after.isoDep)

    fun encode(sessions: List<Session>): String {
        require(sessions.size <= MAX_SESSIONS)
        return JSONObject().put("schema", 1).put("sessions", JSONArray().apply {
            sessions.forEach { session ->
                require(session.observations.size <= MAX_OBSERVATIONS)
                put(JSONArray().apply {
                    session.observations.forEach { obs ->
                        require(obs.families.all { it in families } && obs.ndef in ndefLabels)
                        put(JSONObject().put("families", JSONArray(obs.families))
                            .put("ndef", obs.ndef).put("isoDep", obs.isoDep))
                    }
                })
            }
        }).toString()
    }

    fun decode(raw: String): List<Session> {
        require(raw.length <= 65536)
        val root = JSONObject(raw)
        require(root.getInt("schema") == 1)
        val sessions = root.getJSONArray("sessions")
        require(sessions.length() <= MAX_SESSIONS)
        return (0 until sessions.length()).map { i ->
            val array = sessions.getJSONArray(i)
            require(array.length() <= MAX_OBSERVATIONS)
            Session((0 until array.length()).map { j ->
                val obj = array.getJSONObject(j)
                val list = obj.getJSONArray("families")
                require(list.length() <= families.size)
                val labels = (0 until list.length()).map { list.getString(it) }
                val ndef = obj.getString("ndef")
                require(labels.all { it in families } && labels.distinct().size == labels.size && ndef in ndefLabels)
                Observation(labels, ndef, obj.getBoolean("isoDep"))
            })
        }
    }
}
