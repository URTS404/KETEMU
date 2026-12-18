package org.umn.application_ketemu.core.notification

import kotlinx.coroutines.flow.StateFlow

/**
 * Sakelar "notifikasi luar aplikasi" milik pengguna (tersimpan di perangkat).
 *
 * Dipisahkan sebagai interface dengan dua alasan:
 *  - Dekorator notifikasi ([org.umn.application_ketemu.data.repository.SystemNotifyingNotificationRepository])
 *    bisa diuji tanpa Android — unit test memakai implementasi palsu.
 *  - Penyimpanannya bisa diganti (mis. DataStore) tanpa menyentuh UI/dekorator.
 *
 * Nilai bawaan implementasi produksi adalah `true`: begitu aplikasi dipasang,
 * notifikasi luar aktif selama pengguna memberi izin POST_NOTIFICATIONS.
 */
interface SystemNotificationSettings {

    /** `true` = kartu panel sistem boleh muncul untuk kabar baru. */
    val enabled: StateFlow<Boolean>

    /** Menyimpan pilihan pengguna dari halaman Akun > Pengaturan. */
    fun setEnabled(enabled: Boolean)

    /**
     * Sakelar KHUSUS chat, terpisah dari [enabled].
     *
     * `true` = notifikasi chat baru boleh muncul di panel sistem (bila master
     * [enabled] juga menyala). `false` = chat diminati/mute; badge dan daftar
     * chat di dalam aplikasi tetap berjalan.
     */
    val chatEnabled: StateFlow<Boolean>

    /** Mengubah sakelar notifikasi pesan chat. */
    fun setChatEnabled(enabled: Boolean)
}
