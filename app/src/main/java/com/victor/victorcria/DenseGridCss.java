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
        // truncado para baixo: arredondar (16.6667 x 6 = 100.0002vw)
        // fazia a última coluna quebrar para a linha de baixo
        int cols = Math.max(1, Math.min(12, i));
        String pct = String.format(Locale.US, "%.4f",
                Math.floor(1000000.0d / cols) / 10000.0d);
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
            + "if(!style){style=document.createElement('style');style.id='vc-dense-style';}"
            + "if(!style.isConnected){(document.head||document.documentElement).appendChild(style);}"
            // apply sempre garante o CSS: se o site removeu o style ou
            // mexeu no texto, reaplicar com as mesmas colunas restaura.
            + "style.textContent='" + css + "';"
            + "if(window.__vcDense&&window.__vcDense.on&&typeof window.__vcDense.classify==='function'){window.__vcDense.cols=" + cols + ";window.__vcDense.classify();return 'on';}"
            + "function cardOf(im){var c=im.closest?im.closest('[data-test-id=\"pin\"],[data-test-id=\"pinWrapper\"],[data-test-id=\"pinrep-image\"]'):null;"
            + "if(c){var p=c.parentElement;while(p&&p.children.length<6&&c.parentElement&&c.parentElement.parentElement&&c.parentElement.tagName!=='BODY'){c=c.parentElement;p=c.parentElement;}return c.parentElement?c:null;}"
            + "var el=im;for(var i=0;i<9&&el.parentElement;i++){el=el.parentElement;var par=el.parentElement;if(!par)break;"
            + "if(par.children.length>=6&&el.clientWidth>=70){var withImg=0;for(var j=0;j<par.children.length&&j<24;j++){if(par.children[j].querySelector&&par.children[j].querySelector('img'))withImg++;}if(withImg>=6)return el;}}return null;}"
            // classifyList: só as imagens dadas (nós adicionados);
            // classify() varre tudo e fica p/ a 1ª aplicação/troca de
            // colunas. Imagem ainda pequena ou sem card não é marcada
            // como vista: ganha 1 retry + espera o load, senão o pin
            // ficava fora da grade para sempre
            + "function classifyList(imgs,retry){var again=[];for(var i=0;i<imgs.length;i++){var im=imgs[i];"
            + "if(!im)continue;"
            + "if(im.clientWidth<60||im.clientHeight<40){if(!(im.dataset&&im.dataset.vcChecked))again.push(im);"
            + "if(im.dataset&&!im.dataset.vcWait){im.dataset.vcWait='1';im.addEventListener('load',function(){classifyList([im],false);},{once:true});}continue;}"
            + "var card=cardOf(im);if(!card||!card.parentElement){if(!(im.dataset&&im.dataset.vcChecked))again.push(im);continue;}"
            + "if(im.dataset)im.dataset.vcChecked='1';"
            // mesmo já vista: se o site tirou vc-pin/vc-grid, recoloca
            + "card.classList.add('vc-pin');card.parentElement.classList.add('vc-grid');}"
            + "if(retry&&again.length)setTimeout(function(){classifyList(again,false);},700);}"
            + "function classify(){classifyList(document.images,true);}"
            + "var timer=null;var pending=[];var seen=(typeof Set!=='undefined')?new Set():null;"
            + "function queue(im){if(seen){if(seen.has(im))return;seen.add(im);}pending.push(im);}"
            + "var obs=new MutationObserver(function(muts){"
            + "for(var m=0;m<muts.length;m++){var added=muts[m].addedNodes;if(!added)continue;"
            + "for(var n=0;n<added.length;n++){var node=added[n];if(!node)continue;"
            + "if(node.tagName==='IMG')queue(node);"
            + "else if(node.querySelectorAll){var found=node.querySelectorAll('img');for(var f=0;f<found.length;f++)queue(found[f]);}}}"
            + "if(timer||!pending.length)return;timer=setTimeout(function(){timer=null;var batch=pending;pending=[];if(seen)seen.clear();classifyList(batch,true);},350);});"
            + "obs.observe(document.documentElement,{childList:true,subtree:true});"
            + "window.__vcDense={on:true,cols:" + cols + ",obs:obs,classify:classify};classify();return 'ok';}catch(e){return 'err';}})();";
        webView.evaluateJavascript(js, null);
    }

    static void remove(WebView webView) {
    
        if (webView == null) {
            return;
        }
        webView.evaluateJavascript("(function(){try{if(window.__vcDense){window.__vcDense.obs.disconnect();window.__vcDense=null;}var s=document.getElementById('vc-dense-style');if(s)s.remove();var els=document.querySelectorAll('.vc-pin,.vc-grid');for(var i=0;i<els.length;i++){els[i].classList.remove('vc-pin','vc-grid');}var ims=document.images;for(var j=0;j<ims.length;j++){if(ims[j].dataset){delete ims[j].dataset.vcChecked;delete ims[j].dataset.vcWait;}}return 'off';}catch(e){return 'err';}})();", null);
    }
}
