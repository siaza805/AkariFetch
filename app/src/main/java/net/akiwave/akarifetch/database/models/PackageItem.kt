package net.akiwave.akarifetch.database.models

import net.akiwave.akarifetch.core.packages.PackageBase

data class PackageItem(
    val title: String,
    val plugin: PackageBase
) {
    fun getInstance(): PackageBase = plugin.getInstance()
}