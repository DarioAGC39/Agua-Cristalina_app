package com.example.util

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.WaterOrder
import java.util.Calendar
import kotlin.random.Random

object AguaNotificationHelper {
    const val CHANNEL_ORDERS_ID = "agua_orders_channel"
    const val CHANNEL_REMINDERS_ID = "agua_reminders_channel"

    private const val REMINDER_REQUEST_CODE = 4201
    private const val ORDER_NOTIF_BASE = 7000
    private const val REMINDER_NOTIF_ID = 4202
    private const val PREFS_NAME = "agua_reminder_prefs"
    private const val KEY_LAST_INDEX = "last_reminder_idx"

    val friendlyReminders: List<Pair<String, String>> = listOf(
        "¡Hoy es un bonito día!" to "Hoy es un bonito día para hacer un pedido a Agua Cristalina. ¡Te deseamos mucha frescura!",
        "¡Hora de hidratarte!" to "Un vaso de agua pura cambia tu día. Pide tu botellón antes de quedarte sin agua.",
        "¿Ya revisaste tu botellón?" to "Si está bajito, nosotros te lo llevamos fresquito y sellado hasta tu puerta.",
        "¡Pureza y frescura en cada gota!" to "Que tengas un día maravilloso. Cuando necesites agua o hielo, aquí estamos para ti.",
        "¡Tu cuerpo te lo agradece!" to "Beber agua te llena de energía. ¿Pedimos una recarga de 20 L o una paca x24?",
        "¡Buenos deseos de Agua Cristalina!" to "Te deseamos salud, alegría y abundancia hoy. Recuerda mantenerte bien hidratado.",
        "¡Que no falte el agua en casa!" to "Un toque en la app y tu domiciliario de confianza sale en camino con tu pedido.",
        "¡Un día perfecto para recargar!" to "Botellones, pacas, bolsas de 6 L e hielo 3 kg listos para ti. ¡Feliz jornada!",
        "¡Pequeño recordatorio con cariño!" to "Hidratarse bien es quererse bien. ¡Haz tu pedido y te deseamos un día excelente!",
        "¡Agua fresca para compartir!" to "¿Visitas o reunión hoy? Una paca x24 y una bolsa de hielo 3 kg te salvan el momento.",
        "¡Sonríe, hoy va a ser un gran día!" to "Nosotros nos encargamos del agua pura para que tú disfrutes con tranquilidad.",
        "¡Energía pura para tu familia!" to "En Agua Cristalina cuidamos cada gota con amor. ¿Necesitas un domicilio hoy?",
        "¡Falta poquito para hidratarte!" to "Pide en segundos y paga cómodamente en efectivo al recibir en tu puerta.",
        "¡Que tengas una semana bendecida!" to "Nada mejor que empezar con agua cristalina y fresquita en casa o en el trabajo.",
        "¡Pausa para un sorbito de agua!" to "Tu salud es lo primero. Haz tu pedido cuando quieras, siempre te atendemos con gusto.",
        "¡Te extrañamos por aquí!" to "Hoy es un excelente día para consentir a tu familia con agua pura Agua Cristalina.",
        "¡Ánimo y buena vibra!" to "Cada gota cuenta. Que disfrutes de un día lleno de bienestar y frescura.",
        "¡Listos para llevar tu pedido!" to "Nuestros domiciliarios están activos y felices de llevarte agua hasta tu hogar.",
    )

    private val clientGoodWishes: List<String> = listOf(
        "¡Te deseamos un hermoso día lleno de salud y frescura!",
        "Que hoy te acompañe la mejor energía. ¡Gracias por elegir Agua Cristalina!",
        "Un abrazo de parte de todo el equipo. ¡Que nada falte en tu hogar hoy!",
        "¡Pureza y frescura en cada gota! Que disfrutes una jornada maravillosa.",
        "Hidratarte es cuidarte. ¡Te deseamos éxitos y bienestar en todo lo que hagas!",
    )

    private val driverGoodWishes: List<String> = listOf(
        "¡Muchos éxitos en tu ruta de hoy! Conduce con calma y cuidado.",
        "¡Gracias por tu esfuerzo! Cada entrega lleva frescura y alegría a un hogar.",
        "¡Excelente jornada, campeón! Que tus ventas y ganancias crezcan hoy.",
        "Hidratación y buena vibra en el camino. ¡Te deseamos un día bendecido y seguro!",
        "Tu amabilidad hace la diferencia. ¡Vamos con toda en las entregas de hoy!",
    )

    fun clientGoodWishOfMoment(): String {
        val idx = ((System.currentTimeMillis() / (1000L * 60L * 30L)) % clientGoodWishes.size).toInt()
        return clientGoodWishes[idx.coerceIn(clientGoodWishes.indices)]
    }

    fun driverGoodWishOfMoment(): String {
        val idx = ((System.currentTimeMillis() / (1000L * 60L * 30L)) % driverGoodWishes.size).toInt()
        return driverGoodWishes[idx.coerceIn(driverGoodWishes.indices)]
    }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val ordersChannel = NotificationChannel(
            CHANNEL_ORDERS_ID,
            "Estado de pedidos",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Avisos cuando un domiciliario acepta tu pedido y va en camino."
        }
        val remindersChannel = NotificationChannel(
            CHANNEL_REMINDERS_ID,
            "Recordatorios y buenos deseos",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Mensajes amigables para hidratarte y pedir en Agua Cristalina."
        }
        nm.createNotificationChannel(ordersChannel)
        nm.createNotificationChannel(remindersChannel)
    }

    fun canPostNotifications(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun notifyOrderAccepted(context: Context, order: WaterOrder) {
        ensureChannels(context)
        if (!canPostNotifications(context)) return

        val driverLabel = order.driverName.ifBlank { "Tu domiciliario de confianza" }
        val phonePart = if (order.driverPhone.isNotBlank()) " · Cel/WhatsApp: ${order.driverPhone}" else ""
        val body = "$driverLabel aceptó tu pedido y ya va en camino$phonePart. ¡Te deseamos un excelente día!"

        val contentIntent = PendingIntent.getActivity(
            context,
            ORDER_NOTIF_BASE + order.id.hashCode().and(0x3FF),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ORDERS_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("¡Tu pedido va en camino!")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context)
                .notify(ORDER_NOTIF_BASE + order.id.hashCode().and(0x3FF), notification)
        }
    }

    fun showFriendlyReminderNotification(context: Context) {
        ensureChannels(context)
        if (!canPostNotifications(context)) return

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastIdx = prefs.getInt(KEY_LAST_INDEX, -1)
        var nextIdx = Random.nextInt(friendlyReminders.size)
        if (friendlyReminders.size > 1 && nextIdx == lastIdx) {
            nextIdx = (nextIdx + 1) % friendlyReminders.size
        }
        prefs.edit().putInt(KEY_LAST_INDEX, nextIdx).apply()

        val (title, body) = friendlyReminders[nextIdx]

        val contentIntent = PendingIntent.getActivity(
            context,
            REMINDER_NOTIF_ID,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(REMINDER_NOTIF_ID, notification)
        }
    }

    fun scheduleDailyFriendlyReminders(context: Context) {
        ensureChannels(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, AguaReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REMINDER_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        // Start around 10:00 AM (tomorrow if already past) and repeat inexactly twice a day
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis() + 60_000L) {
                add(Calendar.HOUR_OF_DAY, 12)
            }
        }

        runCatching {
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                AlarmManager.INTERVAL_HALF_DAY,
                pendingIntent,
            )
        }
    }
}

class AguaReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        AguaNotificationHelper.showFriendlyReminderNotification(context.applicationContext)
    }
}
