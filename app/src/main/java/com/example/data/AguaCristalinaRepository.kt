package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AguaCristalinaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google para continuar.")
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "La sesión activa cambió; operación cancelada." }
        }
        return uid
    }

    private fun logStreamErrorIfActive(error: Throwable, uid: String, op: OperationType, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: error
        if (auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamErrorIfActive(error, userId, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeCompanyPricing(userId: String): Flow<CompanyPricing> = flow {
        val path = "config/pricing"
        emitAll(
            db.collection("config").document("pricing")
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) CompanyPricing()
                    else snapshot.toObject(CompanyPricing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: CompanyPricing()
                }
                .catch { error ->
                    logStreamErrorIfActive(error, userId, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeAuthorizedDriver(userId: String, email: String): Flow<AuthorizedDriver?> = flow {
        val normalized = email.trim().lowercase()
        if (normalized.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "authorized_drivers/$normalized"
        emitAll(
            db.collection("authorized_drivers").document(normalized)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(AuthorizedDriver::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamErrorIfActive(error, userId, OperationType.GET, path)
                    emit(null)
                }
        )
    }

    fun observeAllAuthorizedDrivers(adminUid: String): Flow<List<AuthorizedDriver>> = flow {
        val path = "authorized_drivers"
        emitAll(
            db.collection("authorized_drivers")
                .limit(DRIVERS_LIMIT)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AuthorizedDriver::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.displayName.lowercase() }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, adminUid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeDriverAccessoryPricing(userId: String): Flow<DriverAccessoryPricing> = flow {
        val path = "users/$userId/settings/accessories"
        emitAll(
            db.collection("users").document(userId)
                .collection("settings").document("accessories")
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) DriverAccessoryPricing(userId = userId)
                    else snapshot.toObject(DriverAccessoryPricing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: DriverAccessoryPricing(userId = userId)
                }
                .catch { error ->
                    logStreamErrorIfActive(error, userId, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeExpenses(userId: String): Flow<List<DailyExpense>> = flow {
        val path = "users/$userId/expenses"
        emitAll(
            db.collection("users").document(userId)
                .collection("expenses")
                .limit(EXPENSES_LIMIT)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(DailyExpense::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, userId, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeCustomerOrders(userId: String): Flow<List<WaterOrder>> = flow {
        val path = "orders"
        emitAll(
            db.collection("orders")
                .whereEqualTo("customerId", userId)
                .limit(CUSTOMER_ORDERS_LIMIT)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WaterOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, userId, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeDriverOrders(userId: String): Flow<List<WaterOrder>> = flow {
        val path = "orders"
        emitAll(
            db.collection("orders")
                .whereEqualTo("driverId", userId)
                .limit(DRIVER_ORDERS_LIMIT)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WaterOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, userId, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observePendingOrders(userId: String): Flow<List<WaterOrder>> = flow {
        val path = "orders"
        emitAll(
            db.collection("orders")
                .whereEqualTo("status", OrderStatus.PENDING.name)
                .limit(PENDING_ORDERS_LIMIT)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WaterOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, userId, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAllOrdersAdmin(adminUid: String, dayKey: String = todayDayKey()): Flow<List<WaterOrder>> = flow {
        val path = "orders"
        emitAll(
            db.collection("orders")
                .whereEqualTo("dayKey", dayKey)
                .limit(ADMIN_DAY_ORDERS_LIMIT)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WaterOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, adminUid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun fetchOrdersForDateRange(
        userId: String,
        startDayKey: String,
        endDayKey: String,
        maxResults: Long = 6500L,
    ): Result<List<WaterOrder>> {
        val path = "orders"
        return try {
            requireUserId(userId)
            val snapshot = db.collection("orders")
                .whereGreaterThanOrEqualTo("dayKey", startDayKey)
                .whereLessThanOrEqualTo("dayKey", endDayKey)
                .limit(maxResults)
                .get()
                .await()
            val list = snapshot.toObjects(WaterOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun saveUserProfile(
        userId: String,
        email: String,
        displayName: String,
        role: UserRole,
        phone: String = "",
        defaultAddress: String = "",
        exists: Boolean,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val safeEmail = email.trim().lowercase().take(160)
            val safeName = displayName.trim().take(80).ifBlank { "Usuario Agua Cristalina" }
            val safePhone = phone.trim().take(24)
            val safeAddress = defaultAddress.trim().take(160)
            val docRef = db.collection("users").document(uid)
            if (exists) {
                val payload = buildMap<String, Any> {
                    if (safeEmail.isNotBlank()) put("email", safeEmail)
                    put("displayName", safeName)
                    put("role", role.name)
                    put("phone", safePhone)
                    put("defaultAddress", safeAddress)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(payload).await()
            } else {
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    if (safeEmail.isNotBlank()) put("email", safeEmail)
                    put("displayName", safeName)
                    put("role", role.name)
                    if (safePhone.isNotBlank()) put("phone", safePhone)
                    if (safeAddress.isNotBlank()) put("defaultAddress", safeAddress)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (exists) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCompanyPricing(
        adminUid: String,
        pricing: CompanyPricing,
        exists: Boolean,
    ): Result<Unit> {
        val path = "config/pricing"
        return try {
            val uid = requireUserId(adminUid)
            val docRef = db.collection("config").document("pricing")
            val payload = mapOf(
                "botellonPrice" to pricing.botellonPrice.coerceIn(0L, 5_000_000L),
                "botellonCost" to pricing.botellonCost.coerceIn(0L, 5_000_000L),
                "paca24Price" to pricing.paca24Price.coerceIn(0L, 5_000_000L),
                "paca24Cost" to pricing.paca24Cost.coerceIn(0L, 5_000_000L),
                "bolsa6lPrice" to pricing.bolsa6lPrice.coerceIn(0L, 5_000_000L),
                "bolsa6lCost" to pricing.bolsa6lCost.coerceIn(0L, 5_000_000L),
                "hielo3kgPrice" to pricing.hielo3kgPrice.coerceIn(0L, 5_000_000L),
                "hielo3kgCost" to pricing.hielo3kgCost.coerceIn(0L, 5_000_000L),
                "botellonNuevoRefPrice" to pricing.botellonNuevoRefPrice.coerceIn(0L, 5_000_000L),
                "botellonNuevoCost" to pricing.botellonNuevoCost.coerceIn(0L, 5_000_000L),
                "valvulaRefPrice" to pricing.valvulaRefPrice.coerceIn(0L, 5_000_000L),
                "valvulaCost" to pricing.valvulaCost.coerceIn(0L, 5_000_000L),
                "baseRefPrice" to pricing.baseRefPrice.coerceIn(0L, 5_000_000L),
                "baseCost" to pricing.baseCost.coerceIn(0L, 5_000_000L),
                "officeBotellonPrice" to pricing.officeBotellonPrice.coerceIn(0L, 5_000_000L),
                "officePaca24Price" to pricing.officePaca24Price.coerceIn(0L, 5_000_000L),
                "officeBolsa6lPrice" to pricing.officeBolsa6lPrice.coerceIn(0L, 5_000_000L),
                "officeHielo3kgPrice" to pricing.officeHielo3kgPrice.coerceIn(0L, 5_000_000L),
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (exists) {
                docRef.update(payload).await()
            } else {
                docRef.set(payload + ("createdAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (exists) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAuthorizedDriver(
        adminUid: String,
        email: String,
        displayName: String,
        phone: String,
        vehicle: String,
        username: String,
        passwordHash: String?,
        passwordSalt: String?,
        mustChangePassword: Boolean?,
        motoRentalCost: Long,
        active: Boolean,
        exists: Boolean,
    ): Result<Unit> {
        val normalizedEmail = email.trim().lowercase().take(160)
        val path = "authorized_drivers/$normalizedEmail"
        return try {
            val uid = requireUserId(adminUid)
            require(normalizedEmail.length >= 5 && normalizedEmail.contains("@")) {
                "Ingresa un correo Google válido para el domiciliario."
            }
            val safeName = displayName.trim().take(80)
            require(safeName.isNotBlank()) { "Ingresa el nombre del domiciliario." }
            val safePhone = phone.trim().take(24)
            val safeVehicle = vehicle.trim().take(60)
            val safeUsername = username.trim().lowercase().take(32)
            val safeMotoRental = motoRentalCost.coerceIn(0L, 5_000_000L)
            val docRef = db.collection("authorized_drivers").document(normalizedEmail)
            if (exists) {
                val payload = buildMap<String, Any> {
                    put("displayName", safeName)
                    put("phone", safePhone)
                    put("vehicle", safeVehicle)
                    if (safeUsername.isNotBlank()) put("username", safeUsername)
                    if (!passwordHash.isNullOrBlank() && !passwordSalt.isNullOrBlank()) {
                        put("passwordHash", passwordHash)
                        put("passwordSalt", passwordSalt)
                        put("mustChangePassword", mustChangePassword ?: true)
                    }
                    put("motoRentalCost", safeMotoRental)
                    put("active", active)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(payload).await()
            } else {
                val payload = buildMap<String, Any> {
                    put("email", normalizedEmail)
                    put("displayName", safeName)
                    if (safePhone.isNotBlank()) put("phone", safePhone)
                    if (safeVehicle.isNotBlank()) put("vehicle", safeVehicle)
                    if (safeUsername.isNotBlank()) put("username", safeUsername)
                    if (!passwordHash.isNullOrBlank() && !passwordSalt.isNullOrBlank()) {
                        put("passwordHash", passwordHash)
                        put("passwordSalt", passwordSalt)
                        put("mustChangePassword", mustChangePassword ?: true)
                    } else {
                        put("mustChangePassword", false)
                    }
                    put("profileCompleted", safePhone.length >= 7)
                    put("motoRentalCost", safeMotoRental)
                    put("active", active)
                    put("createdBy", uid)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (exists) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDriverPassword(
        driverUid: String,
        driverEmail: String,
        newHash: String,
        newSalt: String,
    ): Result<Unit> {
        val normalizedEmail = driverEmail.trim().lowercase()
        val path = "authorized_drivers/$normalizedEmail"
        return try {
            requireUserId(driverUid)
            db.collection("authorized_drivers").document(normalizedEmail)
                .update(
                    mapOf(
                        "passwordHash" to newHash,
                        "passwordSalt" to newSalt,
                        "mustChangePassword" to false,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun completeDriverProfile(
        driverUid: String,
        driverEmail: String,
        fullName: String,
        phone: String,
    ): Result<Unit> {
        val normalizedEmail = driverEmail.trim().lowercase()
        val path = "authorized_drivers/$normalizedEmail"
        return try {
            requireUserId(driverUid)
            val safeName = fullName.trim().take(80)
            val safePhone = phone.trim().take(24)
            require(safeName.length >= 3) { "Ingresa tu nombre completo." }
            require(safePhone.length >= 7) { "Ingresa un número de celular / WhatsApp válido." }
            db.collection("authorized_drivers").document(normalizedEmail)
                .update(
                    mapOf(
                        "displayName" to safeName,
                        "phone" to safePhone,
                        "profileCompleted" to true,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setDriverActive(adminUid: String, email: String, active: Boolean): Result<Unit> {
        val normalizedEmail = email.trim().lowercase()
        val path = "authorized_drivers/$normalizedEmail"
        return try {
            requireUserId(adminUid)
            db.collection("authorized_drivers").document(normalizedEmail)
                .update(
                    mapOf(
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAuthorizedDriver(adminUid: String, email: String): Result<Unit> {
        val normalizedEmail = email.trim().lowercase()
        val path = "authorized_drivers/$normalizedEmail"
        return try {
            requireUserId(adminUid)
            db.collection("authorized_drivers").document(normalizedEmail).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveDriverAccessoryPricing(
        userId: String,
        config: DriverAccessoryPricing,
        exists: Boolean,
    ): Result<Unit> {
        val path = "users/$userId/settings/accessories"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
                .collection("settings").document("accessories")
            val payload = mapOf(
                "botellonNuevoPrice" to config.botellonNuevoPrice.coerceIn(0L, 5_000_000L),
                "botellonNuevoCost" to config.botellonNuevoCost.coerceIn(0L, 5_000_000L),
                "valvulaPrice" to config.valvulaPrice.coerceIn(0L, 5_000_000L),
                "valvulaCost" to config.valvulaCost.coerceIn(0L, 5_000_000L),
                "basePrice" to config.basePrice.coerceIn(0L, 5_000_000L),
                "baseCost" to config.baseCost.coerceIn(0L, 5_000_000L),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (exists) {
                docRef.update(payload).await()
            } else {
                docRef.set(
                    payload + mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (exists) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addDailyExpense(
        userId: String,
        dayKey: String,
        category: ExpenseCategory,
        description: String,
        amount: Long,
    ): Result<Unit> {
        var path = "users/$userId/expenses"
        return try {
            val uid = requireUserId(userId)
            val safeDesc = description.trim().take(100)
            require(safeDesc.isNotBlank()) { "Ingresa una descripción para el gasto." }
            require(amount in 1L..10_000_000L) { "El monto debe ser mayor a $0." }
            val docRef = db.collection("users").document(uid).collection("expenses").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "dayKey" to dayKey,
                "category" to category.name,
                "description" to safeDesc,
                "amount" to amount,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDailyExpense(userId: String, expenseId: String): Result<Unit> {
        val path = "users/$userId/expenses/$expenseId"
        return try {
            val uid = requireUserId(userId)
            require(expenseId.isNotBlank()) { "Gasto inválido." }
            db.collection("users").document(uid)
                .collection("expenses").document(expenseId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createClientOrder(
        userId: String,
        customerName: String,
        deliveryAddress: String,
        customerPhone: String,
        notes: String,
        customerLat: Double? = null,
        customerLng: Double? = null,
        quantities: OrderQuantities,
        totalAmount: Long,
        estimatedCost: Long,
    ): Result<Unit> {
        var path = "orders"
        return try {
            val uid = requireUserId(userId)
            val totalItems = quantities.totalItems
            val safeAddress = deliveryAddress.trim().take(160)
            val safeName = customerName.trim().take(80).ifBlank { "Cliente" }
            val safePhone = customerPhone.trim().take(24)
            val safeNotes = notes.trim().take(200)
            require(totalItems in 1..2000) { "Selecciona al menos un producto." }
            require(safeAddress.length >= 3) { "Ingresa una dirección de entrega válida." }

            val docRef = db.collection("orders").document()
            path = docRef.path
            val payload = buildMap<String, Any> {
                put("customerId", uid)
                put("customerName", safeName)
                put("deliveryAddress", safeAddress)
                if (safePhone.isNotBlank()) put("customerPhone", safePhone)
                if (safeNotes.isNotBlank()) put("notes", safeNotes)
                if (customerLat != null && customerLng != null &&
                    customerLat in -90.0..90.0 && customerLng in -180.0..180.0
                ) {
                    put("customerLat", customerLat)
                    put("customerLng", customerLng)
                }
                put("paymentMethod", PaymentMethod.CASH.name)
                put("status", OrderStatus.PENDING.name)
                put("dayKey", todayDayKey())
                put("botellonQty", quantities.botellonQty.toLong())
                put("paca24Qty", quantities.paca24Qty.toLong())
                put("bolsa6lQty", quantities.bolsa6lQty.toLong())
                put("hielo3kgQty", quantities.hielo3kgQty.toLong())
                put("botellonNuevoQty", quantities.botellonNuevoQty.toLong())
                put("valvulaQty", quantities.valvulaQty.toLong())
                put("baseQty", quantities.baseQty.toLong())
                put("totalItems", totalItems.toLong())
                put("totalAmount", totalAmount.coerceIn(0L, 50_000_000L))
                put("estimatedCost", estimatedCost.coerceIn(0L, 50_000_000L))
                put("manualOrder", false)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun createManualDriverOrder(
        driverId: String,
        driverName: String,
        driverPhone: String,
        customerName: String,
        deliveryAddress: String,
        customerPhone: String,
        notes: String,
        dayKey: String,
        markDeliveredNow: Boolean,
        quantities: OrderQuantities,
        totalAmount: Long,
        estimatedCost: Long,
    ): Result<Unit> {
        var path = "orders"
        return try {
            val uid = requireUserId(driverId)
            val totalItems = quantities.totalItems
            val safeAddress = deliveryAddress.trim().take(160).ifBlank { "Venta directa" }
            val safeCustomer = customerName.trim().take(80).ifBlank { "Cliente directo" }
            val safeDriver = driverName.trim().take(80).ifBlank { "Domiciliario" }
            val safeDriverPhone = driverPhone.trim().take(24)
            val safePhone = customerPhone.trim().take(24)
            val safeNotes = notes.trim().take(200)
            require(totalItems in 1..2000) { "Selecciona al menos un producto." }
            require(safeAddress.length >= 3) { "Ingresa una dirección o referencia." }

            val docRef = db.collection("orders").document()
            path = docRef.path
            val status = if (markDeliveredNow) OrderStatus.DELIVERED else OrderStatus.EN_ROUTE
            val payload = buildMap<String, Any> {
                put("customerId", uid)
                put("customerName", safeCustomer)
                put("driverId", uid)
                put("driverName", safeDriver)
                if (safeDriverPhone.isNotBlank()) put("driverPhone", safeDriverPhone)
                put("deliveryAddress", safeAddress)
                if (safePhone.isNotBlank()) put("customerPhone", safePhone)
                if (safeNotes.isNotBlank()) put("notes", safeNotes)
                put("paymentMethod", PaymentMethod.CASH.name)
                put("status", status.name)
                put("dayKey", dayKey)
                put("botellonQty", quantities.botellonQty.toLong())
                put("paca24Qty", quantities.paca24Qty.toLong())
                put("bolsa6lQty", quantities.bolsa6lQty.toLong())
                put("hielo3kgQty", quantities.hielo3kgQty.toLong())
                put("botellonNuevoQty", quantities.botellonNuevoQty.toLong())
                put("valvulaQty", quantities.valvulaQty.toLong())
                put("baseQty", quantities.baseQty.toLong())
                put("totalItems", totalItems.toLong())
                put("totalAmount", totalAmount.coerceIn(0L, 50_000_000L))
                put("estimatedCost", estimatedCost.coerceIn(0L, 50_000_000L))
                put("manualOrder", true)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
                if (markDeliveredNow) put("deliveredAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimOrder(
        driverId: String,
        driverName: String,
        driverPhone: String,
        orderId: String,
    ): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            val uid = requireUserId(driverId)
            require(orderId.isNotBlank()) { "Pedido inválido." }
            val safeDriverName = driverName.trim().take(80).ifBlank { "Domiciliario" }
            val safeDriverPhone = driverPhone.trim().take(24)
            val docRef = db.collection("orders").document(orderId)
            val payload = buildMap<String, Any> {
                put("driverId", uid)
                put("driverName", safeDriverName)
                if (safeDriverPhone.isNotBlank()) put("driverPhone", safeDriverPhone)
                put("status", OrderStatus.EN_ROUTE.name)
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.runTransaction { tx ->
                val snapshot = tx.get(docRef)
                if (!snapshot.exists()) {
                    throw IllegalStateException("Este pedido ya no existe.")
                }
                val currentStatus = snapshot.getString("status").orEmpty()
                val existingDriverId = snapshot.getString("driverId").orEmpty()
                if (currentStatus != OrderStatus.PENDING.name) {
                    throw IllegalStateException("Otro domiciliario ya tomó o canceló este pedido.")
                }
                if (existingDriverId.isNotBlank()) {
                    throw IllegalStateException("Este pedido ya está asignado a otro domiciliario.")
                }
                tx.update(docRef, payload)
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: IllegalStateException) {
            Result.failure(e)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimOrders(
        driverId: String,
        driverName: String,
        driverPhone: String,
        orderIds: List<String>,
    ): BatchClaimResult {
        val uniqueIds = orderIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (uniqueIds.isEmpty()) {
            return BatchClaimResult(emptyList(), 0, "Selecciona al menos un pedido.")
        }
        val claimed = mutableListOf<String>()
        var skipped = 0
        var firstError: String? = null
        for (orderId in uniqueIds) {
            val result = claimOrder(driverId, driverName, driverPhone, orderId)
            result.onSuccess {
                claimed.add(orderId)
            }.onFailure { error ->
                skipped++
                if (firstError == null) {
                    firstError = if (error is IllegalStateException && !error.message.isNullOrBlank()) {
                        error.message
                    } else {
                        error.toFriendlySpanishError("No se pudo tomar uno de los pedidos.")
                    }
                }
            }
        }
        return BatchClaimResult(
            claimedIds = claimed,
            skippedCount = skipped,
            firstErrorMessage = firstError,
        )
    }

    suspend fun markOrderDelivered(
        driverId: String,
        orderId: String,
        finalTotalAmount: Long,
        estimatedCost: Long,
    ): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId(driverId)
            require(orderId.isNotBlank()) { "Pedido inválido." }
            db.collection("orders").document(orderId)
                .update(
                    mapOf(
                        "status" to OrderStatus.DELIVERED.name,
                        "totalAmount" to finalTotalAmount.coerceIn(0L, 50_000_000L),
                        "estimatedCost" to estimatedCost.coerceIn(0L, 50_000_000L),
                        "deliveredAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelOrder(userId: String, orderId: String): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId(userId)
            require(orderId.isNotBlank()) { "Pedido inválido." }
            db.collection("orders").document(orderId)
                .update(
                    mapOf(
                        "status" to OrderStatus.CANCELLED.name,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCancelledManualOrder(userId: String, orderId: String): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId(userId)
            require(orderId.isNotBlank()) { "Pedido inválido." }
            db.collection("orders").document(orderId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private companion object {
        const val DRIVERS_LIMIT = 100L
        const val EXPENSES_LIMIT = 60L
        const val CUSTOMER_ORDERS_LIMIT = 50L
        const val DRIVER_ORDERS_LIMIT = 100L
        const val PENDING_ORDERS_LIMIT = 30L
        const val ADMIN_DAY_ORDERS_LIMIT = 400L
    }
}
