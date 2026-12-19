package com.cryptorodeo.prompts

import com.thelightphone.sdk.EntryPoint
import com.thelightphone.sdk.LightEntryPoint
import com.thelightphone.toolmanager.ClientLeafNode
import com.thelightphone.toolmanager.ClientToolManifest
import com.thelightphone.toolmanager.FileBrowserSpec

@EntryPoint
object ToolEntryPoint : LightEntryPoint {

    override fun getToolManagerManifest(): ClientToolManifest {
        return ClientToolManifest(
            title = "Prompts",
            roots = listOf(
                ClientLeafNode(
                    FileBrowserSpec(
                        label = "Prompts",
                        path = "prompts",
                        headerText = "Your prompts. One prompt per line in any .txt file. " +
                            "hidden.txt lists built-in prompts you have hidden.",
                    ),
                    canBeBackedUp = true,
                )
            ),
        )
    }
}
