package nimmerland.createguard.mixin;

import com.google.common.collect.ListMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.Multimaps;
import com.google.common.collect.Table;
import com.google.common.collect.Tables;
import java.util.Collections;
import java.util.Set;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.tterrag.registrate.AbstractRegistrate", remap = false)
abstract class AbstractRegistrateMixin {
    @Shadow @Final @Mutable private Table<Object, Object, Object> registrations;
    @Shadow @Final @Mutable private Multimap<Object, Object> registerCallbacks;
    @Shadow @Final @Mutable private Multimap<Object, Object> afterRegisterCallbacks;
    @Shadow @Final @Mutable private Set<Object> completedRegistrations;
    @Shadow @Final @Mutable private Table<Object, Object, Object> datagensByEntry;
    @Shadow @Final @Mutable private ListMultimap<Object, Object> datagens;
    @Shadow @Final @Mutable private Multimap<Object, Object> creativeModeTabModifiers;

    // NeoForge builds mods on several threads. An add-on that does not wait for Create loads some of
    // Create's classes early, so two threads fill these lists at once and entries can get lost.
    // The views lock single calls, and adding an entry runs no other code under the lock. Registrate's
    // own loops (creative tabs, callbacks after registering, data generation) do run callbacks under it,
    // but only after the mods are built, when no other thread fills the lists any more.
    @Inject(method = "<init>", at = @At("TAIL"), require = 1, allow = 1)
    private void nimmerland$lockLists(String modid, CallbackInfo callback) {
        registrations = Tables.synchronizedTable(registrations);
        registerCallbacks = Multimaps.synchronizedMultimap(registerCallbacks);
        afterRegisterCallbacks = Multimaps.synchronizedMultimap(afterRegisterCallbacks);
        completedRegistrations = Collections.synchronizedSet(completedRegistrations);
        datagensByEntry = Tables.synchronizedTable(datagensByEntry);
        datagens = Multimaps.synchronizedListMultimap(datagens);
        creativeModeTabModifiers = Multimaps.synchronizedMultimap(creativeModeTabModifiers);
    }
}
