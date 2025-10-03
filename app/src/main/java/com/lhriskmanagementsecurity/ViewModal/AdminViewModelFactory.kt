import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.lhriskmanagementsecurity.ViewModal.AdminViewModel
import com.lhriskmanagementsecurity.data.repo.AdminRepository

class AdminViewModelFactory(
    private val repo: AdminRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AdminViewModel::class.java)) {
            return AdminViewModel(repo) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}