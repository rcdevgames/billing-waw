package net.rcdevgames.billingwaw.data

data class BillingPackage(
    val id: String,
    val name: String,
    val durationMinutes: Int,
    val price: Long
)
