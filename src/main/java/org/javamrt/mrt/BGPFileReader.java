// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

import java.io.BufferedInputStream;
import java.io.Closeable;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.URI;
import java.net.URLConnection;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import java.util.zip.GZIPInputStream;

import org.javamrt.utils.Debug;
import org.javamrt.utils.RecordAccess;

/**
 * Streaming parser for binary MRT (Multi-Threaded Routing Toolkit) files and streams
 * supporting RFC 6396 and RFC 8050 (ADD-PATH).
 */
public class BGPFileReader implements Closeable, Iterable<MRTRecord> {
	private static final boolean debug = false;

	/**
	 * Default maximum single MRT record payload size (16 MiB) to guard against malformed/DoS lengths.
	 */
	public static final int DEFAULT_MAX_RECORD_LENGTH = 16 * 1024 * 1024;
	public static final int DEFAULT_MAX_PEER_COUNT = 65_535;
	public static final int DEFAULT_MAX_ENTRY_COUNT = 65_535;
	private static final int URL_CONNECT_TIMEOUT_MS = 10_000;
	private static final int URL_READ_TIMEOUT_MS = 30_000;

	private final InputStream in;
	private final Deque<MRTRecord> recordFifo = new ArrayDeque<>();
	private final byte[] header = new byte[12];
	private final String sourceName;

	private boolean eof = false;
	private boolean closed = false;
	private int maxRecordLength = DEFAULT_MAX_RECORD_LENGTH;
	private int maxPeerCount = DEFAULT_MAX_PEER_COUNT;
	private int maxEntryCount = DEFAULT_MAX_ENTRY_COUNT;

	private byte[] record = null;

	private long collectorBgpId = 0;
	private String viewName = "";
	private long[] bgpId = null;
	private AS[] peerAS = null;
	private InetAddress[] peerIP = null;

	private int recordlen = 0;
	private int type = 0;
	private int subtype = 0;
	private long time = 0;
	private long currentMicroseconds = 0;

	private long recordCounter = 0;

	public BGPFileReader(BufferedInputStream in) {
		this((InputStream) in);
	}

	public BGPFileReader(InputStream in) {
		this(in, Objects.requireNonNull(in, "in").toString());
	}

	private BGPFileReader(InputStream in, String sourceName) {
		this.in = Objects.requireNonNull(in, "in");
		this.sourceName = sourceName;
	}

	/**
	 * Opens a local file path or {@code file://} URI. Remote {@code http://}/{@code https://} URLs
	 * require {@link #BGPFileReader(String, boolean)} with {@code allowRemoteUrls = true} or {@link #open(URI)}.
	 */
	public BGPFileReader(String name) throws Exception {
		this(name, false);
	}

	public BGPFileReader(String name, boolean allowRemoteUrls) throws Exception {
		Objects.requireNonNull(name, "name");
		this.sourceName = name;
		InputStream inStream = openNamedStream(name, allowRemoteUrls);
		this.in = wrapStream(inStream, name.endsWith(".gz"));
	}

	public BGPFileReader(File f) throws IOException {
		Objects.requireNonNull(f, "f");
		if (!f.exists()) {
			throw new FileNotFoundException(f.getPath());
		}
		this.sourceName = f.getCanonicalPath();
		InputStream inStream = new FileInputStream(f);
		this.in = wrapStream(inStream, this.sourceName.endsWith(".gz"));
	}

	public BGPFileReader(Path path) throws IOException {
		Objects.requireNonNull(path, "path");
		if (!Files.exists(path)) {
			throw new FileNotFoundException(path.toString());
		}
		this.sourceName = path.toAbsolutePath().normalize().toString();
		InputStream inStream = Files.newInputStream(path);
		this.in = wrapStream(inStream, this.sourceName.endsWith(".gz"));
	}

	/**
	 * Explicitly opens an MRT stream from a {@code file}, {@code http}, or {@code https} {@link URI}.
	 */
	public static BGPFileReader open(URI uri) throws IOException {
		Objects.requireNonNull(uri, "uri");
		InputStream raw = openUriStream(uri, true);
		String text = uri.toString();
		return new BGPFileReader(wrapStream(raw, text.endsWith(".gz")), text);
	}

	private static InputStream openNamedStream(String name, boolean allowRemoteUrls) throws IOException {
		if (hasUrlScheme(name)) {
			return openUriStream(URI.create(name), allowRemoteUrls);
		}
		File inFile = new File(name);
		if (!inFile.exists()) {
			throw new FileNotFoundException(name);
		}
		return new FileInputStream(inFile);
	}

	private static InputStream openUriStream(URI uri, boolean allowRemoteUrls) throws IOException {
		String scheme = uri.getScheme();
		if ("file".equalsIgnoreCase(scheme)) {
			URLConnection conn = uri.toURL().openConnection();
			return conn.getInputStream();
		}
		if ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme)) {
			if (!allowRemoteUrls) {
				throw new IOException(
						"Remote URLs are disabled by default for SSRF protection; use BGPFileReader.open(URI): " + uri);
			}
			URLConnection conn = uri.toURL().openConnection();
			conn.setConnectTimeout(URL_CONNECT_TIMEOUT_MS);
			conn.setReadTimeout(URL_READ_TIMEOUT_MS);
			return conn.getInputStream();
		}
		throw new IOException("Unsupported URL scheme: " + scheme);
	}

	private static boolean hasUrlScheme(String name) {
		int idx = name.indexOf("://");
		if (idx <= 0) {
			return false;
		}
		for (int i = 0; i < idx; i++) {
			char c = name.charAt(i);
			if (!Character.isLetterOrDigit(c) && c != '+' && c != '-' && c != '.') {
				return false;
			}
		}
		return true;
	}

	private static BufferedInputStream wrapStream(InputStream raw, boolean gzip) throws IOException {
		if (!gzip) {
			return new BufferedInputStream(raw);
		}
		try {
			return new BufferedInputStream(new GZIPInputStream(raw));
		} catch (IOException e) {
			try {
				raw.close();
			} catch (IOException suppressed) {
				e.addSuppressed(suppressed);
			}
			throw e;
		}
	}

	public int getMaxRecordLength() {
		return maxRecordLength;
	}

	public void setMaxRecordLength(int maxRecordLength) {
		if (maxRecordLength <= 0) {
			throw new IllegalArgumentException("maxRecordLength must be positive: " + maxRecordLength);
		}
		this.maxRecordLength = maxRecordLength;
	}

	public int getMaxPeerCount() {
		return maxPeerCount;
	}

	public void setMaxPeerCount(int maxPeerCount) {
		if (maxPeerCount <= 0) {
			throw new IllegalArgumentException("maxPeerCount must be positive: " + maxPeerCount);
		}
		this.maxPeerCount = maxPeerCount;
	}

	public int getMaxEntryCount() {
		return maxEntryCount;
	}

	public void setMaxEntryCount(int maxEntryCount) {
		if (maxEntryCount <= 0) {
			throw new IllegalArgumentException("maxEntryCount must be positive: " + maxEntryCount);
		}
		this.maxEntryCount = maxEntryCount;
	}

	@Override
	public void close() throws IOException {
		if (!closed) {
			closed = true;
			recordFifo.clear();
			this.record = null;
			this.in.close();
		}
	}

	@Override
	public String toString() {
		return this.sourceName;
	}

	public long mrtRecords() {
		return recordCounter;
	}

	public long getCollectorBgpId() {
		return collectorBgpId;
	}

	public String getViewName() {
		return viewName;
	}

	public int getPeerCount() {
		return (peerIP != null) ? peerIP.length : 0;
	}

	@Override
	public Iterator<MRTRecord> iterator() {
		return new Iterator<>() {
			private MRTRecord nextRecord;
			private boolean hasBuffered;

			@Override
			public boolean hasNext() {
				if (hasBuffered) {
					return true;
				}
				try {
					nextRecord = readNext();
					hasBuffered = (nextRecord != null);
					return hasBuffered;
				} catch (Exception e) {
					throw new MRTStreamException("Failed to read MRT record", e);
				}
			}

			@Override
			public MRTRecord next() {
				if (!hasNext()) {
					throw new NoSuchElementException();
				}
				MRTRecord result = nextRecord;
				nextRecord = null;
				hasBuffered = false;
				return result;
			}
		};
	}

	/**
	 * Returns a sequential {@link Stream} of {@link MRTRecord} objects backed by {@link #readNext()}.
	 */
	public Stream<MRTRecord> stream() {
		Spliterator<MRTRecord> spliterator = Spliterators.spliteratorUnknownSize(
				iterator(), Spliterator.ORDERED | Spliterator.NONNULL);
		return StreamSupport.stream(spliterator, false);
	}

	/**
	 * Reads and decodes the next BGP routing event or control record.
	 *
	 * @return the next {@link MRTRecord}, or {@code null} on EOF
	 * @throws Exception on I/O, truncation, or protocol parsing errors
	 */
	public MRTRecord readNext() throws Exception {
		if (closed) {
			throw new IOException("BGPFileReader is closed");
		}
		while (true) {
			if (!recordFifo.isEmpty()) {
				return recordFifo.removeFirst();
			}

			this.record = null;
			this.currentMicroseconds = 0;

			int bytesRead = this.in.readNBytes(header, 0, header.length);
			if (bytesRead == 0) {
				this.eof = true;
				return null;
			}
			recordCounter++;
			if (bytesRead != this.header.length) {
				this.eof = true;
				throw new BGPFileReaderException("Truncated file: " + bytesRead
						+ " instead of " + this.header.length + " bytes", header);
			}
			if (Debug.compileDebug) {
				RecordAccess.dump(Debug.debugStream, header);
			}

			time = RecordAccess.getU32(header, 0);
			type = RecordAccess.getU16(header, 4);
			subtype = RecordAccess.getU16(header, 6);
			long rawLen = RecordAccess.getU32(header, 8);
			if (rawLen > maxRecordLength) {
				this.eof = true;
				throw new BGPFileReaderException(
						"Record length " + rawLen + " exceeds maximum allowed " + maxRecordLength, header);
			}
			recordlen = (int) rawLen;

			if (Debug.compileDebug) {
				Debug.println("TIME: " + time + "\n TYPE: " + type
						+ "\n SUBTYPE: " + subtype + "\n RECORDLENGTH: "
						+ recordlen);
			}

			this.record = new byte[recordlen];
			bytesRead = this.in.readNBytes(record, 0, record.length);
			if (bytesRead != this.record.length) {
				this.eof = true;
				throw new BGPFileReaderException("Truncated file: " + bytesRead
						+ " instead of " + this.record.length + " bytes", record);
			}

			switch (type) {
				case MRTConstants.TABLE_DUMP -> {
					return parseTableDump(subtype);
				}
				case MRTConstants.TABLE_DUMP_v2 -> {
					switch (subtype) {
						case MRTConstants.PEER_INDEX_TABLE -> parsePeerIndexTable();
						case MRTConstants.RIB_IPV4_UNICAST ->
								parseTableDumpv2(MRTConstants.AFI_IPv4, MRTConstants.SAFI_UNICAST, false);
						case MRTConstants.RIB_IPV6_UNICAST ->
								parseTableDumpv2(MRTConstants.AFI_IPv6, MRTConstants.SAFI_UNICAST, false);
						case MRTConstants.RIB_IPV4_MULTICAST ->
								parseTableDumpv2(MRTConstants.AFI_IPv4, MRTConstants.SAFI_MULTICAST, false);
						case MRTConstants.RIB_IPV6_MULTICAST ->
								parseTableDumpv2(MRTConstants.AFI_IPv6, MRTConstants.SAFI_MULTICAST, false);
						case MRTConstants.RIB_IPV4_UNICAST_ADDPATH ->
								parseTableDumpv2(MRTConstants.AFI_IPv4, MRTConstants.SAFI_UNICAST, true);
						case MRTConstants.RIB_IPV6_UNICAST_ADDPATH ->
								parseTableDumpv2(MRTConstants.AFI_IPv6, MRTConstants.SAFI_UNICAST, true);
						case MRTConstants.RIB_IPV4_MULTICAST_ADDPATH ->
								parseTableDumpv2(MRTConstants.AFI_IPv4, MRTConstants.SAFI_MULTICAST, true);
						case MRTConstants.RIB_IPV6_MULTICAST_ADDPATH ->
								parseTableDumpv2(MRTConstants.AFI_IPv6, MRTConstants.SAFI_MULTICAST, true);
						case MRTConstants.RIB_GENERIC -> parseGenericRib(false);
						case MRTConstants.RIB_GENERIC_AP -> parseGenericRib(true);
						default -> throw new BGPFileReaderException(
								"Unknown TABLE_DUMP_V2 subtype " + subtype, header);
					}
				}
				case MRTConstants.BGP4MP_ET -> {
					if (this.record.length < 4) {
						throw new BGPFileReaderException(
								"Truncated BGP4MP_ET microsecond timestamp: " + this.record.length, header);
					}
					this.currentMicroseconds = RecordAccess.getU32(this.record, 0);
					this.record = RecordAccess.getBytes(this.record, 4, this.record.length - 4);
					MRTRecord result = parseBgp4mp(subtype);
					if (result != null) {
						result.setMicroseconds(this.currentMicroseconds);
						return result;
					}
				}
				case MRTConstants.BGP4MP -> {
					MRTRecord result = parseBgp4mp(subtype);
					if (result != null) {
						return result;
					}
				}
				default -> {
					MRTRecord result = new MRTRecord();
					result.setGeneric(header, record);
					return result;
				}
			}
		}
	}

	private MRTRecord parseTableDump(int subtype) throws Exception {
		return switch (subtype) {
			case MRTConstants.AFI_IPv4, MRTConstants.AFI_IPv6 -> new TableDump(header, record, subtype);
			default -> throw new BGPFileReaderException("Unknown TABLE_DUMP subtype " + subtype, header);
		};
	}

	private MRTRecord parseBgp4mp(int subtype) throws Exception {
		switch (subtype) {
			case MRTConstants.BGP4MP_MESSAGE, MRTConstants.BGP4MP_MESSAGE_LOCAL -> {
				return parseBgp4Update(2, false);
			}
			case MRTConstants.BGP4MP_MESSAGE_AS4, MRTConstants.BGP4MP_MESSAGE_LOCAL_AS4 -> {
				return parseBgp4Update(4, false);
			}
			case MRTConstants.BGP4MP_MESSAGE_ADDPATH, MRTConstants.BGP4MP_MESSAGE_LOCAL_ADDPATH -> {
				return parseBgp4Update(2, true);
			}
			case MRTConstants.BGP4MP_MESSAGE_AS4_ADDPATH, MRTConstants.BGP4MP_MESSAGE_LOCAL_AS4_ADDPATH -> {
				return parseBgp4Update(4, true);
			}
			case MRTConstants.BGP4MP_ENTRY -> {
				if (record.length < 12) {
					throw new BGPFileReaderException("Truncated BGP4MP_ENTRY record: " + record.length, header);
				}
				return parseBgp4Entry(RecordAccess.getU16(record, 8));
			}
			case MRTConstants.BGP4MP_STATE_CHANGE -> {
				if (record.length < 8) {
					throw new BGPFileReaderException("Truncated BGP4MP_STATE_CHANGE header", header);
				}
				int afi = RecordAccess.getU16(record, 6);
				int addrSize = afiAddressSize(afi);
				int addrOffs = 8;
				int needed = addrOffs + 2 * addrSize + 4;
				if (record.length < needed) {
					throw new BGPFileReaderException(
							"Truncated BGP4MP_STATE_CHANGE record: " + record.length + " < " + needed, header);
				}
				int stateOffs = addrOffs + 2 * addrSize;
				int oldState = RecordAccess.getU16(record, stateOffs);
				int newState = RecordAccess.getU16(record, stateOffs + 2);
				return new StateChange(
						RecordAccess.getU32(header, 0),
						InetAddress.getByAddress(RecordAccess.getBytes(record, addrOffs, addrSize)),
						new AS(RecordAccess.getU16(record, 0)),
						oldState,
						newState);
			}
			case MRTConstants.BGP4MP_STATE_CHANGE_AS4 -> {
				if (record.length < 12) {
					throw new BGPFileReaderException("Truncated BGP4MP_STATE_CHANGE_AS4 header", header);
				}
				int afi = RecordAccess.getU16(record, 10);
				int addrSize = afiAddressSize(afi);
				int addrOffs = 12;
				int needed = addrOffs + 2 * addrSize + 4;
				if (record.length < needed) {
					throw new BGPFileReaderException(
							"Truncated BGP4MP_STATE_CHANGE_AS4 record: " + record.length + " < " + needed, header);
				}
				int stateOffs = addrOffs + 2 * addrSize;
				int oldState = RecordAccess.getU16(record, stateOffs);
				int newState = RecordAccess.getU16(record, stateOffs + 2);
				return new StateChange(
						RecordAccess.getU32(header, 0),
						InetAddress.getByAddress(RecordAccess.getBytes(record, addrOffs, addrSize)),
						new AS(RecordAccess.getU32(record, 0)),
						oldState,
						newState);
			}
			default -> {
				MRTRecord result = new MRTRecord();
				result.setGeneric(header, record);
				return result;
			}
		}
	}

	private int afiAddressSize(int afi) throws BGPFileReaderException {
		return switch (afi) {
			case MRTConstants.AFI_IPv4 -> 4;
			case MRTConstants.AFI_IPv6 -> 16;
			default -> throw new BGPFileReaderException("Unknown AFI: " + afi, header);
		};
	}

	private void parsePeerIndexTable() throws BGPFileReaderException, UnknownHostException {
		if (record.length < 8) {
			throw new BGPFileReaderException("Truncated PEER_INDEX_TABLE: " + record.length, header);
		}
		int here = 0;
		this.collectorBgpId = RecordAccess.getU32(this.record, here);
		here += 4;
		int viewNameLen = RecordAccess.getU16(this.record, here);
		here += 2;
		if (here + viewNameLen + 2 > this.record.length) {
			throw new BGPFileReaderException(
					"PEER_INDEX_TABLE viewNameLen " + viewNameLen + " exceeds record length", header);
		}
		this.viewName = (viewNameLen > 0)
				? new String(this.record, here, viewNameLen, StandardCharsets.UTF_8)
				: "";
		here += viewNameLen;

		int peerCount = RecordAccess.getU16(this.record, here);
		here += 2;
		if (peerCount > maxPeerCount) {
			throw new BGPFileReaderException(
					"PEER_INDEX_TABLE peerCount " + peerCount + " exceeds maxPeerCount " + maxPeerCount, header);
		}

		bgpId = new long[peerCount];
		peerAS = new AS[peerCount];
		peerIP = new InetAddress[peerCount];

		for (int i = 0; i < peerCount; i++) {
			if (here >= this.record.length) {
				throw new BGPFileReaderException("PEER_INDEX_TABLE truncated at peer " + i, header);
			}
			int peerType = RecordAccess.getU8(this.record, here++);
			int ipLen = ((peerType & 0x01) == 0) ? 4 : 16;
			int asLen = ((peerType & 0x02) == 0) ? 2 : 4;
			if (here + 4 + ipLen + asLen > this.record.length) {
				throw new BGPFileReaderException("PEER_INDEX_TABLE truncated inside peer " + i, header);
			}

			bgpId[i] = RecordAccess.getU32(this.record, here);
			here += 4;
			peerIP[i] = InetAddress.getByAddress(RecordAccess.getBytes(this.record, here, ipLen));
			here += ipLen;
			if (asLen == 2) {
				peerAS[i] = new AS(RecordAccess.getU16(this.record, here));
			} else {
				peerAS[i] = new AS(RecordAccess.getU32(this.record, here));
			}
			here += asLen;
		}
	}

	private void parseTableDumpv2(int nlriType, int safi, boolean addPath)
			throws AttributeException, BGPFileReaderException, PrefixMaskException,
			RFC4893Exception, UnknownHostException {
		ensurePeerIndexLoaded();
		if (Debug.compileDebug) {
			Debug.printf("parseTableDumpv2(%d)%nheader:", nlriType);
			Debug.dump(header);
			Debug.println("record:");
			Debug.dump(record);
		}
		if (record.length < 6) {
			throw new BGPFileReaderException("Truncated TABLE_DUMP_V2 RIB record: " + record.length, header);
		}

		int offset = 0;
		long sequenceNo = RecordAccess.getU32(this.record, offset);
		offset = 4;
		// Per RFC 8050 section 4, the RIB header NLRI has no Path Identifier; it appears per RIB entry.
		Nlri nlri = new Nlri(this.record, offset, nlriType, false);
		offset += nlri.getOffset();

		readTableDumpv2Entries(sequenceNo, nlriType, safi, nlri, offset, addPath, false);
	}

	private void parseGenericRib(boolean addPath)
			throws AttributeException, BGPFileReaderException, PrefixMaskException,
			RFC4893Exception, UnknownHostException {
		ensurePeerIndexLoaded();
		if (record.length < 9) {
			throw new BGPFileReaderException("Truncated RIB_GENERIC record: " + record.length, header);
		}
		int offset = 0;
		long sequenceNo = RecordAccess.getU32(this.record, offset);
		offset += 4;
		int afi = RecordAccess.getU16(this.record, offset);
		offset += 2;
		int safi = RecordAccess.getU8(record, offset++);

		Nlri nlri = new Nlri(this.record, offset, afi, false);
		offset += nlri.getOffset();

		readTableDumpv2Entries(sequenceNo, afi, safi, nlri, offset, addPath, true);
	}

	private void ensurePeerIndexLoaded() throws BGPFileReaderException {
		if (peerIP == null || peerAS == null) {
			throw new BGPFileReaderException(
					"TABLE_DUMP_V2 RIB record encountered before PEER_INDEX_TABLE", header);
		}
	}

	private void readTableDumpv2Entries(long sequenceNo, int afi, int safi, Nlri nlri,
			int offset, boolean addPath, boolean generic)
			throws AttributeException, BGPFileReaderException, PrefixMaskException,
			RFC4893Exception, UnknownHostException {
		if (offset + 2 > this.record.length) {
			throw new BGPFileReaderException("Truncated TABLE_DUMP_V2 entryCount", header);
		}
		int entryCount = RecordAccess.getU16(this.record, offset);
		offset += 2;
		if (entryCount > maxEntryCount) {
			throw new BGPFileReaderException(
					"TABLE_DUMP_V2 entryCount " + entryCount + " exceeds maxEntryCount " + maxEntryCount, header);
		}

		int entryHeaderLen = addPath ? 12 : 8;
		for (int i = 0; i < entryCount; i++) {
			if (offset + entryHeaderLen > this.record.length) {
				throw new BGPFileReaderException("Truncated TABLE_DUMP_V2 RIB entry " + i, header);
			}
			int peerIndex = RecordAccess.getU16(this.record, offset);
			if (peerIndex >= peerIP.length) {
				throw new BGPFileReaderException(
						"Invalid peerIndex " + peerIndex + " (peerCount=" + peerIP.length + ")", header);
			}
			offset += 2;
			long origTime = RecordAccess.getU32(this.record, offset);
			offset += 4;
			long entryPathId = -1L;
			if (addPath) {
				entryPathId = RecordAccess.getU32(this.record, offset);
				offset += 4;
			}
			int attrLen = RecordAccess.getU16(this.record, offset);
			offset += 2;
			if (offset + attrLen > this.record.length) {
				throw new BGPFileReaderException(
						"TABLE_DUMP_V2 attribute length " + attrLen + " exceeds record length", header);
			}
			Attributes attributes = new Attributes(record, attrLen, offset, 4, addPath);
			offset += attrLen;

			if (generic) {
				recordFifo.add(new GenericRib(
						1,
						(int) (sequenceNo & 0xffff),
						afi,
						safi,
						nlri,
						origTime,
						peerIP[peerIndex],
						peerAS[peerIndex],
						attributes,
						entryPathId));
			} else {
				recordFifo.add(new TableDumpv2(
						1,
						(int) (sequenceNo & 0xffff),
						nlri,
						origTime,
						peerIP[peerIndex],
						peerAS[peerIndex],
						attributes,
						safi,
						entryPathId));
			}
		}
	}

	private void enqueueRecord(MRTRecord rec) {
		rec.setMicroseconds(this.currentMicroseconds);
		recordFifo.add(rec);
	}

	private MRTRecord parseBgp4Update(int asSize, boolean addPath) throws Exception {
		int minBase = 2 * asSize + 4;
		if (record.length < minBase) {
			throw new BGPFileReaderException("Truncated BGP4MP message header: " + record.length, header);
		}

		int offset = 0;
		AS srcAs = new AS(RecordAccess.getUINT(record, offset, asSize));
		offset += asSize;
		AS dstAs = new AS(RecordAccess.getUINT(record, offset, asSize));
		offset += asSize;
		int iface = RecordAccess.getU16(record, offset);
		offset += 2;
		int afi = RecordAccess.getU16(record, offset);
		offset += 2;
		int addrSize = afiAddressSize(afi);

		if (offset + 2 * addrSize + 19 > record.length) {
			throw new BGPFileReaderException("Truncated BGP4MP message before BGP header", header);
		}

		InetAddress srcIP = InetAddress.getByAddress(RecordAccess.getBytes(record, offset, addrSize));
		offset += addrSize;
		InetAddress dstIP = InetAddress.getByAddress(RecordAccess.getBytes(record, offset, addrSize));
		offset += addrSize;

		offset += 16; // 16-byte BGP marker

		int bgpSize = RecordAccess.getU16(record, offset);
		offset += 2;
		int bgpType = RecordAccess.getU8(record, offset);
		offset++;

		if (Debug.compileDebug) {
			Debug.printf("Bgp4Update(asSize = %d)%n", asSize);
			Debug.printf("AS srcAs     = %s%n", srcAs);
			Debug.printf("AS dstAs     = %s%n", dstAs);
			Debug.printf("int iface    = %d%n", iface);
			Debug.printf("int Afi      = %d%n", afi);
			Debug.printf("int addrSize = %d%n", addrSize);
			Debug.println("srcIP        = " + srcIP.getHostAddress());
			Debug.println("dstIP        = " + dstIP.getHostAddress());
			Debug.printf("bgpSize      = %d%n", bgpSize);
			Debug.println("bgpType      = " + MRTConstants.bgpType(bgpType));
			Debug.dump(record);
		}

		switch (bgpType) {
			case MRTConstants.BGP4MSG_KEEPALIVE -> {
				return new KeepAlive(header, record);
			}
			case MRTConstants.BGP4MSG_OPEN -> {
				return new Open(header, record);
			}
			case MRTConstants.BGP4MSG_NOTIFICATION -> {
				return new Notification(header, record);
			}
			case MRTConstants.BGP4MSG_UPDATE -> {
				// continue below
			}
			case MRTConstants.BGP4MSG_REFRESH -> {
				byte[] refreshPayload = RecordAccess.getBytes(record, offset, record.length - offset);
				return new Refresh(header, refreshPayload);
			}
			default -> throw new BGPFileReaderException("Unknown BGP4 record type (" + bgpType + ")", header);
		}

		if (offset + 2 > record.length) {
			throw new BGPFileReaderException("Truncated BGP4 UPDATE unfeasibleLen", header);
		}
		int unfeasibleLen = RecordAccess.getU16(record, offset);
		offset += 2;
		if (offset + unfeasibleLen + 2 > record.length) {
			throw new BGPFileReaderException(
					"BGP4 UPDATE unfeasibleLen " + unfeasibleLen + " exceeds record length", header);
		}

		int unfeasibleEnd = offset + unfeasibleLen;
		while (offset < unfeasibleEnd) {
			Nlri wNlri = new Nlri(record, offset, unfeasibleEnd, afi, addPath);
			offset += wNlri.getOffset();
			enqueueRecord(new Withdraw(header, srcIP, srcAs, wNlri.toPrefix()));
		}

		int attrLen = RecordAccess.getU16(record, offset);
		offset += 2;
		if (offset + attrLen > record.length) {
			throw new BGPFileReaderException(
					"BGP4 UPDATE attrLen " + attrLen + " exceeds record length", header);
		}

		if (attrLen > 0) {
			Attributes attributes;
			try {
				attributes = new Attributes(record, attrLen, offset, asSize, addPath);
			} catch (RFC4893Exception rfce) {
				rfce.setTimestamp(this.time);
				rfce.setPeer(srcIP);
				rfce.setAS(srcAs);
				throw rfce;
			}

			MpUnReach mpUnreach = (MpUnReach) attributes.getAttribute(MRTConstants.ATTRIBUTE_MP_UNREACH);
			if (mpUnreach != null) {
				for (Nlri mpu : mpUnreach.getNlri()) {
					enqueueRecord(new Withdraw(header, srcIP, srcAs, mpu.toPrefix()));
				}
			}

			MpReach mpReach = (MpReach) attributes.getAttribute(MRTConstants.ATTRIBUTE_MP_REACH);
			if (mpReach != null) {
				if (Debug.compileDebug) {
					Debug.printf("Has MP_REACH (%s)%n", mpReach.getNlri());
				}
				for (Nlri mpu : mpReach.getNlri()) {
					enqueueRecord(new Advertisement(header, srcIP, srcAs, mpu.toPrefix(), attributes));
				}
			}

			offset += attrLen;

			while (offset < record.length) {
				Nlri aNlri = new Nlri(record, offset, record.length, afi, addPath);
				offset += aNlri.getOffset();
				enqueueRecord(new Advertisement(header, srcIP, srcAs, aNlri.toPrefix(), attributes));
			}
		}

		if (recordFifo.isEmpty()) {
			if (Debug.compileDebug && Debug.doDebug) {
				throw new BGPFileReaderException("recordFifo empty!", record);
			}
			return null;
		}
		return recordFifo.removeFirst();
	}

	private MRTRecord parseBgp4Entry(int afi) throws Exception {
		int addrSize = afiAddressSize(afi);
		if (record.length < 12 + addrSize) {
			throw new BGPFileReaderException("Truncated BGP4MP_ENTRY record: " + record.length, header);
		}
		int view = RecordAccess.getU16(record, 0);
		long rtime = RecordAccess.getU32(record, 4);

		int offset = 12;
		InetAddress nextHop = InetAddress.getByAddress(RecordAccess.getBytes(record, offset, addrSize));
		offset += addrSize;
		Nlri prefix = new Nlri(record, offset, afi, false);
		offset += prefix.getOffset();

		Attributes attrs = new Attributes(record, record.length - offset, offset, false);
		ASPath aspath = attrs.getASPath();
		AS neighborAS = (aspath != null && aspath.length() > 0) ? aspath.get(0) : null;

		return new TableDumpv2(view, 1, prefix, rtime, nextHop, neighborAS, attrs);
	}

	public boolean eof() {
		return this.eof;
	}
}
