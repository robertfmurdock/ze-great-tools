# Deliverer dogfooding log

Follow the [agent tool dogfooding guidance](context/WORK_CHECKLIST.md#agent-tool-dogfooding). Group observations by the release decision. Distinguish what the preview selected from what a destination confirmed. Keep measurement and comparison feedback in the [Fingerprint log](fingerprint-dogfooding.md).

## Preparing a Tools release

- 2027-01-02 — TOOL-347, local 6.9.1 metadata. Applying the checkout plugin let the root call `deliverer.githubArchive` directly. The Tools convention no longer selects between a first release and GitHub evidence. Tools still chooses the CLI and Dashboard origins. Generating the marker and implementation POMs showed the plugin coordinate and core dependency. Only Gradle module metadata exposes the constraint used to align an older Fingerprint across dependencies.
