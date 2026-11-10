package app.what.foundation.ui.controllers

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import kotlinx.coroutines.CoroutineScope

data class DialogEntry(
    val id: Long,
    val full: Boolean = false,
    val cancellable: Boolean = true,
    val content: @Composable () -> Unit
)

@Composable
fun rememberDialogController(): DialogController = LocalDialogController.current

@Composable
fun rememberDialogHostController(
    start: @Composable () -> Unit = {},
    scope: CoroutineScope = rememberCoroutineScope()
): DialogController {
    return remember {
        object : DialogController {
            private var nextEntryId = 0L

            override val backStack: SnapshotStateList<DialogEntry> = mutableStateListOf<DialogEntry>().apply {
                if (start != {}) {
                    add(DialogEntry(id = ++nextEntryId, full = false, cancellable = true, content = start))
                }
            }

            override var isForward: Boolean by mutableStateOf(true)

            override var opened: Boolean by mutableStateOf(false)

            override val currentEntry: DialogEntry?
                get() = backStack.lastOrNull()

            override val canGoBack: Boolean
                get() = backStack.size > 1

            override var full: Boolean
                get() = currentEntry?.full ?: false
                set(value) {
                    val current = currentEntry
                    if (current != null && current.full != value) {
                        val index = backStack.lastIndex
                        backStack[index] = current.copy(full = value)
                    }
                }

            override var cancellable: Boolean
                get() = currentEntry?.cancellable ?: true
                set(value) {
                    val current = currentEntry
                    if (current != null && current.cancellable != value) {
                        val index = backStack.lastIndex
                        backStack[index] = current.copy(cancellable = value)
                    }
                }

            override var content: @Composable () -> Unit
                get() = currentEntry?.content ?: {}
                set(value) {
                    val current = currentEntry
                    if (current != null) {
                        val index = backStack.lastIndex
                        backStack[index] = current.copy(content = value)
                    } else {
                        push(content = value)
                    }
                }

            override fun open(
                full: Boolean,
                cancellable: Boolean,
                content: @Composable () -> Unit
            ) {
                isForward = true
                backStack.clear()
                backStack.add(
                    DialogEntry(
                        id = ++nextEntryId,
                        full = full,
                        cancellable = cancellable,
                        content = content
                    )
                )
                opened = true
            }

            override fun push(
                full: Boolean,
                cancellable: Boolean,
                content: @Composable () -> Unit
            ) {
                isForward = true
                backStack.add(
                    DialogEntry(
                        id = ++nextEntryId,
                        full = full,
                        cancellable = cancellable,
                        content = content
                    )
                )
                opened = true
            }

            override fun pop(): Boolean {
                isForward = false
                if (canGoBack) {
                    backStack.removeAt(backStack.lastIndex)
                    return true
                } else if (backStack.isNotEmpty()) {
                    close()
                    return true
                }
                return false
            }

            override fun replace(
                full: Boolean,
                cancellable: Boolean,
                content: @Composable () -> Unit
            ) {
                isForward = true
                if (backStack.isNotEmpty()) {
                    backStack.removeAt(backStack.lastIndex)
                }
                backStack.add(
                    DialogEntry(
                        id = ++nextEntryId,
                        full = full,
                        cancellable = cancellable,
                        content = content
                    )
                )
                opened = true
            }

            override fun close() {
                isForward = false
                backStack.clear()
                opened = false
            }
        }
    }
}

val LocalDialogController = compositionLocalOf<DialogController> {
    error("DialogController не предоставлен в дереве компонентов")
}

interface DialogController {
    val backStack: List<DialogEntry>
    val currentEntry: DialogEntry?
    val canGoBack: Boolean
    val isForward: Boolean

    var full: Boolean
    var opened: Boolean
    var cancellable: Boolean
    var content: @Composable () -> Unit

    fun open(
        full: Boolean = false,
        cancellable: Boolean = true,
        content: @Composable () -> Unit
    )

    fun push(
        full: Boolean = false,
        cancellable: Boolean = true,
        content: @Composable () -> Unit
    )

    fun pop(): Boolean

    fun replace(
        full: Boolean = false,
        cancellable: Boolean = true,
        content: @Composable () -> Unit
    )

    fun close()
}
