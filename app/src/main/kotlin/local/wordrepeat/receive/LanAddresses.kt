package local.wordrepeat.receive

import java.net.Inet4Address
import java.net.NetworkInterface

object LanAddresses
{
    fun ListIpv4(): List<String>
    {
        val result = mutableListOf<String>()
        runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return emptyList()
            while (interfaces.hasMoreElements())
            {
                val nif = interfaces.nextElement()
                if (!nif.isUp || nif.isLoopback)
                {
                    continue
                }
                val addresses = nif.inetAddresses
                while (addresses.hasMoreElements())
                {
                    val address = addresses.nextElement()
                    if (address is Inet4Address && !address.isLoopbackAddress)
                    {
                        result.add(address.hostAddress ?: continue)
                    }
                }
            }
        }
        return result.distinct()
    }

    fun PrimaryIpv4(): String?
    {
        val all = ListIpv4()
        return all.firstOrNull { it.startsWith("192.168.") }
            ?: all.firstOrNull { it.startsWith("10.") }
            ?: all.firstOrNull { it.startsWith("172.") }
            ?: all.firstOrNull()
    }
}
