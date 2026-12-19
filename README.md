java-mrt
========

Java library and CLI utility to parse the binary MRT (Multi-Threaded Routing Toolkit) format.

I have used this library over the last years extensively.
Please send any bug fixes to me paaguti :#at#: gmail _dot_ com

This library is released under LGPL license. Read `LICENSE.txt`.

## Supported Standards & Record Types

Based on:
* **RFC 6396** (MRT Routing Information Export Format):
  * `TABLE_DUMP` (type 12): IPv4 and IPv6
  * `TABLE_DUMP_v2` (type 13): `PEER_INDEX_TABLE`, `RIB_IPV4_UNICAST`, `RIB_IPV4_MULTICAST`, `RIB_IPV6_UNICAST`, `RIB_IPV6_MULTICAST`, and `RIB_GENERIC`
  * `BGP4MP` (type 16): `BGP4MP_STATE_CHANGE`, `BGP4MP_STATE_CHANGE_AS4`, `BGP4MP_MESSAGE`, `BGP4MP_MESSAGE_AS4`, `BGP4MP_MESSAGE_LOCAL`, `BGP4MP_MESSAGE_LOCAL_AS4`, and `BGP4MP_ENTRY`
  * `BGP4MP_ET` (type 17): Extended-Timestamp MRT headers with microsecond precision (`getMicroseconds()` / `getInstant()`)
  * BGP4 message types: `OPEN`, `UPDATE`, `NOTIFICATION`, `KEEPALIVE`, and `ROUTE-REFRESH` (RFC 2918)
* **RFC 8050** (MRT with BGP ADD-PATH / RFC 7911):
  * `RIB_IPV4_UNICAST_ADDPATH`, `RIB_IPV4_MULTICAST_ADDPATH`, `RIB_IPV6_UNICAST_ADDPATH`, `RIB_IPV6_MULTICAST_ADDPATH`, `RIB_GENERIC_AP`
  * `BGP4MP_MESSAGE_ADDPATH`, `BGP4MP_MESSAGE_AS4_ADDPATH`, `BGP4MP_MESSAGE_LOCAL_ADDPATH`, `BGP4MP_MESSAGE_LOCAL_AS4_ADDPATH`
* **RFC 4893 / RFC 6793**: 4-byte AS number reconstruction (`AS4_PATH`, `AS4_AGGREGATOR`)
* **RFC 8092**: BGP Large Communities (`LARGE_COMMUNITY`, attribute type 32)
* **Additional BGP Attributes**: `ORIGIN`, `AS_PATH`, `NEXT_HOP`, `MULTI_EXIT_DISC`, `LOCAL_PREF`, `ATOMIC_AGGREGATE`, `AGGREGATOR`, `COMMUNITY` (including `no_export`, `no_advertise`, `no_export_subconfed`, `no_peer`), `ORIGINATOR_ID`, `CLUSTER_LIST`, `DPA`, `ADVERTISER`, `CLUSTER_ID`, `MP_REACH_NLRI`, `MP_UNREACH_NLRI`, `EXT_COMMUNITIES` (2-byte AS, IPv4, 4-byte AS), and `AS_PATHLIMIT`
* Transparent `.gz` (GZIP) decompression when opening `.gz` files or URIs

> Unrecognized MRT types or unimplemented subtypes (`BGP4MP_SNAPSHOT`, `RIB_GEO_PEER_TABLE`) are returned as generic `MRTRecord` instances or throw `BGPFileReaderException`.

## Requirements & Building

* **Java 25** or newer
* **Maven 3.9+** (or Apache Ant via `build.xml`)

Build, run the JUnit 5 test suite, generate the JaCoCo coverage report (`target/site/jacoco/index.html`), and package the executable JAR:

```bash
mvn package
```

Run tests only:

```bash
mvn test
```

## CLI Usage (`MRT_BinaryToAscii`)

Convert an MRT dump (plain `.mrt` or gzipped `.mrt.gz`) to machine-readable ASCII lines:

```bash
java -jar target/java-mrt-2.0.0-SNAPSHOT.jar test/dump_as51861_addpath_disabled_bird_1.5.0_patched.mrt
```

Filter by address family, peer, prefix, or AS path:

```bash
# IPv6 routes only
java -jar target/java-mrt-2.0.0-SNAPSHOT.jar -6 dump.mrt.gz

# IPv4 routes only for a specific prefix
java -jar target/java-mrt-2.0.0-SNAPSHOT.jar -4 -P 192.0.2.0/24 dump.mrt

# Updates from a specific peer traversing AS 6939
java -jar target/java-mrt-2.0.0-SNAPSHOT.jar -p fec0::a:cf:0:1 -t 6939 dump.mrt

# Updates originated by AS 7482, printing RFC 4893 violations to stderr
java -jar target/java-mrt-2.0.0-SNAPSHOT.jar -v -o 7482 dump.mrt

# Include BGP4MP_STATE_CHANGE records and print help
java -jar target/java-mrt-2.0.0-SNAPSHOT.jar -m dump.mrt
java -jar target/java-mrt-2.0.0-SNAPSHOT.jar -h
```

CLI options:
* `-h`: print usage help
* `-4` / `-6`: print IPv4 or IPv6 prefixes only (mutually exclusive)
* `-p <peer>`: filter by peer IP address
* `-P <prefix>`: filter by CIDR prefix
* `-o <as>`: filter by originating AS (`AS_PATH` last element)
* `-t <as>`: filter by traversed AS (`AS_PATH` contains AS)
* `-m`: include `StateChange` records
* `-v`: print RFC 4893 validation errors to `stderr`

## Java Library Usage

### Streaming records with `Stream<MRTRecord>`

```java
import java.nio.file.Path;
import org.javamrt.mrt.Advertisement;
import org.javamrt.mrt.BGPFileReader;

try (BGPFileReader reader = new BGPFileReader(Path.of("updates.mrt.gz"))) {
    reader.stream()
          .filter(Advertisement.class::isInstance)
          .map(Advertisement.class::cast)
          .forEach(adv -> System.out.printf(
              "%s | peer=%s (%s) | prefix=%s | pathId=%d | asPath=%s | largeComm=%s%n",
              adv.getInstant(),
              adv.getPeer().getHostAddress(),
              adv.getPeerAS(),
              adv.getPrefix(),
              adv.getPathId(),
              adv.getASPath(),
              adv.getAttributes().getLargeCommunity()));
}
```

### Classic `readNext()` loop with error handling

```java
import java.nio.file.Path;
import org.javamrt.mrt.BGPFileReader;
import org.javamrt.mrt.MRTRecord;
import org.javamrt.mrt.RFC4893Exception;
import org.javamrt.mrt.TableDumpv2;

try (BGPFileReader reader = new BGPFileReader(Path.of("rib.mrt.gz"))) {
    while (!reader.eof()) {
        try {
            MRTRecord record = reader.readNext();
            if (record == null) {
                break;
            }
            if (record instanceof TableDumpv2 rib) {
                System.out.printf("%s multicast=%s pathId=%d%n",
                    rib.getPrefix(), rib.isMulticast(), rib.getPathId());
            } else {
                System.out.println(record);
            }
        } catch (RFC4893Exception e) {
            System.err.println(e.getMessage());
        }
    }
}
```

### Remote URIs and Resource Bounds

Remote `http://` / `https://` URLs are disabled by default in `new BGPFileReader(String)` to prevent unintended SSRF when passing untrusted file paths. Use `BGPFileReader.open(URI)` (or `new BGPFileReader(url, true)`) for remote sources, and optionally tighten bounds for untrusted inputs:

```java
import java.net.URI;
import org.javamrt.mrt.BGPFileReader;

try (BGPFileReader reader = BGPFileReader.open(URI.create("https://example.org/bview.mrt.gz"))) {
    reader.setMaxRecordLength(4 * 1024 * 1024); // default: 16 MiB
    reader.setMaxPeerCount(4096);               // default: 65535
    reader.setMaxEntryCount(4096);              // default: 65535
    reader.forEach(System.out::println);
}
```
