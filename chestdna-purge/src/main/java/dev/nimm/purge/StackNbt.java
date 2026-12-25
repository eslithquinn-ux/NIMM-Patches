package dev.nimm.purge;

import java.io.*;
import java.util.*;
import java.util.regex.Pattern;

/** Parse a named NBT document. Never decode a stack through a registry or reserialize retained tags. */
final class StackNbt {
    static final String KEY = "chestdna:origin";
    static final int LIMIT = 128 * 1024 * 1024;
    private static final Pattern ID = Pattern.compile("(?:[a-z0-9._-]+:)?[a-z0-9._/-]+");
    private record Cut(int from, int to) {}
    record Result(byte[] bytes, int removed) {}
    private final byte[] raw;
    private final ByteArrayInputStream stream;
    private final DataInputStream in;
    private final List<Cut> cuts = new ArrayList<>();
    private boolean blueprint;
    private int budget = 4_000_000;

    private StackNbt(byte[] raw) {
        this.raw = raw;
        stream = new ByteArrayInputStream(raw);
        in = new DataInputStream(stream);
    }

    static void require(boolean valid, String why) throws IOException {
        if (!valid) throw new IOException(why);
    }

    static Result strip(byte[] input) throws IOException {
        return strip(input,false);
    }

    static Result strip(byte[] input, boolean blueprint) throws IOException {
        StackNbt parser = new StackNbt(input);
        parser.blueprint = blueprint;
        parser.parse();
        require(!parser.blueprint,"Unrecognized Toolgun blueprint");
        if (parser.cuts.isEmpty()) return new Result(input, 0);
        ByteArrayOutputStream out = new ByteArrayOutputStream(input.length);
        int start = 0;
        for (Cut cut : parser.cuts) {
            require(cut.from >= start, "Overlapping component spans");
            out.write(input, start, cut.from - start);
            start = cut.to;
        }
        out.write(input, start, input.length - start);
        byte[] result = out.toByteArray();
        StackNbt check = new StackNbt(result);
        check.parse();
        require(check.cuts.isEmpty(), "Component survived cleanup");
        return new Result(result, parser.cuts.size());
    }

    private void parse() throws IOException {
        require(raw.length <= LIMIT && in.readUnsignedByte() == 10, "Expected named compound NBT");
        in.readUTF();
        compound(0);
        require(stream.available() == 0, "Trailing NBT bytes");
    }

    // Component maps also occur outside vanilla id/count stacks (modded filters and attachments).
    // Only accept the verified 1.03q schema, never an arbitrary item-bearing compound.
    private void compound(int depth) throws IOException {
        require(depth <= 256, "NBT nesting exceeds 256");
        Set<String> names = new HashSet<>();
        while (true) {
            int from = raw.length - stream.available();
            int type = in.readUnsignedByte();
            if (type == 0) break;
            require(--budget >= 0, "NBT tag limit");
            String key = in.readUTF();
            require(names.add(key), "Duplicate NBT key");
            if (blueprint && depth == 0 && key.equals("format")) {
                require(type == 8 && in.readUTF().matches("enxv_aeronautics_plot_print_v[89]"),"Unknown Toolgun format");
                blueprint = false;
            } else if (key.equals(KEY) || key.equals("!" + KEY)) {
                require(type == 10,"Unexpected ChestDNA component type");
                origin(key.startsWith("!"));
                cuts.add(new Cut(from, raw.length - stream.available()));
            } else value(type, depth + 1);
        }
    }

    // 1.03q ItemOrigin.CODEC. Refuse unknown fields rather than discard possible nested data.
    private void origin(boolean removed) throws IOException {
        Set<String> seen = new HashSet<>();
        for (int type; (type = in.readUnsignedByte()) != 0;) {
            String name = in.readUTF();
            require(!removed && seen.add(name), "Invalid origin patch");
            switch (name) {
                case "source","dimension","detail","biome","structure" ->
                    require(type == 8 && ID.matcher(in.readUTF()).matches(), "Invalid origin resource");
                case "discoverer" -> { require(type == 8,"Invalid discoverer"); in.readUTF(); }
                case "time" -> { require(type == 4,"Invalid origin time"); in.readLong(); }
                case "pos" -> {
                    require((type == 11 || (type == 9 && in.readByte() == 3)) && length() == 3, "Invalid origin position");
                    in.skipNBytes(12);
                }
                default -> throw new IOException("Unknown ChestDNA origin field: "+name);
            }
        }
        require(removed || seen.contains("source"),"Origin missing source");
    }

    private int length() throws IOException {
        int n = in.readInt();
        require(n >= 0 && n <= stream.available(), "Invalid NBT array/list length");
        return n;
    }

    private void value(int type, int depth) throws IOException {
        require(depth <= 256, "NBT nesting exceeds 256");
        switch (type) {
            case 1 -> in.skipNBytes(1);
            case 2 -> in.skipNBytes(2);
            case 3, 5 -> in.skipNBytes(4);
            case 4, 6 -> in.skipNBytes(8);
            case 7 -> in.skipNBytes(length());
            case 8 -> in.readUTF();
            case 9 -> {
                int item = in.readUnsignedByte(), n = length();
                require(item <= 12 && (item != 0 || n == 0) && n <= budget, "Invalid NBT list");
                budget -= n;
                for (int i = 0; i < n; i++) value(item, depth + 1);
            }
            case 10 -> compound(depth);
            case 11 -> in.skipNBytes(4L * length());
            case 12 -> in.skipNBytes(8L * length());
            default -> throw new IOException("Unsupported tag " + type);
        }
    }
}
