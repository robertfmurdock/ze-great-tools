package com.zegreatrob.tools.test.git

private const val OPTIONAL_SCOPE = "(?:[(][^()\\r\\n]+[)])?"
private const val FOOTER_BLOCK = "(?:\\r?\\n){2}(?:[a-zA-Z0-9-]+(?:: | #)[^\\r\\n]+\\r?\\n(?:[^\\r\\n]*\\r?\\n)*?)??"

const val CONVENTIONAL_VERSION_PATTERN =
    "(?:^|$FOOTER_BLOCK)(?<major>^[a-z][a-z0-9-]*$OPTIONAL_SCOPE!: |(?<=\\n)(?-i:BREAKING(?: |-)CHANGE): [^\\r\\n]+)" +
        "|(?<minor>^feat$OPTIONAL_SCOPE: )" +
        "|(?<patch>^fix$OPTIONAL_SCOPE: )" +
        "|(?<none>^(?:docs|chore)$OPTIONAL_SCOPE: )"

val conventionalCommitConfig = """{
  "implicitPatch": false,
  "versionRegex": "${CONVENTIONAL_VERSION_PATTERN.replace("\\", "\\\\")}",
  "versionRegexScope": "fullMessage",
  "storyIdRegex": "\\[(?<storyId>TICKET-[0-9]+)\\]"
}"""
