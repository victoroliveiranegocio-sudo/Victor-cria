package com.victor.victorcria;

import android.app.AlertDialog;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

/** Recipientes de views/dados das grades e listas.
 *  Extraídos da MainActivity na refatoração de arquitetura. */
final class ViewHolders {
    private ViewHolders() { }

    static final class BookHolder {
        android.widget.FrameLayout frame;
        ImageView cover;
        TextView meta;
        TextView placeholder;
        TextView title;

        BookHolder() {
        }
    }

    static final class FolderHolder {
        GradientImageView big;
        GradientImageView bottom;
        GradientImageView extra1;
        GradientImageView extra2;
        int folderStyle = -1;
        android.widget.FrameLayout strip;
        android.widget.FrameLayout coverFrame;
        TextView count;
        TextView dragBadge;
        TextView name;
        GradientImageView top;

        FolderHolder() {
        }
    }

    static final class ImageHolder {
        TextView check;
        TextView dragBadge;
        ImageView image;
        TextView noteBadge;
        TextView titleLabel;

        ImageHolder() {
        }
    }

    static final class ScannedBook {
        String documentId = null;
        String folderPath = null;
        String id = null;
        long modified;
        long size;
        String title = null;
        String uri = null;

        ScannedBook() {
        }
    }

    static final class ImportProgress {
        volatile boolean cancelled = false;
        ProgressBar bar;
        AlertDialog dialog;
        TextView label;

        ImportProgress() {
        }
    }

    static final class TrashRow {
        Runnable deletePermanently;
        long deletedAt;
        String emoji = null;
        Runnable restore;
        String restoreToast = null;
        String subtitle = null;
        Store.Book thumbBook;
        Store.ImageItem thumbImage;
        String title = null;

        TrashRow() {
        }
    }
}
