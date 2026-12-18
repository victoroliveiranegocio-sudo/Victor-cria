package com.victor.victorcria;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** Persistência da sessão dos sites salvos: última página e rolagem
 *  de cada aba (SharedPreferences "victorcria_ui", chaves v2 com
 *  migração suave das antigas). Extraído da MainActivity na
 *  refatoração da área de sites/WebView. */
final class SocialSessionStore {
    private final Context context;
    private final Map<String, Integer> scrollByUrl;
    private final BooleanSupplier scrollCollectActive;
    private final Supplier<Store> storeSupplier;

    SocialSessionStore(Context context, Map<String, Integer> scrollByUrl,
            BooleanSupplier scrollCollectActive, Supplier<Store> storeSupplier) {
        this.context = context;
        this.scrollByUrl = scrollByUrl;
        this.scrollCollectActive = scrollCollectActive;
        this.storeSupplier = storeSupplier;
    }

    private SharedPreferences prefs() {
        return this.context.getSharedPreferences("victorcria_ui",
                Context.MODE_PRIVATE);
    }

    String savedLastUrl(SocialTab tab) {
        if (tab == null) return null;
        android.content.SharedPreferences prefs =
                prefs();
        String saved = prefs.getString("lasturl_v2_" + tab.key, null);
        if (UrlUtil.plausibleResumeUrl(tab.homeUrl, saved)) return saved;
        if (tab.link != null && UrlUtil.plausibleResumeUrl(tab.homeUrl, tab.link.lastUrl)) {
            return tab.link.lastUrl;
        }
        // migração suave da chave antiga (hashCode da URL inicial)
        if (tab.homeUrl != null) {
            saved = prefs.getString("lasturl_" + tab.homeUrl.hashCode(), null);
            if (UrlUtil.plausibleResumeUrl(tab.homeUrl, saved)) return saved;
        }
        return null;
    }

    int savedScroll(SocialTab tab, String url) {
        if (url == null) return 0;
        Integer inMemory = this.scrollByUrl.get(SocialUrlUtil.socialScrollKey(tab, url));
        if (inMemory != null) return inMemory;
        int saved = prefs()
                .getInt("tabscroll_v2_" + SocialUrlUtil.socialScrollKey(tab, url), 0);
        if (saved > 0) {
            this.scrollByUrl.put(SocialUrlUtil.socialScrollKey(tab, url), saved);
        }
        return saved;
    }

    void remember(SocialTab tab, boolean saveScroll) {
        if (tab == null || tab.webView == null) return;
        String url = tab.webView.getUrl();
        if (url == null || !NetUtil.isHttpUrl(url)) return;
        android.content.SharedPreferences.Editor editor =
                prefs().edit();
        editor.putString("lasturl_v2_" + tab.key, url);
        if (saveScroll) {
            int scrollY = tab.webView.getScrollY();
            if (!tab.loading && !this.scrollCollectActive.getAsBoolean()) {
                this.scrollByUrl.put(SocialUrlUtil.socialScrollKey(tab, url), scrollY);
            } else {
                Integer known = this.scrollByUrl.get(SocialUrlUtil.socialScrollKey(tab, url));
                if (known != null) scrollY = known;
                else scrollY = savedScroll(tab, url);
            }
            editor.putInt("tabscroll_v2_" + SocialUrlUtil.socialScrollKey(tab, url), scrollY);
        }
        editor.apply();
        if (tab.link != null && !url.equals(tab.link.lastUrl)) {
            tab.link.lastUrl = url;
            Store store = this.storeSupplier.get();
            if (store != null && store.socialLinks.contains(tab.link)) {
                store.save();
            }
        }
    }
}
