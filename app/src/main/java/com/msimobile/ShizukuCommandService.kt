
package com.msimobile

class ShizukuCommandService : IShizukuCommand.Stub() {

    override fun getDisplayInfo(): String {
        return try {
            val process = Runtime.getRuntime().exec(
                arrayOf("sh", "-c", "wm size; wm density")
            )

            val output = process.inputStream
                .bufferedReader()
                .use { it.readText() }

            val error = process.errorStream
                .bufferedReader()
                .use { it.readText() }

            val result = process.waitFor()

            if (result == 0) {
                output.trim()
            } else {
                "Erro: $error"
            }

        } catch (e: Exception) {
            "Falha: ${e.message}"
        }
    }
}
