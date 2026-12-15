package dev.nimm.purge;

import java.io.*;
import java.util.Arrays;
import java.util.zip.*;
import static dev.nimm.purge.StackNbt.*;

final class Compression {
    static int detect(byte[] data) throws IOException {
        require(data.length >= 2, "Short NBT file");
        if (data[0] == 10) return 3;
        if (data[0] == 31 && data[1] == (byte)139) return 1;
        if ((data[0] & 15) == 8) return 2;
        throw new IOException("Unknown standalone compression");
    }

    private static long little(byte[] b, int i, int bytes) throws IOException {
        require(i >= 0 && i + bytes <= b.length, "Short gzip header/trailer");
        long n = 0;
        for (int j = 0; j < bytes; j++) n |= (long)(b[i+j] & 255) << (j*8);
        return n;
    }

    private static int gzipStart(byte[] b) throws IOException {
        require(b.length >= 18 && little(b,0,3) == 0x088b1f && (b[3] & 224) == 0, "Invalid gzip header");
        int p = 10;
        if ((b[3] & 4) != 0) p += 2 + (int)little(b,p,2);
        for (int flag : new int[]{8,16}) if ((b[3] & flag) != 0) {
            while (p < b.length && b[p++] != 0) { }
        }
        require(p <= b.length - 8, "Short gzip");
        if ((b[3] & 2) != 0) {
            CRC32 crc = new CRC32();
            crc.update(b,0,p);
            require((crc.getValue() & 65535) == little(b,p,2), "Invalid gzip header CRC");
            p += 2;
        }
        return p;
    }

    static byte[] unpack(int type, byte[] input) throws IOException {
        require(input.length <= LIMIT, "Compressed payload too large");
        if (type == 3) return input;
        if (type == 4) {
            try { return Lz4.read(input); }
            catch (LinkageError err) { throw new IOException("LZ4 requires Minecraft's lz4-java library",err); }
        }
        require(type == 1 || type == 2, "Unsupported region codec " + type);
        boolean gzip = type == 1;
        int offset = gzip ? gzipStart(input) : 0;
        Inflater inflater = new Inflater(gzip);
        try {
            inflater.setInput(input,offset,input.length-offset);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            while (!inflater.finished()) {
                int n = inflater.inflate(buf);
                require(n > 0 || inflater.finished(), "Truncated or dictionary-compressed data");
                require(out.size() + n <= LIMIT, "Inflated NBT exceeds 128 MiB");
                out.write(buf,0,n);
            }
            require(inflater.getRemaining() == (gzip ? 8 : 0), "Trailing data in compressed stream");
            byte[] bytes = out.toByteArray();
            if (gzip) {
                CRC32 crc = new CRC32();
                crc.update(bytes);
                require(little(input,input.length-8,4) == crc.getValue()
                    && little(input,input.length-4,4) == bytes.length,"Bad gzip checksum/length");
            }
            return bytes;
        } catch (DataFormatException bad) { throw new IOException("Invalid compressed stream",bad); }
        finally { inflater.end(); }
    }

    // Keep LZ4 optional when launched as a standalone JAR on a deflate world.
    private static final class Lz4 {
        static OutputStream writer(OutputStream out) throws IOException {
            return new net.jpountz.lz4.LZ4BlockOutputStream(out);
        }
        static byte[] read(byte[] input) throws IOException {
            try (var source = new ByteArrayInputStream(input);
                 var in = new net.jpountz.lz4.LZ4BlockInputStream(source)) {
                byte[] data = in.readNBytes(LIMIT+1);
                require(data.length <= LIMIT && source.available() == 0, "Invalid LZ4 length");
                return data;
            }
        }
    }

    static byte[] pack(int type, byte[] raw) throws IOException {
        if (type == 3) return raw;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (OutputStream compressed = switch (type) {
            case 1 -> new GZIPOutputStream(out);
            case 2 -> new DeflaterOutputStream(out);
            case 4 -> Lz4.writer(out);
            default -> throw new IOException("Unsupported codec " + type);
        }) { compressed.write(raw); }
        byte[] result = out.toByteArray();
        require(Arrays.equals(raw,unpack(type,result)), "Compression verification failed");
        return result;
    }
}
