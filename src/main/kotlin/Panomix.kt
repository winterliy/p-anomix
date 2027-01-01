package winterliy.panomix

import java.util.UUID
import org.bukkit.Location
import org.bukkit.command.Command
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import org.bukkit.plugin.java.JavaPlugin

private class Ground(var name: String, var origin: Location) {
    val players = mutableSetOf<UUID>()
    var pianist: UUID? = null
}

class Panomix : JavaPlugin() {
    private val grounds = mutableMapOf<Int, Ground>()
    private var nativeMode = false

    private fun resolve(id: String): UUID? =
        runCatching { UUID.fromString(id) }.getOrNull() ?: server.getPlayerExact(id)?.uniqueId

    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        if (args.size < 2) return false
        if (args[0] == "native" && args.size == 2) {
            nativeMode = when (args[1]) {
                "on" -> true
                "off" -> false
                else -> return false
            }
            sender.sendMessage("네이티브 모드 설정: ${args[1]}")
            return true
        }
        val index = args[1].toIntOrNull()?.takeIf { it >= 0 } ?: return false
        if (args[0] == "ground" && args.size >= 3 && sender is Player) {
            val name = args.drop(2).joinToString(" ")
            val ground = grounds.getOrPut(index) { Ground(name, sender.location) }
            ground.name = name
            ground.origin = sender.location
        } else {
            val ground = grounds[index] ?: return sender.report("장소를 먼저 설정하세요.")
            when (args[0]) {
                "player" -> {
                    if (args.size != 4) return false
                    val id = resolve(args[3]) ?: return sender.report("온라인 이름 또는 UUID를 입력하세요.")
                    when (args[2]) {
                        "add" -> ground.players.add(id)
                        "delete" -> ground.players.remove(id)
                        else -> return false
                    }
                }
                "pianist" -> ground.pianist = when (args.size) {
                    2 -> null
                    3 -> resolve(args[2]) ?: return sender.report("온라인 이름 또는 UUID를 입력하세요.")
                    else -> return false
                }
                else -> return false
            }
        }
        return sender.report("장소 #$index 설정 적용 (재시작 시 초기화)")
    }

    private fun CommandSender.report(message: String): Boolean {
        sendMessage(message)
        return true
    }
}
