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

    static void loadPhotoInto(MainActivity host, final ImageView imageView, final TextView textView) {
        if (!host.store.hasProfilePhoto()) {
            imageView.setImageBitmap(null);
            if (textView != null) {
                textView.setVisibility(0);
                return;
            }
            return;
        }
        final File profilePhotoFile = host.store.profilePhotoFile();
        String str = "profile:" + profilePhotoFile.lastModified() + ":" + profilePhotoFile.length();
        imageView.setTag(str);
        Bitmap bitmap = host.thumbCache.get(str);
        if (bitmap == null) {
            // avatar é pequeno: decodifica na hora em 256px em vez de
            // esperar atrás da fila de miniaturas da grade (era por
            // isso que a foto só aparecia bem depois de abrir o app)
            bitmap = ImageUtil.decodeSampled(profilePhotoFile, 256);
            if (bitmap != null) host.thumbCache.put(str, bitmap);
        }
        if (bitmap == null) {
            if (textView != null) textView.setVisibility(0);
            return;
        }
        imageView.setImageBitmap(bitmap);
        if (textView != null) {
            textView.setVisibility(8);
        }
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
