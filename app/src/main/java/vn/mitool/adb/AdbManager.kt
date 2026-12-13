package vn.mitool.adb

import android.content.Context
import android.os.Build
import android.sun.security.x509.AlgorithmId
import android.sun.security.x509.CertificateAlgorithmId
import android.sun.security.x509.CertificateExtensions
import android.sun.security.x509.CertificateIssuerName
import android.sun.security.x509.CertificateSerialNumber
import android.sun.security.x509.CertificateSubjectName
import android.sun.security.x509.CertificateValidity
import android.sun.security.x509.CertificateVersion
import android.sun.security.x509.CertificateX509Key
import android.sun.security.x509.KeyIdentifier
import android.sun.security.x509.PrivateKeyUsageExtension
import android.sun.security.x509.SubjectKeyIdentifierExtension
import android.sun.security.x509.X500Name
import android.sun.security.x509.X509CertImpl
import android.sun.security.x509.X509CertInfo
import io.github.muntashirakon.adb.AbsAdbConnectionManager
import java.io.File
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.cert.Certificate
import java.security.cert.CertificateFactory
import java.security.spec.PKCS8EncodedKeySpec
import java.util.Date
import java.util.Random

/**
 * Quản lý kết nối ADB tới chính điện thoại.
 * Tạo 1 cặp khóa + chứng chỉ (lưu lại để chỉ cần ghép nối 1 lần).
 */
class AdbManager private constructor(context: Context) : AbsAdbConnectionManager() {
    private val mKey: PrivateKey
    private val mCert: Certificate

    init {
        setApi(Build.VERSION.SDK_INT)
        val keyFile = File(context.filesDir, "adb_key")
        val certFile = File(context.filesDir, "adb_cert")
        if (keyFile.exists() && certFile.exists()) {
            mKey = KeyFactory.getInstance("RSA").generatePrivate(PKCS8EncodedKeySpec(keyFile.readBytes()))
            mCert = certFile.inputStream().use { CertificateFactory.getInstance("X.509").generateCertificate(it) }
        } else {
            val gen = KeyPairGenerator.getInstance("RSA")
            gen.initialize(2048, SecureRandom())
            val pair = gen.generateKeyPair()
            mKey = pair.private
            mCert = makeCert(pair)
            keyFile.writeBytes(mKey.encoded)
            certFile.writeBytes(mCert.encoded)
        }
    }

    override fun getPrivateKey(): PrivateKey = mKey
    override fun getCertificate(): Certificate = mCert
    override fun getDeviceName(): String = "MiToolVN"

    companion object {
        @Volatile private var inst: AdbManager? = null

        fun get(ctx: Context): AdbManager =
            inst ?: synchronized(this) {
                inst ?: AdbManager(ctx.applicationContext).also { inst = it }
            }

        private fun makeCert(pair: KeyPair): Certificate {
            val alg = "SHA512withRSA"
            val name = X500Name("CN=Mi Tool VN")
            val notBefore = Date()
            val notAfter = Date(System.currentTimeMillis() + 3650L * 24 * 3600 * 1000)
            val ext = CertificateExtensions()
            ext.set("SubjectKeyIdentifier", SubjectKeyIdentifierExtension(KeyIdentifier(pair.public).identifier))
            ext.set("PrivateKeyUsage", PrivateKeyUsageExtension(notBefore, notAfter))
            val info = X509CertInfo()
            info.set("version", CertificateVersion(2))
            info.set("serialNumber", CertificateSerialNumber(Random().nextInt() and Int.MAX_VALUE))
            info.set("algorithmID", CertificateAlgorithmId(AlgorithmId.get(alg)))
            info.set("subject", CertificateSubjectName(name))
            info.set("key", CertificateX509Key(pair.public))
            info.set("validity", CertificateValidity(notBefore, notAfter))
            info.set("issuer", CertificateIssuerName(name))
            info.set("extensions", ext)
            val cert = X509CertImpl(info)
            cert.sign(pair.private, alg)
            return cert
        }
    }
}
