package com.example.myapplication

import com.example.myapplication.together.Notice
import com.example.myapplication.together.mergeInbox
import org.junit.Assert.assertEquals
import org.junit.Test

class InboxTest {
    private fun row(id: Int) = Notice(id.toString().padStart(3, '0'), "test", "", null, 100L)

    @Test fun newMessagePreservesLoadedArchiveWithEqualTimes() {
        val old = (100 downTo 1).map(::row)
        val head = (101 downTo 52).map(::row)
        assertEquals(listOf(row(101)) + old, mergeInbox(head, old))
    }

    @Test fun deletedHeadIsNotRestored() {
        val old = (100 downTo 1).map(::row)
        assertEquals(old.drop(1), mergeInbox(old.drop(1).take(50), old))
    }
}
