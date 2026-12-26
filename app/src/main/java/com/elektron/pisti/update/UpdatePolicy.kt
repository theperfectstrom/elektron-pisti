package com.elektron.pisti.update

import java.net.URI

/** Güncellemelerin yayınlandığı site; yalnızca buradan dosya indirilir. */
const val UPDATE_HOST = "elektron-oyunlar.vercel.app"
/** Bu uygulamanın sitedeki klasörü: version.json ve releases/ burada. */
const val UPDATE_APP_PATH = "pisti"

data class UpdateArtifact(val url: String, val sha256: String, val sizeBytes: Long, val certificateSha256: String)

data class UpdateRelease(
    val versionCode: Int,
    val versionName: String,
    val minVersionCode: Int,
    val notes: List<String>,
    val artifacts: List<UpdateArtifact>,
)

/** Kullanıcıya gösterilecek güncelleme; [required] ise "Daha sonra" yoktur. */
data class UpdateOffer(val release: UpdateRelease, val artifact: UpdateArtifact, val required: Boolean)

/**
 * Sunucudan gelen sürüm bilgisini sınırda doğrular. Saf mantık: birim testlerle denenir.
 * Bahçe Takip'teki güncelleme kurallarının aynısı: tek imza, eşleşen sertifika, yalnızca kendi site.
 */
object UpdatePolicy {
    const val MANIFEST_URL = "https://$UPDATE_HOST/$UPDATE_APP_PATH/version.json"
    const val MAX_APK_BYTES = 64L * 1024 * 1024
    const val MAX_MANIFEST_BYTES = 64 * 1024
    private const val MAX_NOTES = 30
    private const val MAX_NOTES_CHARS = 12_000
    private const val MAX_ARTIFACTS = 8
    private const val MAX_NAME = 64
    private val DIGEST = Regex("[a-fA-F0-9]{64}")
    private val RELEASE_PATH = Regex("/$UPDATE_APP_PATH/releases/[A-Za-z0-9][A-Za-z0-9._-]{0,160}\\.apk")

    /** Göreli dosya yolunu mutlak adrese çevirir; site dışı ya da tuhaf adres kabul edilmez. */
    fun artifactUrl(raw: String): String {
        val uri = URI(MANIFEST_URL).resolve(raw).normalize()
        require(uri.scheme == "https" && uri.host == UPDATE_HOST && uri.port in listOf(-1, 443)) { "Güncelleme adresi geçersiz" }
        require(uri.userInfo == null && uri.rawQuery == null && uri.rawFragment == null) { "Güncelleme adresi geçersiz" }
        require(RELEASE_PATH.matches(uri.rawPath)) { "Güncelleme dosya yolu geçersiz" }
        return uri.toASCIIString()
    }

    /**
     * Kurulu sürümden yeni ve aynı imzalı bir paket varsa teklif döner; yoksa null.
     * Uyumsuz paket (farklı imza) telefonu asla kilitlemez: teklif edilmez.
     */
    fun offer(enabled: Boolean, release: UpdateRelease, installedCode: Int, certificates: Set<String>): UpdateOffer? {
        require(release.versionCode > 0 && release.minVersionCode in 0..release.versionCode) { "Sürüm bilgisi geçersiz" }
        require(release.versionName.isNotBlank() && release.versionName.length <= MAX_NAME) { "Sürüm adı geçersiz" }
        require(release.notes.size <= MAX_NOTES && release.notes.sumOf { it.length } <= MAX_NOTES_CHARS) { "Notlar çok uzun" }
        require(release.artifacts.size in 1..MAX_ARTIFACTS) { "Dosya listesi geçersiz" }
        release.artifacts.forEach {
            artifactUrl(it.url)
            require(DIGEST.matches(it.sha256) && DIGEST.matches(it.certificateSha256)) { "Özet geçersiz" }
            require(it.sizeBytes in 1..MAX_APK_BYTES) { "Dosya boyutu geçersiz" }
        }
        if (!enabled || release.versionCode <= installedCode || certificates.size != 1) return null
        val certificate = certificates.single()
        val matches = release.artifacts.filter { it.certificateSha256.equals(certificate, ignoreCase = true) }
        if (matches.size != 1) return null
        val artifact = matches.single()
        return UpdateOffer(release, artifact.copy(url = artifactUrl(artifact.url)), installedCode < release.minVersionCode)
    }

    /** İndirilen APK kurulu uygulamanın aynısı mı: paket, sürüm ve imza eşleşmeli. */
    fun archiveAllowed(
        packageName: String,
        expectedPackage: String,
        archiveCode: Long,
        offerCode: Int,
        installedCode: Int,
        archiveSignatures: Set<String>,
        installedSignatures: Set<String>,
        manifestCertificate: String,
    ): Boolean =
        packageName == expectedPackage &&
            archiveCode == offerCode.toLong() &&
            archiveCode > installedCode &&
            archiveSignatures.size == 1 &&
            archiveSignatures == installedSignatures &&
            archiveSignatures.single().equals(manifestCertificate, ignoreCase = true)
}
