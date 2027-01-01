/*
 * Copyright (c) Faisal Khan (https://github.com/faisalcodes)
 * Created on 2/2/2023.
 * All rights reserved.
 */

package com.alkitab.android.api

object ApiConfig {
    const val GH_RAW_ROOT = "https://raw.githubusercontent.com/"
    const val CONTENT_REPOSITORY = "furkancemalcaliskan/alkitab-content"
    const val CONTENT_RAW_BASE_URL = "${GH_RAW_ROOT}${CONTENT_REPOSITORY}/main/"
    const val CONTENT_RELEASES_BASE_URL = "https://github.com/${CONTENT_REPOSITORY}/releases/download/"

    const val GITHUB_REPOSITORY_URL = "https://github.com/furkancemalcaliskan/alkitab"
    const val PRIVACY_POLICY_URL = "$GITHUB_REPOSITORY_URL/blob/develop/PRIVACY.md"
    const val GITHUB_ISSUES_BUG_REPORT_URL =
        "$GITHUB_REPOSITORY_URL/issues/new?template=bug_report.yml"
    const val GITHUB_ISSUES_VERSE_REPORT_URL =
        "$GITHUB_REPOSITORY_URL/issues/new?template=verse_report.yml"

}
