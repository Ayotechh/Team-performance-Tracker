package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.backup.BackupValidationResult
import com.example.data.local.TeamMemberEntity
import com.example.domain.calculator.WeekCalendarHelper
import com.example.domain.model.RankedMemberPerformance
import com.example.domain.model.WeekOption
import com.example.domain.model.WorkDay
import com.example.ui.theme.LocalTrackerPalette
import java.util.Locale

@Composable
fun DailyEntryDialog(
  member: RankedMemberPerformance,
  day: WorkDay,
  onSave: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = LocalTrackerPalette.current
  val existingValue = member.cells[day]?.value
  var textValue by remember(member.memberId, day) {
    mutableStateOf(
      existingValue?.let { String.format(Locale.US, "%.2f", it).trimEnd('0').trimEnd('.') } ?: "",
    )
  }
  var localError by remember { mutableStateOf<String?>(null) }
  val focusRequester = remember { FocusRequester() }

  LaunchedEffect(Unit) {
    focusRequester.requestFocus()
  }

  fun validateAndSave(input: String) {
    val clean = input.trim().replace("%", "")
    if (clean.isNotEmpty()) {
      val parsed = clean.toDoubleOrNull()
      if (parsed == null || parsed.isNaN() || parsed.isInfinite() || parsed < 0.0 || parsed > 10000.0) {
        localError = "Enter a valid percentage (0 to 10,000) or clear to leave blank."
        return
      }
    }
    onSave(clean)
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text("${member.memberCode} – ${day.fullName}")
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Enter daily performance percentage. Leave blank to keep this day unrecorded (0% counts as a recorded day).",
          style = MaterialTheme.typography.bodySmall,
          color = palette.textSecondary,
        )
        OutlinedTextField(
          value = textValue,
          onValueChange = {
            textValue = it
            localError = null
          },
          label = { Text("Performance (%)") },
          suffix = { Text("%") },
          singleLine = true,
          isError = localError != null,
          supportingText = localError?.let { err -> { Text(err) } },
          keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Decimal,
            imeAction = ImeAction.Done,
          ),
          keyboardActions = KeyboardActions(
            onDone = { validateAndSave(textValue) },
          ),
          modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .testTag("daily_entry_input"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(
            onClick = { validateAndSave("0") },
            modifier = Modifier.testTag("set_zero_percent_button"),
          ) {
            Text("Set 0%")
          }
          OutlinedButton(
            onClick = { validateAndSave("") },
            modifier = Modifier.testTag("clear_cell_button"),
          ) {
            Text("Clear (Blank)")
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { validateAndSave(textValue) },
        modifier = Modifier.testTag("save_daily_entry_button"),
      ) {
        Text("Save")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    },
  )
}

@Composable
fun TeamManagementDialog(
  activeMembers: List<TeamMemberEntity>,
  onAddMember: (String) -> Unit,
  onEditMember: (String, String) -> Unit,
  onRemoveMember: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = LocalTrackerPalette.current
  var newMemberCode by remember { mutableStateOf("") }
  var editingMember by remember { mutableStateOf<TeamMemberEntity?>(null) }
  var editCodeText by remember { mutableStateOf("") }
  var confirmingRemoval by remember { mutableStateOf<TeamMemberEntity?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Team Member Management") },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = "Adding an ID updates the active team and current report. Removing an ID hides it from future weeks while preserving historical records.",
          style = MaterialTheme.typography.bodySmall,
          color = palette.textSecondary,
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedTextField(
            value = newMemberCode,
            onValueChange = { newMemberCode = it.uppercase() },
            label = { Text("New ID (e.g. PAT1944)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
              capitalization = KeyboardCapitalization.Characters,
              imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(
              onDone = {
                if (newMemberCode.isNotBlank()) {
                  onAddMember(newMemberCode)
                  newMemberCode = ""
                }
              },
            ),
            modifier = Modifier
              .weight(1f)
              .testTag("add_member_input"),
          )
          Button(
            onClick = {
              onAddMember(newMemberCode)
              newMemberCode = ""
            },
            enabled = newMemberCode.isNotBlank(),
            modifier = Modifier.testTag("confirm_add_member_button"),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add member")
          }
        }

        HorizontalDivider(color = palette.border)

        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 280.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          items(activeMembers, key = { it.id }) { member ->
            Surface(
              color = palette.cardElevatedBg,
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, palette.border),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column {
                  Text(
                    text = member.memberCode,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                  )
                  if (member.isPrimaryUser) {
                    Text(
                      text = "Primary User",
                      style = MaterialTheme.typography.labelSmall,
                      color = palette.accentPrimary,
                    )
                  }
                }
                Row {
                  IconButton(
                    onClick = {
                      editingMember = member
                      editCodeText = member.memberCode
                    },
                    modifier = Modifier.testTag("edit_member_${member.memberCode}"),
                  ) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit ${member.memberCode}")
                  }
                  IconButton(
                    onClick = { confirmingRemoval = member },
                    modifier = Modifier.testTag("remove_member_${member.memberCode}"),
                  ) {
                    Icon(
                      Icons.Rounded.Delete,
                      contentDescription = "Remove ${member.memberCode}",
                      tint = MaterialTheme.colorScheme.error,
                    )
                  }
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text("Done")
      }
    },
  )

  editingMember?.let { member ->
    AlertDialog(
      onDismissRequest = { editingMember = null },
      title = { Text("Edit Team Member ID") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "All previous weekly records remain linked to this member.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
          )
          OutlinedTextField(
            value = editCodeText,
            onValueChange = { editCodeText = it.uppercase() },
            label = { Text("Member ID") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("edit_member_input"),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onEditMember(member.id, editCodeText)
            editingMember = null
          },
          modifier = Modifier.testTag("confirm_edit_member_button"),
        ) {
          Text("Save")
        }
      },
      dismissButton = {
        TextButton(onClick = { editingMember = null }) {
          Text("Cancel")
        }
      },
    )
  }

  confirmingRemoval?.let { member ->
    AlertDialog(
      onDismissRequest = { confirmingRemoval = null },
      title = { Text("Remove ${member.memberCode}?") },
      text = {
        Text(
          "This removes ${member.memberCode} from the active team and future newly created reports. Previous weekly reports and historical rankings remain preserved.",
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onRemoveMember(member.id)
            confirmingRemoval = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.testTag("confirm_remove_member_button"),
        ) {
          Text("Remove")
        }
      },
      dismissButton = {
        TextButton(onClick = { confirmingRemoval = null }) {
          Text("Cancel")
        }
      },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewWeeklyReportDialog(
  initialYear: Int,
  initialMonth: Int,
  availableYears: List<Int>,
  existingStartDates: Set<String>,
  onCreateWeek: (WeekOption) -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = LocalTrackerPalette.current
  var chosenYear by remember { mutableIntStateOf(initialYear) }
  var chosenMonth by remember { mutableIntStateOf(initialMonth) }
  val weeks = remember(chosenYear, chosenMonth) {
    WeekCalendarHelper.getWeeksForMonth(chosenYear, chosenMonth)
  }
  var selectedWeek by remember(weeks) {
    mutableStateOf(weeks.firstOrNull { it.startDateIso !in existingStartDates } ?: weeks.firstOrNull())
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Create New Weekly Report") },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "Each reporting week (Monday–Saturday) saves independently and never overwrites existing reports.",
          style = MaterialTheme.typography.bodySmall,
          color = palette.textSecondary,
        )

        Text("Year", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          availableYears.forEach { year ->
            OutlinedButton(
              onClick = { chosenYear = year },
              border = if (chosenYear == year) BorderStroke(2.dp, palette.accentPrimary) else BorderStroke(1.dp, palette.border),
            ) {
              Text(year.toString())
            }
          }
        }

        Text("Month", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          (1..12).forEach { month ->
            OutlinedButton(
              onClick = { chosenMonth = month },
              border = if (chosenMonth == month) BorderStroke(2.dp, palette.accentPrimary) else BorderStroke(1.dp, palette.border),
            ) {
              Text(WeekCalendarHelper.shortMonthName(month))
            }
          }
        }

        Text("Select Week (Mon – Sat)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          weeks.forEach { week ->
            val alreadyExists = week.startDateIso in existingStartDates
            val isSelected = selectedWeek?.startDateIso == week.startDateIso
            Surface(
              onClick = { selectedWeek = week },
              color = if (isSelected) palette.accentContainer else palette.cardElevatedBg,
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) palette.accentPrimary else palette.border,
              ),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column {
                  Text(week.displayTitle, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                  Text(week.dateRangeLabel, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
                if (alreadyExists) {
                  Text(
                    text = "Exists",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.offlineText,
                  )
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      val target = selectedWeek
      val alreadyExists = target != null && target.startDateIso in existingStartDates
      Button(
        onClick = { if (target != null) onCreateWeek(target) },
        enabled = target != null && !alreadyExists,
        modifier = Modifier.testTag("confirm_create_week_button"),
      ) {
        Text(if (alreadyExists) "Already Exists" else "Create Report")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    },
  )
}

@Composable
fun BackupAndRestoreDialog(
  onExportJson: () -> Unit,
  onImportJson: () -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = LocalTrackerPalette.current
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Backup & Restoration (Offline)") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
          color = palette.offlineBg,
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(1.dp, palette.offlineText.copy(alpha = 0.35f)),
        ) {
          Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Icon(Icons.Rounded.Warning, contentDescription = null, tint = palette.offlineText, modifier = Modifier.size(18.dp))
            Text(
              text = "All records are stored locally on this device (no cloud sync). Uninstalling the app or clearing app storage removes local records, so occasional JSON backups are recommended.",
              style = MaterialTheme.typography.bodySmall,
              color = palette.offlineText,
            )
          }
        }

        Button(
          onClick = onExportJson,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("export_json_backup_button"),
        ) {
          Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Export Full JSON Backup")
        }

        OutlinedButton(
          onClick = onImportJson,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("import_json_backup_button"),
        ) {
          Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Import JSON Backup")
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text("Close")
      }
    },
  )
}

@Composable
fun ConfirmBackupRestoreDialog(
  validation: BackupValidationResult.Valid,
  onReplaceAll: () -> Unit,
  onMerge: () -> Unit,
  onCancel: () -> Unit,
) {
  val palette = LocalTrackerPalette.current
  AlertDialog(
    onDismissRequest = onCancel,
    title = { Text("Restore Backup?") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Validated backup exported on ${validation.exportedAtIso}:")
        Text("• ${validation.membersCount} team member(s)", style = MaterialTheme.typography.bodyMedium)
        Text("• ${validation.reportsCount} weekly report(s)", style = MaterialTheme.typography.bodyMedium)
        Text("• ${validation.entriesCount} daily performance entry(s)", style = MaterialTheme.typography.bodyMedium)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "Choose how to restore without silently overwriting data:",
          style = MaterialTheme.typography.bodySmall,
          color = palette.textSecondary,
        )
      }
    },
    confirmButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          onClick = onMerge,
          modifier = Modifier.testTag("confirm_merge_backup_button"),
        ) {
          Text("Merge")
        }
        Button(
          onClick = onReplaceAll,
          colors = ButtonDefaults.buttonColors(containerColor = palette.accentPrimary),
          modifier = Modifier.testTag("confirm_replace_backup_button"),
        ) {
          Text("Replace All")
        }
      }
    },
    dismissButton = {
      TextButton(onClick = onCancel) {
        Text("Cancel")
      }
    },
  )
}

@Composable
fun PngExportPreviewDialog(
  bitmap: Bitmap,
  savedLocationLabel: String?,
  onSaveCopyAs: () -> Unit,
  onSharePng: () -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = LocalTrackerPalette.current
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Weekly Report PNG Ready") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (savedLocationLabel != null) {
          Text(
            text = "Saved offline to: $savedLocationLabel",
            style = MaterialTheme.typography.bodySmall,
            color = palette.accentPrimary,
            fontWeight = FontWeight.SemiBold,
          )
        }
        Surface(
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(1.dp, palette.border),
        ) {
          Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "Exported weekly report PNG preview",
            contentScale = ContentScale.Fit,
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(max = 260.dp),
          )
        }
      }
    },
    confirmButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          onClick = onSaveCopyAs,
          modifier = Modifier.testTag("save_png_as_button"),
        ) {
          Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Save As")
        }
        Button(
          onClick = onSharePng,
          modifier = Modifier.testTag("share_png_button"),
        ) {
          Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Share")
        }
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Close")
      }
    },
  )
}
