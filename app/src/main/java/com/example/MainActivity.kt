package com.example

import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.export.ReportPngExporter
import com.example.ui.screens.WeeklyTrackerDashboardScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.TrackerViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val viewModel: TrackerViewModel = viewModel()
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      MyApplicationTheme(darkTheme = uiState.isDarkMode) {
        val scope = rememberCoroutineScope()
        var pendingPngBitmap by remember { mutableStateOf<Bitmap?>(null) }

        val exportBackupLauncher = rememberLauncherForActivityResult(
          contract = ActivityResultContracts.CreateDocument("application/json"),
        ) { uri ->
          if (uri != null) {
            scope.launch {
              try {
                val json = withContext(Dispatchers.IO) { viewModel.exportBackupJson() }
                withContext(Dispatchers.IO) {
                  contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(json.toByteArray(Charsets.UTF_8))
                    stream.flush()
                  } ?: error("Unable to open backup destination")
                }
                viewModel.showInfoMessage("JSON backup exported successfully.")
              } catch (e: Exception) {
                viewModel.showErrorMessage("Backup export failed: ${e.message ?: "unknown error"}")
              }
            }
          }
        }

        val importBackupLauncher = rememberLauncherForActivityResult(
          contract = ActivityResultContracts.OpenDocument(),
        ) { uri ->
          if (uri != null) {
            scope.launch {
              try {
                val json = withContext(Dispatchers.IO) {
                  contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                    it.readText()
                  } ?: ""
                }
                viewModel.parseBackupJson(json)
              } catch (e: Exception) {
                viewModel.showErrorMessage("Could not read backup file: ${e.message ?: "unknown error"}")
              }
            }
          }
        }

        val savePngAsLauncher = rememberLauncherForActivityResult(
          contract = ActivityResultContracts.CreateDocument("image/png"),
        ) { uri ->
          val bitmap = pendingPngBitmap
          pendingPngBitmap = null
          if (uri != null && bitmap != null) {
            scope.launch {
              try {
                withContext(Dispatchers.IO) {
                  contentResolver.openOutputStream(uri)?.use { stream ->
                    ReportPngExporter.writeBitmapToStream(bitmap, stream)
                  } ?: error("Unable to open PNG destination")
                }
                viewModel.showInfoMessage("PNG report saved successfully.")
              } catch (e: Exception) {
                viewModel.showErrorMessage("Could not save PNG: ${e.message ?: "unknown error"}")
              }
            }
          }
        }

        WeeklyTrackerDashboardScreen(
          uiState = uiState,
          viewModel = viewModel,
          onExportJsonBackup = {
            val stamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            exportBackupLauncher.launch("team_performance_backup_$stamp.json")
          },
          onImportJsonBackup = {
            importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
          },
          onDownloadPng = {
            val bitmap = viewModel.renderCurrentReportBitmap()
            if (bitmap == null) {
              viewModel.showErrorMessage("No active weekly report to export.")
              null
            } else {
              val fileName = viewModel.buildPngFileName()
              val saved = ReportPngExporter.savePngToMediaStoreOrAppStorage(
                context = this@MainActivity,
                fileName = fileName,
                bitmap = bitmap,
              )
              saved.fold(
                onSuccess = { (_, label) ->
                  viewModel.showInfoMessage("PNG exported offline ($label).")
                  bitmap to label
                },
                onFailure = {
                  bitmap to null
                },
              )
            }
          },
          onSavePngCopyAs = { bitmap ->
            pendingPngBitmap = bitmap
            savePngAsLauncher.launch(viewModel.buildPngFileName())
          },
          onSharePng = { bitmap ->
            val fileName = viewModel.buildPngFileName()
            ReportPngExporter.savePngToShareCache(this@MainActivity, fileName, bitmap)
              .onSuccess { uri ->
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                  type = "image/png"
                  putExtra(Intent.EXTRA_STREAM, uri)
                  addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                startActivity(Intent.createChooser(shareIntent, "Share Weekly Report PNG"))
              }
              .onFailure { err ->
                viewModel.showErrorMessage("Share failed: ${err.message ?: "unknown error"}")
              }
          },
        )
      }
    }
  }
}
