package com.app.haven.view.homeUI

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.app.haven.domain.chore.titleCase
import com.app.haven.ui.theme.DashboardColors
import com.app.haven.view.common.AskForNotificationsOnce
import com.app.haven.view.common.DrawerContent
import com.app.haven.viewmodel.home.HomeBalanceViewModel
import com.app.haven.viewmodel.home.HomeChoresViewModel
import com.app.haven.viewmodel.home.HomeExpenseStatsViewModel
import com.app.haven.viewmodel.home.HomeContributionViewModel
import com.app.haven.viewmodel.home.HomeGroceryViewModel
import com.app.haven.viewmodel.home.HomeViewModel
import com.app.haven.viewmodel.home.HouseholdMembersViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import java.util.Calendar
import com.app.haven.view.common.HavenNameplate

@Composable
fun HomeScreen(
    householdId: String?,
    myUid: String?,
    onOpenProfile: () -> Unit,
    onOpenHouseholdDetails: () -> Unit,
    onOpenLedger: () -> Unit,
    onOpenChores: () -> Unit,
    onOpenGrocery: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onOpenVacationMode: () -> Unit = {},
    onLogout: () -> Unit,
    vm: HomeViewModel = viewModel()
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) { vm.load() }

    if (ui.loading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        scrimColor = Color.Black.copy(alpha = 0.4f),
        drawerContent = {
            if (householdId != null && myUid != null) {
                HomeDrawer(
                    householdId = householdId,
                    myUid = myUid,
                    onProfile = { scope.launch { drawerState.close() }; onOpenProfile() },
                    onHousehold = { scope.launch { drawerState.close() }; onOpenHouseholdDetails() },
                    onVacationMode = { scope.launch { drawerState.close() }; onOpenVacationMode() },
                    onSettings = { scope.launch { drawerState.close() }; onOpenSettings() },
                    onLogout = { scope.launch { drawerState.close() }; onLogout() }
                )
            }
        }
    ) {
        Column(Modifier.fillMaxSize()) {
            ui.household?.let { h ->
                HavenNameplate(title = h.name, scrollState = scrollState, onMenu = { scope.launch { drawerState.open() } }, onClick = onOpenHouseholdDetails)
            }
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when {
                    ui.error != null -> {
                        Text(ui.error!!, color = MaterialTheme.colorScheme.error)
                        Button({ vm.load() }) { Text("Retry") }
                    }
                    else -> ui.household?.let {
                        AskForNotificationsOnce()
                        if (householdId != null && myUid != null) {
                            Greeting(householdId, myUid)
                            ExpenseStatsSection(householdId, myUid, onOpenLedger, onOpenChores)
                            BalanceSection(householdId, myUid, onOpenLedger)
                            ChoresSection(householdId, myUid, onOpenChores)
                            GrocerySection(householdId, myUid, onOpenGrocery)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Greeting(
    householdId: String,
    myUid: String,
    membersVm: HouseholdMembersViewModel = viewModel(factory = HouseholdMembersViewModel.factory(householdId))
) {
    val members by membersVm.members.collectAsStateWithLifecycle()
    val name = members.firstOrNull { it.uid == myUid }?.displayName.orEmpty()
    val hour by produceState(
        initialValue = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    ) {
        while (true) {
            value = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            delay(1_000)
        }
    }
    val hello = when {
        hour < 12 -> "Good morning,"
        hour < 17 -> "Good afternoon,"
        else -> "Good evening,"
    }
    Column(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp)) {
        Text(hello, fontSize = 13.sp, color = DashboardColors.Muted)
        Text(titleCase(name), fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = DashboardColors.Ink)
    }
}

@Composable
private fun HomeDrawer(
    householdId: String,
    myUid: String,
    onProfile: () -> Unit,
    onHousehold: () -> Unit,
    onVacationMode: () -> Unit,
    onSettings: () -> Unit,
    onLogout: () -> Unit,
    membersVm: HouseholdMembersViewModel = viewModel(factory = HouseholdMembersViewModel.factory(householdId))
) {
    val members by membersVm.members.collectAsStateWithLifecycle()
    val me = members.firstOrNull { it.uid == myUid }
    DrawerContent(
        name = me?.displayName.orEmpty(),
        photoUrl = me?.photoUrl,
        selected = null,
        onProfile = onProfile,
        onHousehold = onHousehold,
        onVacationMode = onVacationMode,
        onSettings = onSettings,
        onLogout = onLogout
    )
}

@Composable
private fun BalanceSection(
    householdId: String,
    myUid: String,
    onOpenLedger: () -> Unit,
    balanceVm: HomeBalanceViewModel = viewModel(factory = HomeBalanceViewModel.factory(householdId, myUid))
) {
    val state by balanceVm.state.collectAsStateWithLifecycle()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        DashboardSectionTitle("EXPENSES")
        HomeBalanceCard(state, onClick = onOpenLedger)
    }
}

@Composable
private fun ExpenseStatsSection(
    householdId: String,
    myUid: String,
    onOpenLedger: () -> Unit,
    onOpenChores: () -> Unit,
    statsVm: HomeExpenseStatsViewModel = viewModel(factory = HomeExpenseStatsViewModel.factory(householdId, myUid))
) {
    val state by statsVm.state.collectAsStateWithLifecycle()
    val contributionVm: HomeContributionViewModel = viewModel(
        key = "contribution_$householdId-$myUid",
        factory = HomeContributionViewModel.factory(householdId, myUid)
    )

    val contributionState by contributionVm.state.collectAsStateWithLifecycle()

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        DashboardSectionTitle("SUMMARY")
        HomeSummaryCard(
        expenseState = state,
        contributionState = contributionState,
        myUid = myUid,
        onOpenLedger = onOpenLedger,
        onOpenChores = onOpenChores
        )
    }
}

@Composable
private fun ChoresSection(
    householdId: String,
    myUid: String,
    onOpenChores: () -> Unit,
    choresVm: HomeChoresViewModel = viewModel(factory = HomeChoresViewModel.factory(householdId, myUid))
) {
    val mine by choresVm.myChores.collectAsStateWithLifecycle()
    HomeChoresCard(mine, onClick = onOpenChores)
}

@Composable
private fun GrocerySection(
    householdId: String,
    myUid: String,
    onOpenGrocery: () -> Unit,
    groceryVm: HomeGroceryViewModel = viewModel(factory = HomeGroceryViewModel.factory(householdId, myUid))
) {
    val state by groceryVm.unboughtItems.collectAsStateWithLifecycle()
    HomeGroceryCard(state, onClick = onOpenGrocery)
}

@Composable
internal fun DashboardSectionTitle(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title,
        modifier = modifier,
        fontSize = 14.sp,
        letterSpacing = 2.sp,
        fontWeight = FontWeight.SemiBold,
        color = DashboardColors.Slate
    )
}
