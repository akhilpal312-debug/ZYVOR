package com.akhilpal.zyvor

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeout

/**
 * Orchestrates real provider discovery and installation for the ZYVOR extension
 * format. Every provider is a signed-by-source JavaScript module set served over
 * HTTPS from a GitHub source; nothing is side-loaded as an APK and no Android
 * installer prompt is bypassed.
 *
 * Each step below verifies what it claims:
 *  - discovery reads the source manifest (network, with the repository's HTTPS checks),
 *  - installation downloads the module set through [NativeProviderRepository],
 *  - success is only reported after the modules are readable back from disk.
 */
internal enum class ProviderInstallStatus { Pending, Installing, Installed, Updated, Skipped, Failed, Unsupported }

internal data class ProviderInstallProgress(
    val provider: ProviderExtension,
    val status: ProviderInstallStatus,
    val message: String = "",
    val fraction: Float = 0f,
)

internal data class ProviderDiscovery(
    val providers: List<ProviderExtension> = emptyList(),
    val installed: List<ProviderExtension> = emptyList(),
    val error: String? = null,
)

internal class ProviderInstaller(private val manager: NativeProviderManager) {
    private val repository: NativeProviderRepository get() = manager.repository

    suspend fun discover(force: Boolean = false): ProviderDiscovery {
        val installed = repository.installedProviders()
        return try {
            val catalog = repository.fetchManifest(repository.defaultSource(), force = force)
            ProviderDiscovery(providers = catalog.distinctBy { it.rowKey() }, installed = installed)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            ProviderDiscovery(installed = installed, error = failure.localizedMessage ?: "Could not reach the provider source.")
        }
    }

    /**
     * @param onlyUpdates install only providers that are missing or have a newer version.
     */
    suspend fun installAll(
        providers: List<ProviderExtension>,
        onlyUpdates: Boolean = false,
        onProgress: (List<ProviderInstallProgress>) -> Unit,
    ): List<ProviderInstallProgress> {
        val state = providers.map { ProviderInstallProgress(it, ProviderInstallStatus.Pending) }.toMutableList()
        onProgress(state.toList())
        providers.forEachIndexed { index, provider ->
            state[index] = state[index].copy(status = ProviderInstallStatus.Installing, fraction = .1f)
            onProgress(state.toList())
            val installed = repository.installedProviders().firstOrNull {
                it.value == provider.value && it.source.author == provider.source.author
            }
            val result = when {
                provider.disabled -> state[index].copy(
                    status = ProviderInstallStatus.Unsupported,
                    message = "Disabled by its author — unsupported in this build.",
                    fraction = 1f,
                )
                installed != null && installed.version == provider.version &&
                    repository.getProviderModule(provider.value, provider.source.author) != null -> state[index].copy(
                    status = ProviderInstallStatus.Skipped,
                    message = "Already installed · v${installed.version}",
                    fraction = 1f,
                )
                onlyUpdates && installed == null -> state[index].copy(
                    status = ProviderInstallStatus.Skipped,
                    message = "Not installed — use Install All first.",
                    fraction = 1f,
                )
                else -> install(provider) { fraction, note ->
                    state[index] = state[index].copy(fraction = fraction, message = note)
                    onProgress(state.toList())
                }.let { outcome ->
                    state[index].copy(
                        status = outcome.first,
                        message = outcome.second,
                        fraction = 1f,
                    )
                }
            }
            state[index] = result
            onProgress(state.toList())
        }
        return state.toList()
    }

    private suspend fun install(
        provider: ProviderExtension,
        progress: (Float, String) -> Unit,
    ): Pair<ProviderInstallStatus, String> {
        val alreadyInstalled = repository.installedProviders().any {
            it.value == provider.value && it.source.author == provider.source.author
        }
        return try {
            progress(.35f, "Verifying source and downloading modules…")
            withTimeout(INSTALL_TIMEOUT_MS) { manager.install(provider) }
            progress(.85f, "Verifying installed modules…")
            val module = repository.getProviderModule(provider.value, provider.source.author)
            if (module == null) {
                ProviderInstallStatus.Failed to
                    "Installation finished but the module set could not be verified. Try again."
            } else {
                val status = if (alreadyInstalled) ProviderInstallStatus.Updated else ProviderInstallStatus.Installed
                status to "${if (alreadyInstalled) "Updated to" else "Installed"} v${provider.version} · ${module.modules.size} modules verified"
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            ProviderInstallStatus.Failed to (failure.localizedMessage ?: "Installation failed.")
        }
    }

    private fun ProviderExtension.rowKey() = "${source.author}:$value"

    private companion object {
        const val INSTALL_TIMEOUT_MS = 120_000L
    }
}
