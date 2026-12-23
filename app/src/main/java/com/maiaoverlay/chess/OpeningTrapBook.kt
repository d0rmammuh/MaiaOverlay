package com.maiaoverlay.chess

data class OpeningTrapAlert(
    val name: String,
    val isDefense: Boolean,
    val avoidMoveUci: String? = null,
    val counterMoveUci: String? = null,
    val hint: String
)

/**
 * Offline Opening Chess Trap Detector & Counter-Guide (v17.4).
 * Matches board piece-placement + side-to-move so transpositions trigger reliably,
 * and auto-hides after the opening phase (first 12 full moves / 24 plies).
 */
object OpeningTrapBook {
    private val traps: Map<String, OpeningTrapAlert> = mapOf(
        "r1bqkbnr/pppp1ppp/2n5/4p2Q/2B1P3/8/PPPP1PPP/RNB1K1NR b" to OpeningTrapAlert("Scholar's Mate Threat", true, "g8f6", "g7g6", "Qxf7# threatened! Play g6 to block"),
        "r1bqkbnr/pppp1ppp/2n5/4p2Q/2B1P3/8/PPPP1PPP/RNB1K1NR b" to OpeningTrapAlert("Scholar's Mate Threat", true, "g8f6", "g7g6", "Qxf7# threatened! Play g6 to kick Queen"),
        "rnbqkbnr/pppp1ppp/8/4p2Q/4P3/8/PPPP1PPP/RNB1KBNR b" to OpeningTrapAlert("Wayward Queen Attack", true, "g7g6", "b8c6", "Protect e5 first with Nc6 (g6 blunders Qxe5+)"),
        "r1bqkb1r/pppp1ppp/2n2n2/4p1N1/2B1P3/8/PPPP1PPP/RNBQK2R b" to OpeningTrapAlert("Fried Liver Attack", true, "f6e4", "d7d5", "Block the Bishop diagonal with d5!"),
        "r1bqkb1r/ppp2ppp/2n5/3np1N1/2B5/8/PPPP1PPP/RNBQK2R w" to OpeningTrapAlert("Fried Liver Sacrifice Ready", false, null, "g5f7", "Nxf7! Classic Fried Liver King hunt"),
        "r1bqk2r/pppp1ppp/2n2n2/2b1p1N1/2B1P3/8/PPPP1PPP/RNBQK2R w" to OpeningTrapAlert("Traxler Counterattack", true, "g5f7", "c4f7", "Caution: Bxf7+ is safer than Nxf7 (Bxf2+!)"),
        "r1bqkb1r/ppp2ppp/2p2n2/8/4P3/8/PPPP1PPP/RNBQKB1R w" to OpeningTrapAlert("Stafford Gambit Trap", true, "e4e5", "d2d3", "Defend e4 solidly with d3; watch for Bc5/Ng4"),
        "r1bqk2r/ppp2ppp/2p2n2/2b3B1/4P3/3P4/PPP2PPP/RN1QKB1R b" to OpeningTrapAlert("Stafford Queen Trap", false, null, "f6e4", "Nxe4!! If Bxd8 then Bxf2+ & Bg4#"),
        "r1b1kbnr/pppp1ppp/2n5/4P3/1q3B2/5N2/PPP1PPPP/RN1QKB1R w" to OpeningTrapAlert("Englund Gambit Fork", true, "b1c3", "f4d2", "Play Bd2! Avoid Nc3 (loses b2 & traps Rook)"),
        "r1b1kbnr/ppppqppp/2n5/4P3/8/5N2/PPP1PPPP/RNBQKB1R w" to OpeningTrapAlert("Englund Gambit Trap", true, "d1d5", "c1f4", "Develop Bf4; watch out for Qb4+ fork"),
        "r1bqkbnr/pppp1ppp/8/4p3/2BnP3/5N2/PPPP1PPP/RNBQK2R w" to OpeningTrapAlert("Blackburne Shilling Trap", true, "f3e5", "f3d4", "Avoid Nxe5 (Qg5! wins); play Nxd4 instead"),
        "rn1qkbnr/ppp2p1p/3p2p1/4p3/2B1P1b1/2N2N2/PPPP1PPP/R1BQK2R w" to OpeningTrapAlert("Legal's Mate Trap Ready", false, null, "f3e5", "Nxe5! If Bxd1 then Bxf7+ Ke7 Nd5#"),
        "rnbqkbnr/pppp2pp/5p2/4p3/4P3/5N2/PPPP1PPP/RNBQKB1R w" to OpeningTrapAlert("Damiano Defense Trap", false, null, "f3e5", "Nxe5! fxe5 Qh5+ wins material or mates"),
        "rnbqkb1r/pppp1ppp/5n2/4p3/4PP2/2N5/PPPP2PP/R1BQKBNR b" to OpeningTrapAlert("Vienna Gambit Trap", true, "e5f4", "d7d5", "Counter in center with d5! exf4 allows e5"),
        "r1bqkbnr/2p2ppp/p2p4/1p6/3QP3/1B6/PPP2PPP/RNB1K2R b" to OpeningTrapAlert("Noah's Ark Trap", false, null, "c7c5", "c5 followed by c4 traps White's Bishop!"),
        "r1bqkb1r/pppp1pp1/2n5/1B2p2p/4P1n1/5N1P/PPPP1PP1/RNBQ1RK1 w" to OpeningTrapAlert("Fishing Pole Trap", true, "h3g4", "d2d4", "Do NOT take hxg4! Opening h-file leads to mate"),
        "r1bqkb1r/pppn1ppp/5n2/3N2B1/3P4/8/PP2PPPP/R2QKBNR b" to OpeningTrapAlert("Elephant Trap Ready", false, null, "f6d5", "Nxd5! Bxd8 Bb4+ wins back the Queen + piece"),
        "r1b1k2r/ppppqppp/2n5/4P3/1bP2Bn1/5N2/PP1NPPPP/R2QKB1R w" to OpeningTrapAlert("Budapest Smothered Mate", true, "a2a3", "e2e3", "Watch out for Nd3# smothered mate if a3"),
        "r1bqkbnr/pp1npppp/2p5/8/3PN3/8/PPP1QPPP/R1B1KBNR b" to OpeningTrapAlert("Caro-Kann Smothered Mate", true, "g8f6", "e7e6", "Avoid Ngf6! Nd6# is an instant smothered mate"),
        "r1b1kb1r/ppqp1ppp/2n1p3/8/2B1P1n1/2N2N2/PP2QPPP/R1B2RK1 w" to OpeningTrapAlert("Siberian Trap Threat", true, "h2h3", "f1d1", "Avoid h3! Nd4! wins the Queen or mates on h2"),
        "rnbqkb1r/ppp1ppp1/5n1p/6N1/8/3B4/PPP2PPP/RNBQK2R w" to OpeningTrapAlert("Tennison Gambit Trap", false, null, "g5f7", "Nxf7! Kxf7 Bg6+ wins Black's Queen on d8"),
        "rnbqkb1r/pppp1ppp/8/4N3/4n3/8/PPPP1PPP/RNBQKB1R w" to OpeningTrapAlert("Petrov Queen Trap", false, null, "d1e2", "Qe2! If Nf6 then Nc6+ wins the Queen"),
        "r1bqk2r/pppp1ppp/2n2n2/8/1bBPP3/5N2/PP3PPP/RNBQK2R w" to OpeningTrapAlert("Italian Center Fork Check", true, "b1c3", "c1d2", "Play Bd2 to avoid Nxe4 center fork trick"),
        "rnbqk1nr/ppp2ppp/8/4P3/1bP5/4p3/PP1B1PPP/RN1QKBNR w" to OpeningTrapAlert("Lasker Trap Threat", true, "d2b4", "f2e3", "Avoid Bxb4 (exf2+ Ke2 fxg1=N+ wins!)"),
        "rn2kb1r/ppp1pppp/5n2/8/1q4b1/2N1BQ2/PPP3PP/2KR1BNR w" to OpeningTrapAlert("Halosar Trap Ready", false, null, "c3b5", "Nb5! Threatens Nxc7# — if Bxf3 then Nxc7#"),
        "r1bqkb1r/pppp1ppp/2n2n2/4p3/2B1P3/2N2N2/PPPP1PPP/R1BQK2R b" to OpeningTrapAlert("Center Fork Trick Ready", false, null, "f6e4", "Nxe4! Nxe4 d5 forks Bishop & Knight"),
    )

    fun detect(board: ChessBoard, moveCountPlies: Int): OpeningTrapAlert? {
        // Auto-hide Trap Radar after opening phase (12 full moves = 24 plies)
        if (moveCountPlies > 24) return null
        val parts = board.toFen().split(' ')
        if (parts.size < 2) return null
        val key = "${parts[0]} ${parts[1]}"
        return traps[key]
    }
}
