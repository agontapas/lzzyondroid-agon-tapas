package com.clarity.wellbeing.system

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.clarity.wellbeing.MainActivity
import com.clarity.wellbeing.R
import com.clarity.wellbeing.data.local.LocaleHelper
import com.clarity.wellbeing.data.local.PrefsManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.nio.ByteBuffer

/**
 * Strictly on-demand local DNS-filter VpnService for 18+ Shield.
 * Never started or prepared on app startup, onboarding, Focus Mode, or Home Launcher.
 */
class AdultShieldVpnService : VpnService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var tunnelJob: Job? = null
    private var tunInterface: ParcelFileDescriptor? = null

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrapContext(newBase))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopVpnAndSelf()
            return START_NOT_STICKY
        }

        // Only run if user explicitly enabled 18+ Shield and VPN permission is already granted.
        val prefs = PrefsManager(this)
        if (!prefs.blockAdultContentDeviceWide || prepare(this) != null) {
            stopVpnAndSelf()
            return START_NOT_STICKY
        }

        ensureNotificationChannel()
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        establishLocalFilterTunnel()
        return START_NOT_STICKY
    }

    private fun establishLocalFilterTunnel() {
        if (tunInterface != null) {
            isVpnRunning = true
            return
        }

        val builder = Builder()
            .setSession(getString(R.string.adult_blocker_title))
            .setMtu(1500)
            .addAddress("10.88.0.1", 32)
            .addDnsServer(FAMILY_DNS_PRIMARY)
            .addDnsServer(FAMILY_DNS_SECONDARY)
            .addRoute(FAMILY_DNS_PRIMARY, 32)
            .addRoute(FAMILY_DNS_SECONDARY, 32)

        runCatching { builder.addDisallowedApplication(packageName) }

        val pfd = runCatching { builder.establish() }.getOrNull()
        if (pfd == null) {
            stopVpnAndSelf()
            return
        }

        tunInterface = pfd
        isVpnRunning = true

        tunnelJob?.cancel()
        tunnelJob = scope.launch {
            runLocalDnsFilterLoop(pfd)
        }
    }

    private fun runLocalDnsFilterLoop(pfd: ParcelFileDescriptor) {
        val input = FileInputStream(pfd.fileDescriptor)
        val output = FileOutputStream(pfd.fileDescriptor)
        val packetBuffer = ByteArray(32767)
        val upstreamAddress = runCatching { InetAddress.getByName(FAMILY_DNS_PRIMARY) }.getOrNull()

        while (scope.isActive && isVpnRunning) {
            val length = runCatching { input.read(packetBuffer) }.getOrElse { -1 }
            if (length < 0) break
            if (length < 28) continue

            val version = (packetBuffer[0].toInt() ushr 4) and 0x0F
            val protocol = packetBuffer[9].toInt() and 0xFF
            if (version != 4 || protocol != 17) continue // Inspect IPv4 UDP packets

            val ipHeaderLen = (packetBuffer[0].toInt() and 0x0F) * 4
            if (length < ipHeaderLen + 8) continue

            val destPort = ((packetBuffer[ipHeaderLen + 2].toInt() and 0xFF) shl 8) or
                (packetBuffer[ipHeaderLen + 3].toInt() and 0xFF)
            if (destPort != 53) continue // DNS queries only

            val udpPayloadOffset = ipHeaderLen + 8
            val udpPayloadLen = length - udpPayloadOffset
            if (udpPayloadLen < 12) continue

            val dnsPayload = packetBuffer.copyOfRange(udpPayloadOffset, length)
            val domainName = extractDnsQueryDomain(dnsPayload)

            val responseDnsPayload = if (domainName != null && SafeSearchBlocker.isAdultContent(domainName)) {
                buildBlockedNxDomainResponse(dnsPayload)
            } else if (upstreamAddress != null) {
                forwardDnsQuery(dnsPayload, upstreamAddress)
            } else {
                null
            }

            if (responseDnsPayload != null) {
                val replyPacket = buildIpv4UdpReplyPacket(
                    requestPacket = packetBuffer,
                    ipHeaderLen = ipHeaderLen,
                    dnsResponse = responseDnsPayload
                )
                runCatching {
                    synchronized(output) {
                        output.write(replyPacket)
                    }
                }
            }
        }
    }

    private fun forwardDnsQuery(query: ByteArray, upstream: InetAddress): ByteArray? {
        return runCatching {
            DatagramSocket().use { socket ->
                protect(socket)
                socket.soTimeout = 2500
                socket.send(DatagramPacket(query, query.size, upstream, 53))
                val respBuf = ByteArray(4096)
                val respPacket = DatagramPacket(respBuf, respBuf.size)
                socket.receive(respPacket)
                respBuf.copyOf(respPacket.length)
            }
        }.getOrNull()
    }

    private fun extractDnsQueryDomain(dns: ByteArray): String? {
        if (dns.size < 13) return null
        val labels = mutableListOf<String>()
        var idx = 12
        while (idx < dns.size) {
            val len = dns[idx].toInt() and 0xFF
            if (len == 0) break
            if ((len and 0xC0) != 0 || idx + 1 + len > dns.size) return null
            labels.add(String(dns, idx + 1, len, Charsets.UTF_8))
            idx += 1 + len
        }
        return if (labels.isEmpty()) null else labels.joinToString(".")
    }

    private fun buildBlockedNxDomainResponse(query: ByteArray): ByteArray {
        val resp = query.copyOf()
        if (resp.size >= 4) {
            resp[2] = ((resp[2].toInt() and 0x01) or 0x81).toByte() // QR=1, RD copied
            resp[3] = 0x83.toByte() // RA=1, RCODE=3 (NXDOMAIN)
        }
        return resp
    }

    private fun buildIpv4UdpReplyPacket(
        requestPacket: ByteArray,
        ipHeaderLen: Int,
        dnsResponse: ByteArray
    ): ByteArray {
        val totalLen = 20 + 8 + dnsResponse.size
        val out = ByteArray(totalLen)
        val bb = ByteBuffer.wrap(out)

        // IPv4 Header (20 bytes) swapping src/dst IP
        out[0] = 0x45.toByte()
        out[1] = 0x00
        bb.putShort(2, totalLen.toShort())
        bb.putShort(4, 0)
        bb.putShort(6, 0x4000.toShort())
        out[8] = 64.toByte()
        out[9] = 17.toByte() // UDP
        bb.putShort(10, 0)
        System.arraycopy(requestPacket, 16, out, 12, 4) // src = old dst
        System.arraycopy(requestPacket, 12, out, 16, 4) // dst = old src
        bb.putShort(10, computeIpChecksum(out, 20))

        // UDP Header (8 bytes) swapping src/dst port
        out[20] = requestPacket[ipHeaderLen + 2]
        out[21] = requestPacket[ipHeaderLen + 3]
        out[22] = requestPacket[ipHeaderLen]
        out[23] = requestPacket[ipHeaderLen + 1]
        bb.putShort(24, (8 + dnsResponse.size).toShort())
        bb.putShort(26, 0) // Optional UDP checksum = 0 for IPv4

        System.arraycopy(dnsResponse, 0, out, 28, dnsResponse.size)
        return out
    }

    private fun computeIpChecksum(header: ByteArray, length: Int): Short {
        var sum = 0
        var i = 0
        while (i < length) {
            if (i != 10) {
                sum += ((header[i].toInt() and 0xFF) shl 8) or (header[i + 1].toInt() and 0xFF)
            }
            i += 2
        }
        while ((sum ushr 16) != 0) {
            sum = (sum and 0xFFFF) + (sum ushr 16)
        }
        return (sum.inv() and 0xFFFF).toShort()
    }

    private fun stopVpnAndSelf() {
        isVpnRunning = false
        tunnelJob?.cancel()
        tunnelJob = null
        runCatching { tunInterface?.close() }
        tunInterface = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    override fun onRevoke() {
        PrefsManager(this).blockAdultContentDeviceWide = false
        stopVpnAndSelf()
        super.onRevoke()
    }

    override fun onDestroy() {
        isVpnRunning = false
        tunnelJob?.cancel()
        runCatching { tunInterface?.close() }
        tunInterface = null
        scope.cancel()
        super.onDestroy()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.adult_vpn_notif_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.adult_vpn_notif_channel_desc)
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.adult_vpn_notif_title))
            .setContentText(getString(R.string.adult_vpn_notif_text))
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "agon_tapas_adult_vpn_channel"
        private const val NOTIFICATION_ID = 4208
        private const val ACTION_START = "com.agontapas.app.action.START_ADULT_VPN"
        private const val ACTION_STOP = "com.agontapas.app.action.STOP_ADULT_VPN"
        private const val FAMILY_DNS_PRIMARY = "1.1.1.3"
        private const val FAMILY_DNS_SECONDARY = "1.0.0.3"

        @Volatile
        var isVpnRunning: Boolean = false
            private set

        fun start(context: Context) {
            val intent = Intent(context, AdultShieldVpnService::class.java).apply {
                action = ACTION_START
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            isVpnRunning = false
            context.stopService(Intent(context, AdultShieldVpnService::class.java))
        }
    }
}
