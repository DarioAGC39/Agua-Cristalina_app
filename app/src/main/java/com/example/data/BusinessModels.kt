package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Keep
@IgnoreExtraProperties
data class AuthorizedBoss(
    @DocumentId val id: String = "",
    val email: String = "",
    val displayName: String = "",
    val active: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ContractCompany(
    @DocumentId val id: String = "",
    val name: String = "",
    val address: String = "",
    val phone: String = "",
    val notes: String = "",
    val deliveryFee: Long = 2000L,
    val botellonContractPrice: Long = 5000L,
    val active: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class OfficeSale(
    @DocumentId val id: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val customerName: String = "Cliente en oficina",
    val notes: String = "",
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
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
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

enum class ReportPeriod(
    val label: String,
    val maxOrders: Long,
    val maxOfficeSales: Long,
) {
    TODAY("Hoy", 400L, 400L),
    WEEK("7 días", 1800L, 1000L),
    MONTH("30 días", 6500L, 2500L),
    PREV_MONTH("Mes ant.", 6500L, 2500L);

    fun dateRange(today: String = todayDayKey()): Pair<String, String> = when (this) {
        TODAY -> today to today
        WEEK -> shiftDayKey(today, -6) to today
        MONTH -> shiftDayKey(today, -29) to today
        PREV_MONTH -> previousMonthRange(today)
    }

    fun matchesDayKey(dayKey: String, today: String = todayDayKey()): Boolean {
        val (start, end) = dateRange(today)
        return dayKey in start..end
    }
}

private fun previousMonthRange(today: String): Pair<String, String> {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val date = runCatching { sdf.parse(today) }.getOrNull() ?: return shiftDayKey(today, -30) to today
    val cal = Calendar.getInstance().apply {
        time = date
        set(Calendar.DAY_OF_MONTH, 1)
        add(Calendar.MONTH, -1)
    }
    val start = sdf.format(cal.time)
    cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
    val end = sdf.format(cal.time)
    return start to end
}

data class BossReportData(
    val period: ReportPeriod,
    val startDayKey: String,
    val endDayKey: String,
    val orders: List<WaterOrder> = emptyList(),
    val officeSales: List<OfficeSale> = emptyList(),
    val ordersHitLimit: Boolean = false,
    val officeSalesHitLimit: Boolean = false,
)

data class DriverPerformanceRow(
    val driverKey: String,
    val driverName: String,
    val cashOrdersCount: Int,
    val contractOrdersCount: Int,
    val activeDaysCount: Int,
    val totalUnits: Int,
    val grossCashSales: Long,
    val contractOrderValue: Long,
    val productCostOwed: Long,
    val contractDeliveryEarnings: Long,
    val motoRentalTotal: Long,
    val driverProductProfit: Long,
    val driverNetWithContractsAndMoto: Long,
    val totalToCompany: Long,
    val productQuantities: Map<WaterProduct, Int>,
)

data class ProductConsolidatedRow(
    val product: WaterProduct,
    val officeQty: Int,
    val officeAmount: Long,
    val driverCashQty: Int,
    val driverCashAmount: Long,
    val contractQty: Int,
    val contractAmount: Long,
) {
    val driverTotalQty: Int get() = driverCashQty + contractQty
    val totalQty: Int get() = officeQty + driverCashQty + contractQty
    val totalAmount: Long get() = officeAmount + driverCashAmount + contractAmount
}

data class HourlyStat(
    val hour: Int,
    val label: String,
    val ordersCount: Int,
)

data class DailyRevenuePoint(
    val dayKey: String,
    val shortLabel: String,
    val totalRevenue: Long,
)

data class BossReportSnapshot(
    val period: ReportPeriod,
    val officeSales: List<OfficeSale>,
    val deliveredCashOrders: List<WaterOrder>,
    val deliveredContractOrders: List<WaterOrder>,
    val driverRows: List<DriverPerformanceRow>,
    val productRows: List<ProductConsolidatedRow>,
    val totalOfficeAmount: Long,
    val totalOfficeUnits: Int,
    val totalDriverCashAmount: Long,
    val totalDriverCashUnits: Int,
    val totalContractAmount: Long,
    val totalContractUnits: Int,
    val totalProductCostToCompany: Long,
    val totalMotoRentals: Long,
    val totalContractFeesToDrivers: Long,
    val totalDriverEarnings: Long,
    val grandTotalRevenue: Long,
    val grandTotalUnits: Int,
    val averageTicket: Long,
    val contractSharePercent: Int,
    val hourlyStats: List<HourlyStat>,
    val dailySeries: List<DailyRevenuePoint>,
    val peakHourLabel: String,
    val topProductName: String,
    val topDriverName: String,
)

fun buildBossReportSnapshot(
    period: ReportPeriod,
    allOfficeSales: List<OfficeSale>,
    allOrders: List<WaterOrder>,
    authorizedDrivers: List<AuthorizedDriver>,
    pricing: CompanyPricing,
): BossReportSnapshot {
    val today = todayDayKey()
    val officeSales = allOfficeSales.filter { period.matchesDayKey(it.dayKey, today) }
    val deliveredOrders = allOrders.filter {
        it.parsedStatus == OrderStatus.DELIVERED && period.matchesDayKey(it.dayKey, today)
    }
    val cashOrders = deliveredOrders.filter { !it.isContract }
    val contractOrders = deliveredOrders.filter { it.isContract }

    // Driver rental map by normalized name/email fallback (note: AuthorizedDriver is keyed by email while orders store driverId = uid)
    val rentalByName = authorizedDrivers.associate {
        it.displayName.trim().lowercase() to it.motoRentalCost
    }

    val ordersByDriver = deliveredOrders.groupBy {
        it.driverName.trim().ifBlank { "Domiciliario" }
    }
    val driverRows = ordersByDriver.entries.map { (name, orders) ->
        val cashList = orders.filter { !it.isContract }
        val contractList = orders.filter { it.isContract }
        val activeDays = orders.map { it.dayKey }.distinct().size.coerceAtLeast(1)
        val unitRental = rentalByName[name.lowercase()] ?: 0L
        val motoTotal = unitRental * activeDays

        val grossCash = cashList.sumOf { it.totalAmount }
        val contractValue = contractList.sumOf { it.totalAmount }
        val productCostOwed = cashList.sumOf { order ->
            if (order.estimatedCost > 0L) order.estimatedCost else pricing.calculateCost(order.toQuantities())
        }
        val contractFees = contractList.sumOf { it.contractDeliveryFee }
        val productProfit = grossCash - productCostOwed
        val netWithContractsAndMoto = productProfit + contractFees - motoTotal
        val toCompany = productCostOwed + motoTotal - contractFees

        val qtyMap = WaterProduct.entries.associateWith { product ->
            orders.sumOf { it.toQuantities().qtyOf(product) }
        }
        val totalUnits = qtyMap.values.sum()

        DriverPerformanceRow(
            driverKey = name.lowercase(),
            driverName = name,
            cashOrdersCount = cashList.size,
            contractOrdersCount = contractList.size,
            activeDaysCount = activeDays,
            totalUnits = totalUnits,
            grossCashSales = grossCash,
            contractOrderValue = contractValue,
            productCostOwed = productCostOwed,
            contractDeliveryEarnings = contractFees,
            motoRentalTotal = motoTotal,
            driverProductProfit = productProfit,
            driverNetWithContractsAndMoto = netWithContractsAndMoto,
            totalToCompany = toCompany,
            productQuantities = qtyMap,
        )
    }.sortedByDescending { it.grossCashSales + it.contractOrderValue }

    val productRows = WaterProduct.entries.map { product ->
        val officeQty = officeSales.sumOf { it.toQuantities().qtyOf(product) }
        val officeAmt = officeQty * pricing.officePriceOf(product)

        val driverCashQty = cashOrders.sumOf { it.toQuantities().qtyOf(product) }
        val driverCashAmt = driverCashQty * pricing.priceOf(product)

        val contractQty = contractOrders.sumOf { it.toQuantities().qtyOf(product) }
        val contractAmt = if (product == WaterProduct.BOTELLON) {
            // Contract orders commonly set custom botellon pricing; sum proportionally when available
            contractOrders.sumOf { order ->
                val q = order.botellonQty
                if (q > 0 && order.totalItems == q) order.totalAmount else q * pricing.officeBotellonPrice
            }
        } else {
            contractQty * pricing.officePriceOf(product)
        }

        ProductConsolidatedRow(
            product = product,
            officeQty = officeQty,
            officeAmount = officeAmt,
            driverCashQty = driverCashQty,
            driverCashAmount = driverCashAmt,
            contractQty = contractQty,
            contractAmount = contractAmt,
        )
    }.filter { it.totalQty > 0 || it.product in listOf(WaterProduct.BOTELLON, WaterProduct.PACA_24, WaterProduct.BOLSA_6L, WaterProduct.HIELO_3KG) }

    val totalOfficeAmt = officeSales.sumOf { it.totalAmount }
    val totalOfficeUnits = officeSales.sumOf { it.totalItems.toInt() }
    val totalCashAmt = cashOrders.sumOf { it.totalAmount }
    val totalCashUnits = cashOrders.sumOf { it.totalItems.toInt() }
    val totalContractAmt = contractOrders.sumOf { it.totalAmount }
    val totalContractUnits = contractOrders.sumOf { it.totalItems.toInt() }
    val totalProductCost = driverRows.sumOf { it.productCostOwed }
    val totalMotoRentals = driverRows.sumOf { it.motoRentalTotal }
    val totalContractFees = driverRows.sumOf { it.contractDeliveryEarnings }
    val totalDriverEarnings = driverRows.sumOf { it.driverNetWithContractsAndMoto }

    val grandRevenue = totalOfficeAmt + totalCashAmt + totalContractAmt
    val grandUnits = totalOfficeUnits + totalCashUnits + totalContractUnits
    val totalOps = officeSales.size + deliveredOrders.size
    val avgTicket = if (totalOps > 0) grandRevenue / totalOps else 0L
    val contractPct = if (deliveredOrders.isNotEmpty()) {
        (contractOrders.size * 100) / deliveredOrders.size
    } else {
        0
    }

    // Hourly demand slots (6:00 AM .. 9:00 PM)
    val hourBuckets = mutableMapOf<Int, Int>()
    val cal = Calendar.getInstance()
    officeSales.forEach { sale ->
        sale.createdAt?.toDate()?.let { date ->
            cal.time = date
            val h = cal.get(Calendar.HOUR_OF_DAY)
            hourBuckets[h] = (hourBuckets[h] ?: 0) + 1
        }
    }
    deliveredOrders.forEach { order ->
        order.createdAt?.toDate()?.let { date ->
            cal.time = date
            val h = cal.get(Calendar.HOUR_OF_DAY)
            hourBuckets[h] = (hourBuckets[h] ?: 0) + 1
        }
    }
    val hourlyStats = (6..21).map { hour ->
        HourlyStat(
            hour = hour,
            label = if (hour == 12) "12p" else if (hour > 12) "${hour - 12}p" else "${hour}a",
            ordersCount = hourBuckets[hour] ?: 0,
        )
    }
    val peakHour = hourlyStats.maxByOrNull { it.ordersCount }
    val peakHourLabel = if (peakHour != null && peakHour.ordersCount > 0) {
        "${peakHour.hour}:00 (${peakHour.ordersCount} mov.)"
    } else {
        "Sin datos"
    }

    val dailyMap = mutableMapOf<String, Long>()
    officeSales.forEach { dailyMap[it.dayKey] = (dailyMap[it.dayKey] ?: 0L) + it.totalAmount }
    deliveredOrders.forEach { dailyMap[it.dayKey] = (dailyMap[it.dayKey] ?: 0L) + it.totalAmount }
    val dailySeries = dailyMap.entries
        .sortedBy { it.key }
        .takeLast(14)
        .map { (dk, amt) ->
            DailyRevenuePoint(
                dayKey = dk,
                shortLabel = if (dk.length == 10) "${dk.substring(8, 10)}/${dk.substring(5, 7)}" else dk,
                totalRevenue = amt,
            )
        }

    val topProduct = productRows.maxByOrNull { it.totalQty }
    val topProductName = if (topProduct != null && topProduct.totalQty > 0) {
        "${topProduct.product.title} (${topProduct.totalQty})"
    } else {
        "Sin ventas"
    }
    val topDriver = driverRows.maxByOrNull { it.grossCashSales + it.contractDeliveryEarnings }
    val topDriverName = topDriver?.driverName ?: "Sin entregas"

    return BossReportSnapshot(
        period = period,
        officeSales = officeSales.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L },
        deliveredCashOrders = cashOrders.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L },
        deliveredContractOrders = contractOrders.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L },
        driverRows = driverRows,
        productRows = productRows,
        totalOfficeAmount = totalOfficeAmt,
        totalOfficeUnits = totalOfficeUnits,
        totalDriverCashAmount = totalCashAmt,
        totalDriverCashUnits = totalCashUnits,
        totalContractAmount = totalContractAmt,
        totalContractUnits = totalContractUnits,
        totalProductCostToCompany = totalProductCost,
        totalMotoRentals = totalMotoRentals,
        totalContractFeesToDrivers = totalContractFees,
        totalDriverEarnings = totalDriverEarnings,
        grandTotalRevenue = grandRevenue,
        grandTotalUnits = grandUnits,
        averageTicket = avgTicket,
        contractSharePercent = contractPct,
        hourlyStats = hourlyStats,
        dailySeries = dailySeries,
        peakHourLabel = peakHourLabel,
        topProductName = topProductName,
        topDriverName = topDriverName,
    )
}
