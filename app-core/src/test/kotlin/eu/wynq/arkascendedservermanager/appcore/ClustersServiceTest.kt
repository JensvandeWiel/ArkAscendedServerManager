@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.DomainEvent
import eu.wynq.arkascendedservermanager.appapi.model.Cluster
import eu.wynq.arkascendedservermanager.core.db.repositories.ClusterStore
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class ClustersServiceTest {
    private class FakeClusterRepo : ClusterStore {
        val items = mutableListOf<Cluster>()
        var failWith: Throwable? = null

        override fun getClusters(): Result<List<Cluster>> =
            failWith?.let { Result.failure(it) } ?: Result.success(items.toList())

        override fun createCluster(): Result<Cluster> =
            failWith?.let { Result.failure(it) } ?: Result.success(
                Cluster(Uuid.random(), "Cluster-${items.size}").also { items.add(it) },
            )

        override fun saveCluster(cluster: Cluster): Result<Unit> =
            failWith?.let { Result.failure(it) } ?: Result.success(Unit).also {
                val idx = items.indexOfFirst { it.id == cluster.id }
                if (idx >= 0) items[idx] = cluster
            }

        override fun deleteCluster(cluster: Cluster): Result<Unit> =
            failWith?.let { Result.failure(it) } ?: Result.success(Unit).also {
                items.removeAll { it.id == cluster.id }
            }
    }

    @Test
    fun `cluster CRUD surfaces errors and keeps state consistent`() =
        runBlocking {
            val repo = FakeClusterRepo()
            val bus = DomainEventBus()
            val service = ClustersServiceImpl(repo, bus)

            val events = mutableListOf<DomainEvent>()
            val job =
                launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) { bus.events.collect { events.add(it) } }

            val created = service.createCluster().getOrThrow()
            assertEquals(created.id, service.findCluster(created.id)?.id.toString())

            repo.failWith = IllegalStateException("cluster busy")
            assertTrue(service.renameCluster(created.id, "Updated").isFailure)
            assertEquals("cluster busy", service.error.value)
            assertEquals(created.name, service.clusters.value[created.id]?.name)

            assertTrue(service.deleteCluster(created.id).isFailure)
            assertTrue(service.clusters.value.containsKey(created.id))

            repo.failWith = null
            assertTrue(service.renameCluster(created.id, "Updated").isSuccess)
            assertEquals("Updated", service.clusters.value[created.id]?.name)
            assertNull(service.error.value)

            assertTrue(service.deleteCluster(created.id).isSuccess)
            assertTrue(service.clusters.value.isEmpty())
            assertTrue(service.renameCluster(created.id, "Gone").isFailure)

            kotlinx.coroutines.yield()
            job.cancel()
            assertEquals(3, events.filterIsInstance<DomainEvent.ClusterOperationFailed>().size)
        }
}
