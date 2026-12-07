package com.congdu28.quanlytaichinh

internal data class VietQr(val bankCode: String, val maskedRecipient: String, val amount: Long?, val note: String)

private val hexCrc = Regex("[0-9A-Fa-f]{4}")
private val bankIdentifier = Regex("[0-9]{6}")
private val accountIdentifier = Regex("[A-Za-z0-9-]{1,25}")
private val cardIdentifier = Regex("[0-9]{12,19}")
private val zeroDecimalVnd = Regex("[0-9]{1,12}(?:\\.0{0,2})?")

internal fun parseVietQr(raw: String): VietQr? {
    val text = raw.trim()
    if (text.length !in 12..4096 || !text.startsWith("000201") || text.takeLast(8).take(4) != "6304") return null
    val checksum = text.takeLast(4)
    if (!hexCrc.matches(checksum) || crc16(text.dropLast(4)) != checksum.toInt(16)) return null

    val fields = readFields(text) ?: return null
    if (fields["63"] != checksum || fields["53"] != "704" || fields["58"] != "VN") return null
    val account = fields["38"]?.let(::readFields) ?: return null
    if (account["00"] != "A000000727") return null
    val recipientFormat = when (account["02"]) {
        "QRIBFTTA" -> accountIdentifier
        "QRIBFTTC" -> cardIdentifier
        else -> return null
    }
    val recipient = account["01"]?.let(::readFields) ?: return null
    val bankCode = recipient["00"]?.takeIf(bankIdentifier::matches) ?: return null
    val identifier = recipient["01"]?.takeIf(recipientFormat::matches) ?: return null
    val amount = fields["54"]?.let { rawAmount ->
        if (!zeroDecimalVnd.matches(rawAmount)) return null
        rawAmount.substringBefore('.').toLongOrNull()?.takeIf { it in 1..MAX_AMOUNT } ?: return null
    }
    val note = fields["62"]?.let { additional ->
        val data = readFields(additional) ?: return null
        data["08"]?.trim()?.takeUnless { it == "***" }.orEmpty()
    }.orEmpty()
    val ending = identifier.takeLast(minOf(4, identifier.length - 1))
    return VietQr(bankCode, if (ending.isEmpty()) "••••" else "•••• $ending", amount, note)
}

private fun readFields(input: String): Map<String, String>? {
    val fields = mutableMapOf<String, String>()
    var start = 0
    while (start < input.length) {
        if (input.length - start < 4) return null
        val id = input.substring(start, start + 2)
        val lengthText = input.substring(start + 2, start + 4)
        if (!(id + lengthText).all { it in '0'..'9' }) return null
        val length = lengthText.toInt()
        val valueStart = start + 4
        if (length == 0 || fields.containsKey(id) || input.codePointCount(valueStart, input.length) < length) return null
        val end = input.offsetByCodePoints(valueStart, length)
        fields[id] = input.substring(valueStart, end)
        start = end
    }
    return fields
}

private fun crc16(input: String): Int {
    var crc = 0xFFFF
    for (byte in input.toByteArray(Charsets.UTF_8)) {
        crc = crc xor ((byte.toInt() and 0xFF) shl 8)
        repeat(8) {
            val polynomial = if (crc and 0x8000 != 0) 0x1021 else 0
            crc = ((crc shl 1) xor polynomial) and 0xFFFF
        }
    }
    return crc
}
