import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lhriskmanagementsecurity.data.repo.TrackingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class TrackingViewModel(private val repo: TrackingRepository) : ViewModel() {

    val state = MutableStateFlow<ResultState>(ResultState.Idle)

    fun getAllSupervisors() = viewModelScope.launch {
        state.value = ResultState.Loading
        try {
            state.value = ResultState.Success(repo.getAllSupervisors())
        } catch (e: Exception) {
            state.value = ResultState.Error(e.message ?: "Unknown error")
        }
    }

    fun getSupervisorHistory(id: String, hoursBack: Int) = viewModelScope.launch {
        state.value = ResultState.Loading
        try {
            state.value = ResultState.Success(repo.getSupervisorHistory(id, hoursBack))
        } catch (e: Exception) {
            state.value = ResultState.Error(e.message ?: "Unknown error")
        }
    }

    fun testNotification() = viewModelScope.launch {
        try { state.value = ResultState.Success(repo.testNotification()) }
        catch (e: Exception) { state.value = ResultState.Error(e.message ?: "Unknown Error") }
    }

    sealed class ResultState {
        object Idle : ResultState()
        object Loading : ResultState()
        data class Success(val data: Any) : ResultState()
        data class Error(val message: String) : ResultState()
    }
}
