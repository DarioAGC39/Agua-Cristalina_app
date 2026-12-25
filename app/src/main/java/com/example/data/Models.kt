package com.example.data

import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

const val ADMIN_EMAIL = "dario.guerrero@est.iudigital.edu.co"

enum class UserRole(val label: String, val subtitle: String) {
    CLIENT("Cliente", "Haz pedidos de agua y sigue tu entrega en vivo"),
    DRIVER("Domiciliario", "Gestiona domicilios, ventas y ganancias del día"),
    ADMIN("Administrador", "Ventas en oficina, precios, pedidos y acceso de Jefe"),
    BOSS("Jefe", "Crea domiciliarios y contratos, supervisa reportes y estadísticas");

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: CLIENT
    }
}

enum class OrderStatus(val label: String) {
    PENDING("Pendiente"),
    EN_ROUTE("En camino"),
    DELIVERED("Entregado"),
    CANCELLED("Cancelado");

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class PaymentMethod(val label: String, val shortLabel: String) {
    CASH("Efectivo contra entrega", "Efectivo"),
    CONTRACT("Empresa con contrato", "Contrato");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            if (raw == CONTRACT.name) CONTRACT else CASH
    }
}

enum class ExpenseCategory(val label: String) {
    FUEL("Gasolina"),
    MAINTENANCE("Mantenimiento"),
    PARKING("Parqueadero"),
    SUPPLIES("Insumos"),
    OTHER("Otro");

    companion object {
        fun fromRaw(raw: String?): ExpenseCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class WaterProduct(
    val title: String,
    val unitLabel: String,
    val description: String,
    val imageRes: Int? = null,
    val badge: String? = null,
    val variablePrice: Boolean = false,
) {
    BOTELLON(
        title = "Botellón 20 L",
        unitLabel = "Recarga",
        description = "Agua purificada en tu envase retornable sellado",
        imageRes = R.drawable.img_botellon_20l_1798156606954,
        badge = "Más pedido",
    ),
    PACA_24(
        title = "Paca x24 unidades",
        unitLabel = "Paca x24",
        description = "Ideal para hogar, oficina o reuniones",
        imageRes = R.drawable.img_paca_botellas_1798156606175,
    ),
    BOLSA_6L(
        title = "Bolsa de agua 6 L",
        unitLabel = "Bolsa 6 L",
        description = "Presentación familiar práctica y sellada",
        imageRes = R.drawable.img_bolsas_agua_1798156607181,
    ),
    HIELO_3KG(
        title = "Bolsa de hielo 3 kg",
        unitLabel = "Bolsa 3 kg",
        description = "Hielo purificado cristalino para enfriar tus bebidas",
        imageRes = null,
        badge = "Frío",
    ),
    BOTELLON_NUEVO(
        title = "Botellón nuevo con agua",
        unitLabel = "Envase + agua",
        description = "Primera compra con envase propio. Precio lo fija el domiciliario",
        imageRes = R.drawable.img_botellon_20l_1798156606954,
        badge = "Precio variable",
        variablePrice = true,
    ),
    VALVULA(
        title = "Válvula para botellón",
        unitLabel = "Accesorio",
        description = "Dispensador práctico para botellón de 20 L",
        imageRes = null,
        badge = "Precio variable",
        variablePrice = true,
    ),
    BASE_BOTELLON(
        title = "Base para botellón",
        unitLabel = "Accesorio",
        description = "Soporte resistente para colocar tu botellón",
        imageRes = null,
        badge = "Precio variable",
        variablePrice = true,
    ),
}

data class OrderQuantities(
    val botellonQty: Int = 0,
    val paca24Qty: Int = 0,
    val bolsa6lQty: Int = 0,
    val hielo3kgQty: Int = 0,
    val botellonNuevoQty: Int = 0,
    val valvulaQty: Int = 0,
    val baseQty: Int = 0,
) {
    val totalItems: Int
        get() = botellonQty + paca24Qty + bolsa6lQty + hielo3kgQty +
            botellonNuevoQty + valvulaQty + baseQty

    val hasVariableAccessories: Boolean
        get() = botellonNuevoQty > 0 || valvulaQty > 0 || baseQty > 0

    fun qtyOf(product: WaterProduct): Int = when (product) {
        WaterProduct.BOTELLON -> botellonQty
        WaterProduct.PACA_24 -> paca24Qty
        WaterProduct.BOLSA_6L -> bolsa6lQty
        WaterProduct.HIELO_3KG -> hielo3kgQty
        WaterProduct.BOTELLON_NUEVO -> botellonNuevoQty
        WaterProduct.VALVULA -> valvulaQty
        WaterProduct.BASE_BOTELLON -> baseQty
    }

    fun withQty(product: WaterProduct, value: Int): OrderQuantities {
        val safe = value.coerceIn(0, 500)
        return when (product) {
            WaterProduct.BOTELLON -> copy(botellonQty = safe)
            WaterProduct.PACA_24 -> copy(paca24Qty = safe)
            WaterProduct.BOLSA_6L -> copy(bolsa6lQty = safe)
            WaterProduct.HIELO_3KG -> copy(hielo3kgQty = safe)
            WaterProduct.BOTELLON_NUEVO -> copy(botellonNuevoQty = safe)
            WaterProduct.VALVULA -> copy(valvulaQty = safe)
            WaterProduct.BASE_BOTELLON -> copy(baseQty = safe)
        }
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = UserRole.CLIENT.name,
    val phone: String = "",
    val defaultAddress: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedRole: UserRole get() = UserRole.fromRaw(role)
}

@Keep
@IgnoreExtraProperties
data class AuthorizedDriver(
    @DocumentId val id: String = "",
    val email: String = "",
    val displayName: String = "",
    val phone: String = "",
    val vehicle: String = "",
    val username: String = "",
    val passwordHash: String = "",
    val passwordSalt: String = "",
    val mustChangePassword: Boolean = false,
    val profileCompleted: Boolean = true,
    val motoRentalCost: Long = 0L,
    val active: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val hasPasswordConfigured: Boolean
        get() = passwordHash.isNotBlank() && passwordSalt.isNotBlank()

    val needsProfileCompletion: Boolean
        get() = !profileCompleted || displayName.trim().length < 3 || phone.trim().length < 7
}

@Keep
@IgnoreExtraProperties
data class CompanyPricing(
    @DocumentId val id: String = "",
    val botellonPrice: Long = 6000L,
    val botellonCost: Long = 4000L,
    val paca24Price: Long = 6000L,
    val paca24Cost: Long = 5000L,
    val bolsa6lPrice: Long = 2000L,
    val bolsa6lCost: Long = 1700L,
    val hielo3kgPrice: Long = 5000L,
    val hielo3kgCost: Long = 4500L,
    val botellonNuevoRefPrice: Long = 28000L,
    val botellonNuevoCost: Long = 18000L,
    val valvulaRefPrice: Long = 15000L,
    val valvulaCost: Long = 9000L,
    val baseRefPrice: Long = 25000L,
    val baseCost: Long = 15000L,
    val officeBotellonPrice: Long = 5000L,
    val officePaca24Price: Long = 6000L,
    val officeBolsa6lPrice: Long = 2000L,
    val officeHielo3kgPrice: Long = 5000L,
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun priceOf(product: WaterProduct, accessoryPricing: DriverAccessoryPricing? = null): Long = when (product) {
        WaterProduct.BOTELLON -> botellonPrice
        WaterProduct.PACA_24 -> paca24Price
        WaterProduct.BOLSA_6L -> bolsa6lPrice
        WaterProduct.HIELO_3KG -> hielo3kgPrice
        WaterProduct.BOTELLON_NUEVO -> accessoryPricing?.botellonNuevoPrice ?: botellonNuevoRefPrice
        WaterProduct.VALVULA -> accessoryPricing?.valvulaPrice ?: valvulaRefPrice
        WaterProduct.BASE_BOTELLON -> accessoryPricing?.basePrice ?: baseRefPrice
    }

    fun officePriceOf(product: WaterProduct): Long = when (product) {
        WaterProduct.BOTELLON -> officeBotellonPrice
        WaterProduct.PACA_24 -> officePaca24Price
        WaterProduct.BOLSA_6L -> officeBolsa6lPrice
        WaterProduct.HIELO_3KG -> officeHielo3kgPrice
        WaterProduct.BOTELLON_NUEVO -> botellonNuevoRefPrice
        WaterProduct.VALVULA -> valvulaRefPrice
        WaterProduct.BASE_BOTELLON -> baseRefPrice
    }

    fun calculateOfficeTotal(qty: OrderQuantities): Long =
        qty.botellonQty * officeBotellonPrice +
            qty.paca24Qty * officePaca24Price +
            qty.bolsa6lQty * officeBolsa6lPrice +
            qty.hielo3kgQty * officeHielo3kgPrice +
            qty.botellonNuevoQty * botellonNuevoRefPrice +
            qty.valvulaQty * valvulaRefPrice +
            qty.baseQty * baseRefPrice

    fun costOf(product: WaterProduct, accessoryPricing: DriverAccessoryPricing? = null): Long = when (product) {
        WaterProduct.BOTELLON -> botellonCost
        WaterProduct.PACA_24 -> paca24Cost
        WaterProduct.BOLSA_6L -> bolsa6lCost
        WaterProduct.HIELO_3KG -> hielo3kgCost
        WaterProduct.BOTELLON_NUEVO -> accessoryPricing?.botellonNuevoCost ?: botellonNuevoCost
        WaterProduct.VALVULA -> accessoryPricing?.valvulaCost ?: valvulaCost
        WaterProduct.BASE_BOTELLON -> accessoryPricing?.baseCost ?: baseCost
    }

    fun calculateTotal(
        qty: OrderQuantities,
        accessoryPricing: DriverAccessoryPricing? = null,
    ): Long = qty.botellonQty * botellonPrice +
        qty.paca24Qty * paca24Price +
        qty.bolsa6lQty * bolsa6lPrice +
        qty.hielo3kgQty * hielo3kgPrice +
        qty.botellonNuevoQty * (accessoryPricing?.botellonNuevoPrice ?: botellonNuevoRefPrice) +
        qty.valvulaQty * (accessoryPricing?.valvulaPrice ?: valvulaRefPrice) +
        qty.baseQty * (accessoryPricing?.basePrice ?: baseRefPrice)

    fun calculateCost(
        qty: OrderQuantities,
        accessoryPricing: DriverAccessoryPricing? = null,
    ): Long = qty.botellonQty * botellonCost +
        qty.paca24Qty * paca24Cost +
        qty.bolsa6lQty * bolsa6lCost +
        qty.hielo3kgQty * hielo3kgCost +
        qty.botellonNuevoQty * (accessoryPricing?.botellonNuevoCost ?: botellonNuevoCost) +
        qty.valvulaQty * (accessoryPricing?.valvulaCost ?: valvulaCost) +
        qty.baseQty * (accessoryPricing?.baseCost ?: baseCost)
}

@Keep
@IgnoreExtraProperties
data class DriverAccessoryPricing(
    @DocumentId val id: String = "",
    val userId: String = "",
    val botellonNuevoPrice: Long = 28000L,
    val botellonNuevoCost: Long = 18000L,
    val valvulaPrice: Long = 15000L,
    val valvulaCost: Long = 9000L,
    val basePrice: Long = 25000L,
    val baseCost: Long = 15000L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun priceOf(product: WaterProduct): Long = when (product) {
        WaterProduct.BOTELLON_NUEVO -> botellonNuevoPrice
        WaterProduct.VALVULA -> valvulaPrice
        WaterProduct.BASE_BOTELLON -> basePrice
        else -> 0L
    }

    fun costOf(product: WaterProduct): Long = when (product) {
        WaterProduct.BOTELLON_NUEVO -> botellonNuevoCost
        WaterProduct.VALVULA -> valvulaCost
        WaterProduct.BASE_BOTELLON -> baseCost
        else -> 0L
    }
}

@Keep
@IgnoreExtraProperties
data class DailyExpense(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dayKey: String = todayDayKey(),
    val category: String = ExpenseCategory.FUEL.name,
    val description: String = "",
    val amount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedCategory: ExpenseCategory get() = ExpenseCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class WaterOrder(
    @DocumentId val id: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val driverId: String = "",
    val driverName: String = "",
    val driverPhone: String = "",
    val deliveryAddress: String = "",
    val customerPhone: String = "",
    val notes: String = "",
    val customerLat: Double? = null,
    val customerLng: Double? = null,
    val paymentMethod: String = PaymentMethod.CASH.name,
    val contractCompanyId: String = "",
    val contractCompanyName: String = "",
    val contractDeliveryFee: Long = 0L,
    val status: String = OrderStatus.PENDING.name,
    val dayKey: String = todayDayKey(),
    val botellonQty: Long = 0L,
    val paca24Qty: Long = 0L,
    val bolsa6lQty: Long = 0L,
    val hielo3kgQty: Long = 0L,
    val botellonNuevoQty: Long = 0L,
    val valvulaQty: Long = 0L,
    val baseQty: Long = 0L,
    val totalItems: Long = 0L,
    val totalAmount: Long = 0L,
    val estimatedCost: Long = 0L,
    val manualOrder: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    @ServerTimestamp val deliveredAt: Timestamp? = null,
) {
    val parsedStatus: OrderStatus get() = OrderStatus.fromRaw(status)
    val parsedPayment: PaymentMethod get() = PaymentMethod.fromRaw(paymentMethod)
    val isContract: Boolean
        get() = parsedPayment == PaymentMethod.CONTRACT || contractCompanyId.isNotBlank()
    val hasGpsLocation: Boolean
        get() = customerLat != null && customerLng != null &&
            customerLat in -90.0..90.0 && customerLng in -180.0..180.0
    val hasVariableAccessories: Boolean
        get() = botellonNuevoQty > 0L || valvulaQty > 0L || baseQty > 0L

    fun toQuantities(): OrderQuantities = OrderQuantities(
        botellonQty = botellonQty.toInt(),
        paca24Qty = paca24Qty.toInt(),
        bolsa6lQty = bolsa6lQty.toInt(),
        hielo3kgQty = hielo3kgQty.toInt(),
        botellonNuevoQty = botellonNuevoQty.toInt(),
        valvulaQty = valvulaQty.toInt(),
        baseQty = baseQty.toInt(),
    )

    fun itemsSummary(): String = buildList {
        if (botellonQty > 0) add("$botellonQty botellón${if (botellonQty > 1) "es" else ""}")
        if (paca24Qty > 0) add("$paca24Qty paca${if (paca24Qty > 1) "s" else ""} x24")
        if (bolsa6lQty > 0) add("$bolsa6lQty bolsa${if (bolsa6lQty > 1) "s" else ""} 6L")
        if (hielo3kgQty > 0) add("$hielo3kgQty hielo${if (hielo3kgQty > 1) "s" else ""} 3kg")
        if (botellonNuevoQty > 0) add("$botellonNuevoQty bot. nuevo${if (botellonNuevoQty > 1) "s" else ""}")
        if (valvulaQty > 0) add("$valvulaQty válvula${if (valvulaQty > 1) "s" else ""}")
        if (baseQty > 0) add("$baseQty base${if (baseQty > 1) "s" else ""}")
    }.joinToString(" · ")
}

data class BatchClaimResult(
    val claimedIds: List<String>,
    val skippedCount: Int,
    val firstErrorMessage: String? = null,
) {
    val claimedCount: Int get() = claimedIds.size
}

fun summarizeOrdersLoad(orders: List<WaterOrder>): String {
    val botellon = orders.sumOf { it.botellonQty }
    val paca24 = orders.sumOf { it.paca24Qty }
    val bolsa6l = orders.sumOf { it.bolsa6lQty }
    val hielo3kg = orders.sumOf { it.hielo3kgQty }
    val botellonNuevo = orders.sumOf { it.botellonNuevoQty }
    val valvula = orders.sumOf { it.valvulaQty }
    val base = orders.sumOf { it.baseQty }
    return buildList {
        if (botellon > 0) add("$botellon botellón${if (botellon > 1) "es" else ""}")
        if (paca24 > 0) add("$paca24 paca${if (paca24 > 1) "s" else ""} x24")
        if (bolsa6l > 0) add("$bolsa6l bolsa${if (bolsa6l > 1) "s" else ""} 6L")
        if (hielo3kg > 0) add("$hielo3kg hielo${if (hielo3kg > 1) "s" else ""} 3kg")
        if (botellonNuevo > 0) add("$botellonNuevo bot. nuevo${if (botellonNuevo > 1) "s" else ""}")
        if (valvula > 0) add("$valvula válvula${if (valvula > 1) "s" else ""}")
        if (base > 0) add("$base base${if (base > 1) "s" else ""}")
    }.joinToString(" · ")
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class DailySummary(
    val dayKey: String,
    val deliveredOrdersCount: Int,
    val contractOrdersCount: Int = 0,
    val totalUnits: Int,
    val botellonUnits: Int,
    val paca24Units: Int,
    val bolsa6lUnits: Int,
    val hielo3kgUnits: Int,
    val botellonNuevoUnits: Int,
    val valvulaUnits: Int,
    val baseUnits: Int,
    val grossSales: Long,
    val productCost: Long,
    val motoRentalCost: Long = 0L,
    val contractDeliveryEarnings: Long = 0L,
    val operatingExpenses: Long,
) {
    val totalToCompany: Long get() = productCost + motoRentalCost - contractDeliveryEarnings
    val gainAfterCompany: Long get() = grossSales - productCost - motoRentalCost + contractDeliveryEarnings
    val netProfit: Long get() = grossSales - productCost - motoRentalCost + contractDeliveryEarnings - operatingExpenses
    val marginPercent: Int
        get() {
            val revenueBase = grossSales + contractDeliveryEarnings
            return if (revenueBase > 0L) ((netProfit * 100.0) / revenueBase).toInt() else 0
        }
}

fun todayDayKey(): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return sdf.format(Date())
}

fun shiftDayKey(dayKey: String, deltaDays: Int): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val date = runCatching { sdf.parse(dayKey) }.getOrNull() ?: Date()
    val cal = Calendar.getInstance().apply {
        time = date
        add(Calendar.DAY_OF_MONTH, deltaDays)
    }
    return sdf.format(cal.time)
}

fun formatDayLabel(dayKey: String): String {
    val today = todayDayKey()
    val yesterday = shiftDayKey(today, -1)
    return when (dayKey) {
        today -> "Hoy"
        yesterday -> "Ayer"
        else -> {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val formatter = SimpleDateFormat("EEE d MMM", Locale.forLanguageTag("es-CO"))
            val parsed = runCatching { parser.parse(dayKey) }.getOrNull()
            if (parsed != null) formatter.format(parsed).replaceFirstChar { it.uppercase() } else dayKey
        }
    }
}

fun formatCop(amount: Long): String {
    val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("es-CO"))
    val prefix = if (amount < 0L) "-$" else "$"
    return "$prefix${nf.format(kotlin.math.abs(amount))}"
}

fun formatTimeShort(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return "Ahora"
    val formatter = SimpleDateFormat("h:mm a", Locale.forLanguageTag("es-CO"))
    return formatter.format(date)
}
