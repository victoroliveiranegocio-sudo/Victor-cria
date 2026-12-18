package com.victor.victorcria;

import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.os.Parcelable;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;

/** Leitura do que outros apps compartilham com o VICTOR CRIA
 *  (imagens e texto). Extraído da MainActivity. */
public final class ShareUtil {
    private ShareUtil() { }

    public static List<Uri> sharedImageUris(Intent intent) {
        LinkedHashSet linkedHashSet = new LinkedHashSet();
        try {
            Parcelable parcelableExtra = intent.getParcelableExtra("android.intent.extra.STREAM");
            if (parcelableExtra instanceof Uri) {
                linkedHashSet.add((Uri) parcelableExtra);
            }
        } catch (Exception unused) {
        }
        try {
            ArrayList parcelableArrayListExtra = intent.getParcelableArrayListExtra("android.intent.extra.STREAM");
            if (parcelableArrayListExtra != null) {
                Iterator it = parcelableArrayListExtra.iterator();
                while (it.hasNext()) {
                    Uri uri = (Uri) it.next();
                    if (uri != null) {
                        linkedHashSet.add(uri);
                    }
                }
            }
        } catch (Exception unused2) {
        }
        ClipData clipData = intent.getClipData();
        if (clipData != null) {
            for (int i = 0; i < clipData.getItemCount(); i++) {
                Uri uri2 = clipData.getItemAt(i).getUri();
                if (uri2 != null) {
                    linkedHashSet.add(uri2);
                }
            }
        }
        if (linkedHashSet.isEmpty() && intent.getData() != null && intent.getType() != null && intent.getType().startsWith("image/")) {
            linkedHashSet.add(intent.getData());
        }
        return new ArrayList(linkedHashSet);
    }

    public static String sharedText(Intent intent) {
        String stringExtra = intent.getStringExtra("android.intent.extra.TEXT");
        if (stringExtra == null || stringExtra.trim().isEmpty()) {
            stringExtra = intent.getStringExtra("android.intent.extra.HTML_TEXT");
        }
        if ((stringExtra != null && !stringExtra.trim().isEmpty()) || intent.getClipData() == null) {
            return stringExtra;
        }
        ClipData clipData = intent.getClipData();
        for (int i = 0; i < clipData.getItemCount(); i++) {
            CharSequence text = clipData.getItemAt(i).getText();
            if (text != null && text.length() > 0) {
                return text.toString();
            }
        }
        return stringExtra;
    }

    public static List<Uri> urisFrom(Intent intent) {
        ArrayList arrayList = new ArrayList();
        ClipData clipData = intent.getClipData();
        if (clipData != null) {
            for (int i = 0; i < clipData.getItemCount(); i++) {
                Uri uri = clipData.getItemAt(i).getUri();
                if (uri != null) {
                    arrayList.add(uri);
                }
            }
        } else if (intent.getData() != null) {
            arrayList.add(intent.getData());
        }
        return arrayList;
    }
}
