package ai.speckitty.charter.deployable;

import ai.speckitty.charter.kernel.domain.Fingerprint;
import ai.speckitty.charter.packs.application.ConsistentRead;
import ai.speckitty.charter.packs.application.ServiceInfoQuery;
import ai.speckitty.charter.packs.infra.storage.ConfigRoot;
import ai.speckitty.charter.packs.infra.storage.FileSystemPackSources;
import ai.speckitty.charter.packs.infra.storage.Locations;
import ai.speckitty.charter.packs.infra.storage.PackLocation;
import ai.speckitty.charter.packs.infra.storage.TaggedPackSources;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Connects the use cases to the file-based adapter. */
@Configuration(proxyBeanMethods = false)
public class CharterWiring {

    /** For Spring, which instantiates the configuration class. */
    public CharterWiring() {}

    /** Where the packs are; a test may supply a {@code @Primary} one. */
    public interface PackLocations extends Supplier<List<PackLocation>> {}

    /**
     * The packs the read path fingerprints and validates: the same ones the storage layer reads and writes, from its
     * {@code <config-root>/packs}, so the two can never disagree.
     */
    @Bean
    PackLocations packLocations(Locations storage) {
        return storage::all;
    }

    /**
     * The fingerprint over the packs {@code locations} names, judged by the storage layer's write rule, so it reads a
     * pack a replace is swapping as the store does (#490): through the aside copy, and never one beside a pack the
     * service may not write.
     */
    @Bean
    FileSystemPackSources packSources(PackLocations locations, Locations storage) {
        return new FileSystemPackSources(new Locations() {
            @Override
            public List<PackLocation> all() {
                return locations.get();
            }

            @Override
            public Optional<String> whyReadOnly(Path realDirectory) {
                return storage.whyReadOnly(realDirectory);
            }
        });
    }

    /** The source fingerprint over the pack files; injected by its own type. */
    @Bean
    TaggedPackSources taggedPackSources(FileSystemPackSources packs) {
        return new TaggedPackSources(packs);
    }

    /**
     * The one verifier of the freshness rule, over the pack files. It has no stereotype:
     * the deployment holds two {@code PackSources}, so use cases receive this bean, never the port.
     */
    @Bean
    ConsistentRead consistentRead(TaggedPackSources sources) {
        return new ConsistentRead(sources);
    }

    @Bean
    ServiceInfoQuery serviceInfoQuery(
            CharterProperties properties, ObjectProvider<ConfigRoot> root, ConsistentRead read) {
        String configured = properties.worktreeId();
        return new ServiceInfoQuery(
                configured == null || configured.isBlank() ? derivedWorktreeId(root.getIfAvailable()) : configured,
                read);
    }

    /**
     * The worktree id the audit records of a service name when it is started without {@code charter.worktree-id}: the
     * first 16 hex digits of a digest of the configuration root, resolved to its real path where it exists. It depends
     * on the configuration only, not on which packs the root holds at startup, and names no host path.
     *
     * @param root the configuration root, or null when none is configured
     * @return 16 lower-case hex digits
     */
    static String derivedWorktreeId(@Nullable ConfigRoot root) {
        Fingerprint fingerprint = Fingerprint.sha256();
        fingerprint.add(root == null ? "" : realPath(root.root()).toString());
        String digest = fingerprint.value();
        return digest.substring(digest.indexOf(':') + 1, digest.indexOf(':') + 1 + 16);
    }

    private static Path realPath(Path path) {
        try {
            return path.toRealPath();
        } catch (IOException missing) {
            // A pack that does not exist yet is named as configured; loading it refuses later.
            return path.toAbsolutePath().normalize();
        }
    }
}
