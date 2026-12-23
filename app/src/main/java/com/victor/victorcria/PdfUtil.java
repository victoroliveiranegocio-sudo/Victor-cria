package com.victor.victorcria;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.graphics.pdf.PdfRenderer;
import android.os.ParcelFileDescriptor;
import java.io.Closeable;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

public final class PdfUtil {

    public interface FdSupplier {
        ParcelFileDescriptor open() throws IOException;
    }

    public static final class Session implements Closeable {
        private volatile boolean closed;
        private final ParcelFileDescriptor fd;
        private final PdfRenderer renderer;

        public Session(ParcelFileDescriptor parcelFileDescriptor) throws IOException {
            this.fd = parcelFileDescriptor;
            try {
                this.renderer = new PdfRenderer(parcelFileDescriptor);
            } catch (IOException | RuntimeException e) {
                try { this.fd.close(); } catch (IOException unused) { }
                if (e instanceof IOException) throw (IOException) e;
                throw new IOException(e);
            }
        }

        public Session(File file) throws IOException {
            this(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY));
        }

        public boolean isClosed() { return this.closed; }

        /** Marca fechada JA (render novo nem comeca, cache nao
         *  repovoa) e fecha de verdade fora da thread chamadora:
         *  fechar na UI esperava o render em curso na trava da
         *  sessao e travava o voltar. */
        public void requestCloseAsync(
                java.util.concurrent.Executor executor) {
            if (this.closed) return;
            this.closed = true;
            if (executor != null) {
                try {
                    executor.execute(this::closeNow);
                    return;
                } catch (RuntimeException ignored) { }
            }
            closeNow();
        }

        private void closeNow() {
            synchronized (this) {
                try { this.renderer.close(); } catch (Exception unused) { }
                try { this.fd.close(); } catch (Exception unused) { }
            }
        }

        @Override
        public void close() {
            if (this.closed) return;
            this.closed = true;
            closeNow();
        }

        public int pageCount() {
            synchronized (this) {
                return this.closed ? 0 : this.renderer.getPageCount();
            }
        }

        public Bitmap renderPage(int i, int i2, int i3, long j) {
            synchronized (this) {
                if (this.closed || i < 0 || i >= this.renderer.getPageCount()) return null;
                PdfRenderer.Page page = null;
                try {
                    page = this.renderer.openPage(i);
                    float max = Math.max(1, page.getWidth());
                    float f = i2 / max;
                    float max2 = Math.max(1, page.getHeight());
                    if (max2 * f > i3) f = i3 / max2;
                    long j2 = ((long) (max * f)) * ((long) (max2 * f));
                    if (j2 > j) f *= (float) Math.sqrt((double) j / j2);
                    Bitmap bmp = Bitmap.createBitmap(Math.max(1, Math.round(max * f)),
                            Math.max(1, Math.round(max2 * f)), Bitmap.Config.ARGB_8888); // PdfRenderer exige ARGB_8888: em RGB_565 o render() lança exceção e a página não carrega (regressão 2.7.3)
                    bmp.eraseColor(-1);
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                    return bmp;
                } catch (Exception | OutOfMemoryError unused) {
                    return null;
                } finally {
                    if (page != null) try { page.close(); } catch (Exception unused) { }
                }
            }
        }
        /**
         * Renderiza só um recorte da página em alta resolução (camada
         * de detalhe do zoom). As coordenadas do recorte são as do
         * bitmap base da faixa (largura {@code baseWidth}): a página
         * inteira renderizada nessa largura é o sistema de
         * coordenadas do leitor, então o recorte cai exatamente sobre
         * o trecho borrado sem mudar geometria, escala nem posição.
         * O bitmap de saída tem no máximo {@code maxPixels} pixels:
         * zoom de 8x não vira página gigante na memória, só o trecho
         * visível (com margem) fica nítido.
         */
        public Bitmap renderRegion(int pageIndex, int baseWidth,
                float regionX, float regionY, float regionW, float regionH,
                float bitmapPerBasePx, long maxPixels) {
            synchronized (this) {
                if (this.closed || pageIndex < 0
                        || pageIndex >= this.renderer.getPageCount()
                        || baseWidth <= 0 || regionW <= 0f || regionH <= 0f
                        || !(bitmapPerBasePx > 0f)) return null;
                PdfRenderer.Page page = null;
                try {
                    page = this.renderer.openPage(pageIndex);
                    float pageW = Math.max(1, page.getWidth());
                    float pageH = Math.max(1, page.getHeight());
                    // altura do bitmap base desta página (mesma conta
                    // do renderPage: largura manda, altura acompanha)
                    float baseH = pageH * baseWidth / pageW;
                    float x0 = Math.max(0f, Math.min(regionX, baseWidth - 1f));
                    float y0 = Math.max(0f, Math.min(regionY, baseH - 1f));
                    float w = Math.min(regionW, baseWidth - x0);
                    float h = Math.min(regionH, baseH - y0);
                    if (w < 1f || h < 1f) return null;
                    float scale = bitmapPerBasePx;
                    long pixels = (long) (w * scale) * (long) (h * scale);
                    if (pixels > maxPixels && pixels > 0) {
                        scale *= (float) Math.sqrt((double) maxPixels / pixels);
                    }
                    int bw = Math.max(1, Math.round(w * scale));
                    int bh = Math.max(1, Math.round(h * scale));
                    Bitmap bmp = Bitmap.createBitmap(bw, bh,
                            Bitmap.Config.ARGB_8888);
                    bmp.eraseColor(-1);
                    // pontos da página -> pixels do recorte
                    float k = scale * baseWidth / pageW;
                    Matrix matrix = new Matrix();
                    matrix.setScale(k, k);
                    matrix.postTranslate(-x0 * scale, -y0 * scale);
                    page.render(bmp, new Rect(0, 0, bw, bh), matrix,
                            PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                    return bmp;
                } catch (Exception | OutOfMemoryError unused) {
                    return null;
                } finally {
                    if (page != null) try { page.close(); } catch (Exception unused) { }
                }
            }
        }
    }

    private PdfUtil() { }

    public static Bitmap loadOrCreateThumb(FdSupplier fdSupplier, File file, int i) {
        if (file.exists() && file.length() > 0) {
            Bitmap decodeFile = ImageUtil.decodeSampled(file, i);
            if (decodeFile != null) return decodeFile;
        }
        Session session = null;
        try {
            ParcelFileDescriptor open = fdSupplier.open();
            if (open == null) return null;
            session = new Session(open);
            long j = i;
            Bitmap renderPage = session.renderPage(0, i, (i * 3) / 2, ((j * j) * 3) / 2);
            if (renderPage == null) return null;
            // temporário + rename: kill no meio não deixa thumb truncado
            File tmp = null;
            try {
                File parentFile = file.getParentFile();
                if (parentFile != null) parentFile.mkdirs();
                tmp = File.createTempFile("thumb-", ".tmp",
                        parentFile != null ? parentFile : new File("."));
                boolean written;
                try (FileOutputStream out = new FileOutputStream(tmp)) {
                    written = renderPage.compress(Bitmap.CompressFormat.JPEG, 82, out);
                }
                if (!written || tmp.length() == 0 || !tmp.renameTo(file)) {
                    tmp.delete();
                }
            } catch (Exception unused) {
                if (tmp != null) tmp.delete();
            }
            return renderPage;
        } catch (Exception unused) {
            return null;
        } finally {
            if (session != null) session.close();
        }
    }

    public static Bitmap loadOrCreateThumb(final File file, File file2, int i) {
        return loadOrCreateThumb(() -> ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY), file2, i);
    }

    public static int pageCount(FdSupplier fdSupplier) {
        Session session = null;
        try {
            ParcelFileDescriptor open = fdSupplier.open();
            if (open == null) return -1;
            session = new Session(open);
            int pageCount = session.pageCount();
            return pageCount > 0 ? pageCount : -1;
        } catch (Exception unused) {
            return -1;
        } finally {
            if (session != null) session.close();
        }
    }

    public static int pageCount(final File file) {
        if (file == null || !file.exists() || file.length() == 0) return -1;
        return pageCount(() -> ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY));
    }
}
