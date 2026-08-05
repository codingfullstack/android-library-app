package com.example.libraryapp

import com.example.libraryapp.data.pagination.PagedResult
import com.example.libraryapp.data.pagination.PaginationController
import com.example.libraryapp.data.remote.SessionExpiredException
import com.example.libraryapp.data.remote.dto.PaginationMetaDto
import com.example.libraryapp.data.remote.dto.PaginatorLinksDto
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PaginationControllerTest {
    data class Item(val id: Int, val title: String)
    data class Filters(val search: String = "", val status: String? = null)

    @Test
    fun startsInInitialLoadingState() {
        val controller = controllerWithPages()
        val state = controller.state.value

        assertTrue(state.isInitialLoading)
        assertFalse(state.isEmpty)
    }

    @Test
    fun loadsFirstPageFromLaravelPaginator() = runBlocking {
        val controller = controllerWithPages(
            1 to page(
                items = listOf(Item(1, "A")),
                currentPage = 1,
                lastPage = 2,
                nextPage = 2
            )
        )

        val state = controller.loadFirstPage()

        assertEquals(listOf(1), state.items.map { it.id })
        assertEquals(1, state.currentPage)
        assertEquals(2, state.lastPage)
        assertEquals(2, state.nextPage)
        assertTrue(state.hasNextPage)
        assertFalse(state.isLoading)
    }

    @Test
    fun loadsMultiplePagesUsingLinksNext() = runBlocking {
        val controller = controllerWithPages(
            1 to page(listOf(Item(1, "A")), 1, 3, 3),
            3 to page(listOf(Item(3, "C")), 3, 3, null)
        )

        controller.loadFirstPage()
        val state = controller.loadNextPage()

        assertEquals(listOf(1, 3), state.items.map { it.id })
        assertEquals(3, state.currentPage)
        assertNull(state.nextPage)
    }

    @Test
    fun keepsServerTotalSeparateFromLoadedItemsAcrossPages() = runBlocking {
        val firstPageItems = (1..20).map { Item(it, "Item $it") }
        val secondPageItems = (21..40).map { Item(it, "Item $it") }
        val controller = controllerWithPages(
            1 to page(firstPageItems, 1, 3, 2, total = 55),
            2 to page(secondPageItems, 2, 3, 3, total = 55)
        )

        val firstPage = controller.loadFirstPage()

        assertEquals(20, firstPage.items.size)
        assertEquals(55, firstPage.totalItems)

        val secondPage = controller.loadNextPage()

        assertEquals(40, secondPage.items.size)
        assertEquals(55, secondPage.totalItems)
    }

    @Test
    fun refreshClearsItemsAndKeepsFilters() = runBlocking {
        var firstPage = page(listOf(Item(1, "A")), 1, 2, 2)
        val controller = PaginationController(
            initialFilters = Filters(search = "abc"),
            getId = { item: Item -> item.id },
            loadPage = { _, _ -> firstPage }
        )

        controller.loadFirstPage()
        firstPage = page(listOf(Item(9, "Fresh")), 1, 1, null)
        val state = controller.refresh()

        assertEquals(Filters(search = "abc"), state.filters)
        assertEquals(listOf(9), state.items.map { it.id })
        assertEquals(1, state.currentPage)
        assertFalse(state.hasNextPage)
    }

    @Test
    fun refreshKeepsExistingItemsWhileRequestIsRunning() {
        runBlocking {
        var firstPage = page(listOf(Item(1, "A")), 1, 1, null)
        var loadedOnce = false
        val refreshStarted = CompletableDeferred<Unit>()
        val releaseRefresh = CompletableDeferred<Unit>()
        val controller = PaginationController(
            initialFilters = Filters(search = "abc"),
            getId = { item: Item -> item.id },
            loadPage = { _, _ ->
                if (loadedOnce) {
                    refreshStarted.complete(Unit)
                    releaseRefresh.await()
                }
                firstPage
            }
        )

        controller.loadFirstPage()
        loadedOnce = true
        firstPage = page(listOf(Item(2, "Fresh")), 1, 1, null)

        val refresh = async { controller.refresh() }
        refreshStarted.await()
        val refreshing = controller.state.value

        assertEquals(listOf(1), refreshing.items.map { it.id })
        assertTrue(refreshing.isRefreshing)
        assertFalse(refreshing.isEmpty)

        releaseRefresh.complete(Unit)
            refresh.await()
        }
    }

    @Test
    fun loadMoreAppendsItems() = runBlocking {
        val controller = controllerWithPages(
            1 to page(listOf(Item(1, "A")), 1, 2, 2),
            2 to page(listOf(Item(2, "B")), 2, 2, null)
        )

        controller.loadFirstPage()
        val state = controller.loadNextPage()

        assertEquals(listOf(1, 2), state.items.map { it.id })
    }

    @Test
    fun lastPageDoesNotLoadMore() = runBlocking {
        var requestCount = 0
        val controller = PaginationController(
            initialFilters = Filters(),
            getId = { item: Item -> item.id },
            loadPage = { _, _ ->
                requestCount += 1
                page(listOf(Item(1, "Only")), 1, 1, null)
            }
        )

        controller.loadFirstPage()
        controller.loadNextPage()

        assertEquals(1, requestCount)
        assertFalse(controller.state.value.hasNextPage)
    }

    @Test
    fun duplicatePageRequestIsIgnored() = runBlocking {
        var requestCount = 0
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val controller = PaginationController(
            initialFilters = Filters(),
            getId = { item: Item -> item.id },
            loadPage = { _, page ->
                requestCount += 1
                started.complete(Unit)
                release.await()
                page(listOf(Item(page, "Page $page")), page, 2, if (page == 1) 2 else null)
            }
        )

        val first = async { controller.loadFirstPage() }
        started.await()
        val duplicate = async { controller.loadFirstPage() }
        release.complete(Unit)
        first.await()
        duplicate.await()

        assertEquals(1, requestCount)
    }

    @Test
    fun duplicateItemsAreDeduplicatedById() = runBlocking {
        val controller = controllerWithPages(
            1 to page(listOf(Item(1, "Original")), 1, 2, 2),
            2 to page(listOf(Item(1, "Updated"), Item(2, "B")), 2, 2, null)
        )

        controller.loadFirstPage()
        val state = controller.loadNextPage()

        assertEquals(listOf(1, 2), state.items.map { it.id })
        assertEquals("Updated", state.items.first { it.id == 1 }.title)
    }

    @Test
    fun emptyResultKeepsEmptyState() = runBlocking {
        val controller = controllerWithPages(
            1 to page(emptyList(), 1, 1, null)
        )

        val state = controller.loadFirstPage()

        assertTrue(state.items.isEmpty())
        assertTrue(state.isEmpty)
        assertFalse(state.hasNextPage)
    }

    @Test
    fun filterChangeResetsToFirstPageAndClearsOldItems() = runBlocking {
        val calls = mutableListOf<Pair<Filters, Int>>()
        val controller = PaginationController(
            initialFilters = Filters(),
            getId = { item: Item -> item.id },
            loadPage = { filters, page ->
                calls.add(filters to page)
                page(listOf(Item(if (filters.search == "new") 9 else 1, "Item")), 1, 1, null)
            }
        )

        controller.loadFirstPage()
        val state = controller.updateFilters(Filters(search = "new"))

        assertEquals(listOf(Filters() to 1, Filters(search = "new") to 1), calls)
        assertEquals(listOf(9), state.items.map { it.id })
        assertEquals(Filters(search = "new"), state.filters)
    }

    @Test
    fun sameInitialFiltersLoadFirstPageWhenNoPageHasLoadedYet() = runBlocking {
        val calls = mutableListOf<Pair<Filters, Int>>()
        val controller = PaginationController(
            initialFilters = Filters(),
            getId = { item: Item -> item.id },
            loadPage = { filters, page ->
                calls.add(filters to page)
                page(listOf(Item(1, "Initial")), 1, 1, null)
            }
        )

        val state = controller.updateFilters(Filters())

        assertEquals(listOf(Filters() to 1), calls)
        assertEquals(listOf(1), state.items.map { it.id })
        assertFalse(state.isLoading)
    }

    @Test
    fun filterChangeDuringRequestQueuesFirstPageReload() = runBlocking {
        val firstRequestStarted = CompletableDeferred<Unit>()
        val releaseFirstRequest = CompletableDeferred<Unit>()
        val calls = mutableListOf<Pair<Filters, Int>>()
        val controller = PaginationController(
            initialFilters = Filters(),
            getId = { item: Item -> item.id },
            loadPage = { filters, page ->
                calls.add(filters to page)
                if (filters.search.isBlank()) {
                    firstRequestStarted.complete(Unit)
                    releaseFirstRequest.await()
                    page(listOf(Item(1, "Old")), 1, 1, null)
                } else {
                    page(listOf(Item(9, "New")), 1, 1, null)
                }
            }
        )

        val initial = async { controller.loadFirstPage() }
        firstRequestStarted.await()
        val queued = async { controller.updateFilters(Filters(search = "queued")) }
        releaseFirstRequest.complete(Unit)
        initial.await()
        queued.await()

        val state = controller.state.value
        assertEquals(listOf(Filters() to 1, Filters(search = "queued") to 1), calls)
        assertEquals(Filters(search = "queued"), state.filters)
        assertEquals(listOf(9), state.items.map { it.id })
    }

    @Test
    fun retryAfterPaginationErrorLoadsFailedPageOnlyOnce() = runBlocking {
        var failNextPage = true
        var pageTwoRequests = 0
        val controller = PaginationController(
            initialFilters = Filters(),
            getId = { item: Item -> item.id },
            loadPage = { _, page ->
                if (page == 2) {
                    pageTwoRequests += 1
                    if (failNextPage) {
                        failNextPage = false
                        error("network")
                    }
                }
                if (page == 1) {
                    page(listOf(Item(1, "A")), 1, 2, 2)
                } else {
                    page(listOf(Item(2, "B")), 2, 2, null)
                }
            }
        )

        controller.loadFirstPage()
        val failed = controller.loadNextPage()
        val recovered = controller.retry()

        assertEquals("network", failed.paginationError)
        assertEquals(listOf(1, 2), recovered.items.map { it.id })
        assertEquals(2, pageTwoRequests)
        assertNull(recovered.paginationError)
    }

    @Test
    fun retryAfterInitialPageErrorReloadsFirstPage() = runBlocking {
        var failFirstPage = true
        var pageOneRequests = 0
        val controller = PaginationController(
            initialFilters = Filters(search = "initial"),
            getId = { item: Item -> item.id },
            loadPage = { filters, page ->
                assertEquals(Filters(search = "initial"), filters)
                assertEquals(1, page)
                pageOneRequests += 1
                if (failFirstPage) {
                    failFirstPage = false
                    error("first page failed")
                }

                page(listOf(Item(1, "Recovered")), 1, 1, null)
            }
        )

        val failed = controller.loadFirstPage()
        val recovered = controller.retry()

        assertEquals("first page failed", failed.error)
        assertTrue(failed.items.isEmpty())
        assertEquals(listOf(1), recovered.items.map { it.id })
        assertNull(recovered.error)
        assertEquals(2, pageOneRequests)
    }

    @Test
    fun sessionExpirationDoesNotBecomeAVisiblePaginationError() = runBlocking {
        val controller = PaginationController(
            initialFilters = Filters(),
            getId = { item: Item -> item.id },
            loadPage = { _, _ -> throw SessionExpiredException() }
        )

        val state = controller.loadFirstPage()

        assertTrue(state.items.isEmpty())
        assertFalse(state.isLoading)
        assertNull(state.error)
        assertNull(state.paginationError)
    }

    private fun controllerWithPages(vararg pages: Pair<Int, PagedResult<Item>>): PaginationController<Item, Filters> {
        val byPage = pages.toMap()

        return PaginationController(
            initialFilters = Filters(),
            getId = { item: Item -> item.id },
            loadPage = { _, page ->
                byPage.getValue(page)
            }
        )
    }

    private fun page(
        items: List<Item>,
        currentPage: Int,
        lastPage: Int,
        nextPage: Int?,
        total: Int = items.size
    ): PagedResult<Item> {
        return PagedResult(
            data = items,
            links = PaginatorLinksDto(next = nextPage?.let { "https://example.test/api/items?page=$it" }),
            meta = PaginationMetaDto(
                current_page = currentPage,
                last_page = lastPage,
                per_page = 20,
                total = total
            )
        )
    }
}
