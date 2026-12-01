package com.wallpaperstudio.app

import com.wallpaperstudio.app.worker.RotationCandidatePager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException

class RotationCandidatePagerTest {
    @Test
    fun `used first two pages do not exhaust a large provider`() = runBlocking {
        val visited = mutableListOf<Int>()
        val scan = RotationCandidatePager.collect(
            startPage = 0, keyOf = { it: Int -> it.toString() }, eligible = { it >= 24 }
        ) { page ->
            visited += page
            RotationCandidatePager.Page((page * 12 until (page + 1) * 12).toList(), true)
        }
        assertEquals(listOf(0, 1, 2), visited)
        assertEquals((24..35).toList(), scan.items)
        assertEquals(3, scan.nextPage)
    }

    @Test
    fun `bounded empty scan resumes beyond its previous search window`() = runBlocking {
        suspend fun scan(start: Int) = RotationCandidatePager.collect(
            startPage = start, keyOf = { it: Int -> it.toString() }, eligible = { it == 8 },
            maxPages = 6, minCandidates = 1
        ) { page -> RotationCandidatePager.Page(listOf(page), true) }
        val first = scan(0)
        assertTrue(first.items.isEmpty())
        assertEquals(6, first.pagesRead)
        val second = scan(first.nextPage)
        assertEquals(listOf(8), second.items)
        assertEquals(9, second.nextPage)
    }

    @Test
    fun `stale cursor wraps to first page within the same run`() = runBlocking {
        val visited = mutableListOf<Int>()
        val scan = RotationCandidatePager.collect(
            startPage = 99, keyOf = { it: Int -> it.toString() }, eligible = { true }, minCandidates = 1
        ) { page ->
            visited += page
            RotationCandidatePager.Page(if (page == 0) listOf(42) else emptyList(), page == 0)
        }
        assertEquals(listOf(99, 0), visited)
        assertEquals(listOf(42), scan.items)
    }

    @Test
    fun `small exhausted source is visited only once`() = runBlocking {
        val scan = RotationCandidatePager.collect(
            startPage = 0, keyOf = { it: Int -> it.toString() }, eligible = { false }
        ) { RotationCandidatePager.Page(listOf(1), false) }
        assertEquals(1, scan.pagesRead)
        assertTrue(scan.items.isEmpty())
        assertEquals(0, scan.nextPage)
    }

    @Test
    fun `failure retains good candidates and retries failed page`() = runBlocking {
        val scan = RotationCandidatePager.collect(
            startPage = 0, keyOf = { it: Int -> it.toString() }, eligible = { true }
        ) { page ->
            if (page == 1) throw IOException("offline")
            RotationCandidatePager.Page(listOf(7), true)
        }
        assertEquals(listOf(7), scan.items)
        assertEquals(1, scan.nextPage)
        assertEquals("offline", scan.failure?.message)
    }

    @Test
    fun `duplicate provider records and rejected categories are filtered`() = runBlocking {
        val scan = RotationCandidatePager.collect(
            startPage = 0, keyOf = { it: Int -> it.toString() }, eligible = { it != 3 }
        ) { RotationCandidatePager.Page(listOf(1, 1, 2, 3), false) }
        assertEquals(listOf(1, 2), scan.items)
    }

    @Test(expected = CancellationException::class)
    fun `worker cancellation is propagated`() = runBlocking {
        RotationCandidatePager.collect<Int>(0, keyOf = { it.toString() }, eligible = { true }) {
            throw CancellationException("worker stopped")
        }
        Unit
    }
}
