package com.victor.victorcria;

import android.webkit.WebView;

/** Aba de site salvo/banco: WebView, página e rolagem próprias. */
final class SocialTab {
    final String key;
    String homeUrl;
    Store.SocialLink link;
    WebView webView;
    boolean loading;
    SocialTab(String key, String homeUrl, Store.SocialLink link) {
        this.key = key;
        this.homeUrl = homeUrl;
        this.link = link;
    }
}
