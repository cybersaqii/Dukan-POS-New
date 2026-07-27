package com.example.data.models

import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
data class User(
    val uid: String = "",
    val email: String = "",
    val name: String = "",
    val shopName: String = "",
    val phone: String = "",
    val role: String = "owner", // "owner" or "admin"
    val createdAt: Long = System.currentTimeMillis(),
    val subscriptionStatus: String = "trial", // "trial", "active", "expired"
    val subscriptionEndDate: Long = System.currentTimeMillis() + 3 * 24 * 60 * 60 * 1000L,
    val trialEndDate: Long = System.currentTimeMillis() + 3 * 24 * 60 * 60 * 1000L
)

@IgnoreExtraProperties
data class Product(
    val id: String = "",
    val name: String = "",
    val category: String = "General",
    val barcode: String = "",
    val costPrice: Double = 0.0,
    val sellingPrice: Double = 0.0,
    val stockQuantity: Int = 0,
    val minStockThreshold: Int = 5,
    val expiryDate: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@IgnoreExtraProperties
data class Category(
    val id: String = "",
    val name: String = ""
)

@IgnoreExtraProperties
data class Customer(
    val id: String = "",
    val name: String = "",
    val phone: String = "",
    val address: String = "",
    val totalBalance: Double = 0.0, // Positive = customer owes money (Udhaar)
    val updatedAt: Long = System.currentTimeMillis()
)

@IgnoreExtraProperties
data class KhataEntry(
    val id: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val amount: Double = 0.0,
    val type: String = "debit", // "debit" (Naam/Lei - items taken on credit), "credit" (Jama/Gave - payment received)
    val note: String = "",
    val date: Long = System.currentTimeMillis(),
    val billNo: String = ""
)

@IgnoreExtraProperties
data class CartItem(
    val product: Product = Product(),
    val quantity: Int = 1,
    val unitSellingPrice: Double = 0.0,
    val discount: Double = 0.0
) {
    @get:Exclude
    val safeProduct: Product
        get() = product ?: Product()

    @get:Exclude
    val totalPrice: Double
        get() {
            val q = quantity.coerceAtLeast(0)
            val p = if (unitSellingPrice.isNaN() || unitSellingPrice.isInfinite()) 0.0 else unitSellingPrice
            val d = if (discount.isNaN() || discount.isInfinite()) 0.0 else discount
            return ((p * q) - d).coerceAtLeast(0.0)
        }
}

@IgnoreExtraProperties
data class Transaction(
    val id: String = "",
    val billNo: String = "",
    val items: List<CartItem> = emptyList(),
    val subtotal: Double = 0.0,
    val discount: Double = 0.0,
    val tax: Double = 0.0,
    val total: Double = 0.0,
    val paidAmount: Double = 0.0,
    val changeAmount: Double = 0.0,
    val paymentMethod: String = "cash", // "cash", "jazzcash", "easypaisa", "udhaar"
    val customerId: String = "",
    val customerName: String = "",
    val timestamp: Long = System.currentTimeMillis()
) {
    @get:Exclude
    val safeItems: List<CartItem>
        get() = items ?: emptyList()
}

@IgnoreExtraProperties
data class Expense(
    val id: String = "",
    val category: String = "General",
    val amount: Double = 0.0,
    val notes: String = "",
    val date: Long = System.currentTimeMillis()
)

@IgnoreExtraProperties
data class PaymentRequest(
    val requestId: String = "",
    val uid: String = "",
    val shopOwnerName: String = "",
    val shopName: String = "",
    val email: String = "",
    val plan: String = "monthly", // "monthly" or "yearly"
    val amount: Double = 500.0,
    val screenshotBase64: String = "",
    val referenceId: String = "",
    val status: String = "pending", // "pending", "approved", "rejected"
    val requestedAt: Long = System.currentTimeMillis(),
    val reviewedAt: Long = 0L
)

@IgnoreExtraProperties
data class AppSettings(
    val jazzCashNumber: String = "03001234567",
    val jazzCashAccountTitle: String = "DukanPOS Official",
    val easypaisaNumber: String = "03451234567",
    val easypaisaAccountTitle: String = "DukanPOS Official",
    val monthlyPrice: Double = 500.0,
    val yearlyPrice: Double = 5000.0,
    val adminEmails: List<String> = listOf("saqibengr16@gmail.com", "admin@dukanpos.pk")
) {
    @get:Exclude
    val safeAdminEmails: List<String>
        get() = adminEmails ?: listOf("saqibengr16@gmail.com", "admin@dukanpos.pk")
}
