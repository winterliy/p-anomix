package winterliy.panomix

import java.util.UUID
import org.bukkit.Location
import org.bukkit.command.Command
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import org.bukkit.plugin.java.JavaPlugin

import org.bukkit.entity.TextDisplay
import org.bukkit.event.*
import org.bukkit.event.player.PlayerItemHeldEvent
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.event.ClickEvent

private data class Note(val lane: Int, val due: Long, val view: TextDisplay, val hits: MutableSet<UUID> = mutableSetOf())
private class Ground(var name: String, var origin: Location) {
    val notes = mutableListOf<Note>()
    val players = mutableSetOf<UUID>()
    var pianist: UUID? = null
}

class Panomix : JavaPlugin(), Listener {
    private val grounds = mutableMapOf<Int, Ground>()
    private var nativeMode = false

    private fun resolve(id: String): UUID? =
        runCatching { UUID.fromString(id) }.getOrNull() ?: server.getPlayerExact(id)?.uniqueId

    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        if (args.size == 2 && args[0] == "youtube" && nativeMode) return video(sender, args[1])
        if (args.size < 2) return false
        if (args[0] == "native" && args.size == 2) {
            nativeMode = when (args[1]) {
                "on" -> true
                "off" -> false
                else -> return false
            }
            persist()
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
        persist()
        redraw()
        center()
        return sender.report("장소 #$index 설정 적용 (재시작 시 초기화)")
    }

    private var tick = 0L
    private val markers = mutableListOf<TextDisplay>()
    private val lanes = listOf(0, 1, 2, 3, 5, 6, 7, 8)

    private fun persist() {
        config.set("native", nativeMode)
        grounds.forEach { (id, g) ->
            config.set("$id.name", g.name)
            config.set("$id.origin", g.origin)
            config.set("$id.players", g.players.map(UUID::toString))
            config.set("$id.pianist", g.pianist?.toString())
        }
        saveConfig()
    }

    private fun center() {
        server.onlinePlayers.filter { p ->
            grounds.values.any { p.uniqueId in it.players || nativeMode && it.pianist == p.uniqueId }
        }.forEach { it.inventory.heldItemSlot = 4 }
    }

    override fun onEnable() {
        nativeMode = config.getBoolean("native")
        config.getKeys(false).mapNotNull(String::toIntOrNull).forEach { id ->
            val g = Ground(config.getString("$id.name") ?: "$id", config.getLocation("$id.origin") ?: return@forEach)
            g.players.addAll(config.getStringList("$id.players").map(UUID::fromString))
            g.pianist = config.getString("$id.pianist")?.let(UUID::fromString)
            grounds[id] = g
        }
        redraw()
        server.pluginManager.registerEvents(this, this)
        server.messenger.registerIncomingPluginChannel(this, "navier:note") { _, p, data ->
            if (!nativeMode && server.pluginManager.isPluginEnabled("Navier") &&
                data.size == 2 && data[0] >= 0 && data[1] > 0) {
                grounds.values.filter { it.pianist == p.uniqueId }.forEach { drop(it, data[0] % 8) }
            }
        }
        server.scheduler.runTaskTimer(this, Runnable {
            tick++
            if (tick % 10 == 1L) center()
            grounds.values.forEach { g ->
                g.notes.removeIf { note ->
                    val left = note.due - tick
                    if (left < -4) {
                        note.view.remove()
                        (g.players - note.hits).forEach { server.getPlayer(it)?.sendActionBar(Component.text("MISS")) }
                        true
                    } else {
                        note.view.teleport(position(g, note.lane, left))
                        false
                    }
                }
            }
        }, 1L, 1L)
    }

    private fun position(g: Ground, lane: Int, left: Long) =
        g.origin.clone().add(lane - 3.5, 0.6 + left * 0.15, 0.0)

    private fun drop(g: Ground, lane: Int) {
        if (g.notes.size >= 96 || g.notes.any { it.due == tick + 40 && it.lane == lane }) return
        val view = g.origin.world.spawn(position(g, lane, 40), TextDisplay::class.java) {
            it.isPersistent = false
            it.billboard = org.bukkit.entity.Display.Billboard.CENTER
            it.text(Component.text("◆ ${lanes[lane] + 1} ◆"))
        }
        g.notes.add(Note(lane, tick + 40, view))
    }

    @EventHandler(ignoreCancelled = true)
    fun held(e: PlayerItemHeldEvent) {
        val lane = lanes.indexOf(e.newSlot)
        if (lane < 0) return
        val id = e.player.uniqueId
        grounds.values.forEach { g ->
            if (nativeMode && g.pianist == id) {
                e.isCancelled = true
                drop(g, lane)
            }
            if (id in g.players) {
                e.isCancelled = true
                val n = g.notes.filter { it.lane == lane && id !in it.hits }.minByOrNull { kotlin.math.abs(it.due - tick) }
                val error = n?.let { kotlin.math.abs(it.due - tick) } ?: 99L
                if (error <= 4) n?.hits?.add(id)
                e.player.sendActionBar(Component.text(if (error <= 1) "PERFECT" else if (error <= 4) "GOOD" else "MISS"))
            }
        }
    }

    private fun redraw() {
        markers.forEach { it.remove() }
        markers.clear()
        grounds.values.filter { it.players.isNotEmpty() }.forEach { g ->
            lanes.forEachIndexed { i, slot ->
                markers.add(g.origin.world.spawn(position(g, i, 0), TextDisplay::class.java) {
                    it.isPersistent = false
                    it.billboard = org.bukkit.entity.Display.Billboard.CENTER
                    it.text(Component.text("━ ${slot + 1} ━", net.kyori.adventure.text.format.NamedTextColor.AQUA))
                })
            }
        }
    }

    override fun onDisable() {
        markers.forEach { it.remove() }
        grounds.values.forEach { g -> g.notes.forEach { it.view.remove() } }
    }

    private fun video(sender: CommandSender, url: String): Boolean {
        val uri = runCatching { java.net.URI(url) }.getOrNull() ?: return false
        if (uri.scheme != "https" || uri.host !in setOf("youtube.com", "www.youtube.com", "youtu.be")) return false
        val link = Component.text("▶ YouTube에서 열기").clickEvent(ClickEvent.openUrl(url))
        grounds.values.flatMap { it.players + listOfNotNull(it.pianist) }.distinct().forEach { server.getPlayer(it)?.sendMessage(link) }
        return sender.report("참가자에게 링크를 보냈습니다.")
    }

    private fun CommandSender.report(message: String): Boolean {
        sendMessage(message)
        return true
    }
}
