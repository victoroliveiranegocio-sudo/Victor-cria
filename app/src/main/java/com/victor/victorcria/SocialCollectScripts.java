package com.victor.victorcria;

/** Scripts injetados na página para coletar imagens: leitura da
 *  pasta inteira rolando e acumulando (o Pinterest descarta as de
 *  cima), e parada com última coleta voltando à posição inicial.
 *  Extraído da MainActivity na refatoração da área de sites/WebView. */
final class SocialCollectScripts {
    private SocialCollectScripts() { }

    static final String SCROLL_COLLECT_JS =
        "(function(){if(window.__vcIv)clearInterval(window.__vcIv);window.__vcSeen={};var startY=window.scrollY;window.__vcStartY=startY;"
        + "function grab(){var ims=document.images;var cutY=1e9;"
        + "var heads=document.querySelectorAll('h1,h2,h3,h4');"
        + "for(var h=0;h<heads.length;h++){var t=(heads[h].textContent||'').trim().toLowerCase();"
        + "if(t.length<60&&(/related|relacionad|you may also|more like|recomendad|suggested|sugerid/.test(t))){"
        + "var r=heads[h].getBoundingClientRect();var yy=r.top+window.scrollY;if(yy>200&&yy<cutY)cutY=yy;}}"
        + "for(var k=0;k<ims.length;k++){var im=ims[k];var u=im.currentSrc||im.src;"
        + "if(!u||im.clientWidth<80)continue;"
        + "var ir=im.getBoundingClientRect();if(ir.top+window.scrollY>=cutY)continue;"
        + "var blob=(u+' '+(im.alt||'')+' '+(im.className||'')).toLowerCase();"
        + "if(/\\blive\\b|\\bads?\\b|advert|banner|promo|sponsored|patrocinad/.test(blob))continue;"
        + "var a=im.closest?im.closest('a'):null;"
        + "if(a&&a.href){try{var ah=new URL(a.href).hostname;var ch=location.hostname;"
        + "var base=function(x){var p=x.split('.');return p.slice(-2).join('.');};"
        + "if(base(ah)!==base(ch))continue;}catch(e){}}"
        + "window.__vcSeen[u]=1;}}"
        + "function seenCount(){var n=0;for(var u in window.__vcSeen)n++;return n;}"
        + "window.__vcGrab=grab;grab();var y=0;var step=Math.max(300,window.innerHeight*0.45);var rounds=0;var lastH=0;var lastCount=0;var stable=0;"
        + "window.__vcIv=setInterval(function(){grab();rounds++;"
        + "var h=document.body.scrollHeight;var count=seenCount();"
        + "var atBottom=(y+window.innerHeight>=h-50);"
        + "if(atBottom){if(h===lastH&&count===lastCount)stable++;else stable=0;"
        + "lastH=h;lastCount=count;window.scrollTo(0,h);}"
        + "else{y+=step;window.scrollTo(0,y);stable=0;lastH=h;lastCount=count;}"
        + "if((atBottom&&stable>=12)||rounds>700){clearInterval(window.__vcIv);window.__vcIv=null;grab();"
        + "setTimeout(function(){window.scrollTo(0,startY);"
        + "if(window.VictorCriaImages&&VictorCriaImages.onScrollDone)VictorCriaImages.onScrollDone();},800);}},850);})();";

    static final String STOP_AND_GRAB_JS =
            "if(window.__vcIv){clearInterval(window.__vcIv);window.__vcIv=null;}"
            + "if(window.__vcGrab)window.__vcGrab();"
            + "window.scrollTo(0,window.__vcStartY||0);";
}
