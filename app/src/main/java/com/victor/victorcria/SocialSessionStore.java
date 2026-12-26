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
    /** Teto de posições guardadas (memória e prefs): sem poda,
     *  cada URL nova deixava uma entrada para sempre. */
    static final int MAX_SCROLL_ENTRIES = 300;
    private static boolean prefsPruned;
    private static int remembersSincePrune;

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
        String key = SocialUrlUtil.socialScrollKey(tab, url);
        Integer inMemory = this.scrollByUrl.get(key);
        if (inMemory != null) return inMemory;
        SharedPreferences prefs = prefs();
        int saved = prefs.getInt("tabscroll_v2_" + key, 0);
        if (saved <= 0) {
            // migração: posição salva com a URL crua (chave antiga)
            String legacy = SocialUrlUtil.legacySocialScrollKey(tab, url);
            if (!legacy.equals(key)) {
                saved = prefs.getInt("tabscroll_v2_" + legacy, 0);
                Integer legacyMem = this.scrollByUrl.remove(legacy);
                if (saved <= 0 && legacyMem != null) saved = legacyMem;
                if (saved > 0) {
                    prefs.edit().putInt("tabscroll_v2_" + key, saved)
                            .remove("tabscroll_v2_" + legacy).apply();
                }
            }
        }
        if (saved > 0) {
            this.scrollByUrl.put(key, saved);
            pruneMemory(key);
        }
        return saved;
    }

    /** Poda o mapa em memória acima do teto, preservando a chave
     *  atual. HashMap não tem ordem: sai quem não é a atual. */
    private void pruneMemory(String keepKey) {
        if (this.scrollByUrl.size() <= MAX_SCROLL_ENTRIES) return;
        java.util.Iterator<String> it = this.scrollByUrl.keySet().iterator();
        while (it.hasNext()
                && this.scrollByUrl.size() > MAX_SCROLL_ENTRIES) {
            if (!it.next().equals(keepKey)) it.remove();
        }
    }

    /** Poda as prefs uma vez por processo (acervo antigo sem teto)
     *  e de novo sempre que a escrita passar do teto. */
    private void prunePrefs(SharedPreferences prefs, String keepKey) {
        synchronized (SocialSessionStore.class) {
            // getAll a cada remember pesaria: confere na 1ª vez do
            // processo e depois a cada 50 gravações
            if (prefsPruned && ++remembersSincePrune < 50) return;
            remembersSincePrune = 0;
            java.util.Map<String, ?> all = prefs.getAll();
            int count = 0;
            for (String k : all.keySet()) {
                if (k.startsWith("tabscroll_v2_")) count++;
            }
            if (count <= MAX_SCROLL_ENTRIES) {
                prefsPruned = true;
                return;
            }
            SharedPreferences.Editor editor = prefs.edit();
            for (String k : all.keySet()) {
                if (count <= MAX_SCROLL_ENTRIES) break;
                if (k.startsWith("tabscroll_v2_")
                        && !k.equals("tabscroll_v2_" + keepKey)) {
                    editor.remove(k);
                    count--;
                }
            }
            editor.apply();
            prefsPruned = true;
        }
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
                // página zerada pelo site (modal/post aberto,
                // download por cima) não apaga a posição conhecida
                int known = savedScroll(tab, url);
                scrollY = SocialScrollGuard.effectiveRememberY(
                        scrollY, known);
                this.scrollByUrl.put(SocialUrlUtil.socialScrollKey(tab, url), scrollY);
            } else {
                Integer known = this.scrollByUrl.get(SocialUrlUtil.socialScrollKey(tab, url));
                if (known != null) scrollY = known;
                else scrollY = savedScroll(tab, url);
            }
            editor.putInt("tabscroll_v2_" + SocialUrlUtil.socialScrollKey(tab, url), scrollY);
        }
        editor.apply();
        if (saveScroll) {
            String key = SocialUrlUtil.socialScrollKey(tab, url);
            pruneMemory(key);
            prunePrefs(prefs(), key);
        }
        if (tab.link != null && !url.equals(tab.link.lastUrl)) {
            tab.link.lastUrl = url;
            Store store = this.storeSupplier.get();
            if (store != null && store.socialLinks.contains(tab.link)) {
                store.save();
            }
        }
    }
}
