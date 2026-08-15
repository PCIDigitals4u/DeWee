package com.pci.dewee_bihar.utill

// Verhoeff checksum algorithm — used by UIDAI to validate Aadhaar numbers.
// ---------------------------------------------------------------------------
// Verhoeff algorithm — used by UIDAI to generate the last check-digit of
// every Aadhaar number. This lets us validate a 12-digit Aadhaar locally
// without hitting any server.
// ---------------------------------------------------------------------------
  object VerhoeffAlgorithm {
    private val d = arrayOf(
        intArrayOf(0,1,2,3,4,5,6,7,8,9),
        intArrayOf(1,2,3,4,0,6,7,8,9,5),
        intArrayOf(2,3,4,0,1,7,8,9,5,6),
        intArrayOf(3,4,0,1,2,8,9,5,6,7),
        intArrayOf(4,0,1,2,3,9,5,6,7,8),
        intArrayOf(5,9,8,7,6,0,4,3,2,1),
        intArrayOf(6,5,9,8,7,1,0,4,3,2),
        intArrayOf(7,6,5,9,8,2,1,0,4,3),
        intArrayOf(8,7,6,5,9,3,2,1,0,4),
        intArrayOf(9,8,7,6,5,4,3,2,1,0)
    )

    private val p = arrayOf(
        intArrayOf(0,1,2,3,4,5,6,7,8,9),
        intArrayOf(1,5,7,6,2,8,3,0,9,4),
        intArrayOf(5,8,0,3,7,9,6,1,4,2),
        intArrayOf(8,9,1,6,0,4,3,5,2,7),
        intArrayOf(9,4,5,3,1,2,6,8,7,0),
        intArrayOf(4,2,8,6,5,7,3,9,0,1),
        intArrayOf(2,7,9,3,8,0,6,4,1,5),
        intArrayOf(7,0,4,6,9,1,3,2,5,8)
    )

    /** true only if [number] is exactly 12 digits AND passes the Verhoeff checksum. */
    fun isValid(number: String): Boolean {
        if (number.length != 12 || !number.all { it.isDigit() }) return false
        var c = 0
        number.reversed().forEachIndexed { i, ch ->
            val digit = ch - '0'
            c = d[c][p[i % 8][digit]]
        }
        return c == 0
    }
}