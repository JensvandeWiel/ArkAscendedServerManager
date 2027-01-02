@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore.jobs

import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.jobs.Automation
import eu.wynq.arkascendedservermanager.appapi.jobs.JobProgress
import eu.wynq.arkascendedservermanager.appapi.jobs.Jobs
import eu.wynq.arkascendedservermanager.appapi.jobs.Notification
import eu.wynq.arkascendedservermanager.appapi.jobs.Scope
import eu.wynq.arkascendedservermanager.appapi.jobs.Step
import eu.wynq.arkascendedservermanager.appapi.jobs.Trigger
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import eu.wynq.arkascendedservermanager.core.db.repositories.AutomationStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.time.ZoneOffset
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class AutomationEngineTest {
    private val scope = CoroutineScope(Job())
    private val server =
        Server(
            id = Uuid.random(),
            profileName = "Island",
            installationLocation = "C:\\Ark",
            settings = Settings(),
            gameUserSettings = GameUserSettings(),
            game = Game(),
        )
    private val powerState = MutableStateFlow(PowerState.Unknown)
    private val sent = MutableStateFlow(emptyList<String>())
    private var now = 10.hours.inWholeMilliseconds

    private class Store(
        var stored: List<Automation>,
    ) : AutomationStore {
        override fun all() = Result.success(stored)

        override fun put(automation: Automation): Result<Unit> {
            stored = stored.filterNot { it.id == automation.id } + automation
            return Result.success(Unit)
        }

        override fun delete(id: String): Result<Unit> {
            stored = stored.filterNot { it.id == id }
            return Result.success(Unit)
        }
    }

    private class Recorder : Jobs {
        var busy = false
        var fails = 0
        val ran = MutableStateFlow(emptyList<Pair<Scope, List<Step>>>())
        override val progress = MutableStateFlow(emptyMap<Scope, JobProgress>())

        override fun run(
            scope: Scope,
            steps: List<Step>,
            quiet: Boolean,
            finished: (Boolean) -> Unit,
        ): Boolean {
            if (busy) return false
            ran.value += scope to steps
            if (fails > 0) {
                fails--
                finished(false)
            }
            return true
        }

        override fun cancel(scope: Scope) = Unit

        override fun backupFolder(scope: Scope) = ""

        override fun shutdown() = Unit
    }

    private val jobs = Recorder()

    private fun engine(vararg automations: Automation): Pair<AutomationEngine, Store> {
        val store = Store(automations.toList())
        return AutomationEngine(
            appScope = scope,
            store = store,
            jobs = jobs,
            servers = MutableStateFlow(mapOf(server.id to server)),
            powerState = { powerState },
            notify = { _, message, _ -> sent.value += message },
            timing =
                AutomationTiming(
                    tick = 1.hours,
                    zone = { ZoneOffset.UTC },
                    clock = { now },
                    retry = 20.milliseconds,
                ),
        ) to store
    }

    private fun automation(
        id: String,
        trigger: Trigger,
        vararg steps: Step,
        lastRun: Long = now,
    ) = Automation(id, id, Scope.Manager, trigger, steps.toList(), lastRunMillis = lastRun)

    private suspend fun until(done: () -> Boolean) = withTimeout(5.seconds) { while (!done()) delay(5.milliseconds) }

    @AfterTest
    fun tearDown() = scope.cancel()

    @Test
    fun `what is due together for a scope is one job, and stays due while the scope is busy`() {
        val (engine, store) =
            engine(
                automation("save", Trigger.Every(60), Step.SaveWorld),
                automation("backup", Trigger.Every(60), Step.Backup()),
            )
        now += 60.minutes.inWholeMilliseconds

        jobs.busy = true
        engine.runDue()
        jobs.busy = false
        engine.runDue()
        engine.runDue()

        assertEquals(listOf(Scope.Manager as Scope to listOf(Step.SaveWorld, Step.Backup())), jobs.ran.value)
        assertEquals(listOf(now, now), store.stored.map { it.lastRunMillis })
    }

    @Test
    fun `a daily automation runs once after its time`() {
        val (engine, _) = engine(automation("daily", Trigger.Daily(12, 0), Step.SaveWorld))

        engine.runDue()
        assertEquals(0, jobs.ran.value.size)
        now += 3.hours.inWholeMilliseconds
        engine.runDue()
        engine.runDue()

        assertEquals(1, jobs.ran.value.size)
    }

    @Test
    fun `a clock set back does not stall a schedule`() {
        val (engine, _) = engine(automation("save", Trigger.Every(60), Step.SaveWorld))

        now -= 5.hours.inWholeMilliseconds
        engine.runDue()
        engine.runDue()

        assertEquals(1, jobs.ran.value.size)
    }

    @Test
    fun `a failed restart is tried again while the server stays crashed`() =
        runBlocking {
            engine(automation("restart", Trigger.ServerState(setOf(PowerState.Crashed)), Step.Start))
            jobs.fails = 1
            delay(50.milliseconds)
            powerState.value = PowerState.Running
            delay(50.milliseconds)
            powerState.value = PowerState.Crashed

            until { jobs.ran.value.size == 2 }
        }

    @Test
    fun `a new automation waits for its first interval`() {
        val (engine, _) = engine()

        engine.save(automation("new", Trigger.Every(5), Step.SaveWorld, lastRun = 0))
        engine.runDue()

        assertEquals(0, jobs.ran.value.size)
    }

    @Test
    fun `a state change runs the steps on that server and posts the message`() =
        runBlocking {
            val crashed = Trigger.ServerState(setOf(PowerState.Crashed))
            val notification = Notification("https://example.com", "{server} is {state}")
            engine(
                automation("restart", crashed, Step.Start),
                automation("discord", crashed).copy(notification = notification),
            )
            delay(50.milliseconds)

            // Finding a server crashed is not the same as seeing it crash.
            powerState.value = PowerState.Crashed
            delay(50.milliseconds)
            assertEquals(0, jobs.ran.value.size)
            powerState.value = PowerState.Running
            delay(50.milliseconds)
            powerState.value = PowerState.Crashed
            until { jobs.ran.value.isNotEmpty() && sent.value.isNotEmpty() }

            assertEquals(
                listOf(Scope.Server(server.id.toString()) as Scope to listOf<Step>(Step.Start)),
                jobs.ran.value,
            )
            assertEquals(listOf("Island is Crashed"), sent.value)
        }
}
