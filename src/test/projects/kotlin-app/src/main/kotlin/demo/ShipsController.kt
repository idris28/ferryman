package demo

import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException

data class Ship(val name: String, val berth: Int)

@RestController
class ShipsController {

    private val ships = mapOf("orca" to Ship("Orca", 4), "tern" to Ship("Tern", 7))

    @GetMapping("/ships")
    fun all(): List<Ship> = ships.values.sortedBy { it.name }

    @GetMapping("/ships/{id}")
    fun one(@PathVariable id: String): Ship =
        ships[id] ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "No ship $id")
}
