package org.umn.application_ketemu.core.notification

/**
 * Pengirim notifikasi chat ke panel sistem Android (di luar aplikasi).
 *
 * Dipisahkan sebagai interface agar [org.umn.application_ketemu.data.remote.SupabaseChatRepository]
 * tidak bergantung pada `NotificationManager` dan unit test bisa memakai
 * implementasi palsu.
 */
interface ChatNotifier {

    /**
     * Tampilkan / perbarui notifikasi untuk pesan masuk di sebuah percakapan.
     *
     * Notifikasi memakai tag percakapan yang sama, sehingga pesan berikutnya
     * dari pengirim yang sama MENGGANTIKAN kartu yang sama dengan hitungan
     * bertambah (1 → 2 → 3), bukan menumpuk kartu baru.
     */
    fun notifyIncoming(
        conversationId: String,
        partnerName: String,
        reportTitle: String,
        messageId: String,
        body: String,
        sentAt: Long
    )

    /** Hapus kartu notifikasi percakapan ini (dipanggil saat chat dibuka/dibaca). */
    fun clearConversation(conversationId: String)

    /** Hapus semua kartu notifikasi chat (mis. saat sakelar chat dimatikan). */
    fun cancelAllChat()
}

/**
 * Perumusan teks notifikasi chat — dipisahkan agar mudah diuji.
 *
 * Contoh:
 *  - 1 pesan  : "Pesan baru dari Mahasiswa 2"
 *  - 3 pesan  : "3 pesan baru dari Mahasiswa 2"
 */
object ChatNotificationWording {

    fun judul(jumlah: Int, namaPengirim: String): String {
        val nama = namaPengirim.ifBlank { "Pengguna" }
        return if (jumlah <= 1) {
            "Pesan baru dari $nama"
        } else {
            "$jumlah pesan baru dari $nama"
        }
    }

    /**
     * Isi ringkas untuk teks besar notifikasi: daftar pesan terakhir (maks 5)
     * satu per baris, plus keterangan bila ada pesan yang lebih lama lagi.
     */
    fun isiBesar(pesanTerakhir: List<String>, jumlah: Int): String {
        val baris = pesanTerakhir.map { it.ifBlank { "[gambar]" } }
        val sisa = (jumlah - baris.size).coerceAtLeast(0)
        val awalan = if (sisa > 0) "…dan $sisa pesan sebelumnya\n" else ""
        return awalan + baris.joinToString("\n")
    }
}
