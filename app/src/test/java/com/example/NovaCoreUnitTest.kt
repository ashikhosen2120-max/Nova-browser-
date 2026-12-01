package com.example

import com.example.adblock.AdBlockerEngine
import com.example.browser.BrowserUtils
import com.example.data.db.ProxyProfileEntity
import com.example.data.prefs.SearchEngine
import com.example.proxy.Socks5Protocol
import com.example.proxy.Socks5TestResult
import com.example.vpn.VpnConfigParseResult
import com.example.vpn.VpnConfigParser
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.concurrent.thread
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NovaCoreUnitTest {

    @Test
    fun `url resolution handles websites, paths, google search, and blocks dangerous schemes`() {
        assertEquals(
            "https://example.com/docs?q=1",
            BrowserUtils.resolveInputToUrl("example.com/docs?q=1", SearchEngine.GOOGLE, httpsFirst = true)
        )
        assertEquals(
            "https://eff.org",
            BrowserUtils.resolveInputToUrl("https://eff.org", SearchEngine.GOOGLE, httpsFirst = true)
        )
        assertEquals(
            "http://localhost:8080/test",
            BrowserUtils.resolveInputToUrl("localhost:8080/test", SearchEngine.GOOGLE, httpsFirst = true)
        )
        assertEquals(
            "https://www.google.com/search?q=privacy+browser+android",
            BrowserUtils.resolveInputToUrl("privacy browser android", SearchEngine.GOOGLE, httpsFirst = true)
        )
        val jsResult = BrowserUtils.resolveInputToUrl("javascript:alert(1)", SearchEngine.GOOGLE, httpsFirst = true)
        assertTrue(jsResult.startsWith("https://www.google.com/search?q="))
        val fileResult = BrowserUtils.resolveInputToUrl("file:///etc/passwd", SearchEngine.GOOGLE, httpsFirst = true)
        assertTrue(fileResult.startsWith("https://www.google.com/search?q="))
        assertEquals("eff.org", BrowserUtils.extractDisplayHost("https://www.eff.org/issues/privacy"))
        assertTrue(BrowserUtils.formatVisitTimestamp(1733040000000L).isNotBlank())

        val bookmark = com.example.data.db.BookmarkEntity(
            profileId = 1L,
            title = "EFF",
            url = "https://www.eff.org",
            faviconBase64 = "iVBORw0KGgo="
        )
        assertEquals("iVBORw0KGgo=", bookmark.faviconBase64)

        val download = com.example.data.db.DownloadEntity(
            systemDownloadId = 42L,
            fileName = "guide.pdf",
            url = "https://example.org/guide.pdf",
            mimeType = "application/pdf",
            localPath = "Download/guide.pdf"
        )
        assertEquals(42L, download.systemDownloadId)
    }

    @Test
    fun `adblocker rule compilation parses adblock syntax and plain hosts`() {
        val adRule = AdBlockerEngine.compilePattern("||doubleclick.net^", "Ads")
        assertNotNull(adRule)
        assertEquals("doubleclick.net", adRule?.domain)

        val plainHost = AdBlockerEngine.compilePattern("analytics.tiktok.com", "Trackers")
        assertNotNull(plainHost)
        assertEquals("analytics.tiktok.com", plainHost?.domain)

        val comment = AdBlockerEngine.compilePattern("! comment line", "Custom")
        assertNull(comment)
    }

    @Test
    fun `socks5 validator rejects invalid hosts, ports, and incomplete auth`() {
        assertTrue(Socks5Protocol.validateConfig("Home", "192.168.1.50", "1080", "alice", "secret").isValid)
        assertFalse(Socks5Protocol.validateConfig("", "127.0.0.1", "1080", "", "").isValid)
        assertFalse(Socks5Protocol.validateConfig("Bad", "socks5://1.2.3.4", "1080", "", "").isValid)
        assertFalse(Socks5Protocol.validateConfig("BadPort", "1.2.3.4", "70000", "", "").isValid)
        assertFalse(Socks5Protocol.validateConfig("BadAuth", "1.2.3.4", "1080", "", "onlypass").isValid)
    }

    @Test
    fun `socks5 handshake performs real RFC 1928 and RFC 1929 negotiation`() {
        val server = ServerSocket(0, 4, InetAddress.getByName("127.0.0.1"))
        val port = server.localPort
        var receivedUser = ""
        var receivedPass = ""

        val serverThread = thread {
            server.use { srv ->
                srv.accept().use { client ->
                    val input = client.getInputStream()
                    val output = client.getOutputStream()
                    val ver = input.read()
                    val nMethods = input.read()
                    val methods = ByteArray(nMethods)
                    input.read(methods)
                    assertEquals(0x05, ver)
                    assertTrue(methods.contains(0x02))
                    output.write(byteArrayOf(0x05, 0x02))
                    output.flush()

                    val authVer = input.read()
                    assertEquals(0x01, authVer)
                    val uLen = input.read()
                    val uBytes = ByteArray(uLen)
                    input.read(uBytes)
                    receivedUser = String(uBytes)
                    val pLen = input.read()
                    val pBytes = ByteArray(pLen)
                    input.read(pBytes)
                    receivedPass = String(pBytes)
                    output.write(byteArrayOf(0x01, 0x00))
                    output.flush()
                }
            }
        }

        val profile = ProxyProfileEntity(
            name = "LoopbackTest",
            host = "127.0.0.1",
            port = port,
            username = "nova",
            password = "secret"
        )
        val result = Socks5Protocol.testConnection(profile, timeoutMs = 3000)
        serverThread.join(3000)

        assertTrue(result is Socks5TestResult.Success)
        assertEquals("nova", receivedUser)
        assertEquals("secret", receivedPass)
    }

    @Test
    fun `vpn config parser validates WireGuard and OpenVPN configs`() {
        val wgConfig = """
            [Interface]
            PrivateKey = cHJpdmF0ZWtleXBsYWNlaG9sZGVyMTIzNDU2Nzg5MDE=
            Address = 10.7.0.2/32
            DNS = 1.1.1.1

            [Peer]
            PublicKey = cHVibGlja2V5cGxhY2Vob2xkZXIxMjM0NTY3ODkwMTI=
            Endpoint = vpn.example.net:51820
            AllowedIPs = 0.0.0.0/0
        """.trimIndent()

        val parsedWg = VpnConfigParser.parseConfigText("MyWG", wgConfig)
        assertTrue(parsedWg is VpnConfigParseResult.Success)
        val server = (parsedWg as VpnConfigParseResult.Success).server
        assertEquals("WIREGUARD", server.protocol)
        assertEquals("vpn.example.net", server.endpointHost)
        assertEquals(51820, server.endpointPort)
        assertEquals("10.7.0.2/32", server.interfaceAddress)
        assertNull(VpnConfigParser.validateServerEntity(server))

        val badWgKey = wgConfig.replace("cHJpdmF0ZWtleXBsYWNlaG9sZGVyMTIzNDU2Nzg5MDE=", "not-a-valid-key")
        assertTrue(VpnConfigParser.parseConfigText("BadKey", badWgKey) is VpnConfigParseResult.Error)

        val badWgCidr = wgConfig.replace("10.7.0.2/32", "999.0.0.1/32")
        assertTrue(VpnConfigParser.parseConfigText("BadCidr", badWgCidr) is VpnConfigParseResult.Error)

        val manualEntity = com.example.data.db.VpnServerEntity(
            name = "Manual WG",
            protocol = "WIREGUARD",
            endpointHost = "wg.example.com",
            endpointPort = 51820,
            interfaceAddress = "10.0.0.5/32",
            dnsServers = "9.9.9.9",
            publicKey = "cHVibGlja2V5cGxhY2Vob2xkZXIxMjM0NTY3ODkwMTI=",
            privateKey = "cHJpdmF0ZWtleXBsYWNlaG9sZGVyMTIzNDU2Nzg5MDE="
        )
        val builtIni = VpnConfigParser.buildWireGuardConfig(manualEntity)
        assertTrue(builtIni.contains("[Interface]"))
        assertTrue(builtIni.contains("[Peer]"))
        assertTrue(builtIni.contains("Endpoint = wg.example.com:51820"))
        assertTrue(VpnConfigParser.parseConfigText("Reparsed", builtIni) is VpnConfigParseResult.Success)

        val ovpnConfig = """
            client
            dev tun
            proto tcp
            remote gw.example.org 443
        """.trimIndent()
        val parsedOvpn = VpnConfigParser.parseConfigText("MyOVPN", ovpnConfig)
        assertTrue(parsedOvpn is VpnConfigParseResult.Success)
        val ovpnServer = (parsedOvpn as VpnConfigParseResult.Success).server
        assertEquals("OPENVPN", ovpnServer.protocol)
        assertEquals("TCP", ovpnServer.publicKey)
        assertEquals(443, ovpnServer.endpointPort)

        val invalid = VpnConfigParser.parseConfigText("Bad", "not a vpn config")
        assertTrue(invalid is VpnConfigParseResult.Error)
    }
}
