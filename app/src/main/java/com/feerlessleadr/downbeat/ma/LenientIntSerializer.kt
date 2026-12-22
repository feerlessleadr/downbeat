package com.feerlessleadr.downbeat.ma

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonPrimitive

/**
 * Reads a whole number that the server may send as 92 or as 92.0 (Music Assistant 2.11 sends track durations as
 * floats). Anything with a fraction is truncated. Applied to every Int in Models.kt with @file:UseSerializers.
 */
object LenientIntSerializer : KSerializer<Int> {
    override val descriptor = PrimitiveSerialDescriptor("LenientInt", PrimitiveKind.INT)

    override fun deserialize(decoder: Decoder): Int {
        if (decoder !is JsonDecoder) return decoder.decodeInt()
        val p = decoder.decodeJsonElement() as? JsonPrimitive ?: throw IllegalArgumentException("Expected a number")
        return p.content.toIntOrNull() ?: p.content.toDouble().toInt()
    }

    override fun serialize(encoder: Encoder, value: Int) = encoder.encodeInt(value)
}
