# TOOL-325 — Verify public 5.x migration versions after the quota pause

**Work card protocol: 8**

## Goal

Give Gradle users publicly resolvable 5.x versions for trying the v6 settings before upgrading. Leave activation to [TOOL-156](../work/TOOL-156-january-major-removals.md).

## Flow

Read the latest stable 5.x publication record. Follow each coordinate to its origin, then compare GitHub delivery status with Central and Portal resolution. Feed the verified pins to the tool cards and upgrade guide.

## Constraints and acceptance evidence

Run `./gradlew :tools:previewCatchUp --release=5.30.0` with the current 5.x tag substituted. Investigate uncertain attempts. Record the BOM and plugin versions separately, including the marker and implementation they resolve. An archive or successful status alone cannot establish public availability.

## Outcome

Use 5.31.0 for the Tools BOM and all five migration plugins in the [upgrade guide](../../docs/upgrading-to-v6.md#check-your-installed-versions-first). The 5.31.1 release retained those coordinates.

### Component map and verification

The stable Build published the deferred versions. The catch-up preview reported delivery status. Public reads then traced each Portal marker to its Central implementation and checked the BOM constraints. On January 1 a second lookup found all five 5.31.0 POMs and read the matching plugin descriptors from the JARs after 6.0.0 shipped. This establishes availability. The tool cards own the behavior comparisons.

## Execution log

- 2027-01-01 — Build 53142568586 released 5.31.1. The catch-up preview reported success across Central and Portal. Public GETs resolved the Tools BOM at 5.31.0 and the Tagger, Digger, Work Cards, Fingerprint and Certifier Portal markers at 5.31.0. Each marker selected its corresponding `com.zegreatrob.tools:<name>-plugin:5.31.0` implementation. Central served the matching implementation POMs and readable JARs. These are the migration pins for [TOOL-331](../work/TOOL-331-prepare-v6-upgrade-guide.md).

- 2027-01-01 UTC — Before the first stable push after the pause, `:tools:previewCatchUp --release=5.31.0` reported all 53 Central entries and seven Portal plugins deferred. The BOM and all five migration plugins select 5.31.0. GitHub Checks retains 5.26.0 and npm Package retains 5.29.0. The preview now identifies the stable release trigger. Recheck the resulting record and public resolution after Build runs.

- 2026-12-30 — December 30 preview of [5.30.0](https://github.com/robertfmurdock/ze-great-tools/releases/tag/5.30.0) showed 53 Central and seven Portal entries deferred. Tagger, Digger and Work Cards select 5.30.0, Fingerprint retains 5.29.0 and Certifier retains 5.25.1.
- 2026-12-30 — Public GETs returned 404 for the seven recorded Portal marker POMs and corresponding Central implementation POMs, including GitHub Checks 5.26.0 and npm Package 5.29.0, and the 5.30.0 Tools BOM. For the five migration plugins the Portal metadata still lists 5.11.1 and those marker POMs point to their 5.11.1 implementations. Central metadata lists 5.11.0 for the five implementations and BOM. npm returned the 5.30.0 package records for all three CLIs. No registry writes or consumer rehearsal.

**Independent review** — The Digger agent checked the 5.31.1 record, the BOM constraints and both registries (42 s, token count unavailable). Each migration marker selected its expected implementation and Portal and Central served identical JARs. The reviewer also confirmed the guide’s CLI versions and Action inputs. No missing dependencies found. The later registry recheck and closeout text received no second review.
