package com.example.pawpatrol.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pawpatrol.data.repository.IPawPatrolRepository
import com.example.pawpatrol.models.Customer
import com.example.pawpatrol.models.Dog
import com.example.pawpatrol.models.Walk
import com.example.pawpatrol.models.WalkDogCrossRef
import com.example.pawpatrol.models.WalkStatus
import com.example.pawpatrol.models.WalkWithDogs
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import javax.inject.Inject
import androidx.lifecycle.LiveData
import androidx.lifecycle.asLiveData



@HiltViewModel
class PawPatrolViewModel @Inject constructor(
    private val repository: IPawPatrolRepository  // Change from PawPatrolRepository to IPawPatrolRepository
) : ViewModel() {
    // State flows
    private val _customers = MutableStateFlow<List<Customer>>(emptyList())
    val customers = _customers.asStateFlow()

    private val _selectedCustomer = MutableStateFlow<Customer?>(null)
    val selectedCustomer = _selectedCustomer.asStateFlow()
    // Add these properties and methods to your ViewModel class
    private val _customerVerificationResult = MutableStateFlow<CustomerVerificationResult?>(null)
    val customerVerificationResult: StateFlow<CustomerVerificationResult?> = _customerVerificationResult
    
    fun startCustomerVerification(phone: String) {
        viewModelScope.launch {
            try {
                val result = verifyPhoneNumber(phone)
                _customerVerificationResult.value = result
            } catch (e: Exception) {
                Log.e("PawPatrolViewModel", "Error fetching customer", e)
                _customerVerificationResult.value = CustomerVerificationResult.Error("Verification error: ${e.message}")
            }
        }
    }
    fun resetCustomerVerification() {
        _customerVerificationResult.value = null
    }
    // val customerVerificationResult = _customerVerificationResult.asStateFlow()
    private val _dogs = MutableStateFlow<List<Dog>>(emptyList())
    val dogs = _dogs.asStateFlow()

    private val _customerDogs = MutableStateFlow<List<Dog>>(emptyList())
    val customerDogs = _customerDogs.asStateFlow()

    private val _generatedDogId = MutableStateFlow<String?>(null)
    val generatedDogId = _generatedDogId.asStateFlow()
    fun resetGeneratedDogId() {
        _generatedDogId.value = null
    }
    private val _saveResult = MutableSharedFlow<SaveResult>()
    val saveResult = _saveResult.asSharedFlow()
    /**
     * Gets a customer by phone number directly without using flows
     * @param phone The phone number to search for
     * @return The customer if found, null otherwise
     */
    suspend fun getCustomerByPhone(phone: String): Customer? {
        return try {
            repository.getCustomerByPhone(phone).firstOrNull()
        } catch (e: Exception) {
            Log.e("PawPatrolViewModel", "Error fetching customer", e)
            null
        }
    }
    suspend fun verifyPhoneNumber(phone: String): CustomerVerificationResult {
        return try {
            val cleanPhone = phone.filter { it.isDigit() }
            Log.d("PhoneVerification", "Verifying phone: $cleanPhone")
    
            if (cleanPhone.length != 10) {
                Log.w("PhoneVerification", "Invalid phone length: ${cleanPhone.length}")
                return CustomerVerificationResult.Error("Phone must be 10 digits")
            }
            val customer = repository.getCustomerByPhone(cleanPhone)
                .firstOrNull { it != null }
    
            Log.d("PhoneVerification", "Database result: ${customer?.phone}")
    
            customer?.let {
                _selectedCustomer.value = it
                CustomerVerificationResult.Found(it)
            } ?: CustomerVerificationResult.NotFound
        } catch (e: Exception) {
            Log.e("PhoneVerification", "Verification failed", e)
            CustomerVerificationResult.Error("Server error: ${e.message?.take(50)}")
        }
    }
    fun insertCustomer(customer: Customer) {
        viewModelScope.launch {
            try {
                val exists = repository.checkCustomerExists(customer.phone).first()
                if (exists) {
                    _saveResult.emit(SaveResult.Error("Customer with this phone number already exists"))
                    return@launch
                }
    
                repository.insertCustomer(customer)
                val savedCustomer = repository.getCustomerByPhone(customer.phone).first()
    
                if (savedCustomer != null) {
                    _selectedCustomer.value = customer
                    _customerVerificationResult.value = CustomerVerificationResult.Found(customer)
                    _saveResult.emit(SaveResult.Success)
                } else {
                    _saveResult.emit(SaveResult.Error("Failed to verify customer was saved"))
                }
            } catch (e: Exception) {
                _saveResult.emit(SaveResult.Error("Failed to save customer: ${e.message}"))
            }
        }
    }
    fun deleteCustomer(customer: Customer) {
        viewModelScope.launch {
            try {
                // Delete all dogs associated with this customer first
                val dogs = repository.getDogsForCustomer(customer.phone)
                for (dog in dogs) {
                    repository.deleteDog(dog)
                }
                
                // Then delete the customer
                repository.deleteCustomer(customer)
                
                // Refresh the customer list
                searchCustomers("")
            } catch (e: Exception) {
                Log.e("PawPatrolViewModel", "Error deleting customer: ${e.message}")
            }
        }
    }
    fun searchCustomers(query: String) {
        viewModelScope.launch {
            try {
                repository.searchCustomers(query).collect { customers ->
                    _customers.value = customers
                }
            } catch (e: Exception) {
                _customers.value = emptyList()
            }
        }
    }
    fun getDogsByOwner(ownerPhone: String) {
        viewModelScope.launch {
            try {
                repository.getDogsByOwner(ownerPhone).collect { dogs ->
                    _dogs.value = dogs
                    _customerDogs.value = dogs  // Also update the customerDogs StateFlow
                    Log.d("PawPatrolViewModel", "Updated customerDogs with ${dogs.size} dogs")
                }
            } catch (e: Exception) {
                Log.e("PawPatrolViewModel", "Error fetching dogs for owner", e)
                _dogs.value = emptyList()
                _customerDogs.value = emptyList()  // Also clear customerDogs on error
            }
        }
    }
    fun deleteDog(dog: Dog) {
        viewModelScope.launch {
            try {
                try {
                    repository.deleteDog(dog)
                    
                    // Refresh the dog list for the current customer
                    _selectedCustomer.value?.let { customer ->
                        getDogsByOwner(customer.phone)  // Use getDogsByOwner instead of loadDogsForCustomer
                    }
                    
                    _saveResult.emit(SaveResult.Success)
                } catch (e: Exception) {
                    Log.e("PawPatrolViewModel", "Error deleting dog: ${e.message}")
                    _saveResult.emit(SaveResult.Error("Failed to delete dog: ${e.message}"))
                }
            } catch (e: Exception) {
                Log.e("PawPatrolViewModel", "Error deleting dog: ${e.message}")
                _saveResult.emit(SaveResult.Error("Failed to delete dog: ${e.message}"))
            }
        }
    }

    fun setSelectedCustomer(customer: Customer) {
        viewModelScope.launch {
            _selectedCustomer.value = customer
            getDogsByOwner(customer.phone)  // Updated to use getDogsByOwner
        }
    }
    fun clearSelectedCustomer() {
        viewModelScope.launch {
            _selectedCustomer.value = null
            _customerVerificationResult.value = null
        }
    }
    // Add this method to get dogs synchronously for debugging
    suspend fun getDogsByOwnerSync(ownerPhone: String): List<Dog> {
        return repository.getDogsByOwnerSync(ownerPhone)
    }
    
    // Update this method to accept a Long parameter
    suspend fun getDogById(dogId: Long): Dog? {
        return try {
            repository.getDogById(dogId.toString())
        } catch (e: Exception) {
            Log.e("PawPatrolViewModel", "Error fetching dog by ID", e)
            null
        }
    }
    
    // Fix validateDogInput method
    fun validateDogInput(
        name: String,
        breed: String,
        size: String
    ): Boolean {
        return name.isNotBlank() && breed.isNotBlank() && size.isNotBlank()
    }
    
    // Fix saveDog method to handle Long dogId
    fun saveDog(dog: Dog) {
        viewModelScope.launch {
            try {
                val customer = _selectedCustomer.value
                if (customer == null) {
                    _saveResult.emit(SaveResult.Error("No customer selected"))
                    return@launch
                }
                
                // Generate a Long dogId if needed
                val finalDogId = if (dog.dogId == 0L) {
                    System.currentTimeMillis() // Generate a timestamp-based ID
                } else {
                    dog.dogId
                }
                
                val dogWithId = dog.copy(
                    dogId = finalDogId,
                    ownerPhone = customer.phone
                )
    
                repository.insertDog(dogWithId)
                _saveResult.emit(SaveResult.Success)
                getDogsByOwner(customer.phone)
            } catch (e: Exception) {
                _saveResult.emit(SaveResult.Error("Failed to save dog: ${e.message}"))
            }
        }
    }

    // Add these walk-related methods inside the class, before the final closing brace
    suspend fun getWalkWithDogs(walkId: Long): WalkWithDogs? {
        return try {
            repository.getWalkWithDogs(walkId)
        } catch (e: Exception) {
            Log.e("PawPatrolViewModel", "Error fetching walk with dogs", e)
            null
        }
    }


    fun getWalks() = repository.getAllWalks()
    
    fun updateWalk(walk: Walk) {
        viewModelScope.launch {
            repository.updateWalk(walk)
        }
    }
    
    // This method replaces the cancelWalk method
    fun cancelWalk(walk: Walk) {
        viewModelScope.launch {
            val cancelledWalk = walk.copy(status = WalkStatus.CANCELLED)
            repository.updateWalk(cancelledWalk)
        }
    }

    suspend fun insertWalk(walk: Walk): Long {
        return try {
            repository.insertWalk(walk)
        } catch (e: Exception) {
            Log.e("PawPatrolViewModel", "Error inserting walk", e)
            throw e
        }
    }

    suspend fun insertWalkDogCrossRefs(crossRefs: List<WalkDogCrossRef>) {
        try {
            repository.insertWalkDogCrossRefs(crossRefs)
        } catch (e: Exception) {
            Log.e("PawPatrolViewModel", "Error inserting walk-dog cross refs", e)
            throw e
        }
    }
    
    // Add this method if it doesn't exist
    fun updateWalk(walkId: String, status: WalkStatus) {
        viewModelScope.launch {
            try {
                // Convert walkId to Long if needed
                val walkIdLong = walkId.toLongOrNull() ?: return@launch
                
                // Get the current walk
                val walk = repository.getWalkById(walkIdLong) ?: return@launch
                
                // Update the status
                val updatedWalk = walk.copy(status = status)
                repository.updateWalk(updatedWalk)
                
                // Log success
                Log.d("PawPatrolViewModel", "Successfully updated walk $walkId to status $status")
            } catch (e: Exception) {
                Log.e("PawPatrolViewModel", "Error updating walk status: ${e.message}")
            }
        }
    }

    // Add this property to your ViewModel class
    private val _walksData = MutableStateFlow<List<Walk>>(emptyList())
    val walksData = _walksData.asStateFlow()
    
    // Add this method to get walks by status
    fun getWalksByStatus(status: WalkStatus?): LiveData<List<Walk>> {
        return if (status == null) {
            repository.getAllWalks().asLiveData()
        } else {
            repository.getWalksByStatus(status).asLiveData()
        }
    }
    
    // Add this method to your PawPatrolViewModel class
    suspend fun deleteWalk(walk: Walk) {
        repository.deleteWalk(walk)
    }
}

// Keep these classes outside the ViewModel class
sealed class SaveResult {
    object Success : SaveResult()
    data class Error(val message: String) : SaveResult()
}

sealed class CustomerVerificationResult {
    data class Found(val customer: Customer) : CustomerVerificationResult()
    object NotFound : CustomerVerificationResult()
    data class Error(val message: String) : CustomerVerificationResult()
}
