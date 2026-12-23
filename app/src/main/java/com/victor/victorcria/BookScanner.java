package com.victor.victorcria;

/** Varredura recursiva da pasta de livros (PDFs) via SAF. */
public final class BookScanner {
    private BookScanner() { }

    public static java.util.List<ViewHolders.ScannedBook> scanTree(android.content.Context ctx, android.net.Uri treeUri, java.util.function.IntSupplier generation, int expectedGeneration) {
        java.util.List<ViewHolders.ScannedBook> result = new java.util.ArrayList<>();
        java.util.ArrayDeque<String[]> stack = new java.util.ArrayDeque<>();
        try {
            stack.push(new String[]{android.provider.DocumentsContract.getTreeDocumentId(treeUri), ""});
        } catch (Exception e) {
            return null; // erro de leitura não é pasta vazia
        }
        java.util.Set<String> visited = new java.util.HashSet<>();
        String[] cols = {"document_id", "_display_name", "mime_type", "_size", "last_modified"};
        int dirs = 0;
        int entries = 0;
        while (!stack.isEmpty()) {
            if (generation.getAsInt() != expectedGeneration) return null;
            // tetos: estourar devolve null (erro), nunca biblioteca
            // parcial que o chamador trataria como completa e apagaria
            // os livros que ficaram fora da varredura
            if (++dirs > FileUtil.MAX_SCAN_DIRS) return null;
            String[] cur = stack.pop();
            String docId = cur[0], path = cur[1];
            if (docId == null || docId.length() > 4096
                    || path.length() > FileUtil.MAX_SCAN_PATH_CHARS) {
                return null;
            }
            if (!visited.add(docId)) continue;
            android.database.Cursor cursor = null;
            try {
                cursor = ctx.getContentResolver().query(
                    android.provider.DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId),
                    cols, null, null, null);
                if (cursor == null) return null;
                while (cursor.moveToNext()) {
                    if (++entries > FileUtil.MAX_SCAN_ENTRIES) return null;
                    if ((entries & 0x3FF) == 0
                            && generation.getAsInt() != expectedGeneration) {
                        return null;
                    }
                    String childId = cursor.getString(0);
                    String name = cursor.getString(1);
                    String mime = cursor.getString(2);
                    if (childId == null || name == null) continue;
                    if (childId.length() > 4096
                            || name.length() > FileUtil.MAX_SCAN_NAME_CHARS) {
                        continue;
                    }
                    if ("vnd.android.document/directory".equals(mime)) {
                        String childPath = path.isEmpty() ? name : path + "/" + name;
                        int depth = childPath.isEmpty() ? 0
                                : childPath.split("/").length;
                        if (depth > FileUtil.MAX_SCAN_DEPTH
                                || childPath.length()
                                        > FileUtil.MAX_SCAN_PATH_CHARS
                                || stack.size() > FileUtil.MAX_SCAN_DIRS) {
                            return null;
                        }
                        stack.push(new String[]{childId, childPath});
                    } else if ("application/pdf".equals(mime) || name.toLowerCase(java.util.Locale.ROOT).endsWith(".pdf")) {
                        if (result.size() >= FileUtil.MAX_SCAN_BOOKS) return null;
                        ViewHolders.ScannedBook b = new ViewHolders.ScannedBook();
                        b.documentId = childId;
                        b.id = childId;
                        b.title = name.replaceAll("(?i)\\.pdf$", "");
                        b.uri = android.provider.DocumentsContract.buildDocumentUriUsingTree(treeUri, childId).toString();
                        b.folderPath = path;
                        try { b.size = cursor.isNull(3) ? 0 : cursor.getLong(3); } catch (Exception ignored) { }
                        try { b.modified = cursor.isNull(4) ? 0 : cursor.getLong(4); } catch (Exception ignored) { }
                        if (visited.add("book:" + childId)) result.add(b);
                    }
                }
            } catch (Exception e) {
                // falha parcial não pode apagar livros da biblioteca
                if (cursor != null) cursor.close();
                return null;
            } finally {
                if (cursor != null) cursor.close();
            }
        }
        result.sort((a, b) -> a.title.compareToIgnoreCase(b.title));
        return result;
    }
}
