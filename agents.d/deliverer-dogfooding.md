# Deliverer dogfooding log

Follow the [agent tool dogfooding guidance](context/WORK_CHECKLIST.md#agent-tool-dogfooding). Group observations by the release decision. Distinguish what the preview selected from what a destination confirmed. Keep measurement and comparison feedback in the [Fingerprint log](fingerprint-dogfooding.md).

## Coordinating a composite release

- 2027-01-02 — TestMints MINT-83 tried a releaseAndDistribute wrapper and lost strict producer inputs. The extracted participateInStaging still checks requested task names. TestMints kept an explicit release request. Its own planPublication orchestrates two requests for a signed publications.zip, so registering githubArchive would collide with that task and select a different archive workflow.

[TOOL-349](work/TOOL-349-compose-deliverer-release.md) covers strict inputs through caller-defined release tasks.

## Preparing a Tools release

- 2027-01-02 — TOOL-347, local 6.9.1 metadata. Applying the checkout plugin let the root call `deliverer.githubArchive` directly. The Tools convention no longer selects between a first release and GitHub evidence. Tools still chooses the CLI and Dashboard origins. Generating the marker and implementation POMs showed the plugin coordinate and core dependency. Only Gradle module metadata exposes the constraint used to align an older Fingerprint across dependencies.
