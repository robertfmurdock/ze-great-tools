package com.zegreatrob.tools.digger

import com.zegreatrob.tools.digger.core.DiggerCore

internal fun String.freshTagsDefaultChangeWarnings() = lines().count { DiggerCore.FRESH_TAGS_DEFAULT_CHANGE in it }
