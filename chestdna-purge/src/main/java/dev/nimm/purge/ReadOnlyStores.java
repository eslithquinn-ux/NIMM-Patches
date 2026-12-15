package dev.nimm.purge;

import java.io.*;
import java.nio.file.*;
import java.util.regex.*;
import java.util.zip.CRC32;
import static dev.nimm.purge.StackNbt.require;

/** Formats that must never go through the item rewriter. All paths are world-relative. */
final class ReadOnlyStores {
    static boolean metadata(String path) {
        return path.equals("data/lss-timestamps.bin") || path.equals("lss-lod/.lss-store.lock")
            || path.matches("lss-lod/store\\.db(-shm|-wal)?")
            || path.matches("betterdeserttemples/r\\.-?\\d+\\.-?\\d+\\.temples");
    }

    static boolean text(String path) {
        return path.equals("playerdata/bfcmod.playerdata")
            || path.matches("customperm/logs/admin-\\d{4}-\\d{2}-\\d{2}\\.jsonl")
            || path.equals("cobblemonraiddens/bosses.bin.1")
            || path.matches("portable_blueprints/(blueprints/[^/]+/[^/]+\\.bp|shared/([^/]+\\.swm|global\\.sg)"
                +"|general/(block|blueprints_tags)\\.data|server/permission/permissions\\.settings)");
    }

    private static final Pattern UNICODE = Pattern.compile("\\\\u([0-9a-fA-F]{4})");

    // Portable Blueprints can contain escaped SNBT within JSON strings. Never edit text in place.
    static boolean needsReview(Path file) throws IOException {
        if (Files.size(file) > StackNbt.LIMIT) return true;
        try {
            String text = Files.readString(file);
            for (int i=0; i<3 && text.contains("\\u"); i++) {
                text = UNICODE.matcher(text).replaceAll(m ->
                    Matcher.quoteReplacement(String.valueOf((char)Integer.parseInt(m.group(1),16))));
            }
            return text.contains("chestdna:") || text.contains("\\u") || text.indexOf(0) >= 0;
        } catch (java.nio.charset.CharacterCodingException badText) {
            return true;
        }
    }

    // Pocky-l Inventory Backups IBK3 v1. Validate the framing without decoding or changing
    // dictionary-compressed history. Item identities and restore references depend on hashes.
    static void validateFrames(Path file) throws IOException {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(file)))) {
            long left = Files.size(file);
            require(in.readInt()==0x49424b33 && in.readInt()==1,"Unknown IBK header");
            left -= 8;
            byte[] buf = new byte[16384];
            while (left > 0) {
                int length = in.readInt(), expected = in.readInt();
                require(length > 0 && length <= 64*1024*1024 && length <= left-8,"Invalid IBK frame");
                left -= length+8;
                CRC32 crc = new CRC32();
                while (length > 0) {
                    int n = Math.min(buf.length,length);
                    in.readFully(buf,0,n);
                    crc.update(buf,0,n);
                    length -= n;
                }
                require((int)crc.getValue()==expected,"IBK frame checksum mismatch");
            }
            require(left==0 && in.read()==-1,"IBK length changed");
        }
    }
}
