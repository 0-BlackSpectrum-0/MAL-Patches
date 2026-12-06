package app.spectre.extension;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class MalExtensionTests {

    @Test
    public void routerHandlesAnimePathsAndQueryFormats() {
        assertEquals(
            "net.myanimelist://push_screen?screen=S300&anime_id=5114",
            MalUrlRouter.routeUrl("https://myanimelist.net/anime/5114")
        );
        assertEquals(
            "net.myanimelist://push_screen?screen=S300&anime_id=5114",
            MalUrlRouter.routeUrl("https://myanimelist.net/anime/5114/")
        );
        assertEquals(
            "net.myanimelist://push_screen?screen=S300&anime_id=5114",
            MalUrlRouter.routeUrl("https://myanimelist.net/anime/5114/Fullmetal_Alchemist__Brotherhood?q=fma#top")
        );
        assertEquals(
            "net.myanimelist://push_screen?screen=S300&anime_id=5114",
            MalUrlRouter.routeUrl("http://www.myanimelist.net/anime.php?id=5114&cat=info")
        );
        assertEquals(
            "net.myanimelist://push_screen?screen=S300&anime_id=5114",
            MalUrlRouter.routeUrl("HTTPS://m.MyAnimeList.net/anime/5114/Title/")
        );
    }

    @Test
    public void routerUsesS311ForMangaNotPicturesActivityS301() {
        assertEquals(
            "net.myanimelist://push_screen?screen=S311&manga_id=2",
            MalUrlRouter.routeUrl("https://myanimelist.net/manga/2")
        );
        assertEquals(
            "net.myanimelist://push_screen?screen=S311&manga_id=2",
            MalUrlRouter.routeUrl("https://www.myanimelist.net/manga/2/Berserk/")
        );
        assertEquals(
            "net.myanimelist://push_screen?screen=S311&manga_id=13",
            MalUrlRouter.routeUrl("https://m.myanimelist.net/manga.php?id=13&foo=bar")
        );
    }

    @Test
    public void routerSendsForumAndOtherMalPagesToGenericWebViewUrl() {
        assertEquals(
            "net.myanimelist://push_screen?url=https%3A%2F%2Fmyanimelist.net%2Fforum%2F%3Ftopicid%3D2284331",
            MalUrlRouter.routeUrl("https://myanimelist.net/forum/?topicid=2284331")
        );
        assertEquals(
            "net.myanimelist://push_screen?url=https%3A%2F%2Fwww.myanimelist.net%2Fprofile%2FXinil",
            MalUrlRouter.routeUrl("https://www.myanimelist.net/profile/Xinil")
        );
        assertEquals(
            "net.myanimelist://push_screen?url=https%3A%2F%2Fmyanimelist.net%2Fclubs.php%3Fcid%3D1",
            MalUrlRouter.routeUrl("https://myanimelist.net/clubs.php?cid=1")
        );
        assertEquals(
            "net.myanimelist://push_screen?url=https%3A%2F%2Fmyanimelist.net%2Fanime%2Fgenre%2F1%2FAction",
            MalUrlRouter.routeUrl("https://myanimelist.net/anime/genre/1/Action")
        );
    }

    @Test
    public void routerRejectsUnsupportedHostsAndNonHttpSchemes() {
        assertNull(MalUrlRouter.routeUrl(null));
        assertNull(MalUrlRouter.routeUrl(""));
        assertNull(MalUrlRouter.routeUrl("not a url"));
        assertNull(MalUrlRouter.routeUrl("net.myanimelist://push_screen?screen=S300&anime_id=5114"));
        assertNull(MalUrlRouter.routeUrl("https://anilist.co/anime/5114"));
        assertNull(MalUrlRouter.routeUrl("https://evilmyanimelist.net/anime/5114"));
        assertNull(MalUrlRouter.routeUrl("ftp://myanimelist.net/anime/5114"));
    }

    @Test
    public void webDarkNeutralGreyDetectorMatchesOnlyOpaqueDarkGreys() {
        assertTrue(MalWebDark.isNeutralDarkGreyCssColor("rgb(18, 18, 18)"));
        assertTrue(MalWebDark.isNeutralDarkGreyCssColor("rgb(30, 30, 30)"));
        assertTrue(MalWebDark.isNeutralDarkGreyCssColor("rgb(34, 34, 34)"));
        assertTrue(MalWebDark.isNeutralDarkGreyCssColor("rgba(23, 23, 23, 1)"));
        assertTrue(MalWebDark.isNeutralDarkGreyCssColor("rgba(30, 30, 30, 0.9)"));
        assertTrue(MalWebDark.isNeutralDarkGreyCssColor("#1e1e1e"));
        assertTrue(MalWebDark.isNeutralDarkGreyCssColor("#222"));

        assertFalse(MalWebDark.isNeutralDarkGreyCssColor(null));
        assertFalse(MalWebDark.isNeutralDarkGreyCssColor("transparent"));
        assertFalse(MalWebDark.isNeutralDarkGreyCssColor("rgb(0, 0, 0)"));
        assertFalse(MalWebDark.isNeutralDarkGreyCssColor("rgba(30, 30, 30, 0)"));
        assertFalse(MalWebDark.isNeutralDarkGreyCssColor("rgba(30, 30, 30, 0.5)"));
        assertFalse(MalWebDark.isNeutralDarkGreyCssColor("rgb(255, 255, 255)"));
        assertFalse(MalWebDark.isNeutralDarkGreyCssColor("rgb(200, 200, 200)"));
        // Status bar & theme accent colors must remain untouched:
        assertFalse(MalWebDark.isNeutralDarkGreyCssColor("rgb(45, 176, 57)"));
        assertFalse(MalWebDark.isNeutralDarkGreyCssColor("rgb(38, 68, 143)"));
        assertFalse(MalWebDark.isNeutralDarkGreyCssColor("rgb(64, 108, 208)"));
    }
}
