package dev.aliarslan.musvedde

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import dev.aliarslan.musvedde.ui.MainViewModel
import dev.aliarslan.musvedde.ui.file.FileEditorScreen
import dev.aliarslan.musvedde.ui.file.FileEditorViewModel
import dev.aliarslan.musvedde.ui.theme.MusveddeTheme

@AndroidEntryPoint
class FileEditorActivity : ComponentActivity() {

    private val main: MainViewModel by viewModels()
    private val viewModel: FileEditorViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val uri = intent?.data ?: return finish()
        viewModel.load(uri)
        setContent {
            val settings by main.settings.collectAsStateWithLifecycle()
            val loaded = settings ?: return@setContent
            MusveddeTheme(loaded) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    FileEditorScreen(viewModel, loaded, onClose = ::finish)
                }
            }
        }
    }

    companion object {
        fun intent(context: Context, uri: Uri) =
            Intent(context, FileEditorActivity::class.java)
                .setAction(Intent.ACTION_EDIT)
                .setData(uri)
                .addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                        Intent.FLAG_ACTIVITY_NEW_DOCUMENT,
                )
    }
}
