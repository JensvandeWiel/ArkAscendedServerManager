package eu.wynq.arkascendedservermanager.ui.features.onboarding

import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.onboarding_find
import arkascendedservermanager.ui.generated.resources.onboarding_find_point1
import arkascendedservermanager.ui.generated.resources.onboarding_find_point2
import arkascendedservermanager.ui.generated.resources.onboarding_find_point3
import arkascendedservermanager.ui.generated.resources.onboarding_find_title
import arkascendedservermanager.ui.generated.resources.onboarding_overview
import arkascendedservermanager.ui.generated.resources.onboarding_performance_point1
import arkascendedservermanager.ui.generated.resources.onboarding_performance_point2
import arkascendedservermanager.ui.generated.resources.onboarding_performance_point3
import arkascendedservermanager.ui.generated.resources.onboarding_performance_title
import arkascendedservermanager.ui.generated.resources.onboarding_server_point1
import arkascendedservermanager.ui.generated.resources.onboarding_server_point2
import arkascendedservermanager.ui.generated.resources.onboarding_server_point3
import arkascendedservermanager.ui.generated.resources.onboarding_server_title
import arkascendedservermanager.ui.generated.resources.onboarding_servers
import arkascendedservermanager.ui.generated.resources.onboarding_servers_point1
import arkascendedservermanager.ui.generated.resources.onboarding_servers_point2
import arkascendedservermanager.ui.generated.resources.onboarding_servers_point3
import arkascendedservermanager.ui.generated.resources.onboarding_servers_title
import arkascendedservermanager.ui.generated.resources.onboarding_settings
import arkascendedservermanager.ui.generated.resources.onboarding_unsaved
import arkascendedservermanager.ui.generated.resources.onboarding_unsaved_point1
import arkascendedservermanager.ui.generated.resources.onboarding_unsaved_point2
import arkascendedservermanager.ui.generated.resources.onboarding_unsaved_point3
import arkascendedservermanager.ui.generated.resources.onboarding_unsaved_title
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource

/** What changed, with the picture of it. The pictures come from `ScreenshotTest`. */
internal enum class TourPage(
    val title: StringResource,
    val points: List<StringResource>,
    val image: DrawableResource,
) {
    SERVERS(
        Res.string.onboarding_servers_title,
        listOf(
            Res.string.onboarding_servers_point1,
            Res.string.onboarding_servers_point2,
            Res.string.onboarding_servers_point3,
        ),
        Res.drawable.onboarding_servers,
    ),
    SERVER(
        Res.string.onboarding_server_title,
        listOf(
            Res.string.onboarding_server_point1,
            Res.string.onboarding_server_point2,
            Res.string.onboarding_server_point3,
        ),
        Res.drawable.onboarding_settings,
    ),
    FIND(
        Res.string.onboarding_find_title,
        listOf(
            Res.string.onboarding_find_point1,
            Res.string.onboarding_find_point2,
            Res.string.onboarding_find_point3,
        ),
        Res.drawable.onboarding_find,
    ),
    UNSAVED(
        Res.string.onboarding_unsaved_title,
        listOf(
            Res.string.onboarding_unsaved_point1,
            Res.string.onboarding_unsaved_point2,
            Res.string.onboarding_unsaved_point3,
        ),
        Res.drawable.onboarding_unsaved,
    ),
    PERFORMANCE(
        Res.string.onboarding_performance_title,
        listOf(
            Res.string.onboarding_performance_point1,
            Res.string.onboarding_performance_point2,
            Res.string.onboarding_performance_point3,
        ),
        Res.drawable.onboarding_overview,
    ),
}
