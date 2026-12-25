package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ADMIN_EMAIL
import com.example.data.AguaCristalinaRepository
import com.example.data.AuthorizedBoss
import com.example.data.AuthorizedDriver
import com.example.data.BossReportData
import com.example.data.BusinessRepository
import com.example.data.CompanyPricing
import com.example.data.ContractCompany
import com.example.data.DailyExpense
import com.example.data.DailySummary
import com.example.data.DriverAccessoryPricing
import com.example.data.ExpenseCategory
import com.example.data.OfficeSale
import com.example.data.OrderQuantities
import com.example.data.OrderStatus
import com.example.data.ReportPeriod
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.WaterOrder
import com.example.data.shiftDayKey
import com.example.data.toFriendlySpanishError
import com.example.data.todayDayKey
import com.example.util.PasswordUtils
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class AguaViewModel(
    private val repository: AguaCristalinaRepository,
    private val businessRepository: BusinessRepository,
    val currentUserId: String,
    val googleDisplayName: String,
    val googleEmail: String,
) : ViewModel() {

    val isAdminAccount: Boolean = googleEmail.trim().equals(ADMIN_EMAIL, ignoreCase = true)

    private fun <T> Flow<T>.toUiStateFlow(
        tag: String,
        fallbackError: String,
        initial: UiState<T> = UiState.Loading,
    ): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(tag, fallbackError, rootError)
                emit(UiState.Error(rootError.toFriendlySpanishError(fallbackError)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = initial,
            )

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .toUiStateFlow("AguaVM", "No se pudo cargar tu perfil.")

    val companyPricingState: StateFlow<UiState<CompanyPricing>> =
        repository.observeCompanyPricing(currentUserId)
            .toUiStateFlow("AguaVM", "No se pudieron cargar los precios oficiales.")

    val authorizedDriverState: StateFlow<UiState<AuthorizedDriver?>> =
        if (isAdminAccount) {
            MutableStateFlow<UiState<AuthorizedDriver?>>(UiState.Success(null)).asStateFlow()
        } else {
            repository.observeAuthorizedDriver(currentUserId, googleEmail)
                .toUiStateFlow("AguaVM", "No se pudo validar tu autorización.")
        }

    val isAuthorizedDriver: StateFlow<Boolean> = combine(
        authorizedDriverState,
    ) { arr ->
        val driver = (arr[0] as? UiState.Success)?.data
        isAdminAccount || (driver != null && driver.active)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = isAdminAccount,
    )

    val authorizedBossState: StateFlow<UiState<AuthorizedBoss?>> =
        if (isAdminAccount) {
            MutableStateFlow<UiState<AuthorizedBoss?>>(UiState.Success(null)).asStateFlow()
        } else {
            businessRepository.observeAuthorizedBoss(currentUserId, googleEmail)
                .toUiStateFlow("AguaVM", "No se pudo validar tu acceso de jefe.")
        }

    val isAuthorizedBoss: StateFlow<Boolean> = authorizedBossState.map { state ->
        val boss = (state as? UiState.Success)?.data
        isAdminAccount || (boss != null && boss.active)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = isAdminAccount,
    )

    val authorizedBossesState: StateFlow<UiState<List<AuthorizedBoss>>> =
        if (isAdminAccount) {
            businessRepository.observeAllAuthorizedBosses(currentUserId)
                .toUiStateFlow("AguaVM", "No se pudieron cargar las cuentas de jefe.")
        } else {
            flowOf(emptyList<AuthorizedBoss>())
                .toUiStateFlow("AguaVM", "", UiState.Success(emptyList()))
        }

    val authorizedDriversState: StateFlow<UiState<List<AuthorizedDriver>>> =
        isAuthorizedBoss.flatMapLatest { allowed ->
            if (allowed) repository.observeAllAuthorizedDrivers(currentUserId)
            else flowOf(emptyList())
        }.toUiStateFlow(
            "AguaVM",
            "No se pudo cargar el equipo de domiciliarios.",
            initial = if (isAdminAccount) UiState.Loading else UiState.Success(emptyList()),
        )

    private val _selectedDayKey = MutableStateFlow(todayDayKey())
    val selectedDayKey: StateFlow<String> = _selectedDayKey.asStateFlow()

    val adminOrdersState: StateFlow<UiState<List<WaterOrder>>> =
        combine(isAuthorizedBoss, selectedDayKey) { allowed, dayKey -> allowed to dayKey }
            .distinctUntilChanged()
            .flatMapLatest { (allowed, dayKey) ->
                if (allowed) repository.observeAllOrdersAdmin(currentUserId, dayKey)
                else flowOf(emptyList())
            }.toUiStateFlow(
                "AguaVM",
                "No se pudieron cargar los pedidos de la empresa.",
                initial = if (isAdminAccount) UiState.Loading else UiState.Success(emptyList()),
            )

    val officeSalesState: StateFlow<UiState<List<OfficeSale>>> =
        combine(isAuthorizedBoss, selectedDayKey) { allowed, dayKey -> allowed to dayKey }
            .distinctUntilChanged()
            .flatMapLatest { (allowed, dayKey) ->
                if (allowed) businessRepository.observeOfficeSalesForDay(currentUserId, dayKey)
                else flowOf(emptyList())
            }.toUiStateFlow(
                "AguaVM",
                "No se pudieron cargar las ventas de oficina.",
                initial = if (isAdminAccount) UiState.Loading else UiState.Success(emptyList()),
            )

    private val bossReportCache = mutableMapOf<String, BossReportData>()
    private val _bossReportPeriod = MutableStateFlow(ReportPeriod.TODAY)
    val bossReportPeriod: StateFlow<ReportPeriod> = _bossReportPeriod.asStateFlow()

    private val _bossReportState = MutableStateFlow<UiState<BossReportData>>(UiState.Loading)
    val bossReportState: StateFlow<UiState<BossReportData>> = _bossReportState.asStateFlow()

    val contractCompaniesState: StateFlow<UiState<List<ContractCompany>>> =
        combine(isAuthorizedDriver, isAuthorizedBoss) { driver, boss -> driver || boss }
            .distinctUntilChanged()
            .flatMapLatest { allowed ->
                if (allowed) businessRepository.observeContractCompanies(currentUserId)
                else flowOf(emptyList())
            }.toUiStateFlow(
                "AguaVM",
                "No se pudieron cargar las empresas con contrato.",
                initial = UiState.Success(emptyList()),
            )

    val accessoryPricingState: StateFlow<UiState<DriverAccessoryPricing>> =
        repository.observeDriverAccessoryPricing(currentUserId)
            .toUiStateFlow("AguaVM", "No se pudieron cargar tus precios de accesorios.")

    val expensesState: StateFlow<UiState<List<DailyExpense>>> =
        repository.observeExpenses(currentUserId)
            .toUiStateFlow("AguaVM", "No se pudieron cargar los gastos.")

    val customerOrdersState: StateFlow<UiState<List<WaterOrder>>> =
        repository.observeCustomerOrders(currentUserId)
            .toUiStateFlow("AguaVM", "No se pudieron cargar tus pedidos.")

    val driverOrdersState: StateFlow<UiState<List<WaterOrder>>> =
        repository.observeDriverOrders(currentUserId)
            .toUiStateFlow("AguaVM", "No se pudieron cargar tus entregas.")

    val pendingOrdersState: StateFlow<UiState<List<WaterOrder>>> =
        repository.observePendingOrders(currentUserId)
            .toUiStateFlow("AguaVM", "No se pudieron cargar los pedidos disponibles.")

    private val _adminWorkspaceMode = MutableStateFlow(UserRole.ADMIN)
    val adminWorkspaceMode: StateFlow<UserRole> = _adminWorkspaceMode.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _driverSessionUnlocked = MutableStateFlow(isAdminAccount)
    val driverSessionUnlocked: StateFlow<Boolean> = _driverSessionUnlocked.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val summaryBaseFlow = combine(
        selectedDayKey,
        driverOrdersState,
        expensesState,
        companyPricingState,
        accessoryPricingState,
    ) { dayKey, driverOrdersUi, expensesUi, companyUi, accessoryUi ->
        val orders = (driverOrdersUi as? UiState.Success)?.data.orEmpty()
            .filter { it.dayKey == dayKey && it.parsedStatus == OrderStatus.DELIVERED }
        val expenses = (expensesUi as? UiState.Success)?.data.orEmpty()
            .filter { it.dayKey == dayKey }
        val company = (companyUi as? UiState.Success)?.data ?: CompanyPricing()
        val accessories = (accessoryUi as? UiState.Success)?.data ?: DriverAccessoryPricing(userId = currentUserId)

        var botellon = 0
        var paca24 = 0
        var bolsa6l = 0
        var hielo3kg = 0
        var botellonNuevo = 0
        var valvula = 0
        var base = 0
        var gross = 0L
        var productCost = 0L
        var contractCount = 0
        var contractEarnings = 0L

        for (order in orders) {
            val q = order.toQuantities()
            botellon += q.botellonQty
            paca24 += q.paca24Qty
            bolsa6l += q.bolsa6lQty
            hielo3kg += q.hielo3kgQty
            botellonNuevo += q.botellonNuevoQty
            valvula += q.valvulaQty
            base += q.baseQty
            if (order.isContract) {
                // Contract companies pay $0 cash to driver; water cost is NOT owed by driver;
                // company credits the agreed delivery fee to the driver instead.
                contractCount++
                contractEarnings += order.contractDeliveryFee
            } else {
                gross += order.totalAmount
                productCost += if (order.estimatedCost > 0L) {
                    order.estimatedCost
                } else {
                    company.calculateCost(q, accessories)
                }
            }
        }

        DailySummary(
            dayKey = dayKey,
            deliveredOrdersCount = orders.size,
            contractOrdersCount = contractCount,
            totalUnits = botellon + paca24 + bolsa6l + hielo3kg + botellonNuevo + valvula + base,
            botellonUnits = botellon,
            paca24Units = paca24,
            bolsa6lUnits = bolsa6l,
            hielo3kgUnits = hielo3kg,
            botellonNuevoUnits = botellonNuevo,
            valvulaUnits = valvula,
            baseUnits = base,
            grossSales = gross,
            productCost = productCost,
            motoRentalCost = 0L,
            contractDeliveryEarnings = contractEarnings,
            operatingExpenses = expenses.sumOf { it.amount },
        )
    }

    val dailySummary: StateFlow<DailySummary> = combine(
        summaryBaseFlow,
        authorizedDriverState,
    ) { baseSummary, driverUi ->
        val fixedMotoRental = (driverUi as? UiState.Success)?.data?.motoRentalCost ?: 0L
        baseSummary.copy(motoRentalCost = fixedMotoRental)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = DailySummary(
            dayKey = todayDayKey(),
            deliveredOrdersCount = 0,
            totalUnits = 0,
            botellonUnits = 0,
            paca24Units = 0,
            bolsa6lUnits = 0,
            hielo3kgUnits = 0,
            botellonNuevoUnits = 0,
            valvulaUnits = 0,
            baseUnits = 0,
            grossSales = 0L,
            productCost = 0L,
            motoRentalCost = 0L,
            operatingExpenses = 0L,
        ),
    )

    fun setAdminWorkspaceMode(mode: UserRole) {
        if (!isAdminAccount) return
        _adminWorkspaceMode.value = mode
    }

    fun shiftSelectedDay(deltaDays: Int) {
        val next = shiftDayKey(_selectedDayKey.value, deltaDays)
        if (next <= todayDayKey()) {
            _selectedDayKey.value = next
        }
    }

    fun selectToday() {
        _selectedDayKey.value = todayDayKey()
    }

    private fun resolveAllowedRole(): UserRole = when {
        isAdminAccount -> UserRole.ADMIN
        isAuthorizedBoss.value -> UserRole.BOSS
        isAuthorizedDriver.value -> UserRole.DRIVER
        else -> UserRole.CLIENT
    }

    fun saveInitialClientProfile(
        displayName: String,
        phone: String,
        address: String,
    ) {
        val existing = (userProfileState.value as? UiState.Success)?.data
        val allowedRole = resolveAllowedRole()
        launchAction(
            successMsg = "¡Cuenta lista como ${allowedRole.label}!",
            errorFallback = "No se pudo guardar tu perfil.",
        ) {
            repository.saveUserProfile(
                userId = currentUserId,
                email = googleEmail,
                displayName = displayName.ifBlank { existing?.displayName?.ifBlank { googleDisplayName } ?: googleDisplayName },
                role = allowedRole,
                phone = phone.ifBlank { existing?.phone.orEmpty() },
                defaultAddress = address.ifBlank { existing?.defaultAddress.orEmpty() },
                exists = existing != null,
            )
        }
    }

    fun updateProfile(displayName: String, phone: String, defaultAddress: String) {
        val existing = (userProfileState.value as? UiState.Success)?.data
        val allowedRole = existing?.parsedRole?.let { current ->
            when {
                isAdminAccount -> UserRole.ADMIN
                isAuthorizedDriver.value -> UserRole.DRIVER
                current == UserRole.CLIENT -> UserRole.CLIENT
                else -> UserRole.CLIENT
            }
        } ?: resolveAllowedRole()
        launchAction(
            successMsg = "Perfil actualizado",
            errorFallback = "No se pudo actualizar el perfil.",
        ) {
            repository.saveUserProfile(
                userId = currentUserId,
                email = googleEmail,
                displayName = displayName,
                role = allowedRole,
                phone = phone,
                defaultAddress = defaultAddress,
                exists = existing != null,
            )
        }
    }

    // ---- ADMIN ACTIONS ----
    fun saveCompanyPricing(pricing: CompanyPricing, onDone: () -> Unit = {}) {
        if (!isAdminAccount) return
        val current = (companyPricingState.value as? UiState.Success)?.data
        val exists = current != null && current.createdAt != null
        launchAction(
            successMsg = "Precios oficiales actualizados para toda la app",
            errorFallback = "No se pudieron guardar los precios oficiales.",
            onSuccess = onDone,
        ) {
            repository.saveCompanyPricing(currentUserId, pricing, exists = exists)
        }
    }

    fun saveAuthorizedDriver(
        email: String,
        displayName: String,
        phone: String,
        vehicle: String,
        username: String,
        initialPassword: String,
        motoRentalCost: Long,
        active: Boolean,
        exists: Boolean,
        onDone: () -> Unit = {},
    ) {
        if (!isAdminAccount && !isAuthorizedBoss.value) return
        val trimmedPassword = initialPassword.trim()
        val salt = if (trimmedPassword.isNotBlank()) PasswordUtils.generateSaltHex() else null
        val hash = if (salt != null) PasswordUtils.hashPassword(trimmedPassword, salt) else null
        launchAction(
            successMsg = if (exists) "Domiciliario actualizado" else "Domiciliario autorizado",
            errorFallback = "No se pudo guardar el domiciliario.",
            onSuccess = onDone,
        ) {
            repository.saveAuthorizedDriver(
                adminUid = currentUserId,
                email = email,
                displayName = displayName,
                phone = phone,
                vehicle = vehicle,
                username = username,
                passwordHash = hash,
                passwordSalt = salt,
                mustChangePassword = if (hash != null) true else null,
                motoRentalCost = motoRentalCost,
                active = active,
                exists = exists,
            )
        }
    }

    private var failedLoginAttempts = 0
    private var loginLockedUntilElapsedMs = 0L

    fun unlockDriverWithCredentials(username: String, password: String): String? {
        val nowElapsed = android.os.SystemClock.elapsedRealtime()
        if (nowElapsed < loginLockedUntilElapsedMs) {
            val remainingSec = ((loginLockedUntilElapsedMs - nowElapsed) / 1000L).coerceAtLeast(1L)
            return "Demasiados intentos fallidos. Espera ${remainingSec}s antes de intentar de nuevo."
        }
        val driver = (authorizedDriverState.value as? UiState.Success)?.data
            ?: return "Tu cuenta no está registrada como domiciliario autorizado."
        if (!driver.active) {
            return "Tu cuenta de domiciliario está suspendida. Habla con el administrador."
        }
        val cleanUser = username.trim().lowercase()
        val expectedUser = driver.username.trim().lowercase()
        if (cleanUser.isBlank() || password.isBlank()) {
            return "Ingresa tu usuario y contraseña."
        }
        val userMatches = expectedUser.isBlank() || cleanUser == expectedUser
        val passMatches = PasswordUtils.verifyPassword(password, driver.passwordSalt, driver.passwordHash)
        if (!userMatches || !passMatches) {
            failedLoginAttempts++
            if (failedLoginAttempts >= 5) {
                loginLockedUntilElapsedMs = nowElapsed + 60_000L
                failedLoginAttempts = 0
                return "Demasiados intentos fallidos. Acceso bloqueado temporalmente por 60 segundos."
            }
            return "Usuario o contraseña incorrectos. Te quedan ${5 - failedLoginAttempts} intento(s)."
        }
        failedLoginAttempts = 0
        loginLockedUntilElapsedMs = 0L
        _driverSessionUnlocked.value = true
        return null
    }

    fun changeDriverPassword(newPassword: String, onDone: () -> Unit = {}) {
        val trimmed = newPassword.trim()
        val salt = PasswordUtils.generateSaltHex()
        val hash = PasswordUtils.hashPassword(trimmed, salt)
        launchAction(
            successMsg = "Contraseña actualizada con éxito",
            errorFallback = "No se pudo actualizar la contraseña.",
            onSuccess = {
                _driverSessionUnlocked.value = true
                onDone()
            },
        ) {
            repository.updateDriverPassword(currentUserId, googleEmail, hash, salt)
        }
    }

    fun completeDriverProfile(fullName: String, phone: String, onDone: () -> Unit = {}) {
        val existingProfile = (userProfileState.value as? UiState.Success)?.data
        launchAction(
            successMsg = "¡Perfil completado! Muchos éxitos en tu ruta.",
            errorFallback = "No se pudo guardar tus datos.",
            onSuccess = onDone,
        ) {
            val driverResult = repository.completeDriverProfile(currentUserId, googleEmail, fullName, phone)
            if (driverResult.isSuccess) {
                repository.saveUserProfile(
                    userId = currentUserId,
                    email = googleEmail,
                    displayName = fullName,
                    role = UserRole.DRIVER,
                    phone = phone,
                    defaultAddress = existingProfile?.defaultAddress.orEmpty(),
                    exists = existingProfile != null,
                )
            } else {
                driverResult
            }
        }
    }

    fun toggleDriverActive(driver: AuthorizedDriver, active: Boolean) {
        if (!isAdminAccount && !isAuthorizedBoss.value) return
        launchAction(
            successMsg = if (active) "${driver.displayName} reactivado" else "${driver.displayName} suspendido",
            errorFallback = "No se pudo actualizar el estado del domiciliario.",
        ) {
            repository.setDriverActive(currentUserId, driver.email, active)
        }
    }

    fun deleteAuthorizedDriver(driver: AuthorizedDriver) {
        if (!isAdminAccount && !isAuthorizedBoss.value) return
        launchAction(
            successMsg = "Domiciliario eliminado",
            errorFallback = "No se pudo eliminar el domiciliario.",
        ) {
            repository.deleteAuthorizedDriver(currentUserId, driver.email)
        }
    }

    // ---- BOSS ACCOUNTS ----
    fun saveAuthorizedBoss(
        email: String,
        displayName: String,
        active: Boolean,
        exists: Boolean,
        onDone: () -> Unit = {},
    ) {
        if (!isAdminAccount) return
        launchAction(
            successMsg = if (exists) "Cuenta de Jefe actualizada" else "Cuenta de Jefe autorizada",
            errorFallback = "No se pudo guardar la cuenta de Jefe.",
            onSuccess = onDone,
        ) {
            businessRepository.saveAuthorizedBoss(currentUserId, email, displayName, active, exists)
        }
    }

    fun deleteAuthorizedBoss(boss: AuthorizedBoss) {
        if (!isAdminAccount) return
        launchAction(
            successMsg = "Acceso de Jefe eliminado",
            errorFallback = "No se pudo eliminar la cuenta de Jefe.",
        ) {
            businessRepository.deleteAuthorizedBoss(currentUserId, boss.email)
        }
    }

    // ---- CONTRACT COMPANIES ----
    fun saveContractCompany(
        existingId: String?,
        name: String,
        address: String,
        phone: String,
        notes: String,
        deliveryFee: Long,
        botellonContractPrice: Long,
        active: Boolean,
        onDone: () -> Unit = {},
    ) {
        if (!isAdminAccount && !isAuthorizedBoss.value) return
        launchAction(
            successMsg = if (existingId.isNullOrBlank()) "Empresa con contrato creada" else "Empresa actualizada",
            errorFallback = "No se pudo guardar la empresa con contrato.",
            onSuccess = onDone,
        ) {
            businessRepository.saveContractCompany(
                userId = currentUserId,
                existingId = existingId,
                name = name,
                address = address,
                phone = phone,
                notes = notes,
                deliveryFee = deliveryFee,
                botellonContractPrice = botellonContractPrice,
                active = active,
            )
        }
    }

    fun deleteContractCompany(company: ContractCompany) {
        if (!isAdminAccount && !isAuthorizedBoss.value) return
        launchAction(
            successMsg = "Empresa eliminada",
            errorFallback = "No se pudo eliminar la empresa.",
        ) {
            businessRepository.deleteContractCompany(currentUserId, company.id)
        }
    }

    // ---- ADMIN OFFICE SALES ----
    fun createOfficeSale(
        customerName: String,
        notes: String,
        quantities: OrderQuantities,
        customTotalOverride: Long?,
        onSuccess: () -> Unit = {},
    ) {
        if (!isAdminAccount) return
        val company = (companyPricingState.value as? UiState.Success)?.data ?: CompanyPricing()
        val computedTotal = company.calculateOfficeTotal(quantities)
        val finalTotal = (customTotalOverride ?: computedTotal).coerceIn(0L, 50_000_000L)
        val profile = (userProfileState.value as? UiState.Success)?.data
        val sellerName = profile?.displayName?.ifBlank { googleDisplayName } ?: googleDisplayName
        launchAction(
            successMsg = "Venta en oficina registrada (${quantities.totalItems} unid.)",
            errorFallback = "No se pudo registrar la venta de oficina.",
            onSuccess = onSuccess,
        ) {
            businessRepository.createOfficeSale(
                adminUid = currentUserId,
                sellerName = sellerName,
                customerName = customerName,
                notes = notes,
                dayKey = _selectedDayKey.value,
                quantities = quantities,
                totalAmount = finalTotal,
            )
        }
    }

    fun deleteOfficeSale(saleId: String) {
        if (!isAdminAccount) return
        launchAction(
            successMsg = "Venta de oficina eliminada",
            errorFallback = "No se pudo eliminar la venta de oficina.",
        ) {
            businessRepository.deleteOfficeSale(currentUserId, saleId)
        }
    }

    fun logContractDelivery(
        company: ContractCompany,
        notes: String,
        markDeliveredNow: Boolean,
        quantities: OrderQuantities,
        onSuccess: () -> Unit,
    ) {
        val profile = (userProfileState.value as? UiState.Success)?.data
        val driverAuth = (authorizedDriverState.value as? UiState.Success)?.data
        val driverName = driverAuth?.displayName?.ifBlank {
            profile?.displayName?.ifBlank { googleDisplayName } ?: googleDisplayName
        } ?: profile?.displayName?.ifBlank { googleDisplayName } ?: googleDisplayName
        val driverPhone = driverAuth?.phone?.ifBlank { profile?.phone.orEmpty() }
            ?: profile?.phone.orEmpty()
        val pricing = (companyPricingState.value as? UiState.Success)?.data ?: CompanyPricing()
        val contractValue = quantities.botellonQty * company.botellonContractPrice +
            quantities.paca24Qty * pricing.officePaca24Price +
            quantities.bolsa6lQty * pricing.officeBolsa6lPrice +
            quantities.hielo3kgQty * pricing.officeHielo3kgPrice +
            quantities.botellonNuevoQty * pricing.botellonNuevoRefPrice +
            quantities.valvulaQty * pricing.valvulaRefPrice +
            quantities.baseQty * pricing.baseRefPrice
        launchAction(
            successMsg = "Entrega por contrato registrada · Domicilio +$${company.deliveryFee} a tu favor",
            errorFallback = "No se pudo registrar la entrega por contrato.",
            onSuccess = onSuccess,
        ) {
            businessRepository.createContractDeliveryOrder(
                driverId = currentUserId,
                driverName = driverName,
                driverPhone = driverPhone,
                company = company,
                notes = notes,
                dayKey = _selectedDayKey.value,
                markDeliveredNow = markDeliveredNow,
                quantities = quantities,
                contractOrderTotal = contractValue,
            )
        }
    }

    // ---- DRIVER ACCESSORY PRICING ----
    fun saveAccessoryPricing(config: DriverAccessoryPricing, onDone: () -> Unit = {}) {
        val current = (accessoryPricingState.value as? UiState.Success)?.data
        val exists = current != null && current.createdAt != null
        launchAction(
            successMsg = "Tus precios de accesorios fueron guardados",
            errorFallback = "No se pudieron guardar tus precios de accesorios.",
            onSuccess = onDone,
        ) {
            repository.saveDriverAccessoryPricing(currentUserId, config, exists = exists)
        }
    }

    // ---- EXPENSES ----
    fun addExpense(
        category: ExpenseCategory,
        description: String,
        amount: Long,
        onDone: () -> Unit = {},
    ) {
        launchAction(
            successMsg = "Gasto registrado",
            errorFallback = "No se pudo registrar el gasto.",
            onSuccess = onDone,
        ) {
            repository.addDailyExpense(
                userId = currentUserId,
                dayKey = _selectedDayKey.value,
                category = category,
                description = description,
                amount = amount,
            )
        }
    }

    fun deleteExpense(expenseId: String) {
        launchAction(
            successMsg = "Gasto eliminado",
            errorFallback = "No se pudo eliminar el gasto.",
        ) {
            repository.deleteDailyExpense(currentUserId, expenseId)
        }
    }

    // ---- ORDERS ----
    fun placeClientOrder(
        customerName: String,
        deliveryAddress: String,
        customerPhone: String,
        notes: String,
        customerLat: Double?,
        customerLng: Double?,
        quantities: OrderQuantities,
        onSuccess: () -> Unit,
    ) {
        val company = (companyPricingState.value as? UiState.Success)?.data ?: CompanyPricing()
        val total = company.calculateTotal(quantities, accessoryPricing = null)
        val cost = company.calculateCost(quantities, accessoryPricing = null)
        launchAction(
            successMsg = "¡Pedido enviado! Un domiciliario lo tomará pronto.",
            errorFallback = "No se pudo enviar el pedido.",
            onSuccess = onSuccess,
        ) {
            repository.createClientOrder(
                userId = currentUserId,
                customerName = customerName,
                deliveryAddress = deliveryAddress,
                customerPhone = customerPhone,
                notes = notes,
                customerLat = customerLat,
                customerLng = customerLng,
                quantities = quantities,
                totalAmount = total,
                estimatedCost = cost,
            )
        }
    }

    fun logManualOrder(
        customerName: String,
        deliveryAddress: String,
        customerPhone: String,
        notes: String,
        markDeliveredNow: Boolean,
        quantities: OrderQuantities,
        customTotalOverride: Long?,
        onSuccess: () -> Unit,
    ) {
        val profile = (userProfileState.value as? UiState.Success)?.data
        val driverAuth = (authorizedDriverState.value as? UiState.Success)?.data
        val driverName = driverAuth?.displayName?.ifBlank {
            profile?.displayName?.ifBlank { googleDisplayName } ?: googleDisplayName
        } ?: profile?.displayName?.ifBlank { googleDisplayName } ?: googleDisplayName
        val driverPhone = driverAuth?.phone?.ifBlank { profile?.phone.orEmpty() }
            ?: profile?.phone.orEmpty()
        val company = (companyPricingState.value as? UiState.Success)?.data ?: CompanyPricing()
        val accessories = (accessoryPricingState.value as? UiState.Success)?.data ?: DriverAccessoryPricing(userId = currentUserId)
        val computedTotal = company.calculateTotal(quantities, accessories)
        val finalTotal = (customTotalOverride ?: computedTotal).coerceIn(0L, 50_000_000L)
        val cost = company.calculateCost(quantities, accessories)
        launchAction(
            successMsg = if (markDeliveredNow) "Venta en efectivo registrada" else "Pedido agregado a En curso",
            errorFallback = "No se pudo registrar el pedido.",
            onSuccess = onSuccess,
        ) {
            repository.createManualDriverOrder(
                driverId = currentUserId,
                driverName = driverName,
                driverPhone = driverPhone,
                customerName = customerName,
                deliveryAddress = deliveryAddress,
                customerPhone = customerPhone,
                notes = notes,
                dayKey = _selectedDayKey.value,
                markDeliveredNow = markDeliveredNow,
                quantities = quantities,
                totalAmount = finalTotal,
                estimatedCost = cost,
            )
        }
    }

    fun claimOrder(orderId: String, onSuccess: () -> Unit = {}) {
        val profile = (userProfileState.value as? UiState.Success)?.data
        val driverAuth = (authorizedDriverState.value as? UiState.Success)?.data
        val driverName = driverAuth?.displayName?.ifBlank {
            profile?.displayName?.ifBlank { googleDisplayName } ?: googleDisplayName
        } ?: profile?.displayName?.ifBlank { googleDisplayName } ?: googleDisplayName
        val driverPhone = driverAuth?.phone?.ifBlank { profile?.phone.orEmpty() }
            ?: profile?.phone.orEmpty()
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.claimOrder(currentUserId, driverName, driverPhone, orderId)
                    .onSuccess {
                        _messages.tryEmit("Pedido asignado a ti · Cliente notificado")
                        onSuccess()
                    }
                    .onFailure { error ->
                        val friendly = if (error is IllegalStateException && !error.message.isNullOrBlank()) {
                            error.message.orEmpty()
                        } else {
                            error.toFriendlySpanishError("Este pedido ya no está disponible.")
                        }
                        _messages.tryEmit(friendly)
                    }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun claimOrders(orderIds: List<String>, onSuccess: () -> Unit = {}) {
        val distinctIds = orderIds.distinct()
        if (distinctIds.isEmpty()) return
        if (distinctIds.size == 1) {
            claimOrder(distinctIds.first(), onSuccess)
            return
        }
        val profile = (userProfileState.value as? UiState.Success)?.data
        val driverAuth = (authorizedDriverState.value as? UiState.Success)?.data
        val driverName = driverAuth?.displayName?.ifBlank {
            profile?.displayName?.ifBlank { googleDisplayName } ?: googleDisplayName
        } ?: profile?.displayName?.ifBlank { googleDisplayName } ?: googleDisplayName
        val driverPhone = driverAuth?.phone?.ifBlank { profile?.phone.orEmpty() }
            ?: profile?.phone.orEmpty()
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val result = repository.claimOrders(currentUserId, driverName, driverPhone, distinctIds)
                when {
                    result.claimedCount == 0 -> {
                        _messages.tryEmit(result.firstErrorMessage ?: "No se pudieron tomar los pedidos seleccionados.")
                    }
                    result.skippedCount == 0 -> {
                        _messages.tryEmit("${result.claimedCount} pedidos asignados a tu salida · Revisa «En curso»")
                        onSuccess()
                    }
                    else -> {
                        _messages.tryEmit(
                            "Se tomaron ${result.claimedCount} de ${distinctIds.size} pedidos · ${result.skippedCount} ya no estaba disponible."
                        )
                        onSuccess()
                    }
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun deliverOrder(order: WaterOrder, finalTotalAmount: Long) {
        val company = (companyPricingState.value as? UiState.Success)?.data ?: CompanyPricing()
        val accessories = (accessoryPricingState.value as? UiState.Success)?.data ?: DriverAccessoryPricing(userId = currentUserId)
        val computedCost = if (order.isContract) 0L else company.calculateCost(order.toQuantities(), accessories)
        launchAction(
            successMsg = if (order.isContract) {
                "Entrega por contrato confirmada · Domicilio sumado a tu favor"
            } else {
                "Entrega confirmada en efectivo · Sumado a ventas"
            },
            errorFallback = "No se pudo marcar como entregado.",
        ) {
            repository.markOrderDelivered(
                driverId = currentUserId,
                orderId = order.id,
                finalTotalAmount = finalTotalAmount,
                estimatedCost = computedCost,
            )
        }
    }

    fun cancelOrder(orderId: String) {
        launchAction(
            successMsg = "Pedido cancelado",
            errorFallback = "No se pudo cancelar el pedido.",
        ) {
            repository.cancelOrder(currentUserId, orderId)
        }
    }

    fun deleteCancelledManualOrder(orderId: String) {
        launchAction(
            successMsg = "Registro eliminado",
            errorFallback = "No se pudo eliminar el registro.",
        ) {
            repository.deleteCancelledManualOrder(currentUserId, orderId)
        }
    }

    private fun launchAction(
        successMsg: String,
        errorFallback: String,
        onSuccess: () -> Unit = {},
        block: suspend () -> Result<Unit>,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val result = block()
                result.onSuccess {
                    _messages.tryEmit(successMsg)
                    onSuccess()
                }.onFailure { error ->
                    _messages.tryEmit(error.toFriendlySpanishError(errorFallback))
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun selectBossReportPeriod(period: ReportPeriod, forceRefresh: Boolean = false) {
        _bossReportPeriod.value = period
        loadBossReport(period, forceRefresh)
    }

    fun loadBossReport(period: ReportPeriod = _bossReportPeriod.value, forceRefresh: Boolean = false) {
        if (!isAdminAccount && !isAuthorizedBoss.value) return
        val today = todayDayKey()
        val (startDay, endDay) = period.dateRange(today)
        val cacheKey = "${period.name}:$startDay..$endDay"
        if (!forceRefresh) {
            bossReportCache[cacheKey]?.let { cached ->
                _bossReportState.value = UiState.Success(cached)
                return
            }
        }
        viewModelScope.launch {
            _bossReportState.value = UiState.Loading
            try {
                val (ordersRes, officeRes) = coroutineScope {
                    val ordersDef = async {
                        repository.fetchOrdersForDateRange(currentUserId, startDay, endDay, period.maxOrders)
                    }
                    val officeDef = async {
                        businessRepository.fetchOfficeSalesForDateRange(currentUserId, startDay, endDay, period.maxOfficeSales)
                    }
                    ordersDef.await() to officeDef.await()
                }
                val orders = ordersRes.getOrElse { throw it }
                val officeSales = officeRes.getOrElse { throw it }
                val data = BossReportData(
                    period = period,
                    startDayKey = startDay,
                    endDayKey = endDay,
                    orders = orders,
                    officeSales = officeSales,
                    ordersHitLimit = orders.size >= period.maxOrders,
                    officeSalesHitLimit = officeSales.size >= period.maxOfficeSales,
                )
                bossReportCache[cacheKey] = data
                if (_bossReportPeriod.value == period) {
                    _bossReportState.value = UiState.Success(data)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (_bossReportPeriod.value == period) {
                    _bossReportState.value = UiState.Error(
                        e.toFriendlySpanishError("No se pudieron cargar los reportes del periodo."),
                    )
                }
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
