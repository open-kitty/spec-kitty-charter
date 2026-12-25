package ai.speckitty.charter.artifacts.application;

import ai.speckitty.charter.kernel.domain.PackIdentifier;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * The port of the pack-scoped event registry read (ADR-0051 decision 4): one registry a pack holds, read and verified
 * against the source fingerprint by the packs slice, as {@link RoutingCatalogReads} reads a catalog.
 */
public interface EventRegistryReads {

    /**
     * One registry of a pack.
     *
     * @param pack the pack, by configured name or declared {@code pack_id}
     * @param registryId the registry's id
     * @return the registry with the pack revision and the source fingerprint of the read
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal with {@code PACK_NOT_FOUND}, {@code PACK_UNREADABLE},
     *     {@code STALE_INPUT}, or {@code ARTIFACT_NOT_FOUND} when the pack holds no such registry
     */
    Read registry(PackIdentifier pack, String registryId);

    /**
     * A registry as the read serves it.
     *
     * @param id the registry's id
     * @param pack the pack that holds it
     * @param title the title
     * @param description the description, when stated
     * @param entries the event types, in authored order
     */
    record View(String id, PackIdentifier pack, String title, Optional<String> description, List<Entry> entries) {
        /**
         * Checks the fields and copies the list.
         *
         * @param id the id
         * @param pack the pack
         * @param title the title
         * @param description the description
         * @param entries the entries
         */
        public View {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(pack, "pack");
            Objects.requireNonNull(title, "title");
            Objects.requireNonNull(description, "description");
            entries = List.copyOf(entries);
        }
    }

    /**
     * One event type.
     *
     * @param namespace the namespace
     * @param type the type
     * @param name the human label
     */
    record Entry(String namespace, String type, String name) {
        /**
         * Checks the fields.
         *
         * @param namespace the namespace
         * @param type the type
         * @param name the label
         */
        public Entry {
            Objects.requireNonNull(namespace, "namespace");
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(name, "name");
        }
    }

    /**
     * One registry of a pack.
     *
     * @param registry the registry
     * @param revision the pack revision
     * @param sourceFingerprint the source fingerprint of the read
     */
    record Read(View registry, String revision, String sourceFingerprint) {
        /**
         * Checks the fields.
         *
         * @param registry the registry
         * @param revision the revision
         * @param sourceFingerprint the fingerprint
         */
        public Read {
            Objects.requireNonNull(registry, "registry");
            Objects.requireNonNull(revision, "revision");
            Objects.requireNonNull(sourceFingerprint, "sourceFingerprint");
        }
    }
}
