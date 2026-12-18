package org.umn.application_ketemu.core.notification

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import org.umn.application_ketemu.MainActivity
import org.umn.application_ketemu.R

/**
 * [ChatNotifier] di panel notifikasi Android, bergaya WhatsApp:
 *  - kanal khusus "Pesan KETEMU" (IMPORTANCE_HIGH) sehingga muncul sebagai
 *    heads-up pop-up dan bisa dimatikan terpisah dari kanal "Kabar Ketemu";
 *  - satu kartu per PERCAKAPAN: tag = `chat-<conversationId>`, sehingga pesan
 *    beruntun dari pengirim yang sama memperbarui kartu yang sama dan
 *    hitungannya naik (1 → 2 → 3). Judul kartu: "Pesan baru dari X" atau
 *    "3 pesan baru dari X";
 *  - ketukan kartu membuka [MainActivity] dengan extra
 *    [EXTRA_OPEN_CONVERSATION] → langsung menuju layar chat percakapan itu;
 *  - menghormati dua sakelar: "Notifikasi luar aplikasi" (master) dan
 *    "Notifikasi pesan KETEMU" (khusus chat). Bila salah satu mati, kartu
 *    tidak dikirim dan kartu chat yang sudah tampil dibersihkan.
 *
 * Status kartu (jumlah pesan + beberapa pesan terakhir) disimpan di
 * SharedPreferences agar tetap konsisten bila proses aplikasi sempat dibuat
 * ulang saat notifikasi masih terpasang.
 */
class AndroidChatNotifier(
    context: Context,
    private val settings: SystemNotificationSettings,
    private val tapRequests: NotificationTapRequests
) : ChatNotifier {

    private val appContext: Context = context.applicationContext
    private val manager: NotificationManagerCompat = NotificationManagerCompat.from(appContext)
    private val preferences = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val lock = Any()

    private data class Item(val id: String, val body: String, val sentAt: Long)
    private data class State(
        val partnerName: String,
        val reportTitle: String,
        val count: Int,
        val items: List<Item>
    )

    private val states = mutableMapOf<String, State>()

    init {
        synchronized(lock) { muat() }
        // Saat sakelar chat (atau master) dimatikan, kartu chat yang sudah
        // tampil langsung dibersihkan; badge & daftar chat di dalam aplikasi
        // tidak terpengaruh.
        scope.launch {
            settings.chatEnabled.onEach { aktif -> if (!aktif) cancelAllChat() }
                .launchIn(this)
        }
        scope.launch {
            settings.enabled.onEach { aktif -> if (!aktif) cancelAllChat() }
                .launchIn(this)
        }
    }

    override fun notifyIncoming(
        conversationId: String,
        partnerName: String,
        reportTitle: String,
        messageId: String,
        body: String,
        sentAt: Long
    ) {
        val state = synchronized(lock) {
            val lama = states[conversationId]
            if (lama?.items?.any { it.id == messageId } == true) return
            val item = Item(messageId, body, sentAt)
            val baru = State(
                partnerName = partnerName.ifBlank { "Pengguna" },
                reportTitle = reportTitle.ifBlank { "Percakapan" },
                count = (lama?.count ?: 0) + 1,
                items = ((lama?.items ?: emptyList()) + item).takeLast(5)
            )
            states[conversationId] = baru
            simpan()
            baru
        }

        if (!settings.enabled.value || !settings.chatEnabled.value) return
        if (!canPostNotifications()) return

        KetemuNotificationChannels.ensure(appContext)

        val contentIntent = PendingIntent.getActivity(
            appContext,
            REQUEST_OPEN_CHAT_BASE + (conversationId.hashCode() and 0x0fffffff),
            Intent(appContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_OPEN_CONVERSATION, conversationId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val judul = ChatNotificationWording.judul(state.count, state.partnerName)
        val terakhir = state.items.lastOrNull()?.body.orEmpty().ifBlank { "[gambar]" }
        val besar = ChatNotificationWording.isiBesar(
            state.items.map { it.body },
            state.count
        )

        val notifikasi = NotificationCompat.Builder(appContext, KetemuNotificationChannels.CHAT)
            .setSmallIcon(R.drawable.ic_notification_bell)
            .setContentTitle(judul)
            .setContentText(terakhir)
            .setSubText("Tentang ${state.reportTitle}")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(besar)
                    .setSummaryText("Tentang ${state.reportTitle}")
            )
            .setNumber(state.count)
            .setWhen(sentAt)
            .setShowWhen(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setContentIntent(contentIntent)
            .build()

        @Suppress("MissingPermission")
        manager.notify(tagUntuk(conversationId), CHAT_NOTIFICATION_ID, notifikasi)
    }

    override fun clearConversation(conversationId: String) {
        val ids = synchronized(lock) {
            states.remove(conversationId)
            simpan()
            listOf(conversationId)
        }
        ids.forEach { id ->
            runCatching { manager.cancel(tagUntuk(id), CHAT_NOTIFICATION_ID) }
        }
    }

    override fun cancelAllChat() {
        val ids = synchronized(lock) {
            val keys = states.keys.toList()
            states.clear()
            simpan()
            keys
        }
        ids.forEach { id ->
            runCatching { manager.cancel(tagUntuk(id), CHAT_NOTIFICATION_ID) }
        }
    }

    // ------------------------------------------------------------- penyimpanan

    private fun muat() {
        val raw = preferences.getString(KEY_STATES, null) ?: return
        runCatching {
            val root = JSONObject(raw)
            val keys = root.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val obj = root.getJSONObject(id)
                val arr = obj.optJSONArray("items") ?: JSONArray()
                val items = buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        add(
                            Item(
                                id = o.optString("id"),
                                body = o.optString("body"),
                                sentAt = o.optLong("sentAt")
                            )
                        )
                    }
                }
                states[id] = State(
                    partnerName = obj.optString("partnerName", "Pengguna"),
                    reportTitle = obj.optString("reportTitle", "Percakapan"),
                    count = obj.optInt("count", items.size),
                    items = items
                )
            }
        }
    }

    private fun simpan() {
        runCatching {
            val root = JSONObject()
            states.forEach { (id, state) ->
                val obj = JSONObject()
                obj.put("partnerName", state.partnerName)
                obj.put("reportTitle", state.reportTitle)
                obj.put("count", state.count)
                val arr = JSONArray()
                state.items.forEach { item ->
                    arr.put(
                        JSONObject()
                            .put("id", item.id)
                            .put("body", item.body)
                            .put("sentAt", item.sentAt)
                    )
                }
                obj.put("items", arr)
                root.put(id, obj)
            }
            preferences.edit { putString(KEY_STATES, root.toString()) }
        }
    }

    private fun tagUntuk(conversationId: String): String = "chat-$conversationId"

    private fun canPostNotifications(): Boolean = SystemNotificationAccess.canPost(appContext)

    companion object {
        /** Extra intent: ketukan kartu chat membuka layar percakapan ini. */
        const val EXTRA_OPEN_CONVERSATION: String =
            "org.umn.application_ketemu.extra.OPEN_CONVERSATION"

        private const val PREFS_NAME = "ketemu_chat_notifications"
        private const val KEY_STATES = "states"
        private const val CHAT_NOTIFICATION_ID = 2001
        private const val REQUEST_OPEN_CHAT_BASE = 3000
    }
}
