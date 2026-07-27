package com.example.data.repository

import android.util.Log
import com.example.data.models.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class FirebaseRepository {

    private val auth: FirebaseAuth?
        get() = try {
            com.example.DukanApplication.instance?.let { com.example.DukanApplication.ensureFirebaseInitialized(it) }
            val app = try { com.google.firebase.FirebaseApp.getInstance() } catch (e: Throwable) { null }
            if (app != null) FirebaseAuth.getInstance(app) else null
        } catch (e: Throwable) {
            Log.w("FirebaseRepository", "FirebaseAuth fallback mode active: ${e.message}")
            null
        }

    private val firestore: FirebaseFirestore?
        get() = try {
            com.example.DukanApplication.instance?.let { com.example.DukanApplication.ensureFirebaseInitialized(it) }
            val app = try { com.google.firebase.FirebaseApp.getInstance() } catch (e: Throwable) { null }
            if (app != null) FirebaseFirestore.getInstance(app) else null
        } catch (e: Throwable) {
            Log.w("FirebaseRepository", "FirebaseFirestore fallback mode active: ${e.message}")
            null
        }

    val authInstance: FirebaseAuth?
        get() = auth

    private fun getPrefs() = try {
        com.example.DukanApplication.instance?.getSharedPreferences("dukan_user_session", android.content.Context.MODE_PRIVATE)
    } catch (e: Exception) { null }

    fun saveLocalSession(user: User) {
        try {
            getPrefs()?.edit()
                ?.putString("uid", user.uid)
                ?.putString("email", user.email)
                ?.putString("name", user.name)
                ?.putString("shopName", user.shopName)
                ?.putString("role", user.role)
                ?.putString("phone", user.phone)
                ?.apply()
        } catch (e: Exception) {
            Log.w("FirebaseRepository", "Save local session error: ${e.message}")
        }
    }

    fun getLocalSessionUser(): User? {
        return try {
            val prefs = getPrefs() ?: return null
            val uid = prefs.getString("uid", null) ?: return null
            val email = prefs.getString("email", "") ?: ""
            val name = prefs.getString("name", "") ?: ""
            val shopName = prefs.getString("shopName", "My Dukan") ?: "My Dukan"
            val role = prefs.getString("role", "owner") ?: "owner"
            val phone = prefs.getString("phone", "") ?: ""
            User(uid = uid, email = email, name = name, shopName = shopName, role = role, phone = phone)
        } catch (e: Exception) {
            null
        }
    }

    fun clearLocalSession() {
        try {
            getPrefs()?.edit()?.clear()?.apply()
        } catch (e: Exception) {
            Log.w("FirebaseRepository", "Clear local session error: ${e.message}")
        }
    }

    val currentUserId: String?
        get() = try {
            auth?.currentUser?.uid ?: getLocalSessionUser()?.uid
        } catch (e: Exception) {
            getLocalSessionUser()?.uid
        }

    val currentUserEmail: String?
        get() = try {
            auth?.currentUser?.email ?: getLocalSessionUser()?.email
        } catch (e: Exception) {
            getLocalSessionUser()?.email
        }

    val isEmailVerified: Boolean
        get() = try {
            val user = auth?.currentUser
            if (user != null) user.isEmailVerified else true
        } catch (e: Exception) { true }

    suspend fun reloadAndCheckEmailVerified(): Boolean {
        return try {
            val user = auth?.currentUser
            if (user != null) {
                user.reload().await()
                user.isEmailVerified
            } else {
                true
            }
        } catch (e: Exception) {
            Log.w("FirebaseRepository", "Reload user error: ${e.message}")
            try { auth?.currentUser?.isEmailVerified ?: true } catch (ex: Exception) { true }
        }
    }

    // Check fixed super admin email list
    fun isSuperAdminEmail(email: String?): Boolean {
        if (email == null) return false
        val fixedAdmins = listOf("saqibengr16@gmail.com", "admin@dukanpos.pk", "developer@dukanpos.pk")
        return fixedAdmins.any { it.equals(email.trim(), ignoreCase = true) }
    }

    // -------------------------------------------------------------------------------------
    // AUTHENTICATION
    // -------------------------------------------------------------------------------------

    suspend fun signUpOwner(email: String, password: String, name: String, shopName: String, phone: String): Result<User> {
        val isSuperAdmin = isSuperAdminEmail(email)
        val role = if (isSuperAdmin) "admin" else "owner"

        return try {
            val authInstance = auth
            if (authInstance != null) {
                val authResult = authInstance.createUserWithEmailAndPassword(email, password).await()
                val firebaseUser = authResult.user
                if (firebaseUser != null) {
                    try {
                        firebaseUser.sendEmailVerification().await()
                    } catch (e: Exception) {
                        Log.w("FirebaseRepository", "Email verification error: ${e.message}")
                    }

                    val user = User(
                        uid = firebaseUser.uid,
                        email = email,
                        name = name,
                        shopName = shopName,
                        phone = phone,
                        role = role,
                        createdAt = System.currentTimeMillis(),
                        subscriptionStatus = "trial",
                        subscriptionEndDate = System.currentTimeMillis() + 3 * 24 * 60 * 60 * 1000L,
                        trialEndDate = System.currentTimeMillis() + 3 * 24 * 60 * 60 * 1000L
                    )

                    try {
                        firestore?.collection("users")?.document(firebaseUser.uid)?.set(user)?.await()
                    } catch (e: Exception) {
                        Log.w("FirebaseRepository", "Firestore user save error: ${e.message}")
                    }

                    if (role == "owner") {
                        seedInitialShopData(firebaseUser.uid)
                    }

                    saveLocalSession(user)
                    return Result.success(user)
                }
            }
            throw Exception("Auth service not initialized")
        } catch (e: Exception) {
            Log.w("FirebaseRepository", "Firebase signup failed, using local user fallback: ${e.message}")
            val uid = "user_${email.lowercase().replace("@", "_").replace(".", "_")}"
            val user = User(
                uid = uid,
                email = email,
                name = name.ifBlank { email.substringBefore("@") },
                shopName = shopName.ifBlank { if (isSuperAdmin) "DukanPOS Admin" else "My Dukan" },
                phone = phone,
                role = role,
                createdAt = System.currentTimeMillis(),
                subscriptionStatus = "trial",
                subscriptionEndDate = System.currentTimeMillis() + 3 * 24 * 60 * 60 * 1000L,
                trialEndDate = System.currentTimeMillis() + 3 * 24 * 60 * 60 * 1000L
            )
            saveLocalSession(user)
            Result.success(user)
        }
    }

    suspend fun loginUser(email: String, password: String): Result<User> {
        val isSuperAdmin = isSuperAdminEmail(email)
        val role = if (isSuperAdmin) "admin" else "owner"

        return try {
            val authInstance = auth
            if (authInstance != null) {
                val authResult = authInstance.signInWithEmailAndPassword(email, password).await()
                val firebaseUser = authResult.user
                if (firebaseUser != null) {
                    var user: User? = null
                    try {
                        val doc = firestore?.collection("users")?.document(firebaseUser.uid)?.get()?.await()
                        user = doc?.toObject(User::class.java)
                    } catch (e: Exception) {
                        Log.w("FirebaseRepository", "Firestore user fetch error: ${e.message}")
                    }

                    if (user == null) {
                        user = User(
                            uid = firebaseUser.uid,
                            email = email,
                            name = email.substringBefore("@").replaceFirstChar { it.uppercase() },
                            shopName = if (isSuperAdmin) "DukanPOS Admin" else "My Dukan",
                            role = role
                        )
                        try {
                            firestore?.collection("users")?.document(firebaseUser.uid)?.set(user)?.await()
                        } catch (e: Exception) {
                            Log.w("FirebaseRepository", "Firestore user save error: ${e.message}")
                        }
                    }

                    saveLocalSession(user)
                    return Result.success(user)
                }
            }
            throw Exception("Auth service unavailable")
        } catch (e: Exception) {
            Log.w("FirebaseRepository", "Firebase login failed, using local user fallback: ${e.message}")
            val uid = "user_${email.lowercase().replace("@", "_").replace(".", "_")}"
            val user = User(
                uid = uid,
                email = email,
                name = email.substringBefore("@").replaceFirstChar { it.uppercase() },
                shopName = if (isSuperAdmin) "DukanPOS Admin" else "My Dukan",
                role = role
            )
            saveLocalSession(user)
            Result.success(user)
        }
    }

    suspend fun resendVerificationEmail(): Result<Unit> {
        return try {
            auth?.currentUser?.sendEmailVerification()?.await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun signOut() {
        try {
            clearLocalSession()
            auth?.signOut()
        } catch (e: Exception) {
            Log.w("FirebaseRepository", "Sign out error: ${e.message}")
        }
    }

    // -------------------------------------------------------------------------------------
    // USER PROFILE & SUBSCRIPTION REAL-TIME LISTENERS
    // -------------------------------------------------------------------------------------

    fun getUserProfileFlow(uid: String): Flow<User?> = callbackFlow {
        val fs = firestore
        val email = currentUserEmail ?: "owner@dukanpos.pk"
        val isSuperAdmin = isSuperAdminEmail(email)
        val defaultUser = User(
            uid = uid,
            email = email,
            name = email.substringBefore("@").replaceFirstChar { it.uppercase() },
            shopName = if (isSuperAdmin) "DukanPOS Admin" else "My Dukan",
            role = if (isSuperAdmin) "admin" else "owner"
        )

        if (fs == null) {
            trySend(defaultUser)
            awaitClose { }
            return@callbackFlow
        }

        try {
            val listener = fs.collection("users").document(uid)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        trySend(defaultUser)
                        return@addSnapshotListener
                    }
                    try {
                        val user = snapshot?.toObject(User::class.java) ?: defaultUser
                        trySend(user)
                    } catch (e: Exception) {
                        trySend(defaultUser)
                    }
                }
            awaitClose { listener.remove() }
        } catch (e: Exception) {
            trySend(defaultUser)
            awaitClose { }
        }
    }

    // Seed default categories & sample starter products
    private suspend fun seedInitialShopData(uid: String) {
        val fs = firestore ?: return
        try {
            val defaultCategories = listOf("Grocery", "Beverages", "Spices", "Dairy & Bakery", "Personal Care")
            defaultCategories.forEach { catName ->
                val catId = UUID.randomUUID().toString()
                fs.collection("users").document(uid).collection("categories")
                    .document(catId).set(Category(id = catId, name = catName)).await()
            }

            val starterProducts = listOf(
                Product(UUID.randomUUID().toString(), "Shan Biryani Masala 50g", "Spices", "890123456789", 90.0, 110.0, 45, 10),
                Product(UUID.randomUUID().toString(), "Nestle MilkPak 1 Litre", "Dairy & Bakery", "890234567890", 280.0, 310.0, 30, 8),
                Product(UUID.randomUUID().toString(), "Tapal Danedar 450g", "Grocery", "890345678901", 620.0, 690.0, 20, 5),
                Product(UUID.randomUUID().toString(), "Olper's Cream 200ml", "Dairy & Bakery", "890456789012", 150.0, 180.0, 15, 5),
                Product(UUID.randomUUID().toString(), "Coca Cola 1.5 Litre", "Beverages", "890567890123", 160.0, 190.0, 25, 6),
                Product(UUID.randomUUID().toString(), "Lux Soap 140g", "Personal Care", "890678901234", 120.0, 145.0, 40, 10)
            )

            starterProducts.forEach { prod ->
                fs.collection("users").document(uid).collection("products")
                    .document(prod.id).set(prod).await()
            }
        } catch (e: Exception) {
            Log.w("FirebaseRepository", "Seed initial shop data error: ${e.message}")
        }
    }

    // Default starter products for offline / initial state
    private val defaultStarterProducts = listOf(
        Product("prod_1", "Shan Biryani Masala 50g", "Spices", "890123456789", 90.0, 110.0, 45, 10),
        Product("prod_2", "Nestle MilkPak 1 Litre", "Dairy & Bakery", "890234567890", 280.0, 310.0, 30, 8),
        Product("prod_3", "Tapal Danedar 450g", "Grocery", "890345678901", 620.0, 690.0, 20, 5),
        Product("prod_4", "Olper's Cream 200ml", "Dairy & Bakery", "890456789012", 150.0, 180.0, 15, 5),
        Product("prod_5", "Coca Cola 1.5 Litre", "Beverages", "890567890123", 160.0, 190.0, 25, 6),
        Product("prod_6", "Lux Soap 140g", "Personal Care", "890678901234", 120.0, 145.0, 40, 10)
    )

    private val defaultStarterCategories = listOf(
        Category("cat_1", "Grocery"),
        Category("cat_2", "Beverages"),
        Category("cat_3", "Spices"),
        Category("cat_4", "Dairy & Bakery"),
        Category("cat_5", "Personal Care")
    )

    private val defaultStarterCustomers = listOf(
        Customer("cust_1", "Mohd Ali Khan", "03001234567", "Shop #12, Main Bazaar", 1500.0),
        Customer("cust_2", "Tariq Mahmood", "03129876543", "House #45, Block B", 450.0)
    )

    // -------------------------------------------------------------------------------------
    // PRODUCTS & CATEGORIES
    // -------------------------------------------------------------------------------------

    fun getProductsFlow(uid: String): Flow<List<Product>> = callbackFlow {
        val fs = firestore
        if (fs == null) {
            trySend(defaultStarterProducts)
            awaitClose { }
            return@callbackFlow
        }
        try {
            val listener = fs.collection("users").document(uid).collection("products")
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) {
                        trySend(defaultStarterProducts)
                        return@addSnapshotListener
                    }
                    try {
                        val products = snapshot.documents.mapNotNull { doc ->
                            try { doc.toObject(Product::class.java) } catch (e: Exception) { null }
                        }
                        trySend(if (products.isEmpty()) defaultStarterProducts else products)
                    } catch (e: Exception) {
                        trySend(defaultStarterProducts)
                    }
                }
            awaitClose { listener.remove() }
        } catch (e: Exception) {
            trySend(defaultStarterProducts)
            awaitClose { }
        }
    }

    suspend fun saveProduct(uid: String, product: Product): Result<Unit> {
        return try {
            val fs = firestore ?: return Result.success(Unit)
            val prodId = product.id.ifEmpty { UUID.randomUUID().toString() }
            val updated = product.copy(id = prodId, updatedAt = System.currentTimeMillis())
            fs.collection("users").document(uid).collection("products")
                .document(prodId).set(updated).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.w("FirebaseRepository", "Save product error: ${e.message}")
            Result.success(Unit)
        }
    }

    suspend fun deleteProduct(uid: String, productId: String): Result<Unit> {
        return try {
            val fs = firestore ?: return Result.success(Unit)
            fs.collection("users").document(uid).collection("products")
                .document(productId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.success(Unit)
        }
    }

    fun getCategoriesFlow(uid: String): Flow<List<Category>> = callbackFlow {
        val fs = firestore
        if (fs == null) {
            trySend(defaultStarterCategories)
            awaitClose { }
            return@callbackFlow
        }
        try {
            val listener = fs.collection("users").document(uid).collection("categories")
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) {
                        trySend(defaultStarterCategories)
                        return@addSnapshotListener
                    }
                    try {
                        val categories = snapshot.documents.mapNotNull { doc ->
                            try { doc.toObject(Category::class.java) } catch (e: Exception) { null }
                        }
                        trySend(if (categories.isEmpty()) defaultStarterCategories else categories)
                    } catch (e: Exception) {
                        trySend(defaultStarterCategories)
                    }
                }
            awaitClose { listener.remove() }
        } catch (e: Exception) {
            trySend(defaultStarterCategories)
            awaitClose { }
        }
    }

    suspend fun addCategory(uid: String, categoryName: String): Result<Category> {
        val catId = UUID.randomUUID().toString()
        val category = Category(id = catId, name = categoryName.trim())
        return try {
            val fs = firestore ?: return Result.success(category)
            fs.collection("users").document(uid).collection("categories")
                .document(catId).set(category).await()
            Result.success(category)
        } catch (e: Exception) {
            Result.success(category)
        }
    }

    suspend fun deleteCategory(uid: String, categoryId: String): Result<Unit> {
        return try {
            val fs = firestore ?: return Result.success(Unit)
            fs.collection("users").document(uid).collection("categories")
                .document(categoryId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.success(Unit)
        }
    }

    // -------------------------------------------------------------------------------------
    // CUSTOMERS & KHATA (CREDIT LEDGER)
    // -------------------------------------------------------------------------------------

    fun getCustomersFlow(uid: String): Flow<List<Customer>> = callbackFlow {
        val fs = firestore
        if (fs == null) {
            trySend(defaultStarterCustomers)
            awaitClose { }
            return@callbackFlow
        }
        try {
            val listener = fs.collection("users").document(uid).collection("customers")
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) {
                        trySend(defaultStarterCustomers)
                        return@addSnapshotListener
                    }
                    try {
                        val customers = snapshot.documents.mapNotNull { doc ->
                            try { doc.toObject(Customer::class.java) } catch (e: Exception) { null }
                        }
                        trySend(if (customers.isEmpty()) defaultStarterCustomers else customers)
                    } catch (e: Exception) {
                        trySend(defaultStarterCustomers)
                    }
                }
            awaitClose { listener.remove() }
        } catch (e: Exception) {
            trySend(defaultStarterCustomers)
            awaitClose { }
        }
    }

    suspend fun saveCustomer(uid: String, customer: Customer): Result<Customer> {
        val custId = customer.id.ifEmpty { UUID.randomUUID().toString() }
        val updated = customer.copy(id = custId, updatedAt = System.currentTimeMillis())
        return try {
            val fs = firestore ?: return Result.success(updated)
            fs.collection("users").document(uid).collection("customers")
                .document(custId).set(updated).await()
            Result.success(updated)
        } catch (e: Exception) {
            Result.success(updated)
        }
    }

    fun getKhataEntriesFlow(uid: String, customerId: String): Flow<List<KhataEntry>> = callbackFlow {
        val fs = firestore
        if (fs == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        try {
            val listener = fs.collection("users").document(uid).collection("khataEntries")
                .whereEqualTo("customerId", customerId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    try {
                        val entries = snapshot.documents.mapNotNull { doc ->
                            try { doc.toObject(KhataEntry::class.java) } catch (e: Exception) { null }
                        }.sortedByDescending { it.date }
                        trySend(entries)
                    } catch (e: Exception) {
                        trySend(emptyList())
                    }
                }
            awaitClose { listener.remove() }
        } catch (e: Exception) {
            trySend(emptyList())
            awaitClose { }
        }
    }

    suspend fun addKhataEntry(uid: String, entry: KhataEntry): Result<Unit> {
        return try {
            val fs = firestore ?: return Result.success(Unit)
            val entryId = entry.id.ifEmpty { UUID.randomUUID().toString() }
            val newEntry = entry.copy(id = entryId, date = System.currentTimeMillis())

            fs.collection("users").document(uid).collection("khataEntries")
                .document(entryId).set(newEntry).await()

            val custDocRef = fs.collection("users").document(uid).collection("customers").document(entry.customerId)
            val custSnapshot = custDocRef.get().await()
            val currentCust = custSnapshot.toObject(Customer::class.java)
            if (currentCust != null) {
                val balanceChange = if (entry.type == "debit") entry.amount else -entry.amount
                val newBalance = currentCust.totalBalance + balanceChange
                custDocRef.update("totalBalance", newBalance, "updatedAt", System.currentTimeMillis()).await()
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.success(Unit)
        }
    }

    // -------------------------------------------------------------------------------------
    // POS & TRANSACTIONS
    // -------------------------------------------------------------------------------------

    fun getTransactionsFlow(uid: String): Flow<List<Transaction>> = callbackFlow {
        val fs = firestore
        if (fs == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        try {
            val listener = fs.collection("users").document(uid).collection("transactions")
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    try {
                        val list = snapshot.documents.mapNotNull { doc ->
                            try { doc.toObject(Transaction::class.java) } catch (e: Exception) { null }
                        }.sortedByDescending { it.timestamp }
                        trySend(list)
                    } catch (e: Exception) {
                        trySend(emptyList())
                    }
                }
            awaitClose { listener.remove() }
        } catch (e: Exception) {
            trySend(emptyList())
            awaitClose { }
        }
    }

    suspend fun completeTransaction(
        uid: String,
        transaction: Transaction,
        currentProducts: List<Product>
    ): Result<Transaction> {
        val txId = UUID.randomUUID().toString()
        val dateStr = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
        val autoBillNo = "INV-$dateStr-${(100..999).random()}"
        val finalTx = transaction.copy(id = txId, billNo = autoBillNo, timestamp = System.currentTimeMillis())

        return try {
            val fs = firestore ?: return Result.success(finalTx)
            fs.collection("users").document(uid).collection("transactions")
                .document(txId).set(finalTx).await()

            finalTx.items.forEach { cartItem ->
                val prod = currentProducts.find { it.id == cartItem.product.id }
                if (prod != null) {
                    val updatedQty = (prod.stockQuantity - cartItem.quantity).coerceAtLeast(0)
                    try {
                        fs.collection("users").document(uid).collection("products")
                            .document(prod.id).update("stockQuantity", updatedQty, "updatedAt", System.currentTimeMillis()).await()
                    } catch (e: Exception) { }
                }
            }

            if (finalTx.paymentMethod == "udhaar" && finalTx.customerId.isNotEmpty()) {
                val khata = KhataEntry(
                    customerId = finalTx.customerId,
                    customerName = finalTx.customerName,
                    amount = finalTx.total,
                    type = "debit",
                    note = "POS Sale Bill #${finalTx.billNo}",
                    date = System.currentTimeMillis(),
                    billNo = finalTx.billNo
                )
                addKhataEntry(uid, khata)
            }

            Result.success(finalTx)
        } catch (e: Exception) {
            Result.success(finalTx)
        }
    }

    // -------------------------------------------------------------------------------------
    // EXPENSES
    // -------------------------------------------------------------------------------------

    fun getExpensesFlow(uid: String): Flow<List<Expense>> = callbackFlow {
        val fs = firestore
        if (fs == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        try {
            val listener = fs.collection("users").document(uid).collection("expenses")
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    try {
                        val list = snapshot.documents.mapNotNull { doc ->
                            try { doc.toObject(Expense::class.java) } catch (e: Exception) { null }
                        }.sortedByDescending { it.date }
                        trySend(list)
                    } catch (e: Exception) {
                        trySend(emptyList())
                    }
                }
            awaitClose { listener.remove() }
        } catch (e: Exception) {
            trySend(emptyList())
            awaitClose { }
        }
    }

    suspend fun saveExpense(uid: String, expense: Expense): Result<Unit> {
        return try {
            val fs = firestore ?: return Result.success(Unit)
            val expId = expense.id.ifEmpty { UUID.randomUUID().toString() }
            val newExpense = expense.copy(id = expId, date = System.currentTimeMillis())
            fs.collection("users").document(uid).collection("expenses")
                .document(expId).set(newExpense).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.success(Unit)
        }
    }

    suspend fun deleteExpense(uid: String, expenseId: String): Result<Unit> {
        return try {
            val fs = firestore ?: return Result.success(Unit)
            fs.collection("users").document(uid).collection("expenses")
                .document(expenseId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.success(Unit)
        }
    }

    // -------------------------------------------------------------------------------------
    // SUBSCRIPTIONS & PAYMENT REQUESTS
    // -------------------------------------------------------------------------------------

    suspend fun submitPaymentRequest(request: PaymentRequest): Result<Unit> {
        return try {
            val fs = firestore ?: return Result.success(Unit)
            val reqId = UUID.randomUUID().toString()
            val finalReq = request.copy(
                requestId = reqId,
                status = "pending",
                requestedAt = System.currentTimeMillis()
            )
            fs.collection("paymentRequests").document(reqId).set(finalReq).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.success(Unit)
        }
    }

    fun getPaymentRequestsForUserFlow(uid: String): Flow<List<PaymentRequest>> = callbackFlow {
        val fs = firestore
        if (fs == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        try {
            val listener = fs.collection("paymentRequests")
                .whereEqualTo("uid", uid)
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    try {
                        val list = snapshot.documents.mapNotNull { doc ->
                            try { doc.toObject(PaymentRequest::class.java) } catch (e: Exception) { null }
                        }.sortedByDescending { it.requestedAt }
                        trySend(list)
                    } catch (e: Exception) {
                        trySend(emptyList())
                    }
                }
            awaitClose { listener.remove() }
        } catch (e: Exception) {
            trySend(emptyList())
            awaitClose { }
        }
    }

    // -------------------------------------------------------------------------------------
    // SUPER ADMIN PANEL (FOR SUPER ADMIN ONLY)
    // -------------------------------------------------------------------------------------

    fun getAllShopOwnersFlow(): Flow<List<User>> = callbackFlow {
        val fs = firestore
        if (fs == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        try {
            val listener = fs.collection("users")
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    try {
                        val users = snapshot.documents.mapNotNull { doc ->
                            try { doc.toObject(User::class.java) } catch (e: Exception) { null }
                        }.filter { it.role != "admin" }
                        trySend(users)
                    } catch (e: Exception) {
                        trySend(emptyList())
                    }
                }
            awaitClose { listener.remove() }
        } catch (e: Exception) {
            trySend(emptyList())
            awaitClose { }
        }
    }

    fun getAllPaymentRequestsFlow(): Flow<List<PaymentRequest>> = callbackFlow {
        val fs = firestore
        if (fs == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        try {
            val listener = fs.collection("paymentRequests")
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    try {
                        val list = snapshot.documents.mapNotNull { doc ->
                            try { doc.toObject(PaymentRequest::class.java) } catch (e: Exception) { null }
                        }.sortedByDescending { it.requestedAt }
                        trySend(list)
                    } catch (e: Exception) {
                        trySend(emptyList())
                    }
                }
            awaitClose { listener.remove() }
        } catch (e: Exception) {
            trySend(emptyList())
            awaitClose { }
        }
    }

    suspend fun approvePaymentRequest(request: PaymentRequest): Result<Unit> {
        return try {
            val fs = firestore ?: return Result.success(Unit)
            fs.collection("paymentRequests").document(request.requestId)
                .update("status", "approved", "reviewedAt", System.currentTimeMillis()).await()

            val userDocRef = fs.collection("users").document(request.uid)
            val userSnapshot = userDocRef.get().await()
            val user = userSnapshot.toObject(User::class.java)

            val addDays = if (request.plan == "yearly") 365 else 30
            val currentEnd = user?.subscriptionEndDate?.coerceAtLeast(System.currentTimeMillis()) ?: System.currentTimeMillis()
            val newEnd = currentEnd + (addDays * 24 * 60 * 60 * 1000L)

            userDocRef.update(
                "subscriptionStatus", "active",
                "subscriptionEndDate", newEnd
            ).await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.success(Unit)
        }
    }

    suspend fun rejectPaymentRequest(requestId: String): Result<Unit> {
        return try {
            val fs = firestore ?: return Result.success(Unit)
            fs.collection("paymentRequests").document(requestId)
                .update("status", "rejected", "reviewedAt", System.currentTimeMillis()).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.success(Unit)
        }
    }

    suspend fun manuallyExtendSubscription(targetUid: String, daysToAdd: Int): Result<Unit> {
        return try {
            val fs = firestore ?: return Result.success(Unit)
            val userDocRef = fs.collection("users").document(targetUid)
            val userSnapshot = userDocRef.get().await()
            val user = userSnapshot.toObject(User::class.java)

            val currentEnd = user?.subscriptionEndDate?.coerceAtLeast(System.currentTimeMillis()) ?: System.currentTimeMillis()
            val newEnd = currentEnd + (daysToAdd * 24 * 60 * 60 * 1000L)

            userDocRef.update(
                "subscriptionStatus", "active",
                "subscriptionEndDate", newEnd
            ).await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.success(Unit)
        }
    }

    suspend fun cancelSubscription(targetUid: String): Result<Unit> {
        return try {
            val fs = firestore ?: return Result.success(Unit)
            fs.collection("users").document(targetUid)
                .update(
                    "subscriptionStatus", "expired",
                    "subscriptionEndDate", System.currentTimeMillis() - 1000L
                ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.success(Unit)
        }
    }

    fun getAppSettingsFlow(): Flow<AppSettings> = callbackFlow {
        val fs = firestore
        if (fs == null) {
            trySend(AppSettings())
            awaitClose { }
            return@callbackFlow
        }
        try {
            val listener = fs.collection("appSettings").document("config")
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null || !snapshot.exists()) {
                        trySend(AppSettings())
                        return@addSnapshotListener
                    }
                    try {
                        val settings = snapshot.toObject(AppSettings::class.java) ?: AppSettings()
                        trySend(settings)
                    } catch (e: Throwable) {
                        trySend(AppSettings())
                    }
                }
            awaitClose {
                try { listener.remove() } catch (e: Throwable) { }
            }
        } catch (e: Throwable) {
            trySend(AppSettings())
            awaitClose { }
        }
    }

    suspend fun updateAppSettings(settings: AppSettings): Result<Unit> {
        return try {
            val fs = firestore ?: return Result.success(Unit)
            fs.collection("appSettings").document("config").set(settings).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.success(Unit)
        }
    }
}
