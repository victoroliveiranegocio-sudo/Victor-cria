package com.victor.victorcria;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

/** Posicionamento de itens novos na prancheta: procura o primeiro
 *  espaço livre numa grade de 4 colunas, sem sobrepor o que já está
 *  lá (folga de 16). Extraído da MainActivity sem mudar o cálculo. */
final class BoardLayout {
    private BoardLayout() { }

    static float[] freePosition(Store.Board board, float f, float f2) {
        boolean z;
        for (int i = 0; i < 200; i++) {
            for (int i2 = 0; i2 < 4; i2++) {
                float f3 = (i2 * 280.0f) + 40.0f;
                float f4 = (i * 340.0f) + 40.0f;
                Iterator<Store.BoardItem> it = board.items.iterator();
                while (true) {
                    if (!it.hasNext()) {
                        z = true;
                        break;
                    }
                    Store.BoardItem next = it.next();
                    if (f3 < next.x + next.w + 16.0f && f3 + f + 16.0f > next.x && f4 < next.y + next.h + 16.0f && f4 + f2 + 16.0f > next.y) {
                        z = false;
                        break;
                    }
                }
                if (z) {
                    return new float[]{f3, f4};
                }
            }
        }
        float f5 = 40.0f;
        for (Store.BoardItem boardItem : board.items) {
            f5 = Math.max(f5, boardItem.y + boardItem.h + 40.0f);
        }
        return new float[]{40.0f, f5};
    }

    static final class Placement {
        int added;
        int duplicates;
        float startY;
    }

    /** Coloca as imagens novas em grade de 4 colunas abaixo do que
     *  já está na prancheta, pulando duplicadas. heightFor dá a
     *  altura de cada imagem na largura padrão de 240. */
    static Placement placeImages(Store.Board board,
            List<Store.ImageItem> list,
            Function<Store.ImageItem, Float> heightFor) {
        Placement result = new Placement();
        HashSet<String> hashSet = new HashSet<>();
        float f2 = 40.0f;
        float f3 = 40.0f;
        for (Store.BoardItem boardItem : board.items) {
            hashSet.add(boardItem.imageId);
            f3 = Math.max(f3, boardItem.y + boardItem.h + 40.0f);
        }
        result.startY = f3;
        ArrayList<Store.ImageItem> arrayList = new ArrayList<>();
        int i = 0;
        for (Store.ImageItem imageItem : list) {
            if (hashSet.contains(imageItem.id)) {
                i++;
            } else {
                arrayList.add(imageItem);
                hashSet.add(imageItem.id);
            }
        }
        result.added = arrayList.size();
        result.duplicates = i;
        float f4 = f3;
        int i2 = 0;
        float f5 = 0.0f;
        while (i2 < arrayList.size()) {
            float f;
            if (i2 <= 0 || i2 % 4 != 0) {
                f = f5;
            } else {
                f4 += f5 + f2;
                f = 0.0f;
            }
            Store.ImageItem imageItem2 = arrayList.get(i2);
            float aspectHeight = heightFor.apply(imageItem2);
            board.items.add(new Store.BoardItem(UUID.randomUUID().toString(),
                    imageItem2.id, ((i2 % 4) * 280.0f) + f2, f4, 240.0f,
                    aspectHeight));
            f5 = Math.max(f, aspectHeight);
            i2++;
            f2 = 40.0f;
        }
        return result;
    }

    /** Enquadra a câmera da prancheta nas imagens recém-colocadas. */
    static void frameNewImages(Store.Board board, float startY,
            int widthPixels, int dp16, int dp32) {
        float min = Math.min(1.0f, Math.max(0.35f,
                (widthPixels - dp32) / 1120.0f));
        board.scale = min;
        board.tx = dp16 - (40.0f * min);
        board.ty = dp16 - (startY * min);
    }
}
