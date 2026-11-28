package com.iptvhero.pro

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.ViewModelProvider
import com.iptvhero.pro.data.local.AppDatabase
import com.iptvhero.pro.data.repository.IptvRepository
import com.iptvhero.pro.ui.navigation.AppNavigation
import com.iptvhero.pro.ui.viewmodel.MainViewModel
import com.iptvhero.pro.ui.viewmodel.MainViewModelFactory
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {
    private lateinit var mainViewModel: MainViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val database = AppDatabase.getDatabase(applicationContext)
        val httpClient = OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 13) IPTVHeroProTV/6.7")
                    .header("Accept", "*/*")
                    .build()
                chain.proceed(req)
            }
            .build()

        val repository = IptvRepository(
            profileDao = database.profileDao(),
            channelDao = database.channelDao(),
            httpClient = httpClient
        )
        val factory = MainViewModelFactory(repository, applicationContext)
        mainViewModel = ViewModelProvider(this, factory)[MainViewModel::class.java]

        setContent {
            AppNavigation(
                viewModel = mainViewModel,
                onExitApp = { finish() }
            )
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val state = mainViewModel.uiState.value
        if (state.playbackPlaylistUrls.isNotEmpty() && (event?.repeatCount ?: 0) == 0) {
            when (keyCode) {
                KeyEvent.KEYCODE_CHANNEL_UP, KeyEvent.KEYCODE_MEDIA_NEXT -> {
                    mainViewModel.stepChannel(1)
                    return true
                }
                KeyEvent.KEYCODE_CHANNEL_DOWN, KeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
                    mainViewModel.stepChannel(-1)
                    return true
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }
}
