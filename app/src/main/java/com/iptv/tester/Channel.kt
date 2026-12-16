package com.iptv.tester

data class Channel(
    val id: Int,
    val name: String,
    val group: String = "",
    val url: String,
    var status: Status = Status.NONE
) {
    enum class Status {
        NONE,   // not checked
        WAIT,   // checking
        OK,     // working
        FAIL    // not working
    }
}
