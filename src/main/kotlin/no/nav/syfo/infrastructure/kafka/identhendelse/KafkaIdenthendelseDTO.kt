package no.nav.syfo.infrastructure.kafka.identhendelse

import no.nav.syfo.domain.Personident
import org.apache.avro.generic.GenericRecord

// Basert på https://github.com/navikt/pdl/blob/master/libs/contract-pdl-avro/src/main/avro/no/nav/person/pdl/aktor/AktorV2.avdl

data class KafkaIdenthendelseDTO(
    val identifikatorer: List<Identifikator>,
)

data class Identifikator(
    val idnummer: String,
    val type: IdentType,
    val gjeldende: Boolean,
)

enum class IdentType {
    FOLKEREGISTERIDENT,
    AKTORID,
    NPID,
}

fun KafkaIdenthendelseDTO.getFolkeregisterIdenter(): Pair<Personident?, List<Personident>> {
    val (aktive, inaktive) = identifikatorer.filter { it.type == IdentType.FOLKEREGISTERIDENT }.partition { it.gjeldende }
    val aktivIdent = aktive.firstOrNull()?.let { Personident(it.idnummer) }

    return Pair(aktivIdent, inaktive.map { Personident(it.idnummer) })
}

fun GenericRecord.toKafkaIdenthendelseDTO(): KafkaIdenthendelseDTO {
    val identifikatorer = requireNotNull(get("identifikatorer") as? List<*>).map { record ->
        require(record is GenericRecord) { "Har mottatt ugyldig ident" }
        Identifikator(
            idnummer = record.get("idnummer").toString(),
            gjeldende = record.get("gjeldende").toString().toBoolean(),
            type = when (record.get("type").toString()) {
                "FOLKEREGISTERIDENT" -> IdentType.FOLKEREGISTERIDENT
                "AKTORID" -> IdentType.AKTORID
                "NPID" -> IdentType.NPID
                else -> throw IllegalStateException("Har mottatt ident med ukjent type")
            }
        )
    }
    return KafkaIdenthendelseDTO(identifikatorer)
}
