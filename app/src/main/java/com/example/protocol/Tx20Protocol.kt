package com.example.protocol

import org.json.JSONObject

object Tx20ProtocolConstants {
    const val SERVICE_TYPE = "_tx20pro._tcp."
    const val SERVICE_NAME_PREFIX = "TX20-PRO-BOX"
    const val DEFAULT_TCP_PORT = 51725
    const val DISCOVERY_UDP_PORT = 51724
    const val DISCOVER_PROBE = "TX20_DISCOVER_V1"
    const val PROTOCOL_VERSION = 1
}

enum class RemoteAction(val code: String) {
    POWER("POWER"),
    HOME("HOME"),
    BACK("BACK"),
    MENU("MENU"),
    UP("UP"),
    DOWN("DOWN"),
    LEFT("LEFT"),
    RIGHT("RIGHT"),
    OK("OK"),
    VOL_UP("VOL_UP"),
    VOL_DOWN("VOL_DOWN"),
    MUTE("MUTE"),
    ENTER("ENTER"),
    BACKSPACE("BACKSPACE");

    companion object {
        fun fromCode(code: String): RemoteAction? = entries.firstOrNull { it.code == code }
    }
}

sealed class Tx20Command {
    data class Hello(
        val clientName: String,
        val token: String? = null
    ) : Tx20Command()

    data class PairPin(
        val pin: String,
        val clientName: String
    ) : Tx20Command()

    data object Ping : Tx20Command()

    data class MouseMove(val dx: Float, val dy: Float) : Tx20Command()
    data object MouseClick : Tx20Command()
    data object MouseDoubleClick : Tx20Command()
    data class MouseScroll(val dx: Float, val dy: Float) : Tx20Command()
    data class KeyAction(val action: RemoteAction) : Tx20Command()
    data class TextInput(val text: String, val append: Boolean = true) : Tx20Command()

    fun toJsonLine(): String {
        val obj = JSONObject()
        when (this) {
            is Hello -> {
                obj.put("type", "HELLO")
                obj.put("version", Tx20ProtocolConstants.PROTOCOL_VERSION)
                obj.put("clientName", clientName)
                if (!token.isNullOrBlank()) obj.put("token", token)
            }
            is PairPin -> {
                obj.put("type", "PAIR_PIN")
                obj.put("pin", pin)
                obj.put("clientName", clientName)
            }
            Ping -> obj.put("type", "PING")
            is MouseMove -> {
                obj.put("type", "MOUSE_MOVE")
                obj.put("dx", dx.toDouble())
                obj.put("dy", dy.toDouble())
            }
            MouseClick -> obj.put("type", "MOUSE_CLICK")
            MouseDoubleClick -> obj.put("type", "MOUSE_DOUBLE_CLICK")
            is MouseScroll -> {
                obj.put("type", "MOUSE_SCROLL")
                obj.put("dx", dx.toDouble())
                obj.put("dy", dy.toDouble())
            }
            is KeyAction -> {
                obj.put("type", "KEY_ACTION")
                obj.put("action", action.code)
            }
            is TextInput -> {
                obj.put("type", "TEXT_INPUT")
                obj.put("text", text)
                obj.put("append", append)
            }
        }
        return obj.toString()
    }

    companion object {
        fun parseIncoming(line: String): Tx20Command? {
            return try {
                val obj = JSONObject(line)
                when (obj.optString("type")) {
                    "HELLO" -> Hello(
                        clientName = obj.optString("clientName", "Smartphone"),
                        token = obj.optString("token").takeIf { it.isNotBlank() }
                    )
                    "PAIR_PIN" -> PairPin(
                        pin = obj.optString("pin", ""),
                        clientName = obj.optString("clientName", "Smartphone")
                    )
                    "PING" -> Ping
                    "MOUSE_MOVE" -> MouseMove(
                        dx = obj.optDouble("dx", 0.0).toFloat(),
                        dy = obj.optDouble("dy", 0.0).toFloat()
                    )
                    "MOUSE_CLICK" -> MouseClick
                    "MOUSE_DOUBLE_CLICK" -> MouseDoubleClick
                    "MOUSE_SCROLL" -> MouseScroll(
                        dx = obj.optDouble("dx", 0.0).toFloat(),
                        dy = obj.optDouble("dy", 0.0).toFloat()
                    )
                    "KEY_ACTION" -> {
                        val action = RemoteAction.fromCode(obj.optString("action", "")) ?: return null
                        KeyAction(action)
                    }
                    "TEXT_INPUT" -> TextInput(
                        text = obj.optString("text", ""),
                        append = obj.optBoolean("append", true)
                    )
                    else -> null
                }
            } catch (_: Exception) {
                null
            }
        }
    }
}

sealed class Tx20ServerMessage {
    data class AuthOk(
        val deviceName: String,
        val token: String,
        val androidSdk: Int,
        val accessibilityEnabled: Boolean
    ) : Tx20ServerMessage()

    data class PairRequired(val deviceName: String) : Tx20ServerMessage()
    data class PairFailed(val reason: String) : Tx20ServerMessage()
    data object Pong : Tx20ServerMessage()
    data class StatusUpdate(
        val accessibilityEnabled: Boolean,
        val message: String? = null
    ) : Tx20ServerMessage()

    data class ActionFeedback(
        val action: String,
        val supported: Boolean,
        val detail: String
    ) : Tx20ServerMessage()

    companion object {
        fun authOkJson(
            deviceName: String,
            token: String,
            androidSdk: Int,
            accessibilityEnabled: Boolean
        ): String = JSONObject().apply {
            put("type", "AUTH_OK")
            put("deviceName", deviceName)
            put("token", token)
            put("androidSdk", androidSdk)
            put("accessibilityEnabled", accessibilityEnabled)
        }.toString()

        fun pairRequiredJson(deviceName: String): String = JSONObject().apply {
            put("type", "PAIR_REQUIRED")
            put("deviceName", deviceName)
        }.toString()

        fun pairFailedJson(reason: String): String = JSONObject().apply {
            put("type", "PAIR_FAILED")
            put("reason", reason)
        }.toString()

        fun pongJson(): String = JSONObject().apply {
            put("type", "PONG")
        }.toString()

        fun statusUpdateJson(accessibilityEnabled: Boolean, message: String? = null): String = JSONObject().apply {
            put("type", "STATUS_UPDATE")
            put("accessibilityEnabled", accessibilityEnabled)
            if (!message.isNullOrBlank()) put("message", message)
        }.toString()

        fun actionFeedbackJson(action: String, supported: Boolean, detail: String): String = JSONObject().apply {
            put("type", "ACTION_FEEDBACK")
            put("action", action)
            put("supported", supported)
            put("detail", detail)
        }.toString()

        fun udpAnnounceJson(
            deviceName: String,
            ip: String,
            port: Int,
            androidSdk: Int,
            accessibilityEnabled: Boolean
        ): String = JSONObject().apply {
            put("type", "TX20_ANNOUNCE")
            put("deviceName", deviceName)
            put("ip", ip)
            put("port", port)
            put("androidSdk", androidSdk)
            put("accessibilityEnabled", accessibilityEnabled)
        }.toString()

        fun parse(line: String): Tx20ServerMessage? {
            return try {
                val obj = JSONObject(line)
                when (obj.optString("type")) {
                    "AUTH_OK" -> AuthOk(
                        deviceName = obj.optString("deviceName", "TX20 Pro"),
                        token = obj.optString("token", ""),
                        androidSdk = obj.optInt("androidSdk", 24),
                        accessibilityEnabled = obj.optBoolean("accessibilityEnabled", false)
                    )
                    "PAIR_REQUIRED" -> PairRequired(
                        deviceName = obj.optString("deviceName", "TX20 Pro")
                    )
                    "PAIR_FAILED" -> PairFailed(
                        reason = obj.optString("reason", "Invalid PIN")
                    )
                    "PONG" -> Pong
                    "STATUS_UPDATE" -> StatusUpdate(
                        accessibilityEnabled = obj.optBoolean("accessibilityEnabled", false),
                        message = obj.optString("message").takeIf { it.isNotBlank() }
                    )
                    "ACTION_FEEDBACK" -> ActionFeedback(
                        action = obj.optString("action", ""),
                        supported = obj.optBoolean("supported", true),
                        detail = obj.optString("detail", "")
                    )
                    else -> null
                }
            } catch (_: Exception) {
                null
            }
        }
    }
}

data class DiscoveredTvBox(
    val id: String,
    val name: String,
    val host: String,
    val port: Int = Tx20ProtocolConstants.DEFAULT_TCP_PORT,
    val androidSdk: Int? = null,
    val accessibilityEnabled: Boolean? = null,
    val source: String = "Wi-Fi"
)
