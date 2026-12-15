package dev.nimm.purge;

import java.io.*;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.*;
import java.util.*;
import java.util.function.Consumer;
import static java.nio.file.LinkOption.NOFOLLOW_LINKS;
import static java.nio.file.StandardOpenOption.*;
import static java.nio.file.StandardCopyOption.*;
import static dev.nimm.purge.StackNbt.require;

/** The same offline engine is used by the shutdown listener and standalone Java launcher. */
public final class Migration {
    private static final String PENDING = "RECOVERY_REQUIRED";
    private static final String REPORT = "status.txt";
    final boolean clean;
    private final Set<Path> external = new HashSet<>();
    private boolean verifying;
    private final Set<Path> sidecars = new HashSet<>();
    private final Map<Path,Change> changes = new LinkedHashMap<>();
    private final Path world, root, run;
    private long files, removed, copied, lastProgress;
    private final List<String> unsupported = new ArrayList<>();
    private final Consumer<String> notify;
    long chunks;

    private static final class Change {
        int removed;
        int codec;
        String before, after;
    }

    private Migration(Path world, boolean clean, Consumer<String> notify) {
        this.notify = notify;
        this.clean = clean;
        this.world = world;
        root = reports(world);
        run = root.resolve(System.currentTimeMillis()+"-"+UUID.randomUUID());
    }

    private static Path reports(Path world) {
        Path path = world.toAbsolutePath().normalize();
        return path.resolveSibling(path.getFileName()+".chestdnapurge");
    }

    static String status(Path world) throws IOException {
        Path dir = reports(world);
        require(!Files.isSymbolicLink(dir),"Unsafe report path");
        require(Files.notExists(dir.resolve(PENDING),NOFOLLOW_LINKS),"Interrupted commit. Restore backups per "+dir.resolve(PENDING));
        Path last = dir.resolve(REPORT);
        if (Files.notExists(last,NOFOLLOW_LINKS)) return "No previous run.";
        require(Files.isRegularFile(last,NOFOLLOW_LINKS) && Files.size(last) < 32768,"Invalid status file");
        return Files.readString(last);
    }

    public static void main(String[] args) throws Exception {
        if (args.length == 2 && (args[0].equals("status") || args[0].equals("report"))) {
            System.out.println(status(Path.of(args[1])));
            return;
        }
        boolean clean = args.length == 3 && args[0].equals("start") && args[1].equals("confirm");
        require(clean || args.length == 2 && args[0].equals("scan"),
            "Usage: java -jar <jar> scan|status|report|start confirm <world-directory>");
        System.out.println(execute(Path.of(args[args.length-1]),clean));
    }

    static String preview(Path world, Consumer<String> notify) throws IOException {
        require(world.toRealPath().equals(world),"Unexpected world path");
        status(world);
        return new Migration(world,false,notify).perform();
    }

    static String execute(Path directory, boolean clean) throws IOException {
        Path world = directory.toAbsolutePath().normalize();
        require(world.getParent() != null && world.toRealPath().equals(world),"Use the real world path, without symlinks");
        Path lockPath = world.resolve("session.lock");
        require(Files.isRegularFile(world.resolve("level.dat"),NOFOLLOW_LINKS)
            && Files.isRegularFile(lockPath,NOFOLLOW_LINKS),"Missing level.dat or session.lock");
        try (FileChannel channel = FileChannel.open(lockPath,WRITE,NOFOLLOW_LINKS);
             var lock = channel.tryLock()) {
            require(lock != null,"World is in use");
            status(world);
            return new Migration(world,clean,System.out::println).perform();
        } catch (java.nio.channels.OverlappingFileLockException busy) {
            throw new IOException("World already locked",busy);
        }
    }

    void progress(String phase) throws IOException {
        if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException("Interrupted during "+phase);
        long now = System.nanoTime();
        if (now - lastProgress < 5_000_000_000L) return;
        lastProgress = now;
        String line = phase + ". Files " + files + ", chunks " + chunks + ", markers " + removed + ", backed up " + copied;
        notify.accept(line);
        publish(line+" — "+run);
    }

    private String perform() throws IOException {
        Files.createDirectories(run);
        String mode = clean ? "PURGE" : "SCAN";
        publish(mode+" in progress. "+run);
        try {
            inspect();
            if (clean && !changes.isEmpty()) {
                verifyStaged();
                backup();
            }
            StringBuilder manifest = new StringBuilder("markers\toriginalSHA256\tcleanSHA256\tpath\n");
            changes.forEach((path,c) -> manifest.append(c.removed).append('\t').append(c.before)
                .append('\t').append(clean ? c.after : "-").append('\t').append(world.relativize(path)).append('\n'));
            writeNew(run.resolve("changes.tsv"),manifest.toString());
            if (!unsupported.isEmpty()) writeNew(run.resolve("unsupported.txt"),String.join("\n",unsupported)+"\n");
            if (clean && !changes.isEmpty()) commit();
            String summary = mode+(unsupported.isEmpty() ? " OK. " : " PARTIAL. ")+files+" files, "+chunks+" chunks, "
                +changes.size()+" affected files, "+removed+" markers "+(clean ? "removed" : "found")
                +", "+unsupported.size()+" unsupported. "+run;
            publish(summary);
            return summary;
        } catch (Exception failure) {
            String error = mode+" FAILED. "+failure+" See "+run;
            Thread.interrupted(); // Let the final report reach disk even on cancellation.
            try { publish(error); } catch (IOException e) { failure.addSuppressed(e); }
            throw new IOException(error,failure);
        }
    }

    private void inspect() throws IOException {
        Files.walkFileTree(world,new SimpleFileVisitor<>() {
            @Override public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                if (dir.equals(world.resolve("datapacks")) || dir.equals(world.resolve("serverconfig")))
                    return FileVisitResult.SKIP_SUBTREE; // not saved item data
                return FileVisitResult.CONTINUE;
            }
            @Override public FileVisitResult visitFile(Path file,BasicFileAttributes attrs) throws IOException {
                require(attrs.isRegularFile(),"Refusing link/special file "+file);
                if (file.equals(world.resolve("session.lock"))) return FileVisitResult.CONTINUE;
                require(world.relativize(file).toString().chars().noneMatch(Character::isISOControl),"Unsafe filename");
                files++;
                progress("Inspecting saved files");
                try {
                    String name = file.getFileName().toString();
                    if (name.endsWith(".mca")) Region.visit(file,Migration.this);
                    else if (name.endsWith(".mcc")) sidecars.add(file);
                    else if (name.matches(".*\\.(dat|nbt|dat_old|nbt_old)(\\.old|\\.bak)?")) single(file,0);
                    else if (name.matches(".*\\.(json|snbt|txt|toml|json5|mcmeta|properties)(\\.old|\\.bak)?")) {
                        if (attrs.size() > StackNbt.LIMIT || Files.readString(file).contains(StackNbt.KEY))
                            unsupported.add("Text with marker or oversized text\t"+world.relativize(file));
                    } else if (!name.equals("icon.png")) unsupported.add("Unknown format\t"+world.relativize(file));
                } catch (Exception e) { throw new IOException(world.relativize(file)+": "+e,e); }
                return FileVisitResult.CONTINUE;
            }
        });
        sidecars.removeAll(external);
        require(sidecars.isEmpty(),"Orphan external chunk "+sidecars.stream().findFirst().orElse(null));
    }

    // Reopen complete staged files before backing up or moving any originals.
    private void verifyStaged() throws IOException {
        verifying = true;
        long total = chunks;
        external.clear();
        try {
            for (var entry : changes.entrySet()) {
                Path next = copyPath("staged",entry.getKey());
                if (next.toString().endsWith(".mca")) Region.visit(next,this);
                else single(next,entry.getValue().codec);
            }
        } finally {
            verifying = false;
            chunks = total;
        }
    }

    void sidecar(Path file,int codec) throws IOException {
        if (verifying) return; // Modified sidecars are verified independently.
        require(external.add(file), "Duplicate external chunk");
        single(file,codec);
    }

    void single(Path path,int codec) throws IOException {
        require(Files.isRegularFile(path,NOFOLLOW_LINKS) && Files.size(path) <= StackNbt.LIMIT,
            "Missing, linked or oversized NBT "+path);
        byte[] bytes = Files.readAllBytes(path);
        byte[] next = convert(path,codec == 0 ? Compression.detect(bytes) : codec,bytes);
        if (clean && next != null) {
            changes.get(path).codec = codec;
            Files.write(stage(path),next,TRUNCATE_EXISTING);
        }
    }

    byte[] convert(Path path,int codec,byte[] compressed) throws IOException {
        byte[] raw = Compression.unpack(codec,compressed);
        StackNbt.Result result = StackNbt.strip(raw);
        if (result.removed() == 0) return null;
        require(!verifying,"Component remains in staged output: "+path);
        Change change = changes.get(path);
        if (change == null) {
            change = new Change();
            change.before = hash(path);
            changes.put(path,change);
        }
        change.removed = Math.addExact(change.removed,result.removed());
        removed = Math.addExact(removed,result.removed());
        return clean ? Compression.pack(codec,result.bytes()) : null;
    }

    private Path copyPath(String dir,Path file) { return run.resolve(dir).resolve(world.relativize(file)); }

    Path stage(Path file) throws IOException {
        Path next = copyPath("staged",file);
        Files.createDirectories(next.getParent());
        return Files.copy(file,next,COPY_ATTRIBUTES,NOFOLLOW_LINKS);
    }

    private static String hash(Path file) throws IOException {
        try {
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            try (var in = new DigestInputStream(Files.newInputStream(file,NOFOLLOW_LINKS),sha)) {
                in.transferTo(OutputStream.nullOutputStream());
            }
            return HexFormat.of().formatHex(sha.digest());
        } catch (NoSuchAlgorithmException e) { throw new AssertionError(e); }
    }

    private static void force(Path path) throws IOException {
        try (FileChannel ch = FileChannel.open(path,WRITE,NOFOLLOW_LINKS)) { ch.force(true); }
    }

    private static void writeNew(Path path,String text) throws IOException {
        Files.writeString(path,text,CREATE_NEW);
        force(path);
    }

    private void publish(String text) throws IOException {
        Path tmp = run.resolve(UUID.randomUUID()+".tmp");
        writeNew(tmp,text);
        Files.move(tmp,root.resolve(REPORT),ATOMIC_MOVE,REPLACE_EXISTING);
    }

    // Copy the entire closed world, including untouched files, configs and unsupported stores.
    // The transient session lock is never copied or opened a second time.
    private void backup() throws IOException {
        Files.walkFileTree(world,new SimpleFileVisitor<>() {
            @Override public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                Files.createDirectories(copyPath("backup",dir));
                return FileVisitResult.CONTINUE;
            }

            @Override public FileVisitResult visitFile(Path file,BasicFileAttributes attrs) throws IOException {
                require(attrs.isRegularFile(),"Cannot back up link/special file "+file);
                if (file.equals(world.resolve("session.lock"))) return FileVisitResult.CONTINUE;
                progress("Verifying world backup");
                Path copy = copyPath("backup",file);
                Files.copy(file,copy,COPY_ATTRIBUTES,NOFOLLOW_LINKS);
                force(copy);
                String original = hash(file);
                require(hash(copy).equals(original),"Backup mismatch: "+file);
                Change c = changes.get(file);
                if (c != null) {
                    Path next = copyPath("staged",file);
                    require(Files.getFileStore(next).equals(Files.getFileStore(file)),"Different filesystems: "+file);
                    force(next);
                    c.after = hash(next);
                    require(original.equals(c.before) && !c.before.equals(c.after),"Source changed: "+file);
                }
                copied++;
                return FileVisitResult.CONTINUE;
            }
        });
        for (Change c : changes.values()) require(c.after != null,"Missing file during backup");
        writeNew(run.resolve("BACKUP_VERIFIED"),copied+" files verified. Session lock excluded.\n");
    }

    // Only atomic replacements after a successful whole-world pass and verified backups.
    private void commit() throws IOException {
        Path marker = root.resolve(PENDING);
        writeNew(marker,run+"\nWith the server stopped, restore backup/ over "+world+
            " preserving paths. Verify changes.tsv original SHA-256 values before removing this marker.\n");
        List<Path> replaced = new ArrayList<>();
        try {
            for (var entry : changes.entrySet()) {
                Path file = entry.getKey();
                progress("Applying verified changes");
                Change c = entry.getValue();
                Path next = copyPath("staged",file);
                require(hash(file).equals(c.before) && hash(next).equals(c.after),"Changed during migration: "+file);
                Files.move(next,file,ATOMIC_MOVE,REPLACE_EXISTING);
                replaced.add(file);
                require(hash(file).equals(c.after),"Replacement hash mismatch: "+file);
            }
            Files.delete(marker);
        } catch (Exception problem) {
            Thread.interrupted(); // Rollback must complete before returning.
            boolean restored = true;
            for (Path file : replaced.reversed()) {
                try {
                    Path tmp = copyPath("staged",file);
                    Files.copy(copyPath("backup",file),tmp,COPY_ATTRIBUTES);
                    force(tmp);
                    require(hash(tmp).equals(changes.get(file).before),"Bad rollback backup: "+file);
                    Files.move(tmp,file,ATOMIC_MOVE,REPLACE_EXISTING);
                    require(hash(file).equals(changes.get(file).before),"Rollback mismatch");
                } catch (Exception undo) { restored = false; problem.addSuppressed(undo); }
            }
            if (restored) Files.delete(marker);
            throw new IOException(restored ? "Rolled back: "+problem : "RESTORE REQUIRED: "+marker,problem);
        }
    }
}
