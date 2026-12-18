package com.victor.victorcria;

import android.content.DialogInterface;
import android.webkit.JavascriptInterface;
import java.util.List;

/** Ponte JS da coleta de imagens da página do site. Extraído da MainActivity na refatoração. */
final class ImageCollectorBridge {
    private final MainActivity host;
    ImageCollectorBridge(MainActivity host) {
        this.host = host;
    }

    /* renamed from: lambda$onImages$0$com-victor-victorcria-MainActivity$ImageCollectorBridge, reason: not valid java name */
    /* synthetic */ void m278xd3a9452e(String str) {
        if (!host.collectPending) return; // resposta tardia pos-timeout
        host.collectPending = false;
        int i = host.collectMode;
        host.collectMode = 0;
        if (host.socialWebOpen) {
            List<NetUtil.WebImage> parseCollectedImages = NetUtil.parseCollectedImages(str);
            if (i == 1 || i == 2) {
                host.onDenseImagesCollected(parseCollectedImages, i == 2);
            } else if (parseCollectedImages.isEmpty()) {
                host.themedDialog().setTitle("Nenhuma imagem nesta tela").setMessage("Não achei imagens aproveitáveis já carregadas aqui (ícones e avatares são ignorados). Role a página para carregar as imagens, abra a pasta/perfil que você quer e toque em \"Baixar imagens desta tela\" de novo.").setPositiveButton("Entendi", (DialogInterface.OnClickListener) null).show();
            } else {
                host.showWebImagePicker(parseCollectedImages);
            }
        }
    }

    @JavascriptInterface
    public void onScrollDone() {
        host.runOnUiThread(() -> {
            if (!host.scrollCollectActive) return;
            host.scrollCollectActive = false;
            host.collectImagesFromPageNow(0);
        });
    }

    @JavascriptInterface
    public void onImages(final String str) {
        host.runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$ImageCollectorBridge$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                ImageCollectorBridge.this.m278xd3a9452e(str);
            }
        });
    }
}
