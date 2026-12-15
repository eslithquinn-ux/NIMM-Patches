package dev.nimm.purge;

import java.io.*;
import java.nio.*;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.util.*;
import net.minecraft.nbt.*;

public final class PreservationTest {
    private static int checks;
    private static void test(boolean ok,String name) {
        if (!ok) throw new AssertionError(name);
        checks++;
    }

    static CompoundTag item(boolean tagged,int count) {
        CompoundTag stack = new CompoundTag(), components = new CompoundTag(), origin = new CompoundTag();
        origin.putString("source","chestdna:loot");
        origin.putIntArray("pos",new int[]{-1,240,-33001});
        origin.putLong("time",1234);
        origin.putString("discoverer","✦ Keep");
        stack.putString("id","minecraft:diamond");
        stack.putInt("Slot",17);
        stack.putInt("count",count);
        components.putString("minecraft:custom_name","\"unchanged\"");
        if (tagged) components.put(StackNbt.KEY,origin);
        stack.put("components",components);
        return stack;
    }

    static byte[] doc(boolean tagged) throws IOException {
        var root = new CompoundTag();
        root.putString("display","chestdna:origin is ordinary text here");
        root.putLongArray("uuid",new long[]{-1,1234567});
        root.putByteArray("other",new byte[]{0,3,-4});
        root.put("inventory",item(tagged,1000000));
        var slots = new ListTag();
        var outer = item(tagged,1);
        outer.putString("id","minecraft:shulker_box");
        var inner = item(tagged,64);
        var slot = new CompoundTag();
        slot.putInt("slot",5);
        slot.put("item",inner);
        slots.add(slot);
        outer.getCompound("components").put("minecraft:container",slots);
        root.put("nested",outer);
        return encode(root);
    }

    static byte[] encode(CompoundTag root) throws IOException {
        var out = new ByteArrayOutputStream();
        NbtIo.write(root,new DataOutputStream(out));
        return out.toByteArray();
    }

    static Path put(Path world,String name,byte[] content) throws IOException {
        Path file=world.resolve(name);
        Files.createDirectories(file.getParent());
        Files.write(file,content);
        return file;
    }

    static Path world() throws IOException {
        Path dir=Files.createTempDirectory(Path.of(".").toAbsolutePath().normalize(),"world-");
        put(dir,"session.lock",new byte[]{1,2});
        put(dir,"level.dat",Compression.pack(1,doc(false)));
        return dir;
    }

    static void denied(Path dir,Path item,String label) throws IOException {
        byte[] before=Files.readAllBytes(item);
        try { Migration.execute(dir,true); throw new AssertionError(label); }
        catch (IOException expected) { test(Arrays.equals(before,Files.readAllBytes(item)),label); }
    }

    // Sable's location table is 4 KiB for both 128-byte pointer and 4096-byte plot sectors.
    private static byte[] sable(int unit, int flags, byte[] payload) {
        ByteBuffer data=ByteBuffer.allocate(4096+unit);
        data.putInt(7*4,(4096/unit)<<8|1);
        data.position(4096).putInt(payload.length+1).put((byte)flags).put(payload);
        return data.array();
    }

    private static void moddedStores(byte[] raw,byte[] plain) throws IOException {
        Path dir=world();
        String levels="dimensions/nimm/test/sublevels/r.-5.8";
        CompoundTag links=new CompoundTag();
        links.putIntArray("pointers",new int[]{0,1234,-1});
        byte[] pointers=sable(128,0,Compression.pack(1,encode(links)));
        Path ptr=put(dir,levels+".slvlr",pointers);
        byte[] plotBytes=sable(4096,0,Compression.pack(1,raw));
        Path plot=put(dir,levels+".0.slvls",plotBytes);
        byte[] stub=sable(4096,16,new byte[0]);
        Path remote=put(dir,"DIM1/sublevels/r.1.2.3.slvls",stub);
        Path side=put(dir,"DIM1/sublevels/r.1.2.r/7.slvl",raw);
        Path pasture=put(dir,"pokemon/cobbreeding/pastures",plain);
        Path breed=put(dir,"pokemon/cobbreeding/af/"+UUID.randomUUID(),raw);
        String archive="enxv_aeronautics_server_structures/"+UUID.randomUUID()+"/ship.excraft";
        CompoundTag bp=new CompoundTag();
        bp.putString("format","enxv_aeronautics_plot_print_v9");
        bp.put("plot",item(true,1234));
        Path ship=put(dir,archive,Compression.pack(1,encode(bp)));
        byte[] ibkFrame=Compression.pack(2,raw);
        var crc=new java.util.zip.CRC32();
        crc.update(ibkFrame);
        byte[] log=ByteBuffer.allocate(16+ibkFrame.length).putInt(0x49424b33).putInt(1)
            .putInt(ibkFrame.length).putInt((int)crc.getValue()).put(ibkFrame).array();
        Path history=put(dir,"inventorybackups/flows/2026-02-01.ibk",log);
        Path index=put(dir,"inventorybackups/index.dat",raw);
        for (String path:List.of("lss-lod/.lss-store.lock","lss-lod/store.db","lss-lod/store.db-shm",
                "lss-lod/store.db-wal","data/lss-timestamps.bin","betterdeserttemples/r.-10.1.temples",
                "playerdata/bfcmod.playerdata","cobblemonraiddens/bosses.bin.1","customperm/logs/admin-2026-12-03.jsonl",
                "portable_blueprints/general/block.data","portable_blueprints/server/permission/permissions.settings",
                "portable_blueprints/shared/global.sg","portable_blueprints/shared/example.swm",
                "portable_blueprints/blueprints/owner/sample.bp")) put(dir,path,new byte[]{123,125});
        String preview=Migration.execute(dir,false);
        test(preview.contains("10 markers found") && preview.contains("3 known index markers")
            && preview.contains("0 unsupported."),preview);
        test(Arrays.equals(plotBytes,Files.readAllBytes(plot)) && Arrays.equals(raw,Files.readAllBytes(side)),"dry run Sable");
        String report=Migration.execute(dir,true);
        test(report.contains("ARCHIVES PRESERVED") && report.contains("10 markers removed"),report);
        Path output=Path.of(report.substring(report.indexOf("unsupported. ")+13));
        test(Files.readString(output.resolve("preserved.tsv")).contains("\tinventorybackups/index.dat\n"),"archive manifest");
        test(!Files.readString(output.resolve("changes.tsv")).contains("inventorybackups/"),"archives protected");
        test(Arrays.equals(log,Files.readAllBytes(history)) && Arrays.equals(raw,Files.readAllBytes(index)),"IBK and index intact");
        test(Arrays.equals(pointers,Files.readAllBytes(ptr)) && Arrays.equals(stub,Files.readAllBytes(remote)),"Sable references preserved");
        test(Arrays.equals(plain,Files.readAllBytes(side)),"Sable external");
        test(Arrays.equals(sable(4096,0,Compression.pack(1,plain)),Files.readAllBytes(plot)),"Sable plot codec, size and padding");
        test(Arrays.equals(plain,Files.readAllBytes(breed)) && Arrays.equals(plain,Files.readAllBytes(pasture)),"Cobbreeding saves");
        bp.put("plot",item(false,1234));
        test(Arrays.equals(encode(bp),Compression.unpack(1,Files.readAllBytes(ship))),"Toolgun payload");
        test(Migration.execute(dir,true).contains("0 markers removed"),"modded repeat pass");
        log[12]^=1;
        Files.write(history,log);
        put(dir,"portable_blueprints/blueprints/user/test.bp","{\"nbt\":\"chestdna\\u003aorigin\"}".getBytes());
        put(dir,"other/store.db",raw);
        put(dir,"unknown.bp",raw);
        test(Migration.execute(dir,false).contains("4 unsupported."),"CRC, escaped SNBT, unrelated extensions");
        test(Arrays.equals(log,Files.readAllBytes(history)),"damaged history left alone");
        Path bad=world();
        Path keep=put(bad,"good.dat",raw);
        Path file=put(bad,levels+".0.slvls",sable(4096,17,raw));
        denied(bad,keep,"Sable unknown flags");
        Files.write(file,stub);
        denied(bad,keep,"missing Sable external");
        put(bad,levels+".r/7.slvl",raw);
        put(bad,levels+".1.slvls",stub);
        denied(bad,keep,"ambiguous external pointers");
        Path invalid=world();
        Path stop=put(invalid,"player.dat",raw);
        put(invalid,levels+".slvlr",sable(128,0,encode(item(false,1))));
        denied(invalid,stop,"pointer schema");
        put(invalid,levels+".slvlr",pointers);
        put(invalid,archive,raw);
        denied(invalid,stop,"unrecognized Toolgun format");
        bp.putString("format","enxv_aeronautics_plot_print_v10");
        put(invalid,archive,encode(bp));
        denied(invalid,stop,"future Toolgun format");
    }

    private static void blockedStartup(Path dir,String why) throws IOException {
        try {
            Migration.startupLocked(dir,line -> {});
            throw new AssertionError("Expected startup refusal: "+why);
        } catch (IOException expected) {
            test(expected.getMessage().contains(why),expected.toString());
        }
    }

    private static void startup(byte[] raw,byte[] plain) throws IOException {
        Path dir=world(), reports=Migration.reports(dir);
        Path item=put(dir,"playerdata/player.dat",raw);
        Path once=reports.resolve("START_ONCE.txt"), active=reports.resolve("STARTED.txt");
        var messages=new ArrayList<String>();
        Migration.startupLocked(dir,messages::add);
        test(messages.isEmpty() && Files.notExists(reports),"ordinary startup does nothing");
        Files.createDirectories(reports);
        Files.writeString(reports.resolve("status.txt"),"Reading chunks. Old interrupted preview");
        Migration.startupLocked(dir,messages::add);
        test(messages.isEmpty() && Arrays.equals(Files.readAllBytes(item),raw),"old progress never authorizes a purge");
        Migration.queue(dir);
        test(Files.readString(once).strip().equals("start confirm") && Files.notExists(active),"durable queue");
        test(Arrays.equals(Files.readAllBytes(item),raw),"queue does not migrate");
        try { Migration.queue(dir); throw new AssertionError("duplicate request"); }
        catch (IOException expected) { test(expected.getMessage().contains("Pending startup purge"),"prevent duplicate queue"); }
        denied(dir,item,"standalone clean cannot race a queued purge");
        Path recovery=Files.writeString(reports.resolve("RECOVERY_REQUIRED"),"interrupted commit");
        blockedStartup(dir,"Interrupted commit");
        test(Files.exists(once) && Files.notExists(active),"recovery before claim");
        Files.delete(recovery);
        try (FileChannel ch=FileChannel.open(dir.resolve("session.lock"),StandardOpenOption.WRITE);
             var held=ch.lock()) {
            Migration.startupLocked(dir,messages::add);
            test(held.isValid(),"existing server lock");
        }
        test(Files.notExists(once) && Files.notExists(active),"consumed once");
        test(Arrays.equals(Files.readAllBytes(item),plain),"migrated before open");
        String report=Migration.idleStatus(dir);
        test(report.startsWith("PURGE OK.") && messages.getLast().equals(report),"startup status");
        Path run=Path.of(report.substring(report.indexOf("unsupported. ")+13));
        test(Files.isRegularFile(run.resolve("BACKUP_VERIFIED"))
            && Arrays.equals(Files.readAllBytes(run.resolve("backup/playerdata/player.dat")),raw),"startup backup");
        Files.write(item,raw);
        Migration.startupLocked(dir,messages::add);
        test(Arrays.equals(Files.readAllBytes(item),raw) && report.equals(Migration.status(dir)),"restart cannot repeat request");
        Files.writeString(once,"confirm");
        blockedStartup(dir,"Invalid startup request");
        Files.delete(once);
        Files.createSymbolicLink(once,item);
        blockedStartup(dir,"Invalid startup request");
        Files.delete(once);
        Files.writeString(once,"start confirm\r\n");
        Path malformed=put(dir,"bad.dat",new byte[]{0,0});
        blockedStartup(dir,"PURGE FAILED");
        test(Files.notExists(once) && Files.isRegularFile(active) && Arrays.equals(raw,Files.readAllBytes(item)),
            "failure preserves items and marks interrupted request");
        Files.delete(malformed);
        blockedStartup(dir,"Previous startup purge");
        test(Migration.status(dir).startsWith("PURGE FAILED"),"blocked retry preserves diagnosis");
        Files.move(active,once);
        Migration.startupLocked(dir,messages::add);
        test(Arrays.equals(plain,Files.readAllBytes(item)),"explicit file-manager retry");
    }

    public static void main(String[] args) throws Exception {
        byte[] raw=doc(true), plain=doc(false);
        var result=StackNbt.strip(raw);
        test(result.removed()==3,"marker counts");
        test(Arrays.equals(result.bytes(),plain),"only removed origin bytes");
        Path dir=world();
        Path player=put(dir,"playerdata/"+UUID.randomUUID()+".dat",Compression.pack(1,raw));
        Path prev=put(dir,"playerdata/player.dat_old",Compression.pack(1,raw));
        Path saved=put(dir,"data/sophisticatedbackpacks.dat",Compression.pack(2,raw));
        Path structures=put(dir,"generated/test/structures/museum.nbt",raw);
        Path untouched=put(dir,"level.dat_old",Compression.pack(1,plain));
        byte[] original=Files.readAllBytes(untouched);
        ByteBuffer buffer=ByteBuffer.allocate(4096*8);
        for (int codec=1;codec<=4;codec++) {
            byte[] bytes=Compression.pack(codec,raw);
            buffer.putInt((codec-1)*4,(codec+1)*256+1);
            buffer.position((codec+1)*4096).putInt(bytes.length+1).put((byte)codec).put(bytes);
        }
        buffer.putInt(16,6*256+1).position(6*4096).putInt(1).put((byte)130);
        buffer.putInt(20,7*256+1).position(7*4096).putInt(plain.length+1).put((byte)3).put(plain);
        String folder="dimensions/example/custom/region/";
        Path region=put(dir,folder+"r.-2.1.mca",buffer.array());
        Path ext=put(dir,folder+"c.-60.32.mcc",Compression.pack(2,raw));
        Path entities=put(dir,"DIM-1/entities/r.0.0.mca",Arrays.copyOf(buffer.array(),32768));
        Path other=put(dir,"DIM-1/entities/c.4.0.mcc",Compression.pack(2,raw));
        Path end=put(dir,"DIM1/data/example.dat",raw);
        try (FileChannel lock=FileChannel.open(dir.resolve("session.lock"),StandardOpenOption.WRITE);
             var held=lock.lock()) { denied(dir,player,"live lock"); }
        Map<Path,byte[]> before=new HashMap<>();
        for (Path p: List.of(player,prev,saved,structures,region,ext,entities,other,end)) before.put(p,Files.readAllBytes(p));
        Path config=put(dir,"serverconfig/sample.toml",new byte[]{1,2});
        String scan=Migration.execute(dir,false);
        test(!Files.exists(Path.of(scan.substring(scan.indexOf("unsupported. ")+13)).resolve("backup")),"no scan backup");
        test(scan.contains("45 markers"),scan);
        for (var e:before.entrySet()) test(Arrays.equals(e.getValue(),Files.readAllBytes(e.getKey())),"dry run");
        String clean=Migration.execute(dir,true);
        test(clean.contains("45 markers") && clean.contains("9 affected files"),clean);
        Path backup=Path.of(clean.substring(clean.indexOf("unsupported. ")+13)).resolve("backup");
        for (var extra:List.of(untouched,config,dir.resolve("level.dat")))
            test(Files.mismatch(extra,backup.resolve(dir.relativize(extra)))==-1,"full backup");
        test(Files.exists(backup.resolveSibling("BACKUP_VERIFIED")),"backup verified");
        for (var e:before.entrySet()) test(Arrays.equals(e.getValue(),Files.readAllBytes(backup.resolve(dir.relativize(e.getKey())))),"backup");
        test(Arrays.equals(original,Files.readAllBytes(untouched)),"untouched file");
        test(Arrays.equals(plain,Compression.unpack(1,Files.readAllBytes(player))),"offline player");
        test(Arrays.equals(plain,Compression.unpack(2,Files.readAllBytes(ext))),"external");
        ByteBuffer after=ByteBuffer.wrap(Files.readAllBytes(region));
        for (int codec=1;codec<=4;codec++) {
            after.position((codec+1)*4096);
            byte[] encoded=new byte[after.getInt()-1];
            test(after.get()==codec,"codec");
            after.get(encoded);
            test(Arrays.equals(plain,Compression.unpack(codec,encoded)),"region contents");
        }
        test(Arrays.equals(buffer.array(),7*4096,8*4096,after.array(),7*4096,8*4096),"unchanged sector");
        test(Migration.execute(dir,true).contains("0 affected files"),"idempotent");
        Path live=world();
        ByteBuffer open=ByteBuffer.allocate(8192+5+raw.length);
        open.putInt(513).position(8192).putInt(1+raw.length).put((byte)3).put(raw);
        Path unpadded=put(live,"region/r.0.0.mca",open.array());
        test(Migration.preview(live,x -> {}).contains("3 markers found"),"live unpadded final sector");
        denied(live,unpadded,"no rewrite until world closes");
        Files.write(unpadded,Arrays.copyOf(open.array(),open.capacity()-1));
        try { Migration.preview(live,x -> {}); throw new AssertionError("truncated chunk"); }
        catch (IOException expected) { test(expected.getMessage().contains("Invalid chunk size"),"truncated chunk"); }
        Path bad=world();
        Path keep=put(bad,"playerdata/test.dat",raw);
        put(bad,"data/bad.dat",new byte[]{10,0,0,5});
        denied(bad,keep,"malformed NBT");
        put(bad,"data/bad.dat",plain);
        ByteBuffer invalid=ByteBuffer.wrap(buffer.array().clone());
        invalid.put(8196,(byte)127);
        put(bad,"region/r.-2.1.mca",invalid.array());
        denied(bad,keep,"unknown codec");
        invalid.put(8196,(byte)1).putInt(4,513);
        put(bad,"region/r.-2.1.mca",invalid.array());
        denied(bad,keep,"overlap");
        Path bad2=world();
        Path keep2=put(bad2,"data/ok.dat",raw);
        put(bad2,"other.sqlite",new byte[16]);
        String partial=Migration.execute(bad2,true);
        test(partial.contains("PARTIAL") && partial.contains("1 unsupported"),"unknown storage reported");
        test(Arrays.equals(plain,Files.readAllBytes(keep2)) && Files.size(bad2.resolve("other.sqlite"))==16,"opaque store preserved");
        Path bad3=world();
        Path intact=put(bad3,"playerdata/test.dat",raw);
        var unrecognized=item(true,1);
        unrecognized.getCompound("components").getCompound(StackNbt.KEY).putString("extra","unknown");
        put(bad3,"data/weird.dat",encode(unrecognized));
        denied(bad3,intact,"unrecognized origin");
        unrecognized=item(true,1);
        unrecognized.getCompound("components").getCompound(StackNbt.KEY).put("Items",item(false,1));
        put(bad3,"data/weird.dat",encode(unrecognized));
        denied(bad3,intact,"ambiguous nested item");
        var negative=item(false,1);
        negative.getCompound("components").put("!"+StackNbt.KEY,new CompoundTag());
        test(Arrays.equals(StackNbt.strip(encode(negative)).bytes(),encode(item(false,1))),"negative patch");
        byte[] badCrc=Compression.pack(1,raw);
        badCrc[badCrc.length-8]^=1;
        put(bad3,"data/weird.dat",badCrc);
        denied(bad3,intact,"corrupt gzip");
        Path bad4=world();
        Path originalFile=put(bad4,"data/sophisticatedstorage.dat",raw);
        put(bad4,"data/custom.json","{\"chestdna:origin\":{}}".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        test(Migration.execute(bad4,false).contains("1 unsupported"),"unexpected JSON payload");
        Files.createDirectories(bad4.resolveSibling(bad4.getFileName()+".chestdnapurge"));
        Files.writeString(bad4.resolveSibling(bad4.getFileName()+".chestdnapurge").resolve("RECOVERY_REQUIRED"),"interrupted");
        denied(bad4,originalFile,"interrupted transaction");
        var components=item(true,1).getCompound("components");
        components.put("!"+StackNbt.KEY,new CompoundTag());
        components.put("!minecraft:damage",new CompoundTag());
        var pokemon=new CompoundTag();
        pokemon.putString("Species","cobblemon:jirachi");
        pokemon.putIntArray("IVs",new int[]{31,18,0,31,17,31});
        pokemon.putUUID("UUID",UUID.randomUUID());
        pokemon.put("HeldItem",item(true,1));
        pokemon.put("accessories",components);
        var pokeBytes=encode(pokemon);
        var migrated=StackNbt.strip(pokeBytes);
        test(migrated.removed()==3,"bare map, positive and negative patch");
        components.remove("!"+StackNbt.KEY);
        components.remove(StackNbt.KEY);
        pokemon.put("HeldItem",item(false,1));
        test(Arrays.equals(migrated.bytes(),encode(pokemon)),"Pokemon, accessories and unrelated removal preserved");
        Path cancelled=world();
        Path safe=put(cancelled,"pokemon/pc.dat",pokeBytes);
        Thread.currentThread().interrupt();
        denied(cancelled,safe,"interrupted pass");
        Thread.interrupted();
        Path link=cancelled.resolve("datapacks/link");
        Files.createDirectories(link.getParent());
        Files.createSymbolicLink(link,safe);
        denied(cancelled,safe,"unsafe full backup refused");
        Files.delete(link);
        test(Migration.execute(cancelled,true).contains("3 markers removed"),"retry after backup failure");
        test(Arrays.equals(Files.readAllBytes(safe),migrated.bytes()),"retry successful");
        moddedStores(raw,plain);
        startup(raw,plain);
        System.out.println("Preservation checks passed: "+checks);
    }
}
