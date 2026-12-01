package com.example.nghenhac.data.download;

import java.io.IOException;
import java.net.InetAddress;
import java.net.URI;

/** Validate each endpoint before opening a connection, including redirects. */
final class DownloadNetworkPolicy {
    private DownloadNetworkPolicy() {}
    static void publicEndpoint(URI uri) throws IOException {
        for (InetAddress address : InetAddress.getAllByName(uri.getHost())) {
            byte[] bytes=address.getAddress();
            if(address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress()
                    || address.isSiteLocalAddress() || address.isMulticastAddress()
                    || (bytes.length==16 && (bytes[0]&0xfe)==0xfc)
                    || (bytes.length==4 && (bytes[0]&255)==100 && ((bytes[1]&255)&0xc0)==0x40))
                throw new AudioDownloadClient.Failure("source");
        }
    }
}
