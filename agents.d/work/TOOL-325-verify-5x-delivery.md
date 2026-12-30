# TOOL-325 — Verify public 5.x migration versions after the quota pause

**Work card protocol: 8**

## Goal

Give Gradle users publicly resolvable 5.x versions for trying the v6 settings before upgrading. Leave activation to [TOOL-156](TOOL-156-january-major-removals.md).

## Flow

Read the latest stable 5.x publication record. Follow each coordinate to its origin, then compare GitHub delivery status with Central and Portal resolution. Feed the verified pins to the tool cards and upgrade guide.

## Constraints and acceptance evidence

Run `./gradlew :tools:previewCatchUp --release=5.30.0` with the current 5.x tag substituted. Investigate uncertain attempts. Record the BOM and plugin versions separately, including the marker and implementation they resolve. An archive or successful status alone cannot establish public availability.

## Plan

1. Blocked on the quota pause through December 31 UTC. After the pause check the latest stable 5.x record again and refresh the preview. Check normal stable delivery first. Confirm that the specific 5.x migration versions remain available even if the latest release advances.
2. If still needed, the authorized release owner follows [deferred delivery](../context/GITHUB_ACTIONS_PLAYBOOK.md#deferred-tools-delivery) from the existing tag. First settle [TOOL-298](TOOL-298-retained-delivery-freshness.md) or have the release owner explicitly coordinate exclusive delivery with everyone able to publish, from planning through distribution. Actions concurrency covers the same workflow and ref only. This card grants no publishing permission.
3. Fetch the selected BOM POM, plugin markers and implementation POMs and JARs at their own versions. Confirm each marker points to the expected implementation. Record actual resolution separately from release metadata and pass the pins to [TOOL-331](TOOL-331-prepare-v6-upgrade-guide.md). A public 404 cannot clear a retry.
4. Have another contributor check the pins against the actual registry records.

## Execution log

- 2026-12-30 — December 30 preview of [5.30.0](https://github.com/robertfmurdock/ze-great-tools/releases/tag/5.30.0) showed 53 Central and seven Portal entries deferred. Tagger, Digger and Work Cards select 5.30.0, Fingerprint retains 5.29.0 and Certifier retains 5.25.1.
- 2026-12-30 — Public GETs returned 404 for the seven recorded Portal marker POMs and corresponding Central implementation POMs, including GitHub Checks 5.26.0 and npm Package 5.29.0, and the 5.30.0 Tools BOM. For the five migration plugins the Portal metadata still lists 5.11.1 and those marker POMs point to their 5.11.1 implementations. Central metadata lists 5.11.0 for the five implementations and BOM. npm returned the 5.30.0 package records for all three CLIs. No registry writes or consumer rehearsal.
