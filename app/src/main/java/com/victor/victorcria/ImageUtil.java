package com.victor.victorcria;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import java.io.File;
import java.io.FileOutputStream;

/* loaded from: classes.dex */
public final class ImageUtil {
    private ImageUtil() {
    }

    private static Bitmap applyExifRotation(File file, Bitmap bitmap) {
        try {
            int o = new ExifInterface(file.getAbsolutePath()).getAttributeInt("Orientation", 1);
            Matrix matrix = new Matrix();
            // inclui espelhados (selfie): 2,4,5,7
            switch (o) {
                case 2: matrix.postScale(-1, 1); break;
                case 3: matrix.postRotate(180); break;
                case 4: matrix.postScale(1, -1); break;
                case 5: matrix.postRotate(90); matrix.postScale(-1, 1); break;
                case 6: matrix.postRotate(90); break;
                case 7: matrix.postRotate(270); matrix.postScale(-1, 1); break;
                case 8: matrix.postRotate(270); break;
                default: return bitmap;
            }
            Bitmap createBitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
            if (createBitmap != bitmap) {
                bitmap.recycle();
            }
            return createBitmap;
        } catch (Throwable unused) {
            // OOM na rotação EXIF devolve o bitmap sem girar, não derruba
            return bitmap;
        }
    }

    public static Bitmap decodeSampled(File file, int i) {
        if (i <= 0) i = 256;
        if (file != null && file.exists()) {
            BitmapFactory.Options options = new BitmapFactory.Options();
            int i2 = 1;
            options.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(file.getAbsolutePath(), options);
            if (options.outWidth > 0 && options.outHeight > 0) {
                while (true) {
                    int i3 = i2 * 2;
                    if (Math.max(options.outWidth, options.outHeight) / i3 <= i) {
                        break;
                    }
                    i2 = i3;
                }
                BitmapFactory.Options options2 = new BitmapFactory.Options();
                options2.inSampleSize = i2;
                options2.inPreferredConfig = Bitmap.Config.RGB_565;
                Bitmap decodeFile;
                try {
                    decodeFile = BitmapFactory.decodeFile(file.getAbsolutePath(), options2);
                } catch (OutOfMemoryError e) {
                    return null;
                }
                if (decodeFile == null) {
                    return null;
                }
                return applyExifRotation(file, decodeFile);
            }
        }
        return null;
    }

    public static Bitmap loadOrCreateThumb(File file, File file2, int i) {
        Bitmap decodeFile;
        // thumb só vale se for mais novo que a fonte E tamanho/dimensões
        // forem de thumb (arquivo truncado/original copiado regenera)
        if (file != null && file.exists() && file2.exists()
                && file2.lastModified() >= file.lastModified()
                && thumbDimensionsOk(file, file2, i)
                && (decodeFile = decodeSampled(file2, i)) != null) {
            return decodeFile;
        }
        Bitmap decodeSampled = decodeSampled(file, i);
        if (decodeSampled == null) {
            return null;
        }
        // grava em temporário e renomeia: kill no meio da escrita não
        // deixa JPEG truncado como thumb definitivo (rename no mesmo
        // diretório troca o arquivo de uma vez)
        File tmp = null;
        try {
            File parentFile = file2.getParentFile();
            if (parentFile != null) {
                parentFile.mkdirs();
            }
            tmp = File.createTempFile("thumb-", ".tmp",
                    parentFile != null ? parentFile : new File("."));
            boolean written;
            try (FileOutputStream fileOutputStream = new FileOutputStream(tmp)) {
                written = decodeSampled.compress(Bitmap.CompressFormat.JPEG, 82, fileOutputStream);
                fileOutputStream.flush();
                fileOutputStream.getFD().sync();
            }
            if (!written || tmp.length() == 0) {
                tmp.delete();
            } else {
                // .old+rollback: thumb atual só sai depois do novo entrar
                FileUtil.atomicReplace(tmp, file2);
            }
        } catch (Exception unused) {
            if (tmp != null) tmp.delete();
        }
        return decodeSampled;
    }

    private static boolean thumbDimensionsOk(File source, File thumb, int i) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(thumb.getAbsolutePath(), options);
        return FileUtil.thumbSizeLooksValid(source.length(), thumb.length(),
                options.outWidth, options.outHeight, i);
    }
}
