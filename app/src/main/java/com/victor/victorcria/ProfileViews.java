package com.victor.victorcria;

import android.graphics.Bitmap;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Peças do perfil: foto de perfil (decodificada na hora em 256px,
 *  sem esperar a fila de miniaturas — foto já na abertura), campo
 *  de texto do perfil e textos da lixeira. Extraído da
 *  MainActivity sem mudar comportamento. */
final class ProfileViews {
    private ProfileViews() { }

    /** Foto de perfil hi-res (padrao DRAWING V, 768px sem
     *  teto de miniatura): cache entra pronta sem piscar;
     *  fora dele decodifica fora da UI e a inicial segura o
     *  lugar ate chegar. */
    static final int PROFILE_MAX = 768;

    static void loadPhotoInto(MainActivity host, final ImageView imageView, final TextView textView) {
        if (!host.store.hasProfilePhoto()) {
            imageView.setImageBitmap(null);
            if (textView != null) textView.setVisibility(0);
            return;
        }
        final File profilePhotoFile = host.store.profilePhotoFile();
        String str = "profile-hi:" + profilePhotoFile.lastModified() + ":" + profilePhotoFile.length();
        imageView.setTag(str);
        Bitmap bitmap = host.thumbCache.get(str);
        if (bitmap != null && !bitmap.isRecycled()) {
            imageView.setImageBitmap(bitmap);
            if (textView != null) textView.setVisibility(8);
            return;
        }
        host.thumbPool.execute(() -> {
            Bitmap bmp = ImageUtil.decodeSampled(
                    profilePhotoFile, PROFILE_MAX);
            if (bmp == null) return;
            host.thumbCache.put(str, bmp);
            host.runOnUiThread(() -> {
                if (str.equals(imageView.getTag())) {
                    imageView.setImageBitmap(bmp);
                    if (textView != null) {
                        textView.setVisibility(8);
                    }
                }
            });
        });
    }

    static EditText input(MainActivity host, String str, String str2) {
        EditText editText = new EditText(host);
        editText.setHint(str);
        editText.setHintTextColor(Ui.TEXT_DIM);
        editText.setTextColor(Ui.TEXT);
        editText.setTextSize(16.0f);
        editText.setSingleLine(true);
        // caixa Nome/Foco: vidro referencia, sem faixa
        // atravessando nem recorte nas bordas
        editText.setBackground(UiChrome.glassBoxBg(host));
        editText.setPadding(host.dp(18), host.dp(14), host.dp(18), host.dp(14));
        if (str2 != null) {
            editText.setText(str2);
            editText.setSelection(editText.getText().length());
        }
        return editText;
    }

    static String trashNote(MainActivity host) {
        return host.store.trashEnabled ? " Na lixeira, fica guardado por 30 dias e dá para restaurar no Perfil → Lixeira." : "";
    }

    static String trashSubtitle(String str, long j) {
        String str2 = null;
        String format = new SimpleDateFormat("dd/MM/yyyy", Locale.ROOT).format(new Date(j));
        long daysRemaining = TrashUtil.daysRemaining(j, System.currentTimeMillis());
        if (daysRemaining <= 0) {
            str2 = "vence hoje";
        } else if (daysRemaining == 1) {
            str2 = "resta 1 dia";
        } else {
            str2 = "restam " + daysRemaining + " dias";
        }
        return str + " · excluído em " + format + " · " + str2;
    }
}
