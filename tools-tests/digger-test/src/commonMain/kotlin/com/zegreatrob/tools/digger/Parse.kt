package com.zegreatrob.tools.digger

import com.zegreatrob.tools.digger.json.ContributionParser

fun parseCurrentAuthors(output: String) = ContributionParser.parseContribution(output)?.authors
fun parseSemver(output: String) = ContributionParser.parseContribution(output)?.semver
fun parseStoryIds(output: String) = ContributionParser.parseContribution(output)?.storyIds
fun parseAll(output: String) = ContributionParser.parseContributions(output)
