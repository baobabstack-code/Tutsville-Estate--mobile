package com.example.tutsville.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.tutsville.data.model.*
import com.example.ui.theme.*

internal fun resolveDocumentMeta(context: Context, uri: Uri): ContractDocumentMeta {
  try {
    context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
  } catch (_: SecurityException) {
  } catch (_: Exception) {
  }
  var fileName = "Attached Document"
  try {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
      if (cursor.moveToFirst()) {
        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (idx >= 0) {
          cursor.getString(idx)?.takeIf { it.isNotBlank() }?.let { fileName = it }
        }
      }
    }
  } catch (_: Exception) {
  }
  val mime = try {
    context.contentResolver.getType(uri).orEmpty()
  } catch (_: Exception) {
    ""
  }
  return ContractDocumentMeta(
    fileName = fileName,
    contentUri = uri.toString(),
    mimeType = mime,
    attachedAt = EstateDateUtils.todayDisplay()
  )
}

internal fun openAttachedDocument(context: Context, doc: ContractDocumentMeta) {
  if (doc.contentUri.isBlank()) {
    Toast.makeText(context, "Document URI unavailable.", Toast.LENGTH_SHORT).show()
    return
  }
  try {
    val uri = Uri.parse(doc.contentUri)
    val intent = Intent(Intent.ACTION_VIEW).apply {
      setDataAndType(uri, doc.mimeType.ifBlank { "*/*" })
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Open ${doc.fileName}"))
  } catch (_: ActivityNotFoundException) {
    Toast.makeText(context, "No viewer app found for ${doc.fileName}.", Toast.LENGTH_SHORT).show()
  } catch (_: Exception) {
    Toast.makeText(context, "Could not open ${doc.fileName}.", Toast.LENGTH_SHORT).show()
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportCaseDialog(
  initialLocation: String = "",
  isTenant: Boolean = false,
  availableUnits: List<PropertyItem> = emptyList(),
  caseDisciplines: List<String> = EstateConfigOptions.DEFAULT_CASE_DISCIPLINES,
  onSaveCaseDisciplines: ((List<String>) -> Unit)? = null,
  onDismiss: () -> Unit,
  onSubmit: (
    title: String,
    desc: String,
    category: CaseCategory,
    priority: CasePriority,
    location: String,
    preferredDate: String?,
    categoryLabel: String
  ) -> Unit
) {
  val effectiveDisciplines = remember(caseDisciplines) {
    caseDisciplines.ifEmpty { EstateConfigOptions.DEFAULT_CASE_DISCIPLINES }
  }
  val residentLockedUnit = remember(isTenant, initialLocation) {
    if (isTenant) initialLocation.trim().ifBlank { "Assigned Unit" } else ""
  }
  var title by remember { mutableStateOf("") }
  var description by remember { mutableStateOf("") }
  var location by remember(isTenant, initialLocation) {
    mutableStateOf(
      if (isTenant) initialLocation.trim().ifBlank { "Assigned Unit" }
      else initialLocation.trim().ifBlank { "Estate Wide" }
    )
  }
  var locationExpanded by remember { mutableStateOf(false) }
  var selectedDiscipline by remember(effectiveDisciplines) {
    mutableStateOf(effectiveDisciplines.firstOrNull() ?: CaseCategory.PLUMBING.label)
  }
  var disciplineExpanded by remember { mutableStateOf(false) }
  var showManageDisciplines by remember { mutableStateOf(false) }
  var priority by remember { mutableStateOf(CasePriority.MEDIUM) }
  var preferredDate by remember { mutableStateOf("") }
  var showPreferredDatePicker by remember { mutableStateOf(false) }

  if (showManageDisciplines && !isTenant && onSaveCaseDisciplines != null) {
    ManageOptionsSubDialog(
      title = "Manage Case Disciplines",
      options = effectiveDisciplines,
      placeholder = "e.g., Pool & Spa, Smart Locks",
      minItems = 1,
      saveButtonLabel = "Save Disciplines",
      onDismiss = { showManageDisciplines = false },
      onSave = { updated ->
        onSaveCaseDisciplines(updated)
        if (updated.isNotEmpty() && updated.none { it.equals(selectedDiscipline, ignoreCase = true) }) {
          selectedDiscipline = updated.first()
        }
        showManageDisciplines = false
      }
    )
  }

  if (showPreferredDatePicker) {
    val todayKey = remember { EstateDateUtils.todayKey() }
    val todayUtcMillis = remember(todayKey) {
      val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply {
        timeZone = java.util.TimeZone.getTimeZone("UTC")
      }
      fmt.parse(todayKey)?.time ?: System.currentTimeMillis()
    }
    val datePickerState = rememberDatePickerState(
      initialSelectedDateMillis = todayUtcMillis,
      selectableDates = object : SelectableDates {
        override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis >= todayUtcMillis
      }
    )
    DatePickerDialog(
      onDismissRequest = { showPreferredDatePicker = false },
      confirmButton = {
        TextButton(onClick = {
          datePickerState.selectedDateMillis?.let { millis ->
            val fmt = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.US).apply {
              timeZone = java.util.TimeZone.getTimeZone("UTC")
            }
            preferredDate = fmt.format(java.util.Date(millis))
          }
          showPreferredDatePicker = false
        }) { Text("Select", color = TutsvillePrimary, fontWeight = FontWeight.Bold) }
      },
      dismissButton = {
        TextButton(onClick = { showPreferredDatePicker = false }) { Text("Cancel") }
      }
    ) { DatePicker(state = datePickerState) }
  }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = TutsvilleCardBg,
      border = BorderStroke(1.dp, TutsvilleOutline),
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 16.dp)
        .testTag("dialog_report_case")
    ) {
      Column(
        modifier = Modifier
          .padding(20.dp)
          .verticalScroll(rememberScrollState())
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "Report Case",
            style = MaterialTheme.typography.titleLarge.copy(
              fontFamily = FontFamily.Serif,
              fontWeight = FontWeight.Bold,
              color = TutsvillePrimary
            )
          )
          IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Default.Close, contentDescription = "Close", tint = TutsvilleOnSurfaceVariant)
          }
        }
        Text(
          text = "Log a residential case or maintenance work order",
          style = MaterialTheme.typography.bodySmall.copy(color = TutsvilleOnSurfaceVariant)
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Summary *") },
          placeholder = { Text("Brief summary of the issue...") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("case_title_input"),
          shape = RoundedCornerShape(10.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (isTenant) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = TutsvilleBackground,
            border = BorderStroke(1.dp, TutsvilleOutline),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("case_location_input")
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Default.Home,
                contentDescription = "Assigned Unit",
                tint = TutsvillePrimary,
                modifier = Modifier.size(20.dp)
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Location / Assigned Unit",
                  style = MaterialTheme.typography.labelSmall.copy(
                    color = TutsvilleOnSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                  )
                )
                Text(
                  text = residentLockedUnit,
                  style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = TutsvillePrimary
                  )
                )
                Text(
                  text = "All cases are automatically tied to your assigned unit",
                  style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.sp,
                    color = TutsvilleSecondary
                  )
                )
              }
              Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = "Locked to assigned unit",
                tint = TutsvilleOnSurfaceVariant,
                modifier = Modifier.size(16.dp)
              )
            }
          }
        } else {
          ExposedDropdownMenuBox(
            expanded = locationExpanded,
            onExpandedChange = { locationExpanded = !locationExpanded },
            modifier = Modifier.fillMaxWidth()
          ) {
            OutlinedTextField(
              value = location.ifBlank { "Estate Wide" },
              onValueChange = {},
              readOnly = true,
              label = { Text("Location / Unit (Optional)") },
              trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = locationExpanded) },
              supportingText = {
                Text(
                  text = "Choose an existing unit or leave on Estate Wide",
                  fontSize = 11.sp,
                  color = TutsvilleOnSurfaceVariant
                )
              },
              singleLine = true,
              modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                .fillMaxWidth()
                .testTag("case_location_input"),
              shape = RoundedCornerShape(10.dp)
            )
            ExposedDropdownMenu(
              expanded = locationExpanded,
              onDismissRequest = { locationExpanded = false }
            ) {
              DropdownMenuItem(
                text = {
                  Column {
                    Text("Estate Wide (Default)", fontWeight = FontWeight.SemiBold)
                    Text("General estate issue not tied to a single unit", fontSize = 11.sp, color = TutsvilleOnSurfaceVariant)
                  }
                },
                leadingIcon = { Icon(Icons.Default.Apartment, contentDescription = null, tint = TutsvilleSecondary) },
                onClick = {
                  location = "Estate Wide"
                  locationExpanded = false
                }
              )
              availableUnits.forEach { prop ->
                DropdownMenuItem(
                  text = {
                    Column {
                      Text(prop.unitNumber, fontWeight = FontWeight.SemiBold)
                      val residentHint = prop.assignedTenant?.name?.takeIf { it.isNotBlank() }
                        ?.let { " · Resident: $it" } ?: " · ${prop.status.label}"
                      Text(
                        text = "${prop.pavilionWing.ifBlank { "Estate Wing" }}$residentHint",
                        fontSize = 11.sp,
                        color = TutsvilleOnSurfaceVariant
                      )
                    }
                  },
                  leadingIcon = { Icon(Icons.Default.Home, contentDescription = null, tint = TutsvillePrimary) },
                  onClick = {
                    location = prop.unitNumber
                    locationExpanded = false
                  }
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "Category Discipline",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = TutsvillePrimary)
          )
          if (!isTenant && onSaveCaseDisciplines != null) {
            TextButton(
              onClick = { showManageDisciplines = true },
              modifier = Modifier.heightIn(min = 48.dp).testTag("btn_manage_case_disciplines")
            ) {
              Icon(Icons.Default.Tune, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(15.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Manage Discipline", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GoldAccent)
            }
          }
        }
        ExposedDropdownMenuBox(
          expanded = disciplineExpanded,
          onExpandedChange = { disciplineExpanded = !disciplineExpanded }
        ) {
          OutlinedTextField(
            value = selectedDiscipline,
            onValueChange = {},
            readOnly = true,
            label = { Text("Select Category Discipline") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = disciplineExpanded) },
            singleLine = true,
            modifier = Modifier
              .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
              .fillMaxWidth()
              .testTag("dropdown_case_discipline"),
            shape = RoundedCornerShape(10.dp)
          )
          ExposedDropdownMenu(
            expanded = disciplineExpanded,
            onDismissRequest = { disciplineExpanded = false }
          ) {
            effectiveDisciplines.forEach { option ->
              DropdownMenuItem(
                text = { Text(option) },
                onClick = {
                  selectedDiscipline = option
                  disciplineExpanded = false
                }
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
          text = "Priority Level (SLA Window)",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = TutsvillePrimary)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          CasePriority.values().forEach { prio ->
            val isSel = prio == priority
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = if (isSel) TutsvilleSecondary else TutsvilleBackground,
              border = BorderStroke(1.dp, if (isSel) TutsvilleSecondary else TutsvilleOutline),
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .clickable { priority = prio }
            ) {
              Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                Text(
                  text = prio.name.take(3),
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = if (isSel) Color.White else TutsvilleOnSurfaceVariant
                  ),
                  textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(14.dp))
        OutlinedTextField(
          value = preferredDate,
          onValueChange = {},
          readOnly = true,
          label = { Text("Preferred Completion Date (Optional)") },
          placeholder = { Text("Tap calendar icon to pick a target date") },
          trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
              if (preferredDate.isNotBlank()) {
                IconButton(onClick = { preferredDate = "" }, modifier = Modifier.size(40.dp)) {
                  Icon(Icons.Default.Clear, contentDescription = "Clear Date", tint = TutsvilleOnSurfaceVariant, modifier = Modifier.size(18.dp))
                }
              }
              IconButton(onClick = { showPreferredDatePicker = true }, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Default.CalendarMonth, contentDescription = "Pick Preferred Completion Date", tint = TutsvillePrimary)
              }
            }
          },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .clickable { showPreferredDatePicker = true }
            .testTag("case_preferred_date_input"),
          shape = RoundedCornerShape(10.dp)
        )

        Spacer(modifier = Modifier.height(14.dp))
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("Detailed Description") },
          placeholder = { Text("Describe symptoms, affected equipment, or access notes...") },
          modifier = Modifier
            .fillMaxWidth()
            .height(100.dp)
            .testTag("case_description_input"),
          shape = RoundedCornerShape(10.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        Button(
          onClick = {
            if (title.trim().length >= 3) {
              val resolvedLoc = if (isTenant) residentLockedUnit else location.trim().ifBlank { "Estate Wide" }
              onSubmit(
                title.trim(),
                description.trim(),
                CaseCategory.fromLabel(selectedDiscipline),
                priority,
                resolvedLoc,
                preferredDate.trim().takeIf { it.isNotBlank() },
                selectedDiscipline
              )
            }
          },
          enabled = title.trim().length >= 3,
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(containerColor = TutsvillePrimary),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("submit_case_button")
        ) {
          Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Submit Case", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
      }
    }
  }
}

@Composable
fun AddCaseNoteDialog(
  caseItem: CaseItem,
  onDismiss: () -> Unit,
  onSaveNote: (noteText: String) -> Unit
) {
  var noteText by remember { mutableStateOf("") }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = TutsvilleCardBg,
      border = BorderStroke(1.dp, TutsvilleOutline),
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 16.dp)
        .testTag("dialog_add_case_note")
    ) {
      Column(
        modifier = Modifier
          .padding(20.dp)
          .verticalScroll(rememberScrollState())
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Add Case Note",
              style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                color = TutsvillePrimary
              )
            )
            Text(
              text = "#${caseItem.id} • ${caseItem.title}",
              style = MaterialTheme.typography.bodySmall.copy(color = TutsvilleSecondary)
            )
          }
          IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Default.Close, contentDescription = "Close")
          }
        }

        if (caseItem.notes.isNotEmpty()) {
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = "Chronological Notes (${caseItem.notes.size})",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = TutsvillePrimary)
          )
          Spacer(modifier = Modifier.height(6.dp))
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            caseItem.notes.forEach { n ->
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = TutsvilleBackground,
                border = BorderStroke(1.dp, TutsvilleOutline),
                modifier = Modifier.fillMaxWidth()
              ) {
                Column(modifier = Modifier.padding(10.dp)) {
                  Text(
                    text = n.text,
                    style = MaterialTheme.typography.bodySmall.copy(color = TutsvilleOnBackground)
                  )
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = "${n.authorName.ifBlank { "Manager" }} • ${n.createdAt}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, color = TutsvilleOnSurfaceVariant)
                  )
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(14.dp))
        OutlinedTextField(
          value = noteText,
          onValueChange = { noteText = it },
          label = { Text("Manager Note *") },
          placeholder = { Text("Append inspection outcome, contractor update, or resident follow-up...") },
          minLines = 3,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("add_case_note_input"),
          shape = RoundedCornerShape(10.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))
        Button(
          onClick = {
            if (noteText.trim().isNotEmpty()) {
              onSaveNote(noteText.trim())
            }
          },
          enabled = noteText.trim().isNotEmpty(),
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(containerColor = TutsvillePrimary),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("submit_case_note_button")
        ) {
          Icon(Icons.Default.NoteAdd, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Append Note", fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
fun AssignVendorDialog(
  caseItem: CaseItem,
  vendors: List<VendorItem>,
  onDismiss: () -> Unit,
  onAssign: (vendorId: String) -> Unit,
  onAddNewVendor: (() -> Unit)? = null
) {
  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = TutsvilleCardBg,
      border = BorderStroke(1.dp, TutsvilleOutline),
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 20.dp)
    ) {
      Column(modifier = Modifier.padding(20.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column {
            Text(
              text = "Assign Contractor",
              style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                color = TutsvillePrimary
              )
            )
            Text(
              text = "Case #${caseItem.id} • ${caseItem.effectiveCategoryLabel}",
              style = MaterialTheme.typography.bodySmall.copy(color = TutsvilleSecondary)
            )
          }
          IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Default.Close, contentDescription = "Close")
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = caseItem.title,
          style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
        )
        Text(
          text = "Location: ${caseItem.location} • SLA: ${caseItem.priority.label}",
          style = MaterialTheme.typography.bodySmall.copy(color = TutsvilleOnSurfaceVariant)
        )

        Spacer(modifier = Modifier.height(16.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "Approved Vetted Contractors",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = TutsvillePrimary)
          )
          if (onAddNewVendor != null) {
            TextButton(
              onClick = onAddNewVendor,
              contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
              modifier = Modifier.testTag("assign_dialog_add_vendor_button")
            ) {
              Icon(Icons.Default.Add, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(14.dp))
              Spacer(modifier = Modifier.width(3.dp))
              Text("+ Register New", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GoldAccent)
            }
          }
        }
        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 280.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          if (onAddNewVendor != null) {
            item {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = GoldAccent.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable { onAddNewVendor() }
                  .testTag("assign_dialog_register_new_contractor_card")
              ) {
                Row(
                  modifier = Modifier.padding(10.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Surface(
                    shape = CircleShape,
                    color = GoldAccent.copy(alpha = 0.2f),
                    modifier = Modifier.size(32.dp)
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(Icons.Default.PersonAdd, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(16.dp))
                    }
                  }
                  Spacer(modifier = Modifier.width(10.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "+ Onboard New Contractor",
                      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = TutsvillePrimary, fontSize = 13.sp)
                    )
                    Text(
                      text = "Add specialty, phone, and SLA response time",
                      style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp, color = TutsvilleOnSurfaceVariant)
                    )
                  }
                  Icon(Icons.Default.ChevronRight, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(18.dp))
                }
              }
            }
          }

          items(vendors) { vendor ->
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = TutsvilleBackground,
              border = BorderStroke(1.dp, TutsvilleOutline),
              modifier = Modifier
                .fillMaxWidth()
                .clickable { onAssign(vendor.id) }
                .testTag("vendor_item_${vendor.id.lowercase()}")
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = vendor.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = TutsvillePrimary)
                  )
                  Text(
                    text = "Discipline: ${vendor.effectiveDiscipline} • Lead: ${vendor.leadTech.ifBlank { "N/A" }}",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, color = TutsvilleOnSurfaceVariant)
                  )
                  Text(
                    text = "${vendor.activeJobsCount} active jobs",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, color = TutsvilleSecondary)
                  )
                }
                Button(
                  onClick = { onAssign(vendor.id) },
                  shape = RoundedCornerShape(8.dp),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                  colors = ButtonDefaults.buttonColors(containerColor = TutsvillePrimary),
                  modifier = Modifier.heightIn(min = 48.dp)
                ) {
                  Text("Dispatch", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookFacilitySheet(
  facility: Facility,
  initialDate: String = EstateDateUtils.todayDisplay(),
  isSubmitting: Boolean = false,
  availabilityKey: Any? = null,
  isWindowAvailable: (date: String, startHour: Int, durationHours: Int) -> Boolean = { _, _, _ -> true },
  onDismiss: () -> Unit,
  onConfirm: (date: String, startHour: Int, durationHours: Int, guests: Int, notes: String) -> Unit
) {
  val todayKey = remember { EstateDateUtils.todayKey() }
  val todayDisp = remember { EstateDateUtils.todayDisplay() }
  val tomorrowDisp = remember { EstateDateUtils.offsetDisplay(1) }
  val dayAfterDisp = remember { EstateDateUtils.offsetDisplay(2) }

  val safeInitialDate = remember(initialDate, todayKey, todayDisp) {
    val initKey = EstateDateUtils.toDateKey(initialDate)
    if (initKey != null && initKey >= todayKey) EstateDateUtils.displayFromKey(initKey) else todayDisp
  }

  var selectedDate by remember(facility.id, safeInitialDate) { mutableStateOf(safeInitialDate) }
  val dateChoices = remember(selectedDate, todayDisp, tomorrowDisp, dayAfterDisp) {
    val defaults = listOf(todayDisp, tomorrowDisp, dayAfterDisp)
    val selectedKey = EstateDateUtils.toDateKey(selectedDate)
    val alreadyInDefaults = defaults.any { EstateDateUtils.toDateKey(it) == selectedKey }
    if (alreadyInDefaults) defaults.distinct() else listOf(selectedDate, todayDisp, tomorrowDisp).distinct()
  }

  val hasConfiguredSlots = remember(facility.allowedSlots) {
    facility.allowedSlots.any { it.trim().isNotEmpty() }
  }

  val startHourOptions = remember { (8..20).toList() }
  val durationOptions = remember { listOf(1, 2, 3) }
  var selectedStartHour by remember(facility.id) { mutableIntStateOf(9) }
  var selectedDurationHours by remember(facility.id) { mutableIntStateOf(1) }
  var startDropdownExpanded by remember { mutableStateOf(false) }
  var durationDropdownExpanded by remember { mutableStateOf(false) }
  var showDatePicker by remember { mutableStateOf(false) }

  val safeCapacity = facility.capacity.coerceAtLeast(1)
  var guestCount by remember(facility.id, safeCapacity) { mutableIntStateOf(minOf(4, safeCapacity)) }
  var specialNotes by remember(facility.id) { mutableStateOf("") }

  @Suppress("UNUSED_EXPRESSION")
  availabilityKey
  val isSelectedWindowAvailable = hasConfiguredSlots && isWindowAvailable(selectedDate, selectedStartHour, selectedDurationHours)
  val selectedWindowLabel = EstateDateUtils.formatHourWindow(selectedStartHour, selectedDurationHours)
  val canConfirm = !isSubmitting && hasConfiguredSlots && isSelectedWindowAvailable

  if (showDatePicker) {
    val todayUtcMillis = remember(todayKey) {
      val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply {
        timeZone = java.util.TimeZone.getTimeZone("UTC")
      }
      fmt.parse(todayKey)?.time ?: System.currentTimeMillis()
    }
    val initialSelectedUtcMillis = remember(selectedDate, todayUtcMillis) {
      val selKey = EstateDateUtils.toDateKey(selectedDate)
      val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply {
        timeZone = java.util.TimeZone.getTimeZone("UTC")
      }
      (selKey?.let { fmt.parse(it)?.time } ?: todayUtcMillis).coerceAtLeast(todayUtcMillis)
    }
    val datePickerState = rememberDatePickerState(
      initialSelectedDateMillis = initialSelectedUtcMillis,
      selectableDates = object : SelectableDates {
        override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis >= todayUtcMillis
      }
    )
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(onClick = {
          datePickerState.selectedDateMillis?.let { millis ->
            val fmt = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.US).apply {
              timeZone = java.util.TimeZone.getTimeZone("UTC")
            }
            selectedDate = fmt.format(java.util.Date(millis))
          }
          showDatePicker = false
        }) {
          Text("Select", color = TutsvillePrimary, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) {
          Text("Cancel", color = TutsvilleOnSurfaceVariant)
        }
      }
    ) {
      DatePicker(state = datePickerState)
    }
  }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = TutsvilleCardBg,
      border = BorderStroke(1.dp, TutsvilleOutline),
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 16.dp)
        .testTag("dialog_book_facility")
    ) {
      Column(
        modifier = Modifier
          .padding(20.dp)
          .verticalScroll(rememberScrollState())
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Request Amenity",
              style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                color = TutsvillePrimary
              )
            )
            Text(
              text = facility.name,
              style = MaterialTheme.typography.bodyMedium.copy(color = TutsvilleSecondary, fontWeight = FontWeight.SemiBold)
            )
          }
          IconButton(
            onClick = onDismiss,
            enabled = !isSubmitting,
            modifier = Modifier.size(48.dp)
          ) {
            Icon(Icons.Default.Close, contentDescription = "Close")
          }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "Max Capacity: $safeCapacity guests • Location: ${facility.location}",
          style = MaterialTheme.typography.bodySmall.copy(color = TutsvilleOnSurfaceVariant)
        )

        Spacer(modifier = Modifier.height(14.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "Select Date ($selectedDate)",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = TutsvillePrimary)
          )
          TextButton(
            onClick = { showDatePicker = true },
            enabled = !isSubmitting,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            modifier = Modifier.heightIn(min = 48.dp)
          ) {
            Icon(Icons.Default.CalendarMonth, contentDescription = "Pick Calendar Date", tint = GoldAccent, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Pick Date", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GoldAccent)
          }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          dateChoices.forEach { d ->
            val sel = EstateDateUtils.toDateKey(d) == EstateDateUtils.toDateKey(selectedDate)
            val chipLabel = EstateDateUtils.shortChipLabelFromDisplay(d).substringBefore(" (")
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = if (sel) TutsvillePrimary else TutsvilleBackground,
              border = BorderStroke(1.dp, if (sel) TutsvillePrimary else TutsvilleOutline),
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .clickable(enabled = !isSubmitting) { selectedDate = d }
            ) {
              Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)) {
                Text(
                  text = chipLabel,
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                    color = if (sel) Color.White else TutsvilleOnSurfaceVariant
                  ),
                  maxLines = 1,
                  overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                  textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (!hasConfiguredSlots) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = StatusPendingBg,
            border = BorderStroke(1.dp, Color(0xFFF2DCAE)),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("amenity_no_slots_notice")
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Default.Schedule,
                contentDescription = null,
                tint = StatusPendingText,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "No time slots have been configured for this amenity yet. Estate Management must add bookable hours before reservations can be requested.",
                style = MaterialTheme.typography.bodySmall.copy(color = StatusPendingText, fontSize = 11.sp)
              )
            }
          }
        } else {
          Text(
            text = "Hourly Reservation Window",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = TutsvillePrimary)
          )
          Spacer(modifier = Modifier.height(6.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            ExposedDropdownMenuBox(
              expanded = startDropdownExpanded,
              onExpandedChange = { if (!isSubmitting) startDropdownExpanded = !startDropdownExpanded },
              modifier = Modifier.weight(1.2f)
            ) {
              OutlinedTextField(
                value = EstateDateUtils.formatHourLabel(selectedStartHour),
                onValueChange = {},
                readOnly = true,
                label = { Text("Start Time") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = startDropdownExpanded) },
                modifier = Modifier
                  .menuAnchor()
                  .fillMaxWidth()
                  .testTag("dropdown_booking_start_time"),
                shape = RoundedCornerShape(10.dp),
                singleLine = true
              )
              ExposedDropdownMenu(
                expanded = startDropdownExpanded,
                onDismissRequest = { startDropdownExpanded = false }
              ) {
                startHourOptions.forEach { hr ->
                  DropdownMenuItem(
                    text = { Text(EstateDateUtils.formatHourLabel(hr)) },
                    onClick = {
                      selectedStartHour = hr
                      startDropdownExpanded = false
                    }
                  )
                }
              }
            }

            ExposedDropdownMenuBox(
              expanded = durationDropdownExpanded,
              onExpandedChange = { if (!isSubmitting) durationDropdownExpanded = !durationDropdownExpanded },
              modifier = Modifier.weight(1f)
            ) {
              OutlinedTextField(
                value = if (selectedDurationHours == 1) "1 Hour" else "$selectedDurationHours Hours",
                onValueChange = {},
                readOnly = true,
                label = { Text("Duration") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = durationDropdownExpanded) },
                modifier = Modifier
                  .menuAnchor()
                  .fillMaxWidth()
                  .testTag("dropdown_booking_duration"),
                shape = RoundedCornerShape(10.dp),
                singleLine = true
              )
              ExposedDropdownMenu(
                expanded = durationDropdownExpanded,
                onDismissRequest = { durationDropdownExpanded = false }
              ) {
                durationOptions.forEach { dur ->
                  DropdownMenuItem(
                    text = { Text(if (dur == 1) "1 Hour" else "$dur Hours") },
                    onClick = {
                      selectedDurationHours = dur
                      durationDropdownExpanded = false
                    }
                  )
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(8.dp))
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (isSelectedWindowAvailable) StatusCompletedBg else StatusUrgentBg,
            border = BorderStroke(
              1.dp,
              (if (isSelectedWindowAvailable) StatusCompletedText else StatusUrgentText).copy(alpha = 0.35f)
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag(if (isSelectedWindowAvailable) "window_available_banner" else "window_conflict_banner")
          ) {
            Row(
              modifier = Modifier.padding(10.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = if (isSelectedWindowAvailable) Icons.Default.CheckCircle else Icons.Default.EventBusy,
                contentDescription = null,
                tint = if (isSelectedWindowAvailable) StatusCompletedText else StatusUrgentText,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = if (isSelectedWindowAvailable) {
                  "Window $selectedWindowLabel is available on $selectedDate."
                } else {
                  "Hours in $selectedWindowLabel are already approved for another resident on $selectedDate. Pick another time or date."
                },
                style = MaterialTheme.typography.bodySmall.copy(
                  color = if (isSelectedWindowAvailable) StatusCompletedText else StatusUrgentText,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.SemiBold
                )
              )
            }
          }

          Spacer(modifier = Modifier.height(8.dp))
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = StatusPendingBg,
            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier.padding(10.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(Icons.Default.Approval, contentDescription = null, tint = StatusPendingText, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Pending Manager Approval: Your request is confirmed once Estate Management approves the reservation.",
                style = MaterialTheme.typography.bodySmall.copy(color = StatusPendingText, fontSize = 11.sp)
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "Guest Count",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = TutsvillePrimary)
          )
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = { if (guestCount > 1) guestCount-- },
              enabled = !isSubmitting && guestCount > 1,
              modifier = Modifier.size(48.dp)
            ) {
              Icon(Icons.Default.Remove, contentDescription = "Decrease")
            }
            Text(
              text = if (guestCount == 1) "1 guest" else "$guestCount guests",
              style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
              modifier = Modifier.padding(horizontal = 8.dp)
            )
            IconButton(
              onClick = { if (guestCount < safeCapacity) guestCount++ },
              enabled = !isSubmitting && guestCount < safeCapacity,
              modifier = Modifier.size(48.dp)
            ) {
              Icon(Icons.Default.Add, contentDescription = "Increase")
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
          value = specialNotes,
          onValueChange = { specialNotes = it },
          enabled = !isSubmitting,
          label = { Text("Special Requests / Notes") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(10.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))
        Button(
          onClick = {
            if (canConfirm) {
              onConfirm(selectedDate, selectedStartHour, selectedDurationHours, guestCount, specialNotes)
            }
          },
          enabled = canConfirm,
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(containerColor = TutsvillePrimary),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("confirm_booking_button")
        ) {
          if (isSubmitting) {
            CircularProgressIndicator(
              color = Color.White,
              strokeWidth = 2.dp,
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Submitting Request...", fontWeight = FontWeight.Bold)
          } else {
            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Request Amenity Booking", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
fun SendReminderDialog(
  onDismiss: () -> Unit,
  onSend: (title: String, message: String, audience: String, urgency: String, isBroadcast: Boolean) -> Unit
) {
  var title by remember { mutableStateOf("") }
  var message by remember { mutableStateOf("") }
  var audience by remember { mutableStateOf("All Residents & Tenants") }
  var urgency by remember { mutableStateOf("Announcement") }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = TutsvilleCardBg,
      border = BorderStroke(1.dp, TutsvilleOutline),
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 16.dp)
    ) {
      Column(
        modifier = Modifier
          .padding(20.dp)
          .verticalScroll(rememberScrollState())
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "Post Estate Announcement",
            style = MaterialTheme.typography.titleLarge.copy(
              fontFamily = FontFamily.Serif,
              fontWeight = FontWeight.Bold,
              color = TutsvillePrimary
            )
          )
          IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Default.Close, contentDescription = "Close")
          }
        }
        Text(
          text = "Publish an official estate announcement or management bulletin",
          style = MaterialTheme.typography.bodySmall.copy(color = TutsvilleOnSurfaceVariant)
        )

        Spacer(modifier = Modifier.height(14.dp))
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Announcement Title *") },
          placeholder = { Text("e.g., Scheduled Water Shutdown • Wing B") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("reminder_title_input"),
          shape = RoundedCornerShape(10.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = "Target Audience",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = TutsvillePrimary)
        )
        Spacer(modifier = Modifier.height(4.dp))
        listOf("All Residents & Tenants", "Estate Management").forEach { aud ->
          val isSel = aud == audience
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { audience = aud }
              .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            RadioButton(selected = isSel, onClick = { audience = aud })
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = aud, style = MaterialTheme.typography.bodyMedium)
          }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = "Urgency Level",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = TutsvillePrimary)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          listOf("Announcement", "Notice", "High Priority").forEach { level ->
            val selected = urgency == level
            FilterChip(
              selected = selected,
              onClick = { urgency = level },
              label = { Text(level, fontSize = 11.sp, maxLines = 1) }
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
          value = message,
          onValueChange = { message = it },
          label = { Text("Announcement Details *") },
          placeholder = { Text("Provide details, hours, contact info or instructions...") },
          modifier = Modifier
            .fillMaxWidth()
            .height(100.dp)
            .testTag("reminder_message_input"),
          shape = RoundedCornerShape(10.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))
        Button(
          onClick = {
            if (title.isNotBlank()) {
              val isBroadcast = audience.equals("All Residents & Tenants", ignoreCase = true)
              onSend(title.trim(), message.trim(), audience, urgency, isBroadcast)
            }
          },
          enabled = title.isNotBlank(),
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(containerColor = TutsvillePrimary),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("send_reminder_submit_button")
        ) {
          Icon(Icons.Default.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Post Announcement", fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
fun ContractDetailDialog(
  contract: ContractItem,
  currentRole: UserRole = UserRole.MANAGER,
  onDismiss: () -> Unit,
  onTriggerAlert: () -> Unit,
  onRenew: () -> Unit,
  onArchiveToggle: () -> Unit = {},
  onAttachDocument: ((isCodeOfConduct: Boolean, docMeta: ContractDocumentMeta) -> Unit)? = null
) {
  val context = LocalContext.current
  val daysRemaining = contract.effectiveDaysRemaining

  val signedContractPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri ->
    if (uri != null) {
      val meta = resolveDocumentMeta(context, uri)
      onAttachDocument?.invoke(false, meta)
    }
  }
  val codeOfConductPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri ->
    if (uri != null) {
      val meta = resolveDocumentMeta(context, uri)
      onAttachDocument?.invoke(true, meta)
    }
  }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = TutsvilleCardBg,
      border = BorderStroke(1.dp, TutsvilleOutline),
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 16.dp)
    ) {
      Column(
        modifier = Modifier
          .padding(20.dp)
          .verticalScroll(rememberScrollState())
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = if (contract.type == ContractType.TENANT_LEASE) "Lease Agreement" else "Contract Details",
              style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                color = TutsvillePrimary
              )
            )
            Text(
              text = "${contract.type.label} • ${contract.unit}",
              style = MaterialTheme.typography.bodySmall.copy(color = TutsvilleSecondary)
            )
          }
          IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Default.Close, contentDescription = "Close")
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = contract.title,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = TutsvillePrimary)
        )

        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          if (contract.isArchived) {
            StatusPill(
              text = "Archived",
              bgColor = StatusNeutralBg,
              textColor = StatusNeutralText,
              dotColor = StatusNeutralText
            )
          } else {
            StatusPill(
              text = contract.leaseStatus.label,
              bgColor = StatusCompletedBg,
              textColor = StatusCompletedText,
              dotColor = StatusCompletedText
            )
            ContractUrgencyBadge(urgency = contract.urgency, days = daysRemaining)
          }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = TutsvilleBackground,
          border = BorderStroke(1.dp, TutsvilleOutline),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (contract.type == ContractType.TENANT_LEASE) {
              Text(
                text = "Estate Manager: ${contract.managerName.ifBlank { "Tutsville Estate Management" }}" +
                  (contract.managerEmail.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""),
                style = MaterialTheme.typography.bodySmall.copy(color = TutsvilleOnSurfaceVariant)
              )
            }
            Text(
              text = "${if (contract.type == ContractType.TENANT_LEASE) "Resident / Tenant" else "Counterparty"}: ${contract.counterparty}",
              style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
            )
            Text(
              text = "Unit / Scope: ${contract.unit}",
              style = MaterialTheme.typography.bodySmall.copy(color = TutsvillePrimary, fontWeight = FontWeight.SemiBold)
            )
            Text(
              text = "Contract Value: ${contract.annualValue.ifBlank { "Standard Terms" }}",
              style = MaterialTheme.typography.bodyMedium.copy(color = TutsvilleSecondary, fontWeight = FontWeight.Bold)
            )
            Text(
              text = "Term: ${contract.startDate} to ${contract.expiryDate}",
              style = MaterialTheme.typography.bodySmall.copy(color = TutsvilleOnSurfaceVariant)
            )
            if (contract.contactPerson.isNotBlank() || contract.contactEmail.isNotBlank()) {
              Text(
                text = "Point of Contact: ${contract.contactPerson} (${contract.contactEmail})",
                style = MaterialTheme.typography.bodySmall.copy(color = TutsvilleOnSurfaceVariant)
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = "Attached Documents",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = TutsvillePrimary)
        )
        Spacer(modifier = Modifier.height(6.dp))

        ContractDocAttachmentRow(
          label = "Signed Contract",
          doc = contract.signedContractDoc,
          canAttach = currentRole == UserRole.MANAGER && onAttachDocument != null,
          onOpen = { doc -> openAttachedDocument(context, doc) },
          onAttach = { signedContractPicker.launch(arrayOf("application/pdf", "image/*", "*/*")) },
          tagPrefix = "signed_contract"
        )
        Spacer(modifier = Modifier.height(6.dp))
        ContractDocAttachmentRow(
          label = "Code of Conduct",
          doc = contract.codeOfConductDoc,
          canAttach = currentRole == UserRole.MANAGER && onAttachDocument != null,
          onOpen = { doc -> openAttachedDocument(context, doc) },
          onAttach = { codeOfConductPicker.launch(arrayOf("application/pdf", "image/*", "*/*")) },
          tagPrefix = "code_of_conduct"
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = "Lease & Renewal Terms",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = TutsvillePrimary)
        )
        Text(
          text = contract.renewalTerms.ifBlank { "Standard Tutsville Estate residential agreement terms apply." },
          style = MaterialTheme.typography.bodySmall.copy(color = TutsvilleOnSurfaceVariant)
        )

        Spacer(modifier = Modifier.height(18.dp))
        if (currentRole == UserRole.TENANT) {
          OutlinedButton(
            onClick = onDismiss,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp)
          ) {
            Text("Close", fontWeight = FontWeight.Bold, color = TutsvillePrimary)
          }
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              OutlinedButton(
                onClick = onTriggerAlert,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("dialog_send_alert_button")
              ) {
                Text("Send Expiry Alert", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
              }
              Button(
                onClick = onRenew,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TutsvillePrimary),
                modifier = Modifier.weight(1f).height(48.dp).testTag("dialog_renew_contract_button")
              ) {
                Text("Renew (1 Year)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
              }
            }
            OutlinedButton(
              onClick = onArchiveToggle,
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, TutsvilleOutline),
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("dialog_archive_contract_button")
            ) {
              Icon(
                imageVector = if (contract.isArchived) Icons.Default.Unarchive else Icons.Default.Archive,
                contentDescription = null,
                tint = TutsvillePrimary,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = if (contract.isArchived) "Restore to Active" else "Archive Contract",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = TutsvillePrimary
              )
            }
          }
        }
      }
    }
  }
}

@Composable
internal fun ContractDocAttachmentRow(
  label: String,
  doc: ContractDocumentMeta?,
  canAttach: Boolean,
  onOpen: (ContractDocumentMeta) -> Unit,
  onAttach: () -> Unit,
  tagPrefix: String,
  isRequired: Boolean = false
) {
  val missingRequired = isRequired && doc == null
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = TutsvilleBackground,
    border = BorderStroke(
      1.dp,
      if (missingRequired) Color(0xFFC62828).copy(alpha = 0.55f) else TutsvilleOutline
    ),
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = if (isRequired) "$label *" else label,
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = TutsvillePrimary)
        )
        Text(
          text = doc?.fileName?.takeIf { it.isNotBlank() }
            ?: if (isRequired) "Required: Attach document" else "No document attached",
          style = MaterialTheme.typography.bodySmall.copy(
            fontSize = 11.sp,
            color = when {
              doc != null -> TutsvilleSecondary
              isRequired -> Color(0xFFC62828)
              else -> TutsvilleOnSurfaceVariant
            }
          )
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (doc != null && doc.contentUri.isNotBlank()) {
          TextButton(
            onClick = { onOpen(doc) },
            modifier = Modifier.heightIn(min = 48.dp).testTag("btn_open_$tagPrefix")
          ) {
            Icon(Icons.Default.OpenInNew, contentDescription = null, tint = TutsvillePrimary, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Open", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TutsvillePrimary)
          }
        }
        if (canAttach) {
          TextButton(
            onClick = onAttach,
            modifier = Modifier.heightIn(min = 48.dp).testTag("btn_attach_$tagPrefix")
          ) {
            Icon(Icons.Default.AttachFile, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(if (doc == null) "Attach" else "Replace", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GoldAccent)
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddMaintenanceDialog(
  initialDate: String = EstateDateUtils.todayDisplay(),
  vendors: List<VendorItem> = emptyList(),
  properties: List<PropertyItem> = emptyList(),
  engineeringDisciplines: List<String> = EstateConfigOptions.DEFAULT_ENGINEERING_DISCIPLINES,
  onSaveEngineeringDisciplines: ((List<String>) -> Unit)? = null,
  onDismiss: () -> Unit,
  onSchedule: (
    title: String,
    discipline: MaintenanceDiscipline,
    date: String,
    time: String,
    contractor: String,
    targetArea: String,
    intervalMonths: Int,
    notes: String,
    eventCategory: CalendarEventCategory,
    targetScope: EventTargetScope,
    targetUnits: List<String>,
    disciplineLabel: String
  ) -> Unit
) {
  val effectiveEngDisciplines = remember(engineeringDisciplines) {
    engineeringDisciplines.ifEmpty { EstateConfigOptions.DEFAULT_ENGINEERING_DISCIPLINES }
  }
  var title by remember { mutableStateOf("") }
  var eventCategory by remember { mutableStateOf(CalendarEventCategory.MAINTENANCE) }
  var selectedDiscipline by remember(effectiveEngDisciplines) {
    mutableStateOf(effectiveEngDisciplines.firstOrNull() ?: MaintenanceDiscipline.HVAC.label)
  }
  var disciplineDropdownExpanded by remember { mutableStateOf(false) }
  var showManageDisciplines by remember { mutableStateOf(false) }
  var date by remember(initialDate) { mutableStateOf(initialDate) }
  var showDatePicker by remember { mutableStateOf(false) }
  val timeWindowOptions = remember {
    listOf(
      "08:00 AM - 10:00 AM",
      "10:00 AM - 12:00 PM",
      "12:00 PM - 02:00 PM",
      "02:00 PM - 04:00 PM",
      "04:00 PM - 06:00 PM",
      "All Day"
    )
  }
  var time by remember { mutableStateOf(timeWindowOptions[0]) }
  var timeDropdownExpanded by remember { mutableStateOf(false) }
  var contractor by remember { mutableStateOf("") }
  var targetArea by remember { mutableStateOf("") }
  var targetScope by remember { mutableStateOf(EventTargetScope.ALL_RESIDENTS) }
  val selectedTargetUnits = remember { mutableStateListOf<String>() }
  val intervalMonths by remember { mutableIntStateOf(3) }
  var notes by remember { mutableStateOf("") }

  val unitChecklistOptions = remember(properties) {
    (properties.map { it.unitNumber.trim() }.filter { it.isNotEmpty() } + "Clubhouse").distinct()
  }

  if (showManageDisciplines && onSaveEngineeringDisciplines != null) {
    ManageOptionsSubDialog(
      title = "Manage Engineering Disciplines",
      options = effectiveEngDisciplines,
      placeholder = "e.g., Solar & Backup Power",
      minItems = 1,
      saveButtonLabel = "Save Disciplines",
      onDismiss = { showManageDisciplines = false },
      onSave = { updated ->
        onSaveEngineeringDisciplines(updated)
        if (updated.isNotEmpty() && updated.none { it.equals(selectedDiscipline, ignoreCase = true) }) {
          selectedDiscipline = updated.first()
        }
        showManageDisciplines = false
      }
    )
  }

  if (showDatePicker) {
    val datePickerState = rememberDatePickerState()
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(onClick = {
          datePickerState.selectedDateMillis?.let { millis ->
            val fmt = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.US).apply {
              timeZone = java.util.TimeZone.getTimeZone("UTC")
            }
            date = fmt.format(java.util.Date(millis))
          }
          showDatePicker = false
        }) {
          Text("Select", color = TutsvillePrimary, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) {
          Text("Cancel", color = TutsvilleOnSurfaceVariant)
        }
      }
    ) {
      DatePicker(state = datePickerState)
    }
  }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = TutsvilleCardBg,
      border = BorderStroke(1.dp, TutsvilleOutline),
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 16.dp)
        .testTag("dialog_schedule_event")
    ) {
      Column(
        modifier = Modifier
          .padding(20.dp)
          .verticalScroll(rememberScrollState())
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "Schedule Event",
            style = MaterialTheme.typography.titleLarge.copy(
              fontFamily = FontFamily.Serif,
              fontWeight = FontWeight.Bold,
              color = TutsvillePrimary
            )
          )
          IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Default.Close, contentDescription = "Close")
          }
        }
        Text(
          text = "Plan estate maintenance, audits, or resident events",
          style = MaterialTheme.typography.bodySmall.copy(color = TutsvilleOnSurfaceVariant)
        )

        Spacer(modifier = Modifier.height(14.dp))
        Text(
          text = "Event Category",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = TutsvillePrimary)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          CalendarEventCategory.entries.forEach { cat ->
            FilterChip(
              selected = eventCategory == cat,
              onClick = { eventCategory = cat },
              label = { Text(cat.label, fontSize = 11.sp, maxLines = 1) }
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Event Title *") },
          placeholder = { Text("e.g., HVAC Servicing or Annual Resident Mixer") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("maint_title_input"),
          shape = RoundedCornerShape(10.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
          value = date,
          onValueChange = { date = it },
          label = { Text("Scheduled Date *") },
          placeholder = { Text("Select date") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("maint_date_input"),
          shape = RoundedCornerShape(10.dp),
          trailingIcon = {
            IconButton(onClick = { showDatePicker = true }, modifier = Modifier.size(48.dp)) {
              Icon(Icons.Default.CalendarMonth, contentDescription = "Pick Date", tint = TutsvillePrimary)
            }
          }
        )

        Spacer(modifier = Modifier.height(10.dp))
        ExposedDropdownMenuBox(
          expanded = timeDropdownExpanded,
          onExpandedChange = { timeDropdownExpanded = !timeDropdownExpanded }
        ) {
          OutlinedTextField(
            value = time,
            onValueChange = {},
            readOnly = true,
            label = { Text("Time Window") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = timeDropdownExpanded) },
            singleLine = true,
            modifier = Modifier
              .menuAnchor()
              .fillMaxWidth()
              .testTag("maint_time_input"),
            shape = RoundedCornerShape(10.dp)
          )
          ExposedDropdownMenu(
            expanded = timeDropdownExpanded,
            onDismissRequest = { timeDropdownExpanded = false }
          ) {
            timeWindowOptions.forEach { opt ->
              DropdownMenuItem(
                text = { Text(opt) },
                onClick = {
                  time = opt
                  timeDropdownExpanded = false
                }
              )
            }
          }
        }

        if (eventCategory == CalendarEventCategory.MAINTENANCE) {
          Spacer(modifier = Modifier.height(12.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Engineering Discipline",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = TutsvillePrimary)
            )
            if (onSaveEngineeringDisciplines != null) {
              TextButton(
                onClick = { showManageDisciplines = true },
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_manage_engineering_disciplines")
              ) {
                Icon(Icons.Default.Tune, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Manage Discipline", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GoldAccent)
              }
            }
          }
          ExposedDropdownMenuBox(
            expanded = disciplineDropdownExpanded,
            onExpandedChange = { disciplineDropdownExpanded = !disciplineDropdownExpanded }
          ) {
            OutlinedTextField(
              value = selectedDiscipline,
              onValueChange = {},
              readOnly = true,
              label = { Text("Select Engineering Discipline") },
              trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = disciplineDropdownExpanded) },
              singleLine = true,
              modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                .fillMaxWidth()
                .testTag("dropdown_engineering_discipline"),
              shape = RoundedCornerShape(10.dp)
            )
            ExposedDropdownMenu(
              expanded = disciplineDropdownExpanded,
              onDismissRequest = { disciplineDropdownExpanded = false }
            ) {
              effectiveEngDisciplines.forEach { option ->
                DropdownMenuItem(
                  text = { Text(option) },
                  onClick = {
                    selectedDiscipline = option
                    disciplineDropdownExpanded = false
                  }
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(12.dp))
          OutlinedTextField(
            value = contractor,
            onValueChange = { contractor = it },
            label = { Text("Assign Contractor") },
            placeholder = { Text("Enter or pick an approved contractor") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("maint_contractor_input"),
            shape = RoundedCornerShape(10.dp)
          )
          if (vendors.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              vendors.forEach { v ->
                FilterChip(
                  selected = contractor == v.name,
                  onClick = { contractor = v.name },
                  label = { Text(v.name, fontSize = 10.sp, maxLines = 1) }
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = "Notification & Visibility Scope",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = TutsvillePrimary)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          EventTargetScope.entries.forEach { scopeOption ->
            FilterChip(
              selected = targetScope == scopeOption,
              onClick = { targetScope = scopeOption },
              label = { Text(scopeOption.label, fontSize = 11.sp, maxLines = 1) },
              modifier = Modifier.testTag("scope_chip_${scopeOption.name.lowercase()}")
            )
          }
        }

        if (targetScope == EventTargetScope.SPECIFIC_UNITS && unitChecklistOptions.isNotEmpty()) {
          Spacer(modifier = Modifier.height(6.dp))
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            unitChecklistOptions.forEach { unitName ->
              val checked = selectedTargetUnits.contains(unitName)
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 48.dp)
                  .clickable {
                    if (checked) selectedTargetUnits.remove(unitName) else selectedTargetUnits.add(unitName)
                  }
              ) {
                Checkbox(
                  checked = checked,
                  onCheckedChange = { isChecked ->
                    if (isChecked) {
                      if (!selectedTargetUnits.contains(unitName)) selectedTargetUnits.add(unitName)
                    } else {
                      selectedTargetUnits.remove(unitName)
                    }
                  }
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = unitName, style = MaterialTheme.typography.bodySmall)
              }
            }
          }
        } else {
          Spacer(modifier = Modifier.height(6.dp))
          OutlinedTextField(
            value = targetArea,
            onValueChange = { targetArea = it },
            label = { Text("Target Area / Venue") },
            placeholder = { Text("e.g., Clubhouse Lawn or Estate Wide") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp)
          )
        }

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Event Details / Checklist") },
          placeholder = { Text("Enter checklist, setup requirements, or resident instructions") },
          modifier = Modifier.fillMaxWidth().height(80.dp),
          shape = RoundedCornerShape(10.dp)
        )

        Spacer(modifier = Modifier.height(18.dp))
        Button(
          onClick = {
            if (title.trim().length >= 3 && date.isNotBlank()) {
              val resolvedUnits = if (targetScope == EventTargetScope.SPECIFIC_UNITS) {
                selectedTargetUnits.toList()
              } else {
                emptyList()
              }
              val resolvedArea = when {
                targetScope == EventTargetScope.SPECIFIC_UNITS && resolvedUnits.isNotEmpty() -> resolvedUnits.joinToString(", ")
                targetArea.isNotBlank() -> targetArea.trim()
                else -> "Estate Wide"
              }
              onSchedule(
                title.trim(),
                MaintenanceDiscipline.fromLabel(selectedDiscipline),
                date.trim(),
                time.trim(),
                if (eventCategory == CalendarEventCategory.MAINTENANCE) contractor.trim() else "",
                resolvedArea,
                intervalMonths,
                notes.trim(),
                eventCategory,
                targetScope,
                resolvedUnits,
                selectedDiscipline
              )
            }
          },
          enabled = title.trim().length >= 3 && date.isNotBlank() &&
            (targetScope == EventTargetScope.ALL_RESIDENTS || selectedTargetUnits.isNotEmpty()),
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(containerColor = TutsvillePrimary),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_maintenance_button")
        ) {
          Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Schedule Event", fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
fun NotificationPanelSheet(
  notifications: List<ReminderItem>,
  readNoticeIds: Set<String>,
  currentRole: UserRole = UserRole.MANAGER,
  onDismiss: () -> Unit,
  onNoticeClick: (ReminderItem) -> Unit = {},
  onMarkAllRead: () -> Unit = {},
  onMarkRead: (String) -> Unit = {},
  onDeleteNotice: (String) -> Unit = {},
  onClearAllNotices: () -> Unit = {}
) {
  var selectedFilter by remember { mutableStateOf<NoticeRelatedEntityType?>(null) }
  var showClearConfirm by remember { mutableStateOf(false) }

  val filteredItems = remember(notifications, selectedFilter) {
    when (selectedFilter) {
      null -> notifications
      NoticeRelatedEntityType.CASE -> notifications.filter { it.relatedEntityType == NoticeRelatedEntityType.CASE }
      NoticeRelatedEntityType.BOOKING -> notifications.filter { it.relatedEntityType == NoticeRelatedEntityType.BOOKING }
      NoticeRelatedEntityType.EVENT -> notifications.filter { it.relatedEntityType == NoticeRelatedEntityType.EVENT }
      NoticeRelatedEntityType.ADVISORY -> notifications.filter { it.recordType == NoticeRecordType.ANNOUNCEMENT }
    }
  }
  val unreadCount = remember(notifications, readNoticeIds) {
    notifications.count { !readNoticeIds.contains(it.id) }
  }
  val caseCount = remember(notifications) {
    notifications.count { it.relatedEntityType == NoticeRelatedEntityType.CASE }
  }
  val bookingCount = remember(notifications) {
    notifications.count { it.relatedEntityType == NoticeRelatedEntityType.BOOKING }
  }
  val eventCount = remember(notifications) {
    notifications.count { it.relatedEntityType == NoticeRelatedEntityType.EVENT }
  }
  val announcementCount = remember(notifications) {
    notifications.count { it.recordType == NoticeRecordType.ANNOUNCEMENT }
  }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = TutsvilleCardBg,
      border = BorderStroke(1.dp, TutsvilleOutline),
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 20.dp)
        .testTag("notification_panel_sheet")
    ) {
      Column(
        modifier = Modifier
          .padding(20.dp)
          .verticalScroll(rememberScrollState())
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Column {
              Text(
                text = "Notifications",
                style = MaterialTheme.typography.titleLarge.copy(
                  fontFamily = FontFamily.Serif,
                  fontWeight = FontWeight.Bold,
                  color = TutsvillePrimary
                )
              )
              Text(
                text = if (unreadCount > 0) "$unreadCount unread from live database" else "All caught up",
                style = MaterialTheme.typography.labelSmall.copy(color = TutsvilleOnSurfaceVariant, fontSize = 11.sp)
              )
            }
          }

          IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Default.Close, contentDescription = "Close Notifications")
          }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          FilterChip(
            selected = selectedFilter == null,
            onClick = { selectedFilter = null },
            label = { Text("All (${notifications.size})", fontSize = 11.sp, maxLines = 1) }
          )
          FilterChip(
            selected = selectedFilter == NoticeRelatedEntityType.CASE,
            onClick = { selectedFilter = NoticeRelatedEntityType.CASE },
            label = { Text("Cases ($caseCount)", fontSize = 11.sp, maxLines = 1) }
          )
          FilterChip(
            selected = selectedFilter == NoticeRelatedEntityType.BOOKING,
            onClick = { selectedFilter = NoticeRelatedEntityType.BOOKING },
            label = { Text("Bookings ($bookingCount)", fontSize = 11.sp, maxLines = 1) }
          )
          FilterChip(
            selected = selectedFilter == NoticeRelatedEntityType.EVENT,
            onClick = { selectedFilter = NoticeRelatedEntityType.EVENT },
            label = { Text("Events ($eventCount)", fontSize = 11.sp, maxLines = 1) }
          )
          FilterChip(
            selected = selectedFilter == NoticeRelatedEntityType.ADVISORY,
            onClick = { selectedFilter = NoticeRelatedEntityType.ADVISORY },
            label = { Text("Announcements ($announcementCount)", fontSize = 11.sp, maxLines = 1) }
          )
        }

        if (notifications.isNotEmpty()) {
          Spacer(modifier = Modifier.height(6.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            if (unreadCount > 0) {
              TextButton(
                onClick = onMarkAllRead,
                modifier = Modifier.testTag("btn_mark_all_notifications_read")
              ) {
                Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp), tint = TutsvilleSecondary)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Mark All Read", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TutsvilleSecondary)
              }
            } else {
              Spacer(modifier = Modifier.width(1.dp))
            }

            if (currentRole == UserRole.MANAGER) {
              TextButton(
                onClick = { showClearConfirm = true },
                modifier = Modifier.testTag("btn_clear_all_notifications")
              ) {
                Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp), tint = StatusUrgentText)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Clear All", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = StatusUrgentText)
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (filteredItems.isEmpty()) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = TutsvilleBackground,
            border = BorderStroke(1.dp, TutsvilleOutline),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier.padding(20.dp),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Icon(
                imageVector = Icons.Default.NotificationsNone,
                contentDescription = null,
                tint = TutsvilleSecondary,
                modifier = Modifier.size(30.dp)
              )
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = "No Notifications Yet",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = TutsvillePrimary)
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Case lifecycle updates, amenity bookings, and manager announcements from the database will appear here automatically.",
                style = MaterialTheme.typography.bodySmall.copy(color = TutsvilleOnSurfaceVariant, fontSize = 11.sp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
              )
            }
          }
        } else {
          filteredItems.forEach { rem ->
            val isRead = readNoticeIds.contains(rem.id)
            val isHighPriority = rem.urgency.equals("High Priority", ignoreCase = true) ||
              rem.urgency.equals("Action Required", ignoreCase = true)
            val actorRoleLabel = if (rem.createdByRole == UserRole.MANAGER) "Manager" else "Resident"

            Surface(
              shape = RoundedCornerShape(12.dp),
              color = if (isRead) TutsvilleBackground else Color.White,
              border = BorderStroke(
                width = if (isRead) 1.dp else 1.3.dp,
                color = if (isHighPriority && !isRead) Color(0xFFF0B3B3) else if (!isRead) GoldAccent.copy(alpha = 0.7f) else TutsvilleOutline
              ),
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .clickable { onNoticeClick(rem) }
                .testTag("notification_item_${rem.id}")
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                  ) {
                    if (!isRead) {
                      Box(
                        modifier = Modifier
                          .size(8.dp)
                          .background(GoldAccent, androidx.compose.foundation.shape.CircleShape)
                      )
                    }
                    Surface(
                      shape = RoundedCornerShape(4.dp),
                      color = if (rem.recordType == NoticeRecordType.ANNOUNCEMENT) StatusPendingBg else StatusCompletedBg
                    ) {
                      Text(
                        text = rem.triggerEvent.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                          fontSize = 9.sp,
                          fontWeight = FontWeight.Bold,
                          color = if (rem.recordType == NoticeRecordType.ANNOUNCEMENT) StatusPendingText else StatusCompletedText
                        ),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                      )
                    }
                    if (isHighPriority) {
                      Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = StatusUrgentBg
                      ) {
                        Text(
                          text = rem.displayUrgency.uppercase(),
                          style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = StatusUrgentText
                          ),
                          modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                      }
                    }
                  }

                  Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!isRead) {
                      IconButton(
                        onClick = { onMarkRead(rem.id) },
                        modifier = Modifier.size(48.dp)
                      ) {
                        Icon(
                          imageVector = Icons.Default.CheckCircle,
                          contentDescription = "Mark Read",
                          tint = StatusCompletedText,
                          modifier = Modifier.size(18.dp)
                        )
                      }
                    }
                    if (currentRole == UserRole.MANAGER) {
                      IconButton(
                        onClick = { onDeleteNotice(rem.id) },
                        modifier = Modifier
                          .size(48.dp)
                          .testTag("delete_notice_${rem.id}")
                      ) {
                        Icon(
                          imageVector = Icons.Default.DeleteOutline,
                          contentDescription = "Delete Notification",
                          tint = StatusUrgentText,
                          modifier = Modifier.size(18.dp)
                        )
                      }
                    }
                  }
                }

                Text(
                  text = rem.title,
                  style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (isRead) FontWeight.SemiBold else FontWeight.Bold,
                    color = TutsvillePrimary
                  )
                )
                if (rem.message.isNotBlank()) {
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = rem.message,
                    style = MaterialTheme.typography.bodySmall.copy(
                      fontSize = 12.sp,
                      color = TutsvilleOnBackground
                    )
                  )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = "By ${rem.createdByName} ($actorRoleLabel)" +
                    (rem.targetUnit?.let { " • $it" } ?: "") +
                    (rem.timestamp.takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""),
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    color = TutsvilleSecondary,
                    fontWeight = FontWeight.SemiBold
                  )
                )
              }
            }
          }
        }
      }
    }
  }

  if (showClearConfirm) {
    AlertDialog(
      onDismissRequest = { showClearConfirm = false },
      title = { Text("Clear All Notifications?", fontWeight = FontWeight.Bold, color = TutsvillePrimary) },
      text = { Text("This will permanently remove all announcements and activity notifications from the database for all users.") },
      confirmButton = {
        Button(
          onClick = {
            showClearConfirm = false
            onClearAllNotices()
          },
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828))
        ) {
          Text("Clear All", color = Color.White, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showClearConfirm = false }) {
          Text("Cancel", color = TutsvilleOnSurfaceVariant)
        }
      }
    )
  }
}

