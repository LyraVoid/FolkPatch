package me.bmax.apatch.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GithubMirrorTest {

    private val prefix = "https://ghfast.top/"

    @Test fun wrapsHttpsGithubLinks() {
        assertEquals(
            "https://ghfast.top/https://github.com/owner/repo/releases/download/v1/a.zip",
            GithubMirror.wrap(prefix, "https://github.com/owner/repo/releases/download/v1/a.zip"),
        )
        assertEquals(
            "https://ghfast.top/https://raw.githubusercontent.com/owner/repo/main/index.json",
            GithubMirror.wrap(prefix, "https://raw.githubusercontent.com/owner/repo/main/index.json"),
        )
    }

    @Test fun keepsQueryAndFragmentOfTheOriginalLink() {
        assertEquals(
            "https://ghfast.top/https://github.com/owner/repo?tab=readme#top",
            GithubMirror.wrap(prefix, "https://github.com/owner/repo?tab=readme#top"),
        )
    }

    @Test fun acceptsAPrefixWithoutTrailingSlash() {
        assertEquals(
            "https://gh-proxy.com/https://github.com/owner/repo",
            GithubMirror.wrap("https://gh-proxy.com", "https://github.com/owner/repo"),
        )
    }

    @Test fun leavesEveryOtherLinkAlone() {
        assertNull(GithubMirror.wrap(prefix, "https://proxy.example.com/https://github.com/owner/repo"))
        assertNull(GithubMirror.wrap(prefix, "https://gitlab.com/owner/repo"))
        assertNull(GithubMirror.wrap(prefix, "http://github.com/owner/repo"))
        assertNull(GithubMirror.wrap(prefix, "https://api.github.com/repos/owner/repo/releases/latest"))
        assertNull(GithubMirror.wrap(prefix, "/sdcard/a.zip"))
    }
}
