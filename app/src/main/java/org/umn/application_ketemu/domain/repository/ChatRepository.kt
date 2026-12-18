package org.umn.application_ketemu.domain.repository

import kotlinx.coroutines.flow.Flow
import org.umn.application_ketemu.domain.model.ChatMessage
import org.umn.application_ketemu.domain.model.ChatThread
import org.umn.application_ketemu.domain.model.TemplateReply

/**
 * Percakapan pada satu laporan (lihat `db/0019_messages.sql`).
 *
 * Modelnya bukan "chat ke petugas", melainkan **chat antar-pengguna dengan
 * petugas sebagai pengawas**:
 *  - laporan HILANG : pemilik laporan (mahasiswa) ↔ penemu barang
 *  - laporan TEMUAN : penemu (pemilik laporan) ↔ pemilik barang
 *  - STAFF/ADMIN    : boleh membaca semua utas dan boleh ikut menulis
 *
 * Satu laporan + satu lawan bicara = satu utas; server yang memastikan itu
 * lewat `unique (report_id, peer_id)`, jadi menekan tombol chat berkali-kali
 * tidak membuat utas ganda.
 */
interface ChatRepository {

    /** Semua utas yang melibatkan pengguna ini (atau semua utas bila petugas). */
    fun observeThreads(): Flow<List<ChatThread>>

    /** Pesan satu utas, terlama → terbaru. */
    fun observeMessages(conversationId: String): Flow<List<ChatMessage>>

    /**
     * Mulai atau ambil utas untuk sebuah laporan.
     *
     * @return id utas, atau null bila gagal (mis. laporan milik sendiri).
     */
    suspend fun startConversation(reportId: String): String?

    /**
     * Mulai (atau buka ulang) percakapan audit dengan pengguna mana pun,
     * tanpa terikat laporan. Hanya ADMIN; server menolak peran lain.
     */
    suspend fun startAuditConversation(userId: String): String?

    /** Kirim pesan; [isTemplate] menandai pemakaian balasan cepat petugas. */
    suspend fun send(conversationId: String, body: String, isTemplate: Boolean = false): Boolean

    /**
     * Kirim pesan gambar (sudah dikompres oleh [ImageCompressor]).
     *
     * @param bytes isi berkas siap unggah.
     * @param caption teks pendamping; boleh kosong.
     * @return true bila gambar berhasil diunggah dan pesannya tersimpan.
     */
    suspend fun sendImage(
        conversationId: String,
        bytes: ByteArray,
        width: Int,
        height: Int,
        caption: String = ""
    ): Boolean = false

    /** Segarkan dari server (dipakai saat Realtime tidak tersedia). */
    suspend fun refresh()

    /**
     * Tandai seluruh pesan masuk pada percakapan ini sudah dibaca oleh
     * pengguna aktif (server: `tandai_percakapan_dibaca`, db/0059) dan
     * kosongkan `unreadCount` utas di cache lokal.
     */
    suspend fun markRead(conversationId: String) = Unit

    /**
     * Kirim ulang pesan yang tertahan di antrean lokal.
     *
     * Dipanggil otomatis saat jaringan kembali (lihat AppContainer) dan saat
     * pengguna menekan tombol muat ulang. Implementasi tanpa antrean boleh
     * mengabaikan fungsi ini.
     */
    suspend fun flushPending() = Unit

    /**
     * Coba kirim satu pesan yang masih tertahan, dipanggil dari ikon
     * putar ulang di samping gelembung.
     *
     * @return true bila pesan berhasil dikirim.
     */
    suspend fun retry(messageId: String): Boolean = false

    /**
     * Hapus satu pesan milik sendiri (tekan lama pada gelembung).
     * Pesan yang masih di antrean lokal cukup dibuang dari antrean.
     *
     * @return true bila berhasil dihapus.
     */
    suspend fun deleteMessage(messageId: String): Boolean = false

    /** Kabari lawan bicara bahwa pengguna sedang mengetik. */
    suspend fun setTyping(conversationId: String) = Unit

    /** True bila lawan bicara mengetik dalam beberapa detik terakhir. */
    suspend fun isPeerTyping(conversationId: String): Boolean = false

    /** Balasan cepat yang boleh dipakai petugas. */
    fun templates(): List<TemplateReply>
}
