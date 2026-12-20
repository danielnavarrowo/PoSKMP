package com.dnavarro.poskmp.data.updater

import kotlin.test.Test
import kotlin.test.assertEquals

class PlatformUpdaterAssetSelectionTest {

    private val releaseAssets = listOf(
        ReleaseAsset(
            name = "poskmp-1.4.2-1-x86_64.pkg.tar.gz",
            downloadUrl = "https://example.com/poskmp.pkg.tar.gz",
            sizeBytes = 97_814_481L
        ),
        ReleaseAsset(
            name = "poskmp_1.4.2_amd64.deb",
            downloadUrl = "https://example.com/poskmp.deb",
            sizeBytes = 90_000_000L
        ),
        ReleaseAsset(
            name = "poskmp-1.4.2-1.x86_64.rpm",
            downloadUrl = "https://example.com/poskmp.rpm",
            sizeBytes = 90_000_000L
        ),
        ReleaseAsset(
            name = "PoSKMP-1.4.2-x86_64.AppImage",
            downloadUrl = "https://example.com/poskmp.AppImage",
            sizeBytes = 95_000_000L
        )
    )

    @Test
    fun selectLinuxAsset_prefersDebOnDebianAndPopOs() {
        val selected = PlatformUpdater.selectLinuxAsset(
            assets = releaseAssets,
            isCurrentAppImage = false,
            isDebian = true,
            isRedHat = false,
            isArch = false
        )
        assertEquals("poskmp_1.4.2_amd64.deb", selected?.name)
    }

    @Test
    fun selectLinuxAsset_prefersPkgTarOnArch() {
        val selected = PlatformUpdater.selectLinuxAsset(
            assets = releaseAssets,
            isCurrentAppImage = false,
            isDebian = false,
            isRedHat = false,
            isArch = true
        )
        assertEquals("poskmp-1.4.2-1-x86_64.pkg.tar.gz", selected?.name)
    }

    @Test
    fun selectLinuxAsset_prefersRpmOnRedHat() {
        val selected = PlatformUpdater.selectLinuxAsset(
            assets = releaseAssets,
            isCurrentAppImage = false,
            isDebian = false,
            isRedHat = true,
            isArch = false
        )
        assertEquals("poskmp-1.4.2-1.x86_64.rpm", selected?.name)
    }

    @Test
    fun selectLinuxAsset_prefersAppImageWhenRunningAsAppImage() {
        val selected = PlatformUpdater.selectLinuxAsset(
            assets = releaseAssets,
            isCurrentAppImage = true,
            isDebian = true,
            isRedHat = false,
            isArch = false
        )
        assertEquals("PoSKMP-1.4.2-x86_64.AppImage", selected?.name)
    }

    @Test
    fun findMatchingAsset_selectsDebOnThisDebianDevice() {
        val selected = PlatformUpdater.findMatchingAsset(releaseAssets)
        assertEquals("poskmp_1.4.2_amd64.deb", selected?.name)
    }
}
