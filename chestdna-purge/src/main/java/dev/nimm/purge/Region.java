package dev.nimm.purge;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;
import static dev.nimm.purge.StackNbt.require;

/** Edit only occupied chunk records. Keep timestamps, codecs, order and untouched sectors. */
final class Region {
    private static final Pattern NAME = Pattern.compile("r\\.(-?\\d+)\\.(-?\\d+)\\.mca");
    private static final int SECTOR = 4096;

    static void visit(Path path, Migration run) throws IOException {
        Matcher name = NAME.matcher(path.getFileName().toString());
        require(name.matches(), "Nonstandard region name");
        int rx = Math.multiplyExact(Integer.parseInt(name.group(1)),32);
        int rz = Math.multiplyExact(Integer.parseInt(name.group(2)),32);
        RandomAccessFile target = null;
        try (RandomAccessFile file = new RandomAccessFile(path.toFile(),"r")) {
            long length = file.length();
            if (length == 0) return; // empty region created before the first save
            require(length >= 8192 && (!run.clean || length % SECTOR == 0) && length <= 0x1000000L*SECTOR, "Invalid region length");
            BitSet used = new BitSet();
            used.set(0,2);
            for (int index = 0; index < 1024; index++) {
                file.seek(4L * index);
                int loc = file.readInt();
                if (loc == 0) continue;
                int sector = loc >>> 8, span = loc & 255;
                require(span > 0 && (long)(sector+span)*SECTOR <= length + SECTOR - 1
                    && used.nextClearBit(sector) == sector && used.get(sector,sector+span).isEmpty(),
                    "Overlapping or invalid sector at slot " + index);
                used.set(sector,sector+span);
                file.seek((long)sector*SECTOR);
                int size = file.readInt();
                require(size >= 1 && size <= span*SECTOR - 4 && (long)sector*SECTOR + 4 + size <= length, "Invalid chunk size at slot " + index);
                int codec = file.readUnsignedByte();
                int x = rx + index%32, z = rz + index/32;
                run.chunks++;
                run.progress("Reading chunks");
                if ((codec & 128) != 0) {
                    require(size == 1 && (codec & 127) != 0, "Ambiguous external chunk");
                    Path ext = path.resolveSibling("c."+x+"."+z+".mcc");
                    run.sidecar(ext, codec & 127);
                    continue;
                }
                byte[] bytes = new byte[size-1];
                file.readFully(bytes);
                byte[] next;
                try { next = run.convert(path,codec,bytes); }
                catch (IOException error) { throw new IOException("chunk "+x+","+z+": "+error,error); }
                if (next == null || !run.clean) continue;
                if (target == null) target = new RandomAccessFile(run.stage(path).toFile(),"rw");
                int needed = (next.length+5+SECTOR-1)/SECTOR;
                require(needed <= 255, "Recompressed chunk needs external conversion");
                if (needed > span) {
                    target.seek((long)sector*SECTOR);
                    target.write(new byte[span*SECTOR]);
                    sector = (int)(target.length()/SECTOR);
                    require(sector+needed <= 0x1000000, "Region too large");
                    span = needed;
                    target.seek(index*4L);
                    target.writeInt(sector<<8 | span);
                }
                target.seek((long)sector*SECTOR);
                target.writeInt(next.length+1);
                target.writeByte(codec);
                target.write(next);
                target.write(new byte[span*SECTOR-next.length-5]);
            }
        } finally {
            if (target != null) target.close();
        }
    }
}
