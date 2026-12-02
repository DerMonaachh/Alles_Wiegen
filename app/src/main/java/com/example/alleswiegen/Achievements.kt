package com.example.alleswiegen

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.ui.graphics.vector.ImageVector
import java.util.Calendar

data class AchievementDefinition(
    val id: String,
    val title: String,
    val description: String,
    val icon: ImageVector = Icons.Default.EmojiEvents,
    val imageResId: Int? = null,
    val bronzeReq: Int,
    val silverReq: Int,
    val goldReq: Int,
    val isUnlockedInGame: (player: Player, allPlayers: List<Player>) -> Boolean
)

object Achievements {
    val ALL = listOf(
        AchievementDefinition(
            id = "baker_double",
            title = "Bäcker",
            description = "Schaffe 2 oder mehr Bagels in einem einzigen Spiel.",
            imageResId = R.drawable.backer,
            bronzeReq = 1,
            silverReq = 2,
            goldReq = 4,
            isUnlockedInGame = { player, _ -> player.getBagelCount() >= 2 }
        ),
        AchievementDefinition(
            id = "early_bird",
            title = "Der Frühe Vogel",
            description = "Gewinne ein Spiel zwischen 6.00 Uhr und 12.00 Uhr.",
            imageResId = R.drawable.bird,
            bronzeReq = 1,
            silverReq = 5,
            goldReq = 10,
            isUnlockedInGame = { player, allPlayers ->
                val minError = allPlayers.minOfOrNull { it.totalError }
                val isWinner = minError != null && player.totalError == minError
                val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                isWinner && hour in 6..11
            }
        ),
        AchievementDefinition(
            id = "constant",
            title = "Ungut Konstant",
            description = "Habe in einem Spiel immer einen absoluten Fehler zwischen 20g und 30g.",
            imageResId = R.drawable.schanken,
            bronzeReq = 1,
            silverReq = 5,
            goldReq = 10,
            isUnlockedInGame = { player, _ ->
                val regularSips = player.sipsErrors.filter { !it.exxer }
                regularSips.isNotEmpty() && regularSips.all { it.amount in 20..30 }
            }
        ),
        AchievementDefinition(
            id = "nice",
            title = "NICE!",
            description = "Habe am Ende des Spiels genau einen Fehler von 69g.",
            imageResId = R.drawable.nice,
            bronzeReq = 1,
            silverReq = 5,
            goldReq = 10,
            isUnlockedInGame = { player, _ -> player.totalError == 69 }
        ),
        AchievementDefinition(
            id = "king",
            title = "König des Wiegens",
            description = "Beende das Spiel mit einem durchschnittlichen Fehler von unter 6g.",
            imageResId = R.drawable.king,
            bronzeReq = 1,
            silverReq = 4,
            goldReq = 8,
            isUnlockedInGame = { player, _ -> player.sipsErrors.isNotEmpty() && player.averageError() < 6.0 }
        ),
        AchievementDefinition(
            id = "wedding",
            title = "Hochzeit",
            description = "Habe am Ende des Spiels genau den gleichen Fehler wie ein anderer Spieler.",
            imageResId = R.drawable.ehe,
            bronzeReq = 1,
            silverReq = 5,
            goldReq = 10,
            isUnlockedInGame = { player, allPlayers ->
                allPlayers.any { other -> other.name != player.name && other.totalError == player.totalError }
            }
        ),
        AchievementDefinition(
            id = "hole",
            title = "Bagel-Loch",
            description = "Sei das Ziel der Bagel-Strafe.",
            imageResId = R.drawable.loch,
            bronzeReq = 1,
            silverReq = 8,
            goldReq = 16,
            isUnlockedInGame = { player, _ -> player.sipsErrors.any { it.exxer } }
        ),
        AchievementDefinition(
            id = "godlike",
            title = "Gott des Wiegens",
            description = "Gewinne ein Spiel, in dem du zu jeder Zeit geführt hast.",
            imageResId = R.drawable.gott,
            bronzeReq = 1,
            silverReq = 3,
            goldReq = 6,
            isUnlockedInGame = { player, allPlayers ->
                val minError = allPlayers.minOfOrNull { it.totalError }
                val isWinner = minError != null && player.totalError == minError
                if (!isWinner || player.sipsErrors.isEmpty()) return@AchievementDefinition false
                val minRounds = allPlayers.minOfOrNull { it.sipsErrors.size } ?: 0
                if (minRounds == 0) return@AchievementDefinition false

                (0 until minRounds).all { roundIdx ->
                    val playerCumError = player.sipsErrors.take(roundIdx + 1).sumOf { it.amount }
                    allPlayers.all { other ->
                        val otherCumError = other.sipsErrors.take(roundIdx + 1).sumOf { it.amount }
                        playerCumError <= otherCumError
                    }
                }
            }
        ),
        AchievementDefinition(
            id = "foto",
            title = "Foto-Finish",
            description = "Gewinne ein Spiel mit maximal 2g Vorsprung.",
            imageResId = R.drawable.foto,
            bronzeReq = 1,
            silverReq = 5,
            goldReq = 10,
            isUnlockedInGame = { player, allPlayers ->
                val minError = allPlayers.minOfOrNull { it.totalError }
                val isWinner = minError != null && player.totalError == minError
                if (!isWinner || allPlayers.size < 2) return@AchievementDefinition false
                val sorted = allPlayers.sortedBy { it.totalError }
                val secondPlaceError = sorted.firstOrNull { it.name != player.name }?.totalError ?: sorted[1].totalError
                (secondPlaceError - player.totalError) in 0..2
            }
        ),
        AchievementDefinition(
            id = "kingkiller",
            title = "Thronräuber",
            description = "Triff den Erstplatzierten mit einem 'Blauen Hopfen', sodass er durch den direkten Fehler seinen Platz verliert.",
            imageResId = R.drawable.killer,
            bronzeReq = 1,
            silverReq = 5,
            goldReq = 10,
            isUnlockedInGame = { player, _ -> player.kingKilled }
        ),
        AchievementDefinition(
            id = "comeback",
            title = "Comeback",
            description = "Sei nach der ersten Runde Letzter, aber gewinne das Spiel.",
            imageResId = R.drawable.comeback,
            bronzeReq = 1,
            silverReq = 6,
            goldReq = 12,
            isUnlockedInGame = { player, allPlayers ->
                val minError = allPlayers.minOfOrNull { it.totalError }
                val isWinner = minError != null && player.totalError == minError
                if (!isWinner || allPlayers.size < 2) return@AchievementDefinition false
                val round1Errors = allPlayers.mapNotNull { p ->
                    p.sipsErrors.firstOrNull()?.let { p.name to it.amount }
                }
                if (round1Errors.size < allPlayers.size) return@AchievementDefinition false
                val maxRound1Error = round1Errors.maxOfOrNull { it.second } ?: return@AchievementDefinition false
                val playerRound1Error = round1Errors.find { it.first == player.name }?.second
                playerRound1Error == maxRound1Error
            }
        ),
        AchievementDefinition(
            id = "toomany",
            title = "Items für alle",
            description = "Setze in einem Spiel über 5 Items ein.",
            imageResId = R.drawable.items,
            bronzeReq = 1,
            silverReq = 5,
            goldReq = 10,
            isUnlockedInGame = { player, _ -> player.itemsUsedCount > 5 }
        ),
        AchievementDefinition(
            id = "gemeinheit",
            title = "Nachtreten",
            description = "Verteile die Bagel-Strafe an den aktuell Letzten.",
            imageResId = R.drawable.treter,
            bronzeReq = 1,
            silverReq = 2,
            goldReq = 3,
            isUnlockedInGame = { player, _ -> player.gaveBagelToLast }
        ),
        AchievementDefinition(
            id = "close",
            title = "Knappe Sache",
            description = "Sei Teil eines Spiels, in dem alle Spieler innerhalb von 20g Gesamtfehler liegen (mindestens 4 Spieler).",
            imageResId = R.drawable.knapp,
            bronzeReq = 1,
            silverReq = 4,
            goldReq = 8,
            isUnlockedInGame = { _, allPlayers ->
                if (allPlayers.size < 4) false
                else {
                    val maxErr = allPlayers.maxOf { it.totalError }
                    val minErr = allPlayers.minOf { it.totalError }
                    (maxErr - minErr) <= 20
                }
            }
        ),
        AchievementDefinition(
            id = "invincible",
            title = "Unverwundbar",
            description = "Gewinne ein Spiel, in dem du von mindestens 3 roten und/oder blauen Hopfen getroffen wurdest.",
            imageResId = R.drawable.unbesiegbar,
            bronzeReq = 1,
            silverReq = 4,
            goldReq = 8,
            isUnlockedInGame = { player, allPlayers ->
                val minError = allPlayers.minOfOrNull { it.totalError }
                val isWinner = minError != null && player.totalError == minError
                isWinner && player.redBlueHopfenHitCount >= 3
            }
        ),
        AchievementDefinition(
            id = "fullhouse",
            title = "Volle Hütte",
            description = "Sei in der besseren Hälfte bei einem Spiel mit mehr als 6 Spielern.",
            imageResId = R.drawable.hutte,
            bronzeReq = 1,
            silverReq = 4,
            goldReq = 8,
            isUnlockedInGame = { player, allPlayers ->
                if (allPlayers.size <= 6) false
                else {
                    val sorted = allPlayers.sortedBy { it.totalError }
                    val rank = sorted.indexOfFirst { it.name == player.name } + 1
                    rank <= (allPlayers.size / 2)
                }
            }
        ),
    )
}
