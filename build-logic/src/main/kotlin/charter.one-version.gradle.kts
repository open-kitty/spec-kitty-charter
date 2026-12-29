// One version (ADR-0103), applied by the root project: every project's `version` is the charter contract's info.version, so
// the service, the pack-doctor jar and the clients carry it without a version of their own. The two contract CHANGELOGs
// are checked against it on every build (:contracts:checkContractCompatibility, :contracts:checkPacksChangelog).
val releaseVersion = contractInfoVersion.get()
allprojects { version = releaseVersion }
