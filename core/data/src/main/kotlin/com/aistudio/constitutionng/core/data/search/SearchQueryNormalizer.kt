package com.aistudio.constitutionng.core.data.search

object SearchQueryNormalizer {

  private val stopWords = setOf(
    "the", "a", "an", "of", "to", "in", "for", "and", "or", "is", "are", "was",
    "were", "be", "by", "with", "on", "at", "from", "without", "being", "my",
    "your", "can", "i", "me", "am", "what", "how", "if", "when", "who",
  )

  private val typoAndColloquialMap = mapOf(
    "arest" to "arrest",
    "arested" to "arrested",
    "detaind" to "detained",
    "detain" to "detained",
    "polic" to "police",
    "olopa" to "police",
    "sars" to "police",
    "told" to "informed",
    "why" to "grounds",
    "reason" to "grounds",
    "bail" to "liberty",
    "custody" to "detained",
    "station" to "arrested",
    "tortur" to "torture",
    "beaten" to "torture",
    "slap" to "dignity",
    "brutality" to "torture",
    "phon" to "telephone",
    "phone" to "telephone",
    "serch" to "privacy",
    "search" to "privacy",
    "warrant" to "privacy",
    "cort" to "court",
    "triel" to "hearing",
    "trial" to "hearing",
    "innocnt" to "innocent",
    "propaty" to "property",
    "propty" to "property",
    "land" to "property",
    "trib" to "ethnic",
    "tribe" to "ethnic",
    "discriminat" to "discrimination",
    "spech" to "expression",
    "speech" to "expression",
    "protest" to "assemble",
    "governor" to "governor",
    "presidnt" to "president",
    "constitusion" to "constitution",
    "citizn" to "citizen",
    "stat" to "state",
    "policing" to "police",
  )

  data class NormalizedQuery(
    val raw: String,
    val directSectionCandidate: String?,
    val contentTokens: List<String>,
    val expandedTokens: List<String>,
  )

  fun normalize(rawQuery: String): NormalizedQuery {
    val trimmed = rawQuery.trim()
    val secRegex = Regex("""^(?:sec(?:tion)?\.?\s*|s\.?\s*)(\d+[A-Za-z]?)(?:\(.*\))?$""", RegexOption.IGNORE_CASE)
    val secMatch = secRegex.matchEntire(trimmed)
    val directSection = secMatch?.groupValues?.getOrNull(1)?.uppercase()

    val cleanTokens =
      trimmed
        .lowercase()
        .replace(Regex("""[^a-z0-9\s]"""), " ")
        .split(Regex("""\s+"""))
        .filter { it.isNotBlank() && it !in stopWords }

    val mapped = cleanTokens.map { tok -> typoAndColloquialMap[tok] ?: tok }.distinct()
    val expanded = (cleanTokens + mapped).distinct()

    return NormalizedQuery(
      raw = trimmed,
      directSectionCandidate = directSection,
      contentTokens = cleanTokens,
      expandedTokens = expanded,
    )
  }

  fun toFtsAndQuery(tokens: List<String>): String? {
    val safe = tokens.mapNotNull { sanitizeFtsToken(it) }.distinct().take(6)
    if (safe.isEmpty()) return null
    return safe.joinToString(" AND ") { "${it}*" }
  }

  fun toFtsOrQuery(tokens: List<String>): String? {
    val safe = tokens.mapNotNull { sanitizeFtsToken(it) }.distinct().take(10)
    if (safe.isEmpty()) return null
    return safe.joinToString(" OR ") { "${it}*" }
  }

  private fun sanitizeFtsToken(token: String): String? {
    val clean = token.replace(Regex("""[^a-zA-Z0-9]"""), "")
    return if (clean.length >= 2) clean else null
  }
}
