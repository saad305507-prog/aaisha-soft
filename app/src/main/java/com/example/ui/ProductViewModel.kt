package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AaishaConstants
import com.example.data.model.AaishaProduct
import com.example.data.model.UiState
import com.example.data.remote.AaishaFirestoreRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ProductOperationState {
    data object Idle : ProductOperationState
    data object Loading : ProductOperationState
    data class Success(val message: String, val affectedProductId: String? = null) : ProductOperationState
    data class Error(val message: String) : ProductOperationState
}

class ProductViewModel(
    private val repository: AaishaFirestoreRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _operationState = MutableStateFlow<ProductOperationState>(ProductOperationState.Idle)
    val operationState: StateFlow<ProductOperationState> = _operationState.asStateFlow()

    private val _fetchedProductsState = MutableStateFlow<UiState<List<AaishaProduct>>>(UiState.Loading)
    val fetchedProductsState: StateFlow<UiState<List<AaishaProduct>>> = _fetchedProductsState.asStateFlow()

    private val _selectedProductState = MutableStateFlow<UiState<AaishaProduct?>>(UiState.Success(null))
    val selectedProductState: StateFlow<UiState<AaishaProduct?>> = _selectedProductState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedWarehouse = MutableStateFlow(AaishaConstants.SHOP_WAREHOUSE)
    val selectedWarehouse: StateFlow<String> = _selectedWarehouse.asStateFlow()

    private val _stockFilter = MutableStateFlow("الكل")
    val stockFilter: StateFlow<String> = _stockFilter.asStateFlow()

    private val _toastEvents = MutableSharedFlow<Pair<String, Boolean>>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<Pair<String, Boolean>> = _toastEvents.asSharedFlow()

    /**
     * Real-time Firestore listener stream for the signed-in user's products collection.
     */
    val productsState: StateFlow<UiState<List<AaishaProduct>>> =
        repository.observeProducts(currentUserId)
            .map<List<AaishaProduct>, UiState<List<AaishaProduct>>> { products ->
                UiState.Success(products)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing products", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "حدث خطأ في قراءة الأصناف"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val filteredProducts: StateFlow<List<AaishaProduct>> =
        combine(
            productsState,
            searchQuery,
            selectedWarehouse,
            stockFilter
        ) { state, query, warehouse, status ->
            val all = (state as? UiState.Success)?.data ?: emptyList()
            all.filter { product ->
                val warehouseOk = warehouse.isBlank() || warehouse == "الكل" || product.warehouse == warehouse
                val statusOk = status == "الكل" || product.stockStatus == status
                val queryOk = product.matchesCodeOrName(query)
                warehouseOk && statusOk && queryOk
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateSelectedWarehouse(warehouse: String) {
        _selectedWarehouse.value = warehouse
    }

    fun updateStockFilter(filter: String) {
        _stockFilter.value = filter
    }

    fun clearOperationState() {
        _operationState.value = ProductOperationState.Idle
    }

    // ------------------------------------------------------------------------
    // Firestore CRUD Operations: Create (Add), Read (Fetch), Update, Delete
    // ------------------------------------------------------------------------

    fun addProduct(
        product: AaishaProduct,
        onSuccess: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            _operationState.value = ProductOperationState.Loading
            try {
                repository.addProduct(product)
                    .onSuccess { newId ->
                        val msg = "تمت إضافة الصنف للمخزن"
                        _operationState.value = ProductOperationState.Success(msg, newId)
                        _toastEvents.tryEmit(msg to false)
                        onSuccess(newId)
                    }
                    .onFailure { err ->
                        val msg = err.localizedMessage ?: "تعذرت إضافة الصنف"
                        _operationState.value = ProductOperationState.Error(msg)
                        _toastEvents.tryEmit(msg to true)
                    }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun fetchProducts(onResult: (Result<List<AaishaProduct>>) -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            _fetchedProductsState.value = UiState.Loading
            _operationState.value = ProductOperationState.Loading
            try {
                val result = repository.fetchProducts(currentUserId)
                result
                    .onSuccess { products ->
                        _fetchedProductsState.value = UiState.Success(products)
                        _operationState.value = ProductOperationState.Success("تم تحديث قائمة الأصناف (${products.size})")
                    }
                    .onFailure { err ->
                        val msg = err.localizedMessage ?: "تعذر جلب الأصناف من Firestore"
                        _fetchedProductsState.value = UiState.Error(msg)
                        _operationState.value = ProductOperationState.Error(msg)
                        _toastEvents.tryEmit(msg to true)
                    }
                onResult(result)
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun fetchProductById(
        productId: String,
        onResult: (Result<AaishaProduct?>) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            _selectedProductState.value = UiState.Loading
            try {
                val result = repository.fetchProductById(productId, currentUserId)
                result
                    .onSuccess { product ->
                        _selectedProductState.value = UiState.Success(product)
                    }
                    .onFailure { err ->
                        val msg = err.localizedMessage ?: "تعذر قراءة بيانات الصنف"
                        _selectedProductState.value = UiState.Error(msg)
                        _toastEvents.tryEmit(msg to true)
                    }
                onResult(result)
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun updateProduct(
        product: AaishaProduct,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            _operationState.value = ProductOperationState.Loading
            try {
                repository.updateProduct(product)
                    .onSuccess {
                        val msg = "تم تحديث الصنف وباركوداته"
                        _operationState.value = ProductOperationState.Success(msg, product.id)
                        _toastEvents.tryEmit(msg to false)
                        onSuccess()
                    }
                    .onFailure { err ->
                        val msg = err.localizedMessage ?: "تعذر تحديث بيانات الصنف"
                        _operationState.value = ProductOperationState.Error(msg)
                        _toastEvents.tryEmit(msg to true)
                    }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun deleteProduct(
        productId: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            _operationState.value = ProductOperationState.Loading
            try {
                repository.deleteProduct(productId)
                    .onSuccess {
                        val msg = "تم حذف الصنف"
                        _operationState.value = ProductOperationState.Success(msg, productId)
                        _toastEvents.tryEmit(msg to false)
                        onSuccess()
                    }
                    .onFailure { err ->
                        val msg = err.localizedMessage ?: "تعذر حذف الصنف لارتباطه بعمليات أو أرصدة"
                        _operationState.value = ProductOperationState.Error(msg)
                        _toastEvents.tryEmit(msg to true)
                    }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun saveProduct(
        product: AaishaProduct,
        isEdit: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        if (isEdit) {
            updateProduct(product, onSuccess)
        } else {
            addProduct(product) { onSuccess() }
        }
    }

    fun addBarcodeToProduct(product: AaishaProduct, barcode: String) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.addBarcodeToProduct(product, barcode)
                    .onSuccess {
                        val msg = "تمت إضافة الباركود للصنف"
                        _operationState.value = ProductOperationState.Success(msg, product.id)
                        _toastEvents.tryEmit(msg to false)
                    }
                    .onFailure { err ->
                        val msg = err.localizedMessage ?: "تعذرت إضافة الباركود"
                        _operationState.value = ProductOperationState.Error(msg)
                        _toastEvents.tryEmit(msg to true)
                    }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun saveBarcodesList(product: AaishaProduct, barcodes: List<String>) {
        val cleaned = barcodes.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val nextSku = product.sku.trim().ifBlank { cleaned.firstOrNull() ?: "" }
        val updated = product.copy(
            sku = nextSku,
            barcodes = (listOf(nextSku) + cleaned).filter { it.isNotEmpty() }.distinct()
        )
        updateProduct(updated)
    }

    fun transferStock(
        productId: String,
        fromWarehouse: String,
        toWarehouse: String,
        qty: Double
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val currentProducts = (productsState.value as? UiState.Success)?.data ?: emptyList()
                repository.transferStock(currentProducts, productId, fromWarehouse, toWarehouse, qty)
                    .onSuccess {
                        val msg = "تم تحويل الكمية إلى $toWarehouse"
                        _operationState.value = ProductOperationState.Success(msg, productId)
                        _toastEvents.tryEmit(msg to false)
                    }
                    .onFailure { err ->
                        val msg = err.localizedMessage ?: "تعذر تحويل الكمية"
                        _operationState.value = ProductOperationState.Error(msg)
                        _toastEvents.tryEmit(msg to true)
                    }
            } finally {
                _isBusy.value = false
            }
        }
    }

    private companion object {
        const val TAG = "ProductVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
