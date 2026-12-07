package com.app.haven.viewmodel.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.app.haven.actions.chores.ChoreActions
import com.app.haven.actions.household.HouseholdActions
import com.app.haven.appContainer
import com.app.haven.domain.chore.*
import kotlinx.coroutines.flow.*

data class MemberContribution(
    val uid: String,
    val name: String,
    val count: Int,
    val percentage: Double
)

sealed interface HomeContributionState {
    data object Loading : HomeContributionState
    data object Error : HomeContributionState

    data class Success(
        val total: Int,
        val myCount: Int,
        val members: List<MemberContribution>
    ) : HomeContributionState
}

class HomeContributionViewModel(
    chores: ChoreActions,
    households: HouseholdActions,
    householdId: String,
    myUid: String
) : ViewModel() {

    val state: StateFlow<HomeContributionState> = combine(
        households.observeMembers(householdId),
        chores.observeCompletions(householdId)
    ) { storedMembers, completions ->

        val today = todayEpochDay()

        val members = storedMembers
            .filter { it.active }
            .sortedBy { it.uid }
            .map { m ->
                HouseholdMember(
                    uid = m.uid,
                    name = m.displayName,
                    joinedEpochDay = m.joinedAt?.let {
                        epochDayOfMillis(it.time)
                    } ?: today,
                    active = m.active,
                    onVacation = m.vacation,
                    vacationPeriods = m.vacationPeriods.map {
                        VacationPeriod(it.startEpochDay, it.endEpochDay)
                    } + if (m.vacation) {
                        listOf(VacationPeriod(m.vacationStartEpochDay))
                    } else emptyList(),
                    pastMemberships = m.membershipPeriods.map {
                        MembershipPeriod(it.joinedEpochDay, it.leftEpochDay)
                    }
                )
            }

        // Use the same comparison period for every displayed number.
        val shared = completions.filter { done ->
            members.all {
                it.participatedOn(done.completedEpochDay)
            }
        }

        val percentages = contributionPercentages(members, completions)

        val contributions = members.map { member ->
            MemberContribution(
                uid = member.uid,
                name = member.name,
                count = contributionCount(member, shared),
                percentage = percentages[member.uid] ?: 0.0
            )
        }

        val result: HomeContributionState =
            HomeContributionState.Success(
                total = contributions.sumOf { it.count },
                myCount = contributions.firstOrNull {
                    it.uid == myUid
                }?.count ?: 0,
                members = contributions
            )

        result
    }
        .retryWhen { cause, attempt ->
            if (cause is com.google.firebase.firestore.FirebaseFirestoreException &&
                cause.code in setOf(
                    com.google.firebase.firestore.FirebaseFirestoreException.Code.UNAVAILABLE,
                    com.google.firebase.firestore.FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
                ) && attempt < 5) {
                kotlinx.coroutines.delay(1000L)
                true
            } else false
        }
        .catch { emit(HomeContributionState.Error) }
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            HomeContributionState.Loading
        )

    companion object {
        fun factory(householdId: String, myUid: String) =
            viewModelFactory {
                initializer {
                    val c = appContainer()
                    HomeContributionViewModel(
                        c.choreRepository,
                        c.householdActions,
                        householdId,
                        myUid
                    )
                }
            }
    }
}
