package dev.nimm.purge;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;
import static dev.nimm.purge.StackNbt.require;

/** Edit only occupied chunk records. Keep timestamps, codecs, order and untouched sectors. */
final class Region {
    private static final Pattern NAME = Pattern.compile("r\\.(-?\\d+)\\.(-?\\d+)\\.mca");
    private static final Pattern SABLE = Pattern.compile("r\\.(-?\\d+)\\.(-?\\d+)(?:\\.\\d+\\.slvls|\\.slvlr)");

    static boolean sable(Path path) {
        return path.getParent().endsWith("sublevels") && SABLE.matcher(path.getFileName().toString()).matches();
    }

    static void visit(Path path, Migration run) throws IOException {
        String filename = path.getFileName().toString();
        boolean sable = sable(path), pointers = filename.endsWith(".slvlr");
        int header = sable ? 4096 : 8192, unit = pointers ? 128 : 4096;
        Matcher name = (sable ? SABLE : NAME).matcher(filename);
        require(name.matches(), "Nonstandard region name");
        int rx = Math.multiplyExact(Integer.parseInt(name.group(1)),32);
        int rz = Math.multiplyExact(Integer.parseInt(name.group(2)),32);
        RandomAccessFile target = null;
        try (RandomAccessFile file = new RandomAccessFile(path.toFile(),"r")) {
            long length = file.length();
            if (length == 0) return; // empty region created before the first save
            require(length >= header && (!run.clean || length % unit == 0) && length <= 0x1000000L*unit, "Invalid region length");
            BitSet used = new BitSet();
            used.set(0,header/unit);
            for (int index = 0; index < 1024; index++) {
                file.seek(4L * index);
                int loc = file.readInt();
                if (loc == 0) continue;
                int sector = loc >>> 8, span = loc & 255;
                require(span > 0 && (long)(sector+span)*unit <= length + unit - 1
                    && used.nextClearBit(sector) == sector && used.get(sector,sector+span).isEmpty(),
                    "Overlapping or invalid sector at slot " + index);
                used.set(sector,sector+span);
                file.seek((long)sector*unit);
                int size = file.readInt();
                require(size >= 1 && size <= span*unit - 4 && (long)sector*unit + 4 + size <= length, "Invalid chunk size at slot " + index);
                int codec = file.readUnsignedByte();
                int x = rx + index%32, z = rz + index/32;
                run.chunks++;
                run.progress("Reading chunks");
                if (sable) {
                    require(codec == 0 || codec == 16,"Unknown Sable flags");
                    if (codec == 16) {
                        require(size == 1,"Ambiguous Sable external record");
                        Path dir = path.resolveSibling("r."+name.group(1)+"."+name.group(2)+".r");
                        run.sidecar(dir.resolve(index+".slvl"),0,pointers);
                        continue;
                    }
                } else if ((codec & 128) != 0) {
                    require(size == 1 && (codec & 127) != 0, "Ambiguous external chunk");
                    Path ext = path.resolveSibling("c."+x+"."+z+".mcc");
                    run.sidecar(ext, codec & 127,false);
                    continue;
                }
                byte[] bytes = new byte[size-1];
                file.readFully(bytes);
                byte[] next;
                try { next = sable ? run.sableRecord(path,bytes,pointers) : run.convert(path,codec,bytes); }
                catch (IOException error) { throw new IOException("slot "+index+": "+error,error); }
                if (next == null || !run.clean) continue;
                if (target == null) target = new RandomAccessFile(run.stage(path).toFile(),"rw");
                int needed = (next.length+5+unit-1)/unit;
                require(needed <= 255, "Recompressed chunk needs external conversion");
                if (needed > span) {
                    target.seek((long)sector*unit);
                    target.write(new byte[span*unit]);
                    sector = (int)(target.length()/unit);
                    require(sector+needed <= 0x1000000, "Region too large");
                    span = needed;
                    target.seek(index*4L);
                    target.writeInt(sector<<8 | span);
                }
                target.seek((long)sector*unit);
                target.writeInt(next.length+1);
                target.writeByte(codec);
                target.write(next);
                target.write(new byte[span*unit-next.length-5]);
            }
        } finally {
            if (target != null) target.close();
        }
    }
}
