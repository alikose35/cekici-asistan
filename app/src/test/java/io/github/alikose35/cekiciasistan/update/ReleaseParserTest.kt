package io.github.alikose35.cekiciasistan.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReleaseParserTest {
    @Test fun picksApkAsset() = assertEquals(
        ReleaseInfo(
            "v1.2.0",
            "https://github.com/alikose35/cekici-asistan/releases/download/v1.2.0/cekici-asistan-v1.2.0.apk",
            "notlar",
        ),
        parseLatestRelease(
            """{"tag_name":"v1.2.0","body":"notlar","assets":[{"name":"x.txt","browser_download_url":"u1"},
              {"name":"cekici-asistan-v1.2.0.apk","browser_download_url":"https://github.com/alikose35/cekici-asistan/releases/download/v1.2.0/cekici-asistan-v1.2.0.apk"}],"extra":1}""",
        ),
    )

    @Test fun noApkAsset() = assertNull(parseLatestRelease("""{"tag_name":"v1.2.0","assets":[]}"""))

    @Test fun nullBody() = assertEquals(
        "",
        parseLatestRelease("""{"tag_name":"v1","body":null,"assets":[{"name":"a.apk","browser_download_url":"u"}]}""")?.notes,
    )

    @Test fun garbage() = assertNull(parseLatestRelease("rate limit"))
}
