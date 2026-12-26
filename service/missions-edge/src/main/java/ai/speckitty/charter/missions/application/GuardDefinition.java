package ai.speckitty.charter.missions.application;

import ai.speckitty.charter.kernel.domain.ConfigValue;
import java.util.Objects;
import java.util.Optional;

/**
 * A guard as the resolved definition serves it (ADR-0054): what the executor runs, to the guard/1 interface, when it
 * decides a transition. The missions slice names the packs' guard only through its adapters, so the adapter that reads
 * a guard gives this view of it.
 *
 * @param id the guard's id
 * @param title its title
 * @param description its description, when it declares one
 * @param interfaceName the interface it is run to, {@code guard/1}
 * @param implementedBy its implementation as authored, {@code builtin:<id>} or {@code asset:<id>}
 * @param assetId the asset that implements it, when its read can be linked: one of the guard's own pack, and under an
 *     activation only while that pack's copy is in force
 * @param configSchema the JSON Schema an entry's config is checked against, when the guard declares one; a guard
 *     implemented by a built-in whose config schema the packs contract owns ({@code builtin:review-independent})
 *     declares none, and its entries' config is checked against that published schema
 * @param timeoutSeconds the longest it may run, when stated
 * @param network whether it may reach the network, when stated
 * @param onIndeterminate what a could-not-evaluate answer counts as, when stated
 */
public record GuardDefinition(
        String id,
        String title,
        Optional<String> description,
        String interfaceName,
        String implementedBy,
        Optional<String> assetId,
        Optional<ConfigValue> configSchema,
        Optional<Integer> timeoutSeconds,
        Optional<Boolean> network,
        Optional<String> onIndeterminate) {

    /**
     * Checks every part.
     *
     * @param id the id
     * @param title the title
     * @param description the description
     * @param interfaceName the interface
     * @param implementedBy the implementation
     * @param assetId the asset
     * @param configSchema the config schema
     * @param timeoutSeconds the timeout
     * @param network the network flag
     * @param onIndeterminate the indeterminate rule
     */
    public GuardDefinition {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(interfaceName, "interfaceName");
        Objects.requireNonNull(implementedBy, "implementedBy");
        Objects.requireNonNull(assetId, "assetId");
        Objects.requireNonNull(configSchema, "configSchema");
        Objects.requireNonNull(timeoutSeconds, "timeoutSeconds");
        Objects.requireNonNull(network, "network");
        Objects.requireNonNull(onIndeterminate, "onIndeterminate");
    }

    GuardDefinition withoutAsset() {
        return new GuardDefinition(
                id,
                title,
                description,
                interfaceName,
                implementedBy,
                Optional.empty(),
                configSchema,
                timeoutSeconds,
                network,
                onIndeterminate);
    }
}
