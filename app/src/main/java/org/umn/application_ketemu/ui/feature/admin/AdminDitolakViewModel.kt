package org.umn.application_ketemu.ui.feature.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.umn.application_ketemu.data.session.SessionStore
import org.umn.application_ketemu.domain.model.Claim
import org.umn.application_ketemu.domain.model.ClaimStatus
import org.umn.application_ketemu.domain.model.ResolusiKetemu
import org.umn.application_ketemu.domain.model.StatusResolusi
import org.umn.application_ketemu.domain.model.sisaKesempatanKlaim
import org.umn.application_ketemu.domain.model.urutanPenolakanKlaim
import org.umn.application_ketemu.domain.repository.ClaimRepository
import org.umn.application_ketemu.domain.repository.ResolusiRepository

/**
 * Satu klaim yang ditolak petugas, lengkap dengan hitungan penolakan untuk
 * pengklaim pada laporan itu (batas pengajuan ulang 3 kali, db/0065).
 */
data class KlaimDitolak(
    val klaim: Claim,
    val penolakanKe: Int,
    val sisaKesempatan: Int
)

/**
 * Tab "Ditolak" di Panel Petugas: menampung dua hal yang sebelumnya hilang
 * begitu diputus — klaim yang DITOLAK dan pengajuan "barang sudah ketemu"
 * (resolusi) yang DITOLAK. Hanya baca; keputusan sudah final di database.
 */
class AdminDitolakViewModel(
    private val claimRepository: ClaimRepository,
    private val resolusiRepository: ResolusiRepository,
    private val session: SessionStore
) : ViewModel() {

    val isAllowed: StateFlow<Boolean> = session.currentUser
        .map { it.role.canModerate }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    /** Klaim DITOLAK, terbaru di atas. */
    val klaimDitolak: StateFlow<List<KlaimDitolak>> = claimRepository.observeClaims()
        .map { semua ->
            semua.filter { it.status == ClaimStatus.DITOLAK }
                .sortedByDescending { it.decidedAt ?: it.createdAt }
                .map { klaim ->
                    KlaimDitolak(
                        klaim = klaim,
                        penolakanKe = urutanPenolakanKlaim(semua, klaim),
                        sisaKesempatan = sisaKesempatanKlaim(
                            semua,
                            klaim.reportId,
                            klaim.claimantId
                        )
                    )
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Pengajuan "barang sudah ketemu" yang DITOLAK, terbaru di atas. */
    val resolusiDitolak: StateFlow<List<ResolusiKetemu>> = resolusiRepository.observePending()
        .map { semua ->
            semua.filter { it.status == StatusResolusi.DITOLAK }
                .sortedByDescending { it.decidedAt ?: it.createdAt }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}
