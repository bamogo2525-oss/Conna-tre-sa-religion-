package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.SentiersRepository
import com.example.data.messaging.MessagingRepository
import com.example.data.AuthenticationRepository
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.MessagingViewModel
import com.example.ui.viewmodel.SpiritualPracticeViewModel

class ViewModelFactory(
    private val sentiersRepository: SentiersRepository,
    private val messagingRepository: MessagingRepository,
    private val authenticationRepository: AuthenticationRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(MainViewModel::class.java) -> {
                @Suppress("UNCHECKED_CAST")
                MainViewModel(sentiersRepository) as T
            }
            modelClass.isAssignableFrom(MessagingViewModel::class.java) -> {
                @Suppress("UNCHECKED_CAST")
                MessagingViewModel(messagingRepository) as T
            }
            modelClass.isAssignableFrom(AuthViewModel::class.java) -> {
                @Suppress("UNCHECKED_CAST")
                AuthViewModel(authenticationRepository) as T
            }
            modelClass.isAssignableFrom(SpiritualPracticeViewModel::class.java) -> {
                @Suppress("UNCHECKED_CAST")
                SpiritualPracticeViewModel(sentiersRepository) as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
