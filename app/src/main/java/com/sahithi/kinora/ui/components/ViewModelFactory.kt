package com.sahithi.kinora.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sahithi.kinora.KinoraApp
import com.sahithi.kinora.ServiceLocator

@Composable
fun services(): ServiceLocator = (LocalContext.current.applicationContext as KinoraApp).services

/** Creates a ViewModel with access to the app's repositories. */
@Composable
inline fun <reified VM : ViewModel> kinoraViewModel(
    key: String? = null,
    crossinline create: (ServiceLocator) -> VM,
): VM {
    val locator = services()
    return viewModel(
        key = key,
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = create(locator) as T
        },
    )
}
