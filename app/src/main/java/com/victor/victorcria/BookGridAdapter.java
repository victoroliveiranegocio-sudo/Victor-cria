package com.victor.victorcria;

import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;

/** Grade de livros/PDFs. Extraído da MainActivity na refatoração. */
final class BookGridAdapter extends BaseAdapter {
    private final MainActivity host;

    private final java.util.WeakHashMap<View, String> styleSigs =
            new java.util.WeakHashMap<>();
    BookGridAdapter(MainActivity host) {
        this.host = host;
    }

    @Override // android.widget.Adapter
    public int getCount() {
        return host.readerController.filteredBooks.size();
    }

    @Override // android.widget.Adapter
    public Object getItem(int i) {
        return i >= 0 && i < host.readerController.filteredBooks.size()
                ? host.readerController.filteredBooks.get(i) : null;
    }

    @Override // android.widget.Adapter
    public long getItemId(int i) {
        return i;
    }

    @Override // android.widget.Adapter
    public View getView(int i, View view, ViewGroup viewGroup) {
        LinearLayout linearLayout;
        ViewHolders.BookHolder bookHolder;
        int bookColumns = host.bookColumns();
        int dp = ((host.getResources().getDisplayMetrics().widthPixels - host.dp(32)) - host.dp((bookColumns - 1) * 8)) / bookColumns;
        int i2 = (dp * MainActivity.TAB_LESSONS) / 3;
        if ((view instanceof LinearLayout) && (view.getTag() instanceof ViewHolders.BookHolder)) {
            linearLayout = (LinearLayout) view;
            bookHolder = (ViewHolders.BookHolder) view.getTag();
        } else {
            linearLayout = new LinearLayout(host);
            linearLayout.setOrientation(1);
            bookHolder = new ViewHolders.BookHolder();
            FrameLayout frameLayout = new FrameLayout(host);
            bookHolder.frame = frameLayout;
            bookHolder.placeholder = host.text("PDF", 20.0f, Ui.TEXT_DIM, true);
            bookHolder.placeholder.setGravity(17);
            frameLayout.addView(bookHolder.placeholder, new FrameLayout.LayoutParams(-1, -1));
            bookHolder.cover = new ImageView(host);
            bookHolder.cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
            frameLayout.addView(bookHolder.cover, new FrameLayout.LayoutParams(-1, -1));
            linearLayout.addView(frameLayout, new LinearLayout.LayoutParams(-1, i2));
            bookHolder.title = host.text("", 13.0f, Ui.TEXT, true);
            bookHolder.title.setMaxLines(2);
            bookHolder.title.setEllipsize(TextUtils.TruncateAt.END);
            bookHolder.title.setPadding(0, host.dp(MainActivity.TAB_PROFILE), 0, 0);
            linearLayout.addView(bookHolder.title, new LinearLayout.LayoutParams(-1, host.dp(40)));
            bookHolder.meta = host.text("", 11.0f, Ui.TEXT_DIM, false);
            bookHolder.meta.setSingleLine(true);
            bookHolder.meta.setEllipsize(TextUtils.TruncateAt.END);
            linearLayout.addView(bookHolder.meta);
            linearLayout.setTag(bookHolder);
        }
        String styleSig = Ui.SURFACE_ALT + ":" + Ui.TEXT + ":"
                + Ui.TEXT_DIM + ":" + Appearance.font;
        if (!styleSig.equals(styleSigs.get(linearLayout))) {
            styleSigs.put(linearLayout, styleSig);
            if (bookHolder.frame != null)
                bookHolder.frame.setBackground(host.roundedBg(Ui.SURFACE_ALT, 10));
            bookHolder.title.setTypeface(Appearance.typeface(true));
            bookHolder.meta.setTypeface(Appearance.typeface(false));
        }
        // altura da capa acompanha as colunas mesmo em célula
        // reciclada (antes ficava a altura da criação)
        if (bookHolder.frame != null
                && (bookHolder.frame.getLayoutParams() == null
                        || bookHolder.frame.getLayoutParams().height != i2)) {
            bookHolder.frame.setLayoutParams(
                    new LinearLayout.LayoutParams(-1, i2));
        }
        int cellH = i2 + host.dp(62);
        if (!(linearLayout.getLayoutParams() instanceof AbsListView.LayoutParams)
                || linearLayout.getLayoutParams().width != dp
                || linearLayout.getLayoutParams().height != cellH) {
            linearLayout.setLayoutParams(new AbsListView.LayoutParams(dp, cellH));
        }
        Store.Book book = i >= 0 && i < host.readerController.filteredBooks.size()
                ? host.readerController.filteredBooks.get(i) : null;
        if (book == null) {
            bookHolder.title.setText("");
            bookHolder.meta.setText("");
            bookHolder.cover.setImageBitmap(null);
            return linearLayout;
        }
        String bookTitle = book.title == null ? "" : book.title;
        if (!bookTitle.contentEquals(bookHolder.title.getText())) {
            bookHolder.title.setText(bookTitle);
        }
        StringBuilder sb = new StringBuilder();
        if (book.pageCount > 0) {
            sb.append(book.pageCount);
            sb.append(book.pageCount == 1 ? " pág." : " págs.");
        } else if (book.pageCount < 0) {
            sb.append("não abriu");
        } else {
            sb.append("PDF");
        }
        if (book.lastPage > 0 && book.pageCount > 1) {
            sb.append(" · pág. ");
            sb.append(book.lastPage + 1);
            sb.append("/");
            sb.append(book.pageCount);
        } else if (book.fileSize > 0) {
            sb.append(" · ");
            sb.append(FormatUtil.formatSize(book.fileSize));
        }
        if (book.folderPath != null && !book.folderPath.isEmpty() && book.lastPage == 0) {
            sb.append(" · ");
            sb.append(book.folderPath);
        }
        String meta = sb.toString();
        if (!meta.contentEquals(bookHolder.meta.getText())) {
            bookHolder.meta.setText(meta);
        }
        host.loadBookThumbInto(bookHolder.cover, bookHolder.placeholder, book);
        // prefetch das proximas fileiras na direcao da rolagem
        for (int k = 1; k <= bookColumns * 3; k++) {
            int j = i + k;
            if (j < host.readerController.filteredBooks.size()) {
                host.readerController.prefetchBookThumb(
                        host.readerController.filteredBooks.get(j));
            }
        }
        return linearLayout;
    }
}
