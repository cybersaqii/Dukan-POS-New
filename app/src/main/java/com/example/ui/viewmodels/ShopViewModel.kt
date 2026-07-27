package com.example.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.models.*
import com.example.data.repository.FirebaseRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class ShopViewModel(
    val repository: FirebaseRepository = FirebaseRepository(),
    val uid: String
) : ViewModel() {

    // Firestore Collections State
    val userProfile: StateFlow<User?> = repository.getUserProfileFlow(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val products: StateFlow<List<Product>> = repository.getProductsFlow(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<Category>> = repository.getCategoriesFlow(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customers: StateFlow<List<Customer>> = repository.getCustomersFlow(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<Transaction>> = repository.getTransactionsFlow(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val expenses: StateFlow<List<Expense>> = repository.getExpensesFlow(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val appSettings: StateFlow<AppSettings> = repository.getAppSettingsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val userPaymentRequests: StateFlow<List<PaymentRequest>> = repository.getPaymentRequestsForUserFlow(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // -------------------------------------------------------------------------------------
    // REAL-TIME COMPUTED METRICS
    // -------------------------------------------------------------------------------------

    // 1. Total Current Stock Value (sum of stockQuantity * costPrice)
    val totalCurrentStockValue: StateFlow<Double> = products.map { list ->
        try {
            list.sumOf { (it.stockQuantity.coerceAtLeast(0)) * (if (it.costPrice.isNaN() || it.costPrice.isInfinite()) 0.0 else it.costPrice) }
        } catch (e: Throwable) { 0.0 }
    }.catch { emit(0.0) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // 2. Today's Sales
    val todaySales: StateFlow<Double> = transactions.map { list ->
        try {
            val todayStr = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
            list.filter {
                try {
                    SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date(it.timestamp)) == todayStr
                } catch (e: Throwable) { false }
            }.sumOf { if (it.total.isNaN() || it.total.isInfinite()) 0.0 else it.total }
        } catch (e: Throwable) { 0.0 }
    }.catch { emit(0.0) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // 3. Low Stock Alert Count
    val lowStockCount: StateFlow<Int> = products.map { list ->
        try {
            list.count { it.stockQuantity <= it.minStockThreshold }
        } catch (e: Throwable) { 0 }
    }.catch { emit(0) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // 4. Total Customers
    val totalCustomersCount: StateFlow<Int> = customers.map {
        try { it.size } catch (e: Throwable) { 0 }
    }.catch { emit(0) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // 5. Total Udhaar Owed by Customers
    val totalUdhaarOwed: StateFlow<Double> = customers.map { list ->
        try {
            list.filter { it.totalBalance > 0 }.sumOf { if (it.totalBalance.isNaN() || it.totalBalance.isInfinite()) 0.0 else it.totalBalance }
        } catch (e: Throwable) { 0.0 }
    }.catch { emit(0.0) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // Subscription status calculation
    val isSubscriptionActive: StateFlow<Boolean> = userProfile.map { user ->
        try {
            if (user == null) true
            else user.subscriptionEndDate > System.currentTimeMillis()
        } catch (e: Throwable) { true }
    }.catch { emit(true) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val daysRemaining: StateFlow<Int> = userProfile.map { user ->
        try {
            if (user == null) 3
            else {
                val diffMs = user.subscriptionEndDate - System.currentTimeMillis()
                (diffMs / 86400000L).coerceAtLeast(0L).toInt()
            }
        } catch (e: Throwable) { 3 }
    }.catch { emit(3) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 3)

    // -------------------------------------------------------------------------------------
    // POS / CART STATE
    // -------------------------------------------------------------------------------------

    private val _cartItems = MutableStateFlow<List<CartItem>>(emptyList())
    val cartItems: StateFlow<List<CartItem>> = _cartItems.asStateFlow()

    private val _cartDiscount = MutableStateFlow(0.0)
    val cartDiscount: StateFlow<Double> = _cartDiscount.asStateFlow()

    private val _cartTaxRate = MutableStateFlow(0.0) // Tax percentage e.g. 0%
    val cartTaxRate: StateFlow<Double> = _cartTaxRate.asStateFlow()

    val cartSubtotal: StateFlow<Double> = _cartItems.map { list ->
        try { list.sumOf { it.totalPrice } } catch (e: Throwable) { 0.0 }
    }.catch { emit(0.0) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val cartTotal: StateFlow<Double> = combine(_cartItems, _cartDiscount, _cartTaxRate) { items, discount, taxRate ->
        try {
            val sub = items.sumOf { it.totalPrice }
            val tax = (sub - discount).coerceAtLeast(0.0) * (taxRate / 100.0)
            ((sub - discount) + tax).coerceAtLeast(0.0)
        } catch (e: Throwable) { 0.0 }
    }.catch { emit(0.0) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    private val _lastCompletedTransaction = MutableStateFlow<Transaction?>(null)
    val lastCompletedTransaction: StateFlow<Transaction?> = _lastCompletedTransaction.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun addToCart(product: Product) {
        val current = _cartItems.value.toMutableList()
        val index = current.indexOfFirst { it.product.id == product.id }
        if (index >= 0) {
            val existing = current[index]
            if (existing.quantity + 1 <= product.stockQuantity) {
                current[index] = existing.copy(quantity = existing.quantity + 1)
            } else {
                _statusMessage.value = "Cannot exceed available stock (${product.stockQuantity})"
            }
        } else {
            if (product.stockQuantity > 0) {
                current.add(CartItem(product = product, quantity = 1, unitSellingPrice = product.sellingPrice))
            } else {
                _statusMessage.value = "Item is out of stock!"
            }
        }
        _cartItems.value = current
    }

    fun updateCartQuantity(product: Product, newQty: Int) {
        val current = _cartItems.value.toMutableList()
        val index = current.indexOfFirst { it.product.id == product.id }
        if (index >= 0) {
            if (newQty <= 0) {
                current.removeAt(index)
            } else if (newQty <= product.stockQuantity) {
                current[index] = current[index].copy(quantity = newQty)
            } else {
                _statusMessage.value = "Max available stock is ${product.stockQuantity}"
            }
        }
        _cartItems.value = current
    }

    fun applyCartDiscount(discount: Double) {
        _cartDiscount.value = discount.coerceAtLeast(0.0)
    }

    fun clearCart() {
        _cartItems.value = emptyList()
        _cartDiscount.value = 0.0
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun clearReceiptDialog() {
        _lastCompletedTransaction.value = null
    }

    fun completeCheckout(
        paymentMethod: String,
        selectedCustomer: Customer?,
        paidAmount: Double
    ) {
        val items = _cartItems.value
        if (items.isEmpty()) {
            _statusMessage.value = "Cart is empty!"
            return
        }

        val subtotal = items.sumOf { it.totalPrice }
        val discount = _cartDiscount.value
        val tax = (subtotal - discount).coerceAtLeast(0.0) * (_cartTaxRate.value / 100.0)
        val grandTotal = ((subtotal - discount) + tax).coerceAtLeast(0.0)

        val change = (paidAmount - grandTotal).coerceAtLeast(0.0)

        val tx = Transaction(
            items = items,
            subtotal = subtotal,
            discount = discount,
            tax = tax,
            total = grandTotal,
            paidAmount = if (paymentMethod == "udhaar") 0.0 else paidAmount,
            changeAmount = change,
            paymentMethod = paymentMethod,
            customerId = selectedCustomer?.id ?: "",
            customerName = selectedCustomer?.name ?: if (paymentMethod == "udhaar") "Udhaar Customer" else "Cash Customer"
        )

        viewModelScope.launch {
            repository.completeTransaction(uid, tx, products.value).fold(
                onSuccess = { completedTx ->
                    _lastCompletedTransaction.value = completedTx
                    clearCart()
                    _statusMessage.value = "Sale Completed! Invoice #${completedTx.billNo}"
                },
                onFailure = { ex ->
                    _statusMessage.value = "Checkout error: ${ex.message}"
                }
            )
        }
    }

    // -------------------------------------------------------------------------------------
    // INVENTORY & CATEGORY ACTIONS
    // -------------------------------------------------------------------------------------

    fun saveProduct(product: Product) {
        viewModelScope.launch {
            repository.saveProduct(uid, product).fold(
                onSuccess = { _statusMessage.value = "Product saved successfully" },
                onFailure = { _statusMessage.value = "Error: ${it.message}" }
            )
        }
    }

    fun deleteProduct(productId: String) {
        viewModelScope.launch {
            repository.deleteProduct(uid, productId).fold(
                onSuccess = { _statusMessage.value = "Product deleted" },
                onFailure = { _statusMessage.value = "Error: ${it.message}" }
            )
        }
    }

    fun addCategory(categoryName: String) {
        if (categoryName.isBlank()) return
        viewModelScope.launch {
            repository.addCategory(uid, categoryName).fold(
                onSuccess = { _statusMessage.value = "Category added" },
                onFailure = { _statusMessage.value = "Error adding category: ${it.message}" }
            )
        }
    }

    fun deleteCategory(categoryId: String) {
        viewModelScope.launch {
            repository.deleteCategory(uid, categoryId).fold(
                onSuccess = { _statusMessage.value = "Category deleted" },
                onFailure = { _statusMessage.value = "Error: ${it.message}" }
            )
        }
    }

    // -------------------------------------------------------------------------------------
    // KHATA / CUSTOMER ACTIONS
    // -------------------------------------------------------------------------------------

    fun saveCustomer(customer: Customer) {
        viewModelScope.launch {
            repository.saveCustomer(uid, customer).fold(
                onSuccess = { _statusMessage.value = "Customer saved" },
                onFailure = { _statusMessage.value = "Error: ${it.message}" }
            )
        }
    }

    fun getKhataEntriesFlow(customerId: String): Flow<List<KhataEntry>> {
        return repository.getKhataEntriesFlow(uid, customerId)
    }

    fun addKhataEntry(entry: KhataEntry) {
        viewModelScope.launch {
            repository.addKhataEntry(uid, entry).fold(
                onSuccess = { _statusMessage.value = "Khata entry recorded" },
                onFailure = { _statusMessage.value = "Error: ${it.message}" }
            )
        }
    }

    // -------------------------------------------------------------------------------------
    // EXPENSE ACTIONS
    // -------------------------------------------------------------------------------------

    fun saveExpense(expense: Expense) {
        viewModelScope.launch {
            repository.saveExpense(uid, expense).fold(
                onSuccess = { _statusMessage.value = "Expense logged" },
                onFailure = { _statusMessage.value = "Error: ${it.message}" }
            )
        }
    }

    fun deleteExpense(expenseId: String) {
        viewModelScope.launch {
            repository.deleteExpense(uid, expenseId).fold(
                onSuccess = { _statusMessage.value = "Expense deleted" },
                onFailure = { _statusMessage.value = "Error: ${it.message}" }
            )
        }
    }

    // -------------------------------------------------------------------------------------
    // SUBSCRIPTION REQUEST SUBMISSION
    // -------------------------------------------------------------------------------------

    fun submitSubscriptionPayment(
        plan: String,
        amount: Double,
        screenshotBase64: String,
        referenceId: String
    ) {
        val user = userProfile.value
        val req = PaymentRequest(
            uid = uid,
            shopOwnerName = user?.name ?: "Shop Owner",
            shopName = user?.shopName ?: "My Shop",
            email = user?.email ?: "",
            plan = plan,
            amount = amount,
            screenshotBase64 = screenshotBase64,
            referenceId = referenceId
        )

        viewModelScope.launch {
            repository.submitPaymentRequest(req).fold(
                onSuccess = {
                    _statusMessage.value = "Payment submitted! Super Admin will review shorty."
                },
                onFailure = { ex ->
                    _statusMessage.value = "Submission error: ${ex.message}"
                }
            )
        }
    }
}
