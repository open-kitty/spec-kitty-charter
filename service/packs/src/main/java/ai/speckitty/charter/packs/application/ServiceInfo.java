package ai.speckitty.charter.packs.application;

/**
 * What the service says about the inputs it answers from.
 *
 * @param sourceFingerprint the digest of the inputs the answers depend on, as the service verified it: read twice,
 *     with the same value both times ({@link ai.speckitty.charter.packs.domain.PackSources#fingerprint()})
 */
public record ServiceInfo(String sourceFingerprint) {}
