package com.victor.victorcria;

import android.webkit.WebView;
import java.util.Locale;

/** Grade densa injetada na página (CSS/JS): reorganiza os cards do
 *  site em N colunas ocupando 100% da largura. Extraído da
 *  MainActivity na refatoração da área de sites/WebView. */
final class DenseGridCss {
    private DenseGridCss() { }

    static void apply(WebView webView, int i) {
    
        if (webView == null) {
            return;
        }
        // grade estável ocupando 100% da largura da tela (Poco M6 Pro 4G e outros)
        String pct = String.format(Locale.US, "%.4f", 100.0d / i);
        String css = "html,body{width:100%!important;max-width:100vw!important;overflow-x:hidden!important;margin:0!important;padding:0!important}"
            + ".vc-grid{display:flex!important;flex-wrap:wrap!important;height:auto!important;min-height:0!important;position:relative!important;align-items:flex-start!important;width:100vw!important;max-width:100vw!important;margin:0!important;padding:0!important;box-sizing:border-box!important}"
            + ".vc-grid>.vc-pin{position:relative!important;left:auto!important;right:auto!important;top:auto!important;bottom:auto!important;transform:none!important;width:" + pct + "vw!important;max-width:" + pct + "vw!important;flex:0 0 " + pct + "vw!important;height:auto!important;min-height:0!important;margin:0!important;padding:1.5px!important;box-sizing:border-box!important;overflow:hidden!important}"
            + ".vc-pin img{width:100%!important;height:auto!important;max-height:none!important;position:static!important;display:block!important}"
            + ".vc-pin div:has(>img){padding-bottom:0!important;height:auto!important;position:relative!important;width:100%!important}"
            + ".vc-pin a{display:block!important;width:100%!important}"
            + ".vc-pin button{display:none!important}"
            + ".vc-pin [data-test-id=\"pinrep-title\"],.vc-pin [data-test-id=\"pin-title\"],.vc-pin [data-test-id=\"description\"],.vc-pin [data-test-id=\"pinrep-footer\"],.vc-pin [data-test-id=\"pin-footer\"]{display:none!important}";
        String js = "(function(){try{"
            + "var style=document.getElementById('vc-dense-style');"
            + "if(!style){style=document.createElement('style');style.id='vc-dense-style';(document.head||document.documentElement).appendChild(style);}"
            + "style.textContent='" + css + "';"
            + "if(window.__vcDense&&window.__vcDense.on){window.__vcDense.classify();return 'on';}"
            + "function cardOf(im){var c=im.closest?im.closest('[data-test-id=\"pin\"],[data-test-id=\"pinWrapper\"],[data-test-id=\"pinrep-image\"]'):null;"
            + "if(c){var p=c.parentElement;while(p&&p.children.length<6&&c.parentElement&&c.parentElement.parentElement&&c.parentElement.tagName!=='BODY'){c=c.parentElement;p=c.parentElement;}return c.parentElement?c:null;}"
            + "var el=im;for(var i=0;i<9&&el.parentElement;i++){el=el.parentElement;var par=el.parentElement;if(!par)break;"
            + "if(par.children.length>=6&&el.clientWidth>=70){var withImg=0;for(var j=0;j<par.children.length&&j<24;j++){if(par.children[j].querySelector&&par.children[j].querySelector('img'))withImg++;}if(withImg>=6)return el;}}return null;}"
            + "function classify(){var imgs=document.images;for(var i=0;i<imgs.length;i++){var im=imgs[i];"
            + "if(im.clientWidth<60||im.clientHeight<40)continue;var card=cardOf(im);if(!card||!card.parentElement)continue;"
            + "if(card.classList.contains('vc-pin'))continue;card.classList.add('vc-pin');card.parentElement.classList.add('vc-grid');}}"
            + "var timer=null;var obs=new MutationObserver(function(){if(timer)return;timer=setTimeout(function(){timer=null;classify();},350);});"
            + "obs.observe(document.documentElement,{childList:true,subtree:true});"
            + "window.__vcDense={on:true,obs:obs,classify:classify};classify();return 'ok';}catch(e){return 'err';}})();";
        webView.evaluateJavascript(js, null);
    }

    static void remove(WebView webView) {
    
        if (webView == null) {
            return;
        }
        webView.evaluateJavascript("(function(){try{if(window.__vcDense){window.__vcDense.obs.disconnect();window.__vcDense=null;}var s=document.getElementById('vc-dense-style');if(s)s.remove();var els=document.querySelectorAll('.vc-pin,.vc-grid');for(var i=0;i<els.length;i++){els[i].classList.remove('vc-pin','vc-grid');}return 'off';}catch(e){return 'err';}})();", null);
    }
}
