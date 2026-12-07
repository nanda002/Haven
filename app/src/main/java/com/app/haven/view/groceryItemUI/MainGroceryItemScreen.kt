package com.app.haven.view.groceryItemUI

import com.app.haven.ui.theme.AdaptiveColors

import com.app.haven.ui.theme.FrostedGlassBackground

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import com.app.haven.ui.theme.HavenBlue
import com.app.haven.ui.theme.HavenPageTitleStyle
import com.app.haven.ui.theme.OffWhite
import com.app.haven.ui.theme.SageGreen
import com.app.haven.ui.theme.SageSoft
import com.app.haven.ui.theme.SageMuted
import com.app.haven.ui.theme.SageInk
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.app.haven.domain.InputLimits
import com.app.haven.domain.grocerylist.GroceryItem
import com.app.haven.view.common.LimitedTextField
import com.app.haven.domain.grocerylist.listName
import com.app.haven.viewmodel.groceryitem.MainGroceryItemViewModel
import com.app.haven.viewmodel.groceryitem.ScanState
import com.app.haven.viewmodel.groceryitem.Suggestion
import androidx.compose.ui.text.font.FontStyle

@Composable
fun GroceryListRoute(
    householdId: String,
    myUid: String,
    //bottom bar's "Add to expense": opens the Enter prices screen
    onAddToExpense: () -> Unit = {},
    //"Show Bought Items": opens the bought history
    onShowBought: () -> Unit = {},
    onScan: () -> Unit = {},
    scannedCode: String? = null,
    onScannedCodeHandled: () -> Unit = {},
    vm: MainGroceryItemViewModel = viewModel(factory = MainGroceryItemViewModel.factory(householdId, myUid))
) {
    //if scanned code is not null, pass the value to vm
    LaunchedEffect(scannedCode) {
        scannedCode?.let { code ->
            vm.onBarcodeScanned(code)
            onScannedCodeHandled()
        }
    }
    //viewmodel states, collectAsStateWithLifeCycle() is used for connecting the
    //viewmodel flow to the UI, starts collection while lifecycle is active
    val items by vm.items.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val scan by vm.scan.collectAsStateWithLifecycle()
    val suggestions by vm.suggestions.collectAsStateWithLifecycle()
    //passing the viewmodel functions as callbacks
    MainGroceryItemScreen(
        myUid = myUid,
        items = items,
        error = error,
        onAdd = vm::onAdd,
        onToggleBought = vm::onToggleBought,
        onRename = vm::onRename,
        onDelete = vm::onDelete,
        onAddToExpense = onAddToExpense,
        onDeleteFromBought = vm::onDeleteFromBought,
        onShowBought = onShowBought,
        onScan = onScan,
        scan = scan,
        onRetryScan = vm::onRetryScan,
        onScanDismissed = vm::onScanDismissed,
        suggestions = suggestions,
        onQueryChanged = vm::onQueryChanged
    )
}

@Composable
fun MainGroceryItemScreen(
    myUid: String,
    items: List<GroceryItem>,
    error: String?,
    //called with the typed name; call onAdded() once it was added so the field is cleared for the next item
    onAdd: (name: String, onAdded: () -> Unit) -> Unit,
    //checkbox: mark an item bought / not bought
    onToggleBought: (GroceryItem) -> Unit,
    onRename: (GroceryItem, String, String) -> Unit,
    onDelete: (String) -> Unit,
    //bottom bar's "Add to expense"
    onAddToExpense: () -> Unit = {},
    onDeleteFromBought: () -> Unit = {},
    //"Show Bought Items" button
    onShowBought: () -> Unit = {},
    onScan: () -> Unit = {},
    scan: ScanState = ScanState.Hidden,
    onRetryScan: () -> Unit = {},
    onScanDismissed: () -> Unit = {},
    suggestions: List<Suggestion> = emptyList(),
    onQueryChanged: (String) -> Unit = {}
) {
    //what the user is typing in the add bar (survives rotation)
    var text by rememberSaveable { mutableStateOf("") }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingDeleteId by rememberSaveable { mutableStateOf<String?>(null) }
    val editing = items.firstOrNull { it.id == editingId }
    val pendingDelete = items.firstOrNull { it.id == pendingDeleteId }

    //bottom bar: items this user bought that are still on the list
    val boughtByMeCount = items.count { it.bought && it.paidByUid == myUid }
    var dismissedAtCount by rememberSaveable { mutableIntStateOf(0) }
    //unchecking items lowers the count, so lower the dismissed mark too
    LaunchedEffect(boughtByMeCount) {
        if (boughtByMeCount < dismissedAtCount) dismissedAtCount = boughtByMeCount
    }
    val showBar = boughtByMeCount > 0 && boughtByMeCount > dismissedAtCount

    val submit = { if (text.isNotBlank()) onAdd(text) { text = ""; onQueryChanged("") } }

    //pop up if user decided to edit an entry
    editing?.let { item ->
        var newName by remember(item.id) { mutableStateOf(item.description) }
        var newNote by remember(item.id) { mutableStateOf(item.note) }

        AlertDialog(
            onDismissRequest = { editingId = null },
            title = { Text("Edit item") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    //for the item name
                    LimitedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        maxLength = InputLimits.ITEM,
                        label = "Item",
                        shape = RoundedCornerShape(24.dp)
                    )
                    //for the item note
                    LimitedTextField(
                        value = newNote,
                        onValueChange = { newNote = it },
                        maxLength = InputLimits.ITEM_NOTE,
                        label = "Note (Optional)",
                        shape = RoundedCornerShape(24.dp),
                        singleLine = false
                    )
                }
            },
            confirmButton = {
                TextButton({ onRename(item, newName, newNote); editingId = null }, enabled = newName.isNotBlank()) { Text("Save") }
            },
            dismissButton = { TextButton({ editingId = null }) { Text("Cancel") } }
        )
    }

    //delete confirmation
    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            title = { Text("Delete item?") },
            text = { Text("\"${item.description}\" will be removed for everyone in the household.") },
            confirmButton = {
                TextButton({ onDelete(item.id); pendingDeleteId = null }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton({ pendingDeleteId = null }) { Text("Cancel") } }
        )
    }

    ScanProductDialog(
        scan = scan,
        onAddToList = { item -> onAdd(item.listName()) { onScanDismissed() } },
        onRetry = onRetryScan,
        onDismiss = onScanDismissed
    )

    Column(
        Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AdaptiveColors.groceries)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "GROCERIES",
                style = HavenPageTitleStyle
            )

            Button(
                onClick = onShowBought,
                modifier = Modifier.align(Alignment.CenterHorizontally),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentColor = AdaptiveColors.ink
                ),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 0.dp
                )
            ) {
                Text("History")
            }

        //add bar: type an item, then tap +
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            LimitedTextField(
                value = text,
                onValueChange = { text = it; onQueryChanged(it) },
                maxLength = InputLimits.ITEM,
                label = "Add an item",
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(24.dp),
                containerColor = AdaptiveColors.card,
                showCounter = false,
                usePlaceholder = true
            )
            //barcode scanner icon
            IconButton(onClick = onScan) {
                Icon(
                    Icons.Default.QrCodeScanner,
                    contentDescription = "Scan a barcode",
                    tint = AdaptiveColors.ink
                )
            }
            //'+' button icon
            FilledIconButton(
                onClick = submit,
                enabled = text.isNotBlank(),
                shape = CircleShape,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = AdaptiveColors.button,
                    contentColor = AdaptiveColors.buttonText,
                    disabledContainerColor = AdaptiveColors.button.copy(alpha = 0.3f),
                    disabledContentColor = AdaptiveColors.buttonText
                )
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add item")
            }
        }
        //showing the suggestions below the add bar
        if (suggestions.isNotEmpty()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 96.dp),
                shape = RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp),
                tonalElevation = 3.dp,
                shadowElevation = 3.dp
            ) {
                Column {
                    suggestions.forEach { suggestion ->
                        ListItem(
                            headlineContent = { Text(suggestion.name) },
                            leadingContent = {
                                Icon(
                                    if (suggestion.fromHistory) Icons.Default.History else Icons.Default.Search,
                                    contentDescription = null
                                )
                            },
                            modifier = Modifier.clickable { onAdd(suggestion.name) { text = ""; onQueryChanged("") } }
                        )
                    }
                }
            }
        }
        error?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        }

        Spacer(Modifier.height(8.dp))

        //the list of bought items takes the space between the add bar and the bottom bar
        Box(Modifier
            .weight(1f)
            .fillMaxWidth()) {
            if (items.isEmpty()) {
                Text("Nothing on the list yet", Modifier.align(Alignment.Center))
            } else {
                //items not checked off
                //partition separates the items in the list
                //into two groups based on the condition !it.bought
                val (toBuy, bought) = items.partition { !it.bought }

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(
                        horizontal = 16.dp,
                        vertical = 8.dp
                    )
                ) {
                    item {
                        GrocerySectionCard(
                            title = "To Buy",
                            color = AdaptiveColors.card
                        ) {
                            if (toBuy.isEmpty()) {
                                Text(
                                    "No pending items to buy!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(start = 8.dp, bottom = 8.dp)
                                )
                            } else {
                                toBuy.forEach { item ->
                                    key(item.id) {
                                        GroceryRow(item, myUid, onToggleBought, onEdit = { editingId = it.id }, onDelete = { pendingDeleteId = it.id })
                                    }
                                }
                            }
                        }
                    }

                    //list items that are bought
                    if (bought.isNotEmpty()) {
                        item {
                            GrocerySectionCard(
                                title = "Bought",
                                color = AdaptiveColors.groceries
                            ) {
                                bought.forEach { item ->
                                    key(item.id) {
                                        //for bought section, the last three parameters are not used
                                        //but kept for format of grocery row
                                        GroceryRow(item, myUid, onToggleBought, onEdit = {}, onDelete = {})
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        //bar shown at the bottom of the screen
        //using animated visibility for smooth in n out transitions
        AnimatedVisibility(
            visible = showBar,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            AddToExpenseBar(
                count = boughtByMeCount,
                onAddToExpense = onAddToExpense,
                onClear = onDeleteFromBought,
                onDismiss = { dismissedAtCount = boughtByMeCount }
            )
        }
    }
}

@Composable
private fun GrocerySectionCard(
    title: String,
    color: androidx.compose.ui.graphics.Color,
    content: @Composable ColumnScope.() -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = color,
            contentColor = AdaptiveColors.ink
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(horizontal = 8.dp, vertical = 12.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = AdaptiveColors.ink,
                modifier = Modifier.padding(start = 8.dp, bottom = 8.dp)
            )
            content()
        }
    }
}

@Composable
fun GroceryRow(
    item: GroceryItem,
    myUid: String,
    onToggleBought: (GroceryItem) -> Unit,
    onEdit: (GroceryItem) -> Unit,
    onDelete: (GroceryItem) -> Unit
) {
    //anyone can check an item off; only the person who bought it can uncheck it
    val canToggle = !item.bought || item.paidByUid == myUid
    //only the person who added it can edit/delete, and only before it's bought
    //(once someone buys it, it's theirs to uncheck, so the adder can't remove it from under them)
    val canEdit = item.addedByUid == myUid && !item.bought

    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .toggleable(
                    value = item.bought,
                    enabled = canToggle,
                    role = Role.Checkbox,
                    onValueChange = { onToggleBought(item) }
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(
                        if (item.bought) {
                            SageMuted.copy(alpha = if (canToggle) 1f else 0.55f)
                        } else Color.Transparent
                    )
                    .border(
                        width = 1.5.dp,
                        color = SageMuted.copy(alpha = if (canToggle) 1f else 0.55f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (item.bought) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                item.description,
                style = MaterialTheme.typography.bodyLarge,
                color = if (item.bought) AdaptiveColors.sageInk else AdaptiveColors.ink,
                textDecoration = if (item.bought) TextDecoration.LineThrough else null
            )
            if (item.note.isNotBlank()) {
                Surface(
                    color = AdaptiveColors.groceries,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
                ) {
                    Row(
                        Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Notes,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = AdaptiveColors.sageInk
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            item.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = AdaptiveColors.sageInk
                        )
                    }
                }
            }
            val subtitle = if (item.bought) "Bought by ${item.paidByName}" else "Added by ${item.addedByName}"
            Text(subtitle,
                style = MaterialTheme.typography.bodySmall,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)   )
        }
        if (canEdit) {
            IconButton({ onEdit(item) }) { Icon(Icons.Default.Edit, contentDescription = "Edit ${item.description}") }
            IconButton({ onDelete(item) }) { Icon(Icons.Default.Delete, contentDescription = "Delete ${item.description}") }
        }
    }
}

@Composable
private fun AddToExpenseBar(
    count: Int,
    onAddToExpense: () -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        shape = MaterialTheme.shapes.medium,
        color = AdaptiveColors.groceries,
        tonalElevation = 3.dp,
        shadowElevation = 3.dp
    ) {
        Row(
            Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                if (count == 1) "1 bought item" else "$count bought items",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onClear) { Text("Clear items") }
            Button(onClick = onAddToExpense) { Text("Add to expense") }
//            IconButton(onClick = onDismiss) {
//                Icon(Icons.Default.Close, contentDescription = "Dismiss")
//            }
        }
    }
}
