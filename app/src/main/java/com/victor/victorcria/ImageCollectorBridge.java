package com.victor.victorcria;

import android.content.DialogInterface;
import android.webkit.JavascriptInterface;
import java.util.List;

/** Ponte JS da coleta de imagens da página do site. Cada coleta
 *  iniciada pelo app gera um token aleatório; a página só
 *  responde com esse token, então site nenhum forja coleta nem
 *  encerra a leitura rolante por conta própria. */
final class ImageCollectorBridge {
    private final MainActivity host;
    ImageCollectorBridge(MainActivity host) {
        this.host = host;
    }

    private void onImagesChecked(String str) {
        if (!host.collectPending) return; // resposta tardia pos-timeout
        host.collectPending = false;
        int i = host.collectMode;
        host.collectMode = 0;
        if (host.socialWebOpen) {
            List<NetUtil.WebImage> parseCollectedImages =
                    NetUtil.parseCollectedImages(str);
            if (i == 1 || i == 2) {
                host.onDenseImagesCollected(parseCollectedImages, i == 2);
            } else if (parseCollectedImages.isEmpty()) {
                SocialBrowser.holdPagePosition(host);
                SocialBrowser.clearCollectOrigin();
                host.themedDialog().setTitle("Nenhuma imagem nesta tela")
                        .setMessage("Não achei imagens aproveitáveis já carregadas aqui (ícones e avatares são ignorados). Role a página para carregar as imagens, abra a pasta/perfil que você quer e toque em \"Baixar imagens desta tela\" de novo.")
                        .setPositiveButton("Entendi",
                                (DialogInterface.OnClickListener) null)
                        .show();
            } else {
                host.showWebImagePicker(parseCollectedImages);
            }
        } else {
            SocialBrowser.clearCollectOrigin();
        }
    }

    @JavascriptInterface
    public void onScrollDone(final String token) {
        if (!SocialBrowser.consumeScrollCollectToken(token)) return;
        host.runOnUiThread(() -> {
            if (!host.scrollCollectActive) return;
            host.scrollCollectActive = false;
            // volta síncrono para onde estava antes da leitura,
            // antes de coletar/abrir a grade
            SocialBrowser.restoreScrollCollectStart(host);
            host.collectImagesFromPageNow(0);
        });
    }

    @JavascriptInterface
    public void onImages(final String str, final String token) {
        if (!SocialBrowser.consumeCollectToken(token)) return;
        host.runOnUiThread(() -> onImagesChecked(str));
    }
}
