package com.mavka.magicstudiesapp.data.repository.music

enum class LicenseCode {
    BY,
    BY_SA,
    BY_NC,
    BY_ND,
    BY_NC_SA,
    BY_NC_ND,
    CC0,
    PDM,
    UNKNOWN
}

data class License(
    val code: LicenseCode,
    val version: String,
    val label: String
)

val AllowedLicenses: Set<LicenseCode> = setOf(
    LicenseCode.BY,
    LicenseCode.BY_SA,
    LicenseCode.CC0,
    LicenseCode.PDM
)

fun parseLicense(url: String): License {
    val cleanUrl = url.trim().lowercase()

    if (cleanUrl.contains("creativecommons.org/publicdomain/zero/1.0")) {
        return License(
            code = LicenseCode.CC0,
            version = "1.0",
            label = "CC0 1.0"
        )
    }

    if (cleanUrl.contains("creativecommons.org/publicdomain/mark") || cleanUrl.contains("pdm")) {
        return License(
            code = LicenseCode.PDM,
            version = "1.0",
            label = "Public Domain"
        )
    }

    val ccRegex = Regex("creativecommons.org/licenses/([a-z-]+)/([0-9.]+)")
    val match = ccRegex.find(cleanUrl)

    if (match != null) {
        val rawCode = match.groupValues[1]
        val version = match.groupValues[2]

        val code = when (rawCode) {
            "by" -> LicenseCode.BY
            "by-sa" -> LicenseCode.BY_SA
            "by-nc" -> LicenseCode.BY_NC
            "by-nd" -> LicenseCode.BY_ND
            "by-nc-sa" -> LicenseCode.BY_NC_SA
            "by-nc-nd" -> LicenseCode.BY_NC_ND
            else -> LicenseCode.UNKNOWN
        }

        if (code != LicenseCode.UNKNOWN) {
            val formattedCode = rawCode.uppercase().replace("-", " ")
            val label = "CC $formattedCode $version"
            return License(code = code, version = version, label = label)
        }
    }

    return License(
        code = LicenseCode.UNKNOWN,
        version = "",
        label = "Unknown License"
    )
}

fun buildAttributionText(title: String, artistName: String, licenseLabel: String, licenseUrl: String): String {
    return "\"$title\" by $artistName, $licenseLabel ($licenseUrl)"
}
