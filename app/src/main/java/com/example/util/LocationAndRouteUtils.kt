package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.example.data.WaterOrder
import com.example.data.formatCop
import com.example.data.formatTimeShort

fun hasLocationPermission(context: Context): Boolean {
    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    return fine || coarse
}

@SuppressLint("MissingPermission")
fun fetchBestLastKnownLocation(context: Context): Pair<Double, Double>? {
    if (!hasLocationPermission(context)) return null
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val providers = buildList {
        if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) add(LocationManager.GPS_PROVIDER)
        if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) add(LocationManager.NETWORK_PROVIDER)
        add(LocationManager.PASSIVE_PROVIDER)
    }
    var best: Location? = null
    for (provider in providers) {
        val loc = runCatching { lm.getLastKnownLocation(provider) }.getOrNull() ?: continue
        if (best == null || loc.accuracy < best.accuracy) {
            best = loc
        }
    }
    return best?.let { it.latitude to it.longitude }
}

fun openTurnByTurnNavigation(context: Context, order: WaterOrder) {
    val query = if (order.hasGpsLocation) {
        "${order.customerLat},${order.customerLng}"
    } else {
        order.deliveryAddress
    }
    val navUri = Uri.parse("google.navigation:q=${Uri.encode(query)}")
    val navIntent = Intent(Intent.ACTION_VIEW, navUri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (runCatching { context.startActivity(navIntent) }.isSuccess) return

    openInMapChooser(context, order)
}

fun openInMapChooser(context: Context, order: WaterOrder) {
    val geoUri = if (order.hasGpsLocation) {
        val label = Uri.encode(order.customerName.ifBlank { "Cliente Agua Cristalina" })
        Uri.parse("geo:${order.customerLat},${order.customerLng}?q=${order.customerLat},${order.customerLng}($label)")
    } else {
        Uri.parse("geo:0,0?q=${Uri.encode(order.deliveryAddress)}")
    }
    val geoIntent = Intent(Intent.ACTION_VIEW, geoUri)
    val chooser = Intent.createChooser(geoIntent, "Abrir ruta con...").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (runCatching { context.startActivity(chooser) }.isSuccess) return

    val dest = if (order.hasGpsLocation) {
        "${order.customerLat},${order.customerLng}"
    } else {
        order.deliveryAddress
    }
    val webUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${Uri.encode(dest)}")
    val webIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (runCatching { context.startActivity(webIntent) }.isFailure) {
        Toast.makeText(context, "No hay una app de mapas disponible.", Toast.LENGTH_SHORT).show()
    }
}

fun dialCustomer(context: Context, phone: String) {
    val clean = phone.trim()
    if (clean.isBlank()) return
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(clean)}")).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (runCatching { context.startActivity(intent) }.isFailure) {
        Toast.makeText(context, "No se pudo abrir el marcador telefónico.", Toast.LENGTH_SHORT).show()
    }
}

fun openWhatsAppCustomer(context: Context, order: WaterOrder) {
    val digits = order.customerPhone.filter { it.isDigit() }
    if (digits.isBlank()) return
    val intlDigits = when {
        digits.length == 10 && digits.startsWith("3") -> "57$digits"
        else -> digits
    }
    val msg = "¡Hola ${order.customerName}! Soy tu domiciliario de Agua Cristalina. Voy en camino hacia ${order.deliveryAddress}."
    val uri = Uri.parse("https://wa.me/$intlDigits?text=${Uri.encode(msg)}")
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (runCatching { context.startActivity(intent) }.isFailure) {
        Toast.makeText(context, "No se pudo abrir WhatsApp.", Toast.LENGTH_SHORT).show()
    }
}

fun openWhatsAppDriver(context: Context, order: WaterOrder) {
    val digits = order.driverPhone.filter { it.isDigit() }
    if (digits.isBlank()) return
    val intlDigits = when {
        digits.length == 10 && digits.startsWith("3") -> "57$digits"
        else -> digits
    }
    val driverName = order.driverName.ifBlank { "domiciliario" }
    val msg = "¡Hola $driverName! Te escribo sobre mi pedido de Agua Cristalina hacia ${order.deliveryAddress}."
    val uri = Uri.parse("https://wa.me/$intlDigits?text=${Uri.encode(msg)}")
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (runCatching { context.startActivity(intent) }.isFailure) {
        Toast.makeText(context, "No se pudo abrir WhatsApp.", Toast.LENGTH_SHORT).show()
    }
}

fun copyAddressToClipboard(context: Context, address: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText("Dirección de entrega", address))
    Toast.makeText(context, "Dirección copiada", Toast.LENGTH_SHORT).show()
}

fun shareOrderReceipt(context: Context, order: WaterOrder) {
    val shortId = order.id.takeLast(6).uppercase().ifBlank { "RECIBO" }
    val receiptText = buildString {
        appendLine("AGUA CRISTALINA — Comprobante de entrega")
        appendLine("Recibo #: $shortId")
        appendLine("Fecha: ${order.dayKey} · ${formatTimeShort(order.deliveredAt ?: order.updatedAt)}")
        appendLine("--------------------------------")
        appendLine("Cliente: ${order.customerName}")
        if (order.deliveryAddress.isNotBlank()) {
            appendLine("Dirección: ${order.deliveryAddress}")
        }
        if (order.driverName.isNotBlank()) {
            val phoneSuffix = if (order.driverPhone.isNotBlank()) " (${order.driverPhone})" else ""
            appendLine("Domiciliario: ${order.driverName}$phoneSuffix")
        }
        appendLine("--------------------------------")
        appendLine("Detalle: ${order.itemsSummary()}")
        appendLine("Método de pago: Efectivo contra entrega")
        appendLine("TOTAL PAGADO: ${formatCop(order.totalAmount)}")
        appendLine("--------------------------------")
        append("¡Gracias por confiar en Agua Cristalina!")
    }
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Comprobante Agua Cristalina #$shortId")
        putExtra(Intent.EXTRA_TEXT, receiptText)
    }
    val chooser = Intent.createChooser(sendIntent, "Compartir comprobante").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (runCatching { context.startActivity(chooser) }.isFailure) {
        Toast.makeText(context, "No se pudo compartir el comprobante.", Toast.LENGTH_SHORT).show()
    }
}
