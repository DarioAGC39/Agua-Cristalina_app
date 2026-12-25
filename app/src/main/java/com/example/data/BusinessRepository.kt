package com.example.data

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

class BusinessRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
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

    // ---- BOSS ALLOWLIST ----
    fun observeAuthorizedBoss(userId: String, email: String): Flow<AuthorizedBoss?> = flow {
        val normalized = email.trim().lowercase()
        if (normalized.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "authorized_bosses/$normalized"
        emitAll(
            db.collection("authorized_bosses").document(normalized)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(AuthorizedBoss::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamErrorIfActive(error, userId, OperationType.GET, path)
                    emit(null)
                }
        )
    }

    fun observeAllAuthorizedBosses(adminUid: String): Flow<List<AuthorizedBoss>> = flow {
        val path = "authorized_bosses"
        emitAll(
            db.collection("authorized_bosses")
                .limit(BOSSES_LIMIT)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AuthorizedBoss::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.displayName.lowercase() }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, adminUid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun saveAuthorizedBoss(
        adminUid: String,
        email: String,
        displayName: String,
        active: Boolean,
        exists: Boolean,
    ): Result<Unit> {
        val normalized = email.trim().lowercase().take(160)
        val path = "authorized_bosses/$normalized"
        return try {
            val uid = requireUserId(adminUid)
            require(normalized.length >= 5 && normalized.contains("@")) {
                "Ingresa un correo Google válido para el Jefe."
            }
            val safeName = displayName.trim().take(80).ifBlank { "Jefe Agua Cristalina" }
            val docRef = db.collection("authorized_bosses").document(normalized)
            if (exists) {
                docRef.update(
                    mapOf(
                        "displayName" to safeName,
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "email" to normalized,
                        "displayName" to safeName,
                        "active" to active,
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun deleteAuthorizedBoss(adminUid: String, email: String): Result<Unit> {
        val normalized = email.trim().lowercase()
        val path = "authorized_bosses/$normalized"
        return try {
            requireUserId(adminUid)
            db.collection("authorized_bosses").document(normalized).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- CONTRACT COMPANIES ----
    fun observeContractCompanies(userId: String): Flow<List<ContractCompany>> = flow {
        val path = "contract_companies"
        emitAll(
            db.collection("contract_companies")
                .limit(CONTRACTS_LIMIT)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ContractCompany::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name.lowercase() }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, userId, OperationType.LIST, path)
                    emit(emptyList())
                }
        )
    }

    suspend fun saveContractCompany(
        userId: String,
        existingId: String?,
        name: String,
        address: String,
        phone: String,
        notes: String,
        deliveryFee: Long,
        botellonContractPrice: Long,
        active: Boolean,
    ): Result<Unit> {
        val isUpdate = !existingId.isNullOrBlank()
        var path = "contract_companies"
        return try {
            val uid = requireUserId(userId)
            val safeName = name.trim().take(100)
            require(safeName.length >= 2) { "Ingresa el nombre de la empresa con contrato." }
            val safeAddress = address.trim().take(160)
            val safePhone = phone.trim().take(24)
            val safeNotes = notes.trim().take(200)
            val safeFee = deliveryFee.coerceIn(0L, 5_000_000L)
            val safePrice = botellonContractPrice.coerceIn(0L, 5_000_000L)

            val docRef = if (isUpdate) {
                db.collection("contract_companies").document(existingId.orEmpty())
            } else {
                db.collection("contract_companies").document()
            }
            path = docRef.path
            if (isUpdate) {
                docRef.update(
                    mapOf(
                        "name" to safeName,
                        "address" to safeAddress,
                        "phone" to safePhone,
                        "notes" to safeNotes,
                        "deliveryFee" to safeFee,
                        "botellonContractPrice" to safePrice,
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    buildMap<String, Any> {
                        put("name", safeName)
                        if (safeAddress.isNotBlank()) put("address", safeAddress)
                        if (safePhone.isNotBlank()) put("phone", safePhone)
                        if (safeNotes.isNotBlank()) put("notes", safeNotes)
                        put("deliveryFee", safeFee)
                        put("botellonContractPrice", safePrice)
                        put("active", active)
                        put("createdBy", uid)
                        put("createdAt", FieldValue.serverTimestamp())
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isUpdate) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteContractCompany(userId: String, companyId: String): Result<Unit> {
        val path = "contract_companies/$companyId"
        return try {
            requireUserId(userId)
            require(companyId.isNotBlank()) { "Empresa inválida." }
            db.collection("contract_companies").document(companyId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- ADMIN OFFICE SALES ----
    fun observeOfficeSalesForDay(userId: String, dayKey: String): Flow<List<OfficeSale>> = flow {
        val path = "office_sales"
        emitAll(
            db.collection("office_sales")
                .whereEqualTo("dayKey", dayKey)
                .limit(OFFICE_DAY_SALES_LIMIT)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(OfficeSale::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, userId, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun fetchOfficeSalesForDateRange(
        userId: String,
        startDayKey: String,
        endDayKey: String,
        maxResults: Long = 2500L,
    ): Result<List<OfficeSale>> {
        val path = "office_sales"
        return try {
            requireUserId(userId)
            val snapshot = db.collection("office_sales")
                .whereGreaterThanOrEqualTo("dayKey", startDayKey)
                .whereLessThanOrEqualTo("dayKey", endDayKey)
                .limit(maxResults)
                .get()
                .await()
            val list = snapshot.toObjects(OfficeSale::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun createOfficeSale(
        adminUid: String,
        sellerName: String,
        customerName: String,
        notes: String,
        dayKey: String,
        quantities: OrderQuantities,
        totalAmount: Long,
    ): Result<Unit> {
        var path = "office_sales"
        return try {
            val uid = requireUserId(adminUid)
            val totalItems = quantities.totalItems
            require(totalItems in 1..2000) { "Selecciona al menos un producto." }
            val safeCustomer = customerName.trim().take(80).ifBlank { "Cliente en oficina" }
            val safeSeller = sellerName.trim().take(80).ifBlank { "Administrador" }
            val safeNotes = notes.trim().take(200)
            val docRef = db.collection("office_sales").document()
            path = docRef.path
            val payload = buildMap<String, Any> {
                put("sellerId", uid)
                put("sellerName", safeSeller)
                put("customerName", safeCustomer)
                if (safeNotes.isNotBlank()) put("notes", safeNotes)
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

    suspend fun deleteOfficeSale(adminUid: String, saleId: String): Result<Unit> {
        val path = "office_sales/$saleId"
        return try {
            requireUserId(adminUid)
            require(saleId.isNotBlank()) { "Venta inválida." }
            db.collection("office_sales").document(saleId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- DRIVER CONTRACT DELIVERY ORDER ----
    suspend fun createContractDeliveryOrder(
        driverId: String,
        driverName: String,
        driverPhone: String,
        company: ContractCompany,
        notes: String,
        dayKey: String,
        markDeliveredNow: Boolean,
        quantities: OrderQuantities,
        contractOrderTotal: Long,
    ): Result<Unit> {
        var path = "orders"
        return try {
            val uid = requireUserId(driverId)
            val totalItems = quantities.totalItems
            require(totalItems in 1..2000) { "Selecciona al menos un producto." }
            val safeDriver = driverName.trim().take(80).ifBlank { "Domiciliario" }
            val safeDriverPhone = driverPhone.trim().take(24)
            val safeAddress = company.address.trim().take(160).ifBlank { company.name.take(160) }.ifBlank { "Sede contrato" }
            val safeNotes = notes.trim().take(200)
            val docRef = db.collection("orders").document()
            path = docRef.path
            val status = if (markDeliveredNow) OrderStatus.DELIVERED else OrderStatus.EN_ROUTE
            val payload = buildMap<String, Any> {
                put("customerId", uid)
                put("customerName", company.name.trim().take(80).ifBlank { "Empresa contrato" })
                put("driverId", uid)
                put("driverName", safeDriver)
                if (safeDriverPhone.isNotBlank()) put("driverPhone", safeDriverPhone)
                put("deliveryAddress", safeAddress)
                if (company.phone.isNotBlank()) put("customerPhone", company.phone.trim().take(24))
                if (safeNotes.isNotBlank()) put("notes", safeNotes)
                put("paymentMethod", PaymentMethod.CONTRACT.name)
                put("contractCompanyId", company.id.take(128))
                put("contractCompanyName", company.name.trim().take(100))
                put("contractDeliveryFee", company.deliveryFee.coerceIn(0L, 5_000_000L))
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
                put("totalAmount", contractOrderTotal.coerceIn(0L, 50_000_000L))
                // Water taken out for contract companies is NOT charged to the driver
                put("estimatedCost", 0L)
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

    private companion object {
        const val BOSSES_LIMIT = 20L
        const val CONTRACTS_LIMIT = 60L
        const val OFFICE_DAY_SALES_LIMIT = 400L
    }
}
