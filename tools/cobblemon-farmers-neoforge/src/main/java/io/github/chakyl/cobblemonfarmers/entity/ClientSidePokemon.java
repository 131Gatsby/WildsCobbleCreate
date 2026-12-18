package io.github.chakyl.cobblemonfarmers.entity;

import com.cobblemon.mod.common.api.abilities.Ability;
import com.cobblemon.mod.common.api.abilities.Abilities;
import com.cobblemon.mod.common.pokemon.Pokemon;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;

/**
 * A Pokemon rebuilt on the client from the data stored on a worker item. It must not roll a random
 * ability (that needs server-side registries), so it uses the dummy ability instead.
 */
public class ClientSidePokemon extends Pokemon {
    public ClientSidePokemon() {
        super();
    }

    @Override
    public Ability rollAbility() {
        return Abilities.INSTANCE.getDUMMY().create(true, com.cobblemon.mod.common.api.Priority.LOWEST);
    }

    public ClientSidePokemon loadFromNBTClient(RegistryAccess registryAccess, CompoundTag nbt) {
        this.loadFromNBT(registryAccess, nbt);
        return this;
    }
}
