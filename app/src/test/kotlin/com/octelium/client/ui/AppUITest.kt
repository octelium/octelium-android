package com.octelium.client.ui

import android.app.Application
import android.content.ClipboardManager
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.github.takahirom.roborazzi.captureRoboImage
import com.octelium.client.AppContainer
import com.octelium.client.core.network.HostResolver
import com.octelium.client.core.network.getHostCheck
import com.octelium.client.core.prefs.Prefs
import com.octelium.client.core.prefs.ThemeMode
import com.octelium.client.prefs.PrefsRepository
import com.octelium.client.runtime.RuntimeState
import io.grpc.inprocess.InProcessChannelBuilder
import io.grpc.inprocess.InProcessServerBuilder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import octelium.api.client.daemon.v1.Daemonv1
import octelium.api.client.daemon.v1.Daemonv1.ConnectionStatus
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, qualifiers = "w400dp-h860dp-xxhdpi", sdk = [36])
class AppUITest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val serverName = "cluster-${UUID.randomUUID()}"
    private val server = InProcessServerBuilder.forName(serverName)
        .directExecutor()
        .addService(FakeUserService())
        .build()
        .start()

    @After
    fun tearDown() {
        server.shutdownNow()
        scope.cancel()
    }

    private lateinit var vm: MainViewModel

    private fun launch(
        domains: List<Daemonv1.DomainState>,
        runtimeState: RuntimeState? = null,
        resolver: HostResolver = HostResolver { getHostCheck(it, listOf("192.0.2.1"), null) },
    ): FakeDaemon {
        lateinit var daemon: FakeDaemon

        val container = AppContainer(
            context = RuntimeEnvironment.getApplication(),
            getRuntime = { c ->
                daemon = FakeDaemon(c.statusStore, domains)
                FakeRuntime(runtimeState ?: getReadyState(daemon))
            },
            channels = { InProcessChannelBuilder.forName(serverName).directExecutor().build() },
            preferences = PrefsRepository(
                PreferenceDataStoreFactory.create(scope = scope) { File(tmp.root, "prefs.preferences_pb") },
            ),
            resolver = resolver,
        )

        container.statusStore.update(daemon.getStatus())

        vm = MainViewModel(container)
        composeRule.setContent {
            OcteliumUI(vm)
        }

        return daemon
    }

    private fun waitForText(text: String, substring: Boolean = false) {
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForContentDescription(text: String) {
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithContentDescription(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForPrefs(fn: (Prefs) -> Boolean) {
        composeRule.waitUntil(10_000) {
            ShadowLooper.idleMainLooper()
            vm.prefs.value?.let(fn) == true
        }
    }

    private fun capture(name: String) {
        val dir = System.getProperty("roborazzi.output.dir") ?: "build/outputs/roborazzi"
        composeRule.onRoot().captureRoboImage(File(dir, "$name.png").path)
    }

    @Test
    fun testSignIn() {
        launch(emptyList())

        waitForText("Sign in to Octelium")
        composeRule.onNodeWithText("Continue in browser").assertExists()
        composeRule.onNodeWithText("Privacy policy").assertExists()
        composeRule.onNodeWithText("Connect this device to your Cluster.").assertIsDisplayed()
        composeRule.onNodeWithText("What data is shared?").assertIsDisplayed()
        composeRule.onNodeWithText("app-generated device ID", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Services").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Connect").assertDoesNotExist()
        assertTrue(composeRule.onAllNodesWithText("Use an authentication Token").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithContentDescription("Account menu", substring = true).fetchSemanticsNodes().isEmpty())
        capture("sign-in")

        composeRule.onNodeWithText("Cluster domain").performClick()
        waitForText("Enter the domain your organization gave you", substring = true)
        composeRule.onNodeWithText("Cluster domain").performClick()
        composeRule.onNodeWithText("What data is shared?").performClick()
        waitForText("app-generated device ID", substring = true)
        composeRule.onNodeWithText("identity provider verifies", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("What data is shared?").performClick()

        composeRule.onNode(hasText("access.example.com")).performTextInput("invalid")
        composeRule.onNodeWithText("Continue in browser").performClick()

        waitForText("Invalid Cluster domain")
        composeRule.onNodeWithText("Could not start sign in").assertExists()
    }

    @Test
    fun testConnectionMark() {
        val daemon = launch(listOf(getLoggedOutDomain("example.com")))
        waitForText("Sign in to example.com")
        val mark = composeRule.onNodeWithTag("Octelium mark")
        val bounds = mark.getUnclippedBoundsInRoot()

        fun assertCentered() {
            assertEquals(bounds, mark.getUnclippedBoundsInRoot())
            val image = mark.captureToImage().toPixelMap()
            val center = image.width / 2
            assertTrue(image[center, center].red > 0.8f)
            assertTrue(image[center / 2, center - center / 12].red < 0.1f)
            assertTrue(image[center * 3 / 2, center + center / 12].red < 0.1f)
        }

        assertCentered()
        daemon.setDomain(getAuthenticatedDomain("example.com"))
        waitForText("Tap the icon to connect.")
        assertCentered()
        daemon.setDomain(getAuthenticatedDomain("example.com", ConnectionStatus.State.CONNECTING))
        waitForText("Establishing a secure tunnel…")
        capture("connection-connecting")
        daemon.setDomain(getAuthenticatedDomain("example.com", ConnectionStatus.State.CONNECTED))
        waitForText("Tap the icon to disconnect.")
        assertCentered()
        daemon.setDomain(getAuthenticatedDomain("example.com", ConnectionStatus.State.DISCONNECTING))
        waitForText("Closing the secure tunnel…")
        daemon.setDomain(getLoggedOutDomain("example.com"))
        waitForText("Sign in to example.com")
        assertCentered()
        composeRule.onNodeWithContentDescription("Connect").assertDoesNotExist()
        composeRule.onNodeWithText("Sign out").assertDoesNotExist()
    }

    @Test
    fun testSettingsFromSignIn() {
        launch(emptyList())
        waitForText("Sign in to Octelium")
        composeRule.onNodeWithContentDescription("Settings").performClick()
        waitForText("Theme")
        composeRule.onNodeWithContentDescription("Close").performClick()
        waitForText("Sign in to Octelium")
        composeRule.onNodeWithText("Continue in browser").assertIsDisplayed()
    }

    @Test
    fun testSignInClusterAPIHost() {
        val daemon = launch(
            emptyList(),
            resolver = { getHostCheck(it, emptyList(), listOf("192.0.2.1")) },
        )

        waitForText("Sign in to Octelium")
        composeRule.onNode(hasText("access.example.com")).performTextInput("c01.example.com")
        composeRule.onNodeWithText("Continue in browser").performClick()

        waitForText("Could not start sign in")
        waitForText("octelium-api.c01.example.com resolves to 192.0.2.1 but Android refuses", substring = true)
        assertTrue(daemon.calls.none { it == "Authenticate" })
        capture("sign-in-api-host")
    }

    @Test
    @Config(qualifiers = "+night")
    fun testSignInDark() {
        launch(emptyList())

        waitForText("Sign in to Octelium")
        capture("sign-in-dark")
    }

    @Test
    fun testConnected() {
        val daemon = launch(listOf(getAuthenticatedDomain("example.com", ConnectionStatus.State.CONNECTED)))

        waitForText("alice@example.com")
        composeRule.onNodeWithText("Connected").assertIsDisplayed()
        composeRule.onNodeWithText("Tap the icon to disconnect.").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Disconnect").assertExists()
        composeRule.onNodeWithText("Account").assertIsDisplayed()
        composeRule.onNodeWithText("Tunnel").assertDoesNotExist()
        capture("connection-connected")

        composeRule.onNodeWithContentDescription("Disconnect").performClick()

        composeRule.waitUntil(10_000) { daemon.calls.contains("Disconnect") }
        waitForText("Tap the icon to connect.")
        composeRule.onNodeWithContentDescription("Connect").assertExists()
        assertTrue(composeRule.onAllNodesWithText("Tunnel").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun testTunnelDetails() {
        launch(listOf(getAuthenticatedDomain("example.com", ConnectionStatus.State.CONNECTED)))

        waitForText("Cluster")
        composeRule.onNodeWithText("Cluster").performClick()
        waitForText("Tunnel")
        composeRule.onNodeWithText("WireGuard").assertExists()
        composeRule.onNodeWithText("100.64.0.5/32").assertExists()
        composeRule.onNodeWithText("Secured for 1h 2m").assertExists()
        capture("connection-tunnel")
    }

    @Test
    @Config(qualifiers = "+night")
    fun testConnectedDark() {
        launch(listOf(getAuthenticatedDomain("example.com", ConnectionStatus.State.CONNECTED)))

        waitForText("alice@example.com")
        capture("connection-connected-dark")
    }

    @Test
    @Config(qualifiers = "+night")
    fun testDisconnectedDark() {
        launch(listOf(getAuthenticatedDomain("example.com")))

        waitForText("alice@example.com")
        capture("connection-disconnected-dark")
    }

    @Test
    fun testVpnDisclosure() {
        val daemon = launch(listOf(getAuthenticatedDomain("example.com")))
        waitForContentDescription("Connect")
        composeRule.onNodeWithContentDescription("Connect").performClick()
        waitForText("Agree and connect")
        composeRule.onNodeWithText("Connect to example.com").assertExists()
        composeRule.onNodeWithText("Full DNS is on by default", substring = true).assertExists()
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.waitForIdle()
        assertTrue(vm.vpnConsent.value.isEmpty())
        assertTrue("Connect" !in daemon.calls)

        composeRule.onNodeWithContentDescription("Connect").performClick()
        waitForText("Agree and connect")
        composeRule.onNodeWithText("Agree and connect").performClick()
        composeRule.waitUntil(10_000) {
            ShadowLooper.idleMainLooper()
            vm.vpnConsent.value == setOf("example.com")
        }
    }

    @Test
    fun testDisconnected() {
        launch(
            listOf(
                getAuthenticatedDomain("example.com"),
                getLoggedOutDomain("staging.example.com"),
            ),
        )

        waitForText("Tap the icon to connect.")
        composeRule.onNodeWithText("Disconnected").assertIsDisplayed()
        composeRule.onNodeWithText("Services").assertExists()
        waitForText("alice@example.com")
        capture("connection-disconnected")

        composeRule.onNodeWithText("Sign out").performScrollTo().performClick()
        waitForText("Signing out of example.com", substring = true)
        capture("sign-out-dialog")
        composeRule.onNodeWithText("Cancel").performClick()

        composeRule.onNodeWithText("Account").performClick()
        waitForText("Manage Clusters")
        composeRule.onNodeWithText("Signed in").assertExists()
        composeRule.onNodeWithText("CREDENTIALS UPDATED").assertExists()
        composeRule.onNodeWithText("2 hours ago").assertExists()
        composeRule.onNodeWithText("in 19 hours").assertExists()
        composeRule.onNodeWithText("default").assertExists()
        composeRule.onNodeWithText("Application settings").assertExists()
        assertTrue(composeRule.onAllNodesWithText("Sign out").fetchSemanticsNodes().size == 2)
        capture("account-sheet")

        composeRule.onNodeWithText("Manage Clusters").performClick()
        waitForText("Add another Cluster")
        waitForText("staging.example.com")
    }

    @Test
    fun testClusterSwitcher() {
        launch(
            listOf(
                getAuthenticatedDomain("example.com"),
                getLoggedOutDomain("staging.example.com"),
            ),
        )

        waitForText("Tap the icon to connect.")
        vm.setMultiCluster(true)
        waitForPrefs { it.multiCluster }

        composeRule.waitUntil(10_000) {
            composeRule.onAllNodes(hasClickAction() and hasText("example.com")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNode(hasClickAction() and hasText("example.com")).performClick()

        waitForText("staging.example.com")
        capture("cluster-switcher")

        composeRule.onNodeWithText("staging.example.com").performClick()
        waitForText("Sign in to staging.example.com")
    }

    @Test
    fun testSignedOut() {
        launch(listOf(getLoggedOutDomain("example.com")))

        waitForText("Sign in to example.com")
        composeRule.onNodeWithText("Continue in browser").assertExists()
        assertTrue(composeRule.onAllNodesWithText("Services").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun testSessionExpired() {
        val daemon = launch(listOf(getAuthenticatedDomain("example.com", ConnectionStatus.State.CONNECTED)))

        waitForText("Tap the icon to disconnect.")
        composeRule.onNodeWithText("Sign out").assertExists()

        daemon.setDomain(
            getLoggedOutDomain("example.com").toBuilder()
                .setLastError(
                    Daemonv1.Error.newBuilder()
                        .setCode(Daemonv1.Error.Code.AUTHENTICATION_REQUIRED)
                        .setMessage("Interactive authentication is not available in this mode. Please authenticate yourself first")
                )
                .build(),
        )

        waitForText("Sign in to example.com")
        composeRule.onNodeWithText("Sign in required").assertExists()
        composeRule.onNodeWithText("Your credentials are no longer usable. Sign in to the Cluster again.").assertExists()
        composeRule.onNodeWithText("Continue in browser").assertExists()
        assertTrue(composeRule.onAllNodesWithText("Signed in").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Sign out").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("CREDENTIALS UPDATED").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Your Cluster credentials are ready").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Try again").fetchSemanticsNodes().isEmpty())
        capture("connection-session-expired")
    }

    @Test
    fun testServices() {
        launch(listOf(getAuthenticatedDomain("example.com", ConnectionStatus.State.CONNECTED)))

        waitForText("Services")
        composeRule.onNodeWithText("Services").performClick()

        waitForText("portal")
        composeRule.onNodeWithText("Connected").assertIsDisplayed()
        composeRule.onNodeWithText("example.com").assertIsDisplayed()
        composeRule.onNodeWithText("Web App  ·  default  ·  8080").assertExists()
        composeRule.onNodeWithText("Public").assertExists()
        composeRule.onNodeWithText("Open").assertIsDisplayed()
        composeRule.onNodeWithText("6").assertExists()
        composeRule.onNodeWithText("events").assertIsDisplayed()
        composeRule.onNodeWithText("Company Portal").assertDoesNotExist()
        capture("services")

        composeRule.onNodeWithText("portal").performClick()
        waitForText("Private hostname")
        composeRule.onNodeWithText("Company Portal").assertExists()
        composeRule.onNodeWithText("portal.local.example.com").assertIsDisplayed()
        composeRule.onNodeWithText("https://portal.example.com").assertExists()
        composeRule.onNodeWithText("TLS").assertExists()
        composeRule.onNodeWithText("fdee:1::10").assertExists()
        composeRule.onNodeWithText("portal.default").assertExists()
        capture("services-details")

        composeRule.onNodeWithContentDescription("Copy Private hostname").performClick()
        waitForText("Copied")
        composeRule.runOnIdle {
            val clipboard = composeRule.activity.getSystemService(ClipboardManager::class.java)
            assertEquals("portal.local.example.com", clipboard.primaryClip?.getItemAt(0)?.text?.toString())
        }
        composeRule.onNodeWithContentDescription("Close").performClick()
        composeRule.onNodeWithText("Private hostname").assertDoesNotExist()
        composeRule.onNodeWithText("portal").assertIsDisplayed()
    }

    @Test
    fun testOpenPublicService() {
        launch(listOf(getAuthenticatedDomain("example.com", ConnectionStatus.State.CONNECTED)))

        waitForText("Services")
        composeRule.onNodeWithText("Services").performClick()
        waitForText("Open")
        composeRule.onNodeWithText("Open").performClick()
        composeRule.runOnIdle {
            assertEquals("https://portal.example.com", shadowOf(composeRule.activity).nextStartedActivity.dataString)
        }
        composeRule.onNodeWithText("Private hostname").assertDoesNotExist()
    }

    @Test
    fun testServiceDetailsFilter() {
        launch(listOf(getAuthenticatedDomain("example.com", ConnectionStatus.State.CONNECTED)))

        waitForText("Services")
        composeRule.onNodeWithText("Services").performClick()
        waitForText("api-production")
        composeRule.onNodeWithText("api-production").performClick()
        waitForText("The main HTTP API")
        composeRule.onNodeWithText("production").performClick()
        waitForText("2")
        composeRule.onNodeWithText("Private hostname").assertDoesNotExist()
        composeRule.onNodeWithText("api-production").assertIsDisplayed()
        composeRule.onNodeWithText("postgres-production").assertIsDisplayed()
        composeRule.onNodeWithText("portal").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w360dp-h720dp-xhdpi")
    fun testServicesLargeText() {
        RuntimeEnvironment.setFontScale(1.5f)
        launch(listOf(getAuthenticatedDomain("example.com")))
        waitForText("Services")
        composeRule.onNodeWithText("Services").performClick()
        waitForText("portal")
        composeRule.onNodeWithText("Open").assertIsDisplayed()
        capture("services-large-text")
        composeRule.onNodeWithText("portal").performClick()
        waitForText("Private hostname")
        composeRule.onNodeWithText("portal.default").performScrollTo().assertIsDisplayed()
        capture("services-large-text-details")
    }

    @Test
    fun testServicesFilters() {
        launch(listOf(getAuthenticatedDomain("example.com")))

        waitForText("Services")
        composeRule.onNodeWithText("Services").performClick()
        waitForText("portal")
        composeRule.onNodeWithText("Disconnected").assertIsDisplayed()
        composeRule.onNodeWithText("Connect").assertIsDisplayed()
        capture("services-disconnected")

        composeRule.onNodeWithText("Namespace").performClick()
        waitForText("All namespaces")
        capture("services-namespace")
        composeRule.onNode(hasText("infra") and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
            .performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("portal").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithText("ssh-infra").assertIsDisplayed()
        composeRule.onNodeWithText("k8s-infra").assertIsDisplayed()
        composeRule.onNodeWithText("2").assertExists()
        capture("services-filtered")

        composeRule.onNodeWithText("Type").performClick()
        waitForText("All types")
        capture("services-type-sheet")
        composeRule.onNode(hasText("SSH") and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
            .performClick()
        waitForText("1")
        composeRule.onNodeWithText("k8s-infra").assertDoesNotExist()
        composeRule.onNodeWithText("ssh-infra").assertIsDisplayed()
        composeRule.onNodeWithText("Clear").assertExists()
        composeRule.onNodeWithContentDescription("Remove the Namespace filter").performClick()
        composeRule.onNodeWithContentDescription("Remove the Type filter").performClick()
        waitForText("portal")

        composeRule.onNodeWithText("Connect").performClick()
        waitForText("Agree and connect")
        composeRule.onNodeWithText("Cancel").performClick()
    }

    @Test
    fun testServicesSearch() {
        launch(listOf(getAuthenticatedDomain("example.com", ConnectionStatus.State.CONNECTED)))

        waitForText("Services")
        composeRule.onNodeWithText("Services").performClick()
        waitForText("portal")

        composeRule.onNode(hasText("Search services")).performTextInput("production")
        waitForText("api-production")
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("portal").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithText("2").assertExists()

        composeRule.onNodeWithContentDescription("Clear search").performClick()
        composeRule.onNode(hasText("Search services")).performTextInput("nothing")
        waitForText("No matching Services")
        composeRule.onNodeWithText("Clear filters").performClick()
        waitForText("portal")
    }

    @Test
    @Config(qualifiers = "+night")
    fun testServicesDark() {
        launch(listOf(getAuthenticatedDomain("example.com", ConnectionStatus.State.CONNECTED)))

        waitForText("Services")
        composeRule.onNodeWithText("Services").performClick()
        waitForText("portal")
        capture("services-dark")
        composeRule.onNodeWithText("postgres-production").performClick()
        waitForText("Private hostname")
        capture("services-details-dark")
    }

    @Test
    fun testSettings() {
        val daemon = launch(
            listOf(
                getAuthenticatedDomain("example.com"),
                getLoggedOutDomain("staging.example.com"),
            ),
        )

        waitForContentDescription("Settings")
        composeRule.onNodeWithContentDescription("Settings").performClick()

        waitForText("Preferences for this Android application, independent of any Cluster.")
        composeRule.onNodeWithText("Theme").assertExists()
        composeRule.onNodeWithText("Always-on VPN").assertExists()
        composeRule.onNodeWithText("Multiple Clusters").assertExists()
        capture("settings-application")

        composeRule.onNodeWithText("Dark").performClick()
        waitForPrefs { it.theme == ThemeMode.DARK }
        capture("settings-application-dark")
        composeRule.onNodeWithText("Light").performClick()
        waitForPrefs { it.theme == ThemeMode.LIGHT }

        composeRule.onNodeWithText("Cluster").performClick()
        waitForText("Auto connect")
        composeRule.onNodeWithText("Full DNS").assertExists()
        capture("settings-cluster")

        composeRule.onNodeWithText("Auto connect").performClick()
        waitForText("Unsaved changes")
        composeRule.onNodeWithText("Save").performClick()
        composeRule.waitUntil(10_000) { daemon.calls.contains("UpdateDomainSettings") }
        waitForText("Saved")
        assertTrue(daemon.getStatus().domainsList.first { it.domain == "example.com" }.settings.autoConnect)

        composeRule.onNodeWithText("Clusters").performClick()
        waitForText("staging.example.com")
        composeRule.onNodeWithText("Add another Cluster").assertExists()
        capture("settings-clusters")

        composeRule.onNodeWithContentDescription("More actions for staging.example.com").performScrollTo().performClick()
        waitForText("Remove")
        capture("settings-clusters-menu")
    }

    @Test
    fun testDiagnostics() {
        launch(listOf(getAuthenticatedDomain("example.com", ConnectionStatus.State.CONNECTED)))

        waitForContentDescription("Settings")
        composeRule.onNodeWithContentDescription("Settings").performClick()
        waitForText("Diagnostics")
        composeRule.onNodeWithText("Diagnostics").performScrollTo().performClick()

        waitForText("Runtime information for troubleshooting the application and liboctelium.")
        waitForText("Available")
        composeRule.onNodeWithText("v1.0").assertExists()
        composeRule.onNodeWithText(TEST_CALLBACK_URL).assertExists()
        capture("diagnostics")

        composeRule.onNodeWithText("octelium-api.example.com").assertExists()
        composeRule.onNodeWithText("Check DNS").performScrollTo().performClick()
        waitForText("Resolved")
        composeRule.onNodeWithText("192.0.2.1").performScrollTo()
        capture("diagnostics-dns")
    }

    @Test
    fun testStartupError() {
        launch(emptyList(), RuntimeState.Failed("Could not decrypt the state", isResettable = true))

        waitForText("Octelium could not start")
        composeRule.onNodeWithText("Could not decrypt the state").assertExists()
        composeRule.onNodeWithText("Try again").assertExists()
        composeRule.onNodeWithText("Reset local state").performClick()

        waitForText("Reset the local state")
        capture("startup-error")
    }

    @Test
    fun testOperationBanner() {
        launch(
            listOf(
                getLoggedOutDomain("example.com").toBuilder()
                    .setLastOperation(
                        Daemonv1.Operation.newBuilder()
                            .setId("op")
                            .setDomain("example.com")
                            .setType(Daemonv1.Operation.Type.AUTHENTICATE)
                            .setState(Daemonv1.Operation.State.WAITING_FOR_USER)
                            .setCancellable(true)
                            .setAction(
                                Daemonv1.Action.newBuilder()
                                    .setOpenURL(Daemonv1.Action.OpenURL.newBuilder().setUrl("https://example.com/login"))
                            )
                    )
                    .build(),
            ),
        )

        waitForText("Signing in example.com")
        composeRule.onNodeWithText("Open the browser again").assertExists()
        composeRule.onNodeWithText("Cancel").assertExists()
        capture("operation-banner")
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-mdpi")
    fun testTablet() {
        launch(listOf(getAuthenticatedDomain("example.com", ConnectionStatus.State.CONNECTED)))

        waitForText("alice@example.com")
        composeRule.onNodeWithText("Tap the icon to disconnect.").assertIsDisplayed()
        capture("tablet-connected")

        composeRule.onNodeWithText("Services").performClick()
        waitForText("portal")
        composeRule.onNodeWithText("postgres-production").performClick()
        waitForText("postgres-production.local.example.com")
        composeRule.onNodeWithText("portal").assertIsDisplayed()
        capture("tablet-services")
        composeRule.onNodeWithText("portal").performClick()
        waitForText("Company Portal")
        composeRule.onNodeWithText("postgres-production.local.example.com").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Close").performClick()
        composeRule.onNodeWithText("Company Portal").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-night-mdpi")
    fun testTabletSignInDark() {
        launch(emptyList())

        waitForText("Sign in to Octelium")
        capture("tablet-sign-in-dark")
    }

    @Test
    @Config(qualifiers = "w960dp-h540dp-land-television-night-xhdpi")
    fun testTV() {
        launch(listOf(getAuthenticatedDomain("example.com", ConnectionStatus.State.CONNECTED)))

        waitForText("alice@example.com")
        composeRule.onNodeWithContentDescription("Disconnect").assertExists()
        capture("tv-connected")

        composeRule.onNodeWithText("Services").performClick()
        waitForText("portal")
        capture("tv-services")
    }

    @Test
    @Config(qualifiers = "w960dp-h540dp-land-television-night-xhdpi")
    fun testTVSignIn() {
        launch(emptyList())

        waitForText("Sign in to Octelium")
        composeRule.onNodeWithText("Continue in browser").assertIsDisplayed()
        capture("tv-sign-in")
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun testSmallPhone() {
        launch(listOf(getAuthenticatedDomain("example.com", ConnectionStatus.State.CONNECTED)))

        waitForText("alice@example.com")
        capture("small-connected")

        composeRule.onNodeWithText("Services").performClick()
        waitForText("portal")
        capture("small-services")
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("events"))
        composeRule.onNodeWithText("Search services").assertIsDisplayed()
        composeRule.onNodeWithText("events").performClick()
        waitForText("events.local.example.com")
        composeRule.onNodeWithContentDescription("Close").performClick()
        composeRule.onNodeWithText("events").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w800dp-h360dp-land-xhdpi")
    fun testLandscapePhoneSignIn() {
        launch(emptyList())

        waitForText("Sign in to Octelium")
        composeRule.onNodeWithText("Continue in browser").assertIsDisplayed()
        capture("landscape-sign-in")
    }
}
