package com.victor.victorcria;

import android.app.AlertDialog;
import android.content.DialogInterface;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Diálogos de pasta/imagem: opções, renomear, mover, excluir
 *  (lixeira), escolher pasta de destino e adicionar imagens.
 *  Extraído da MainActivity sem mudar comportamento. */
final class FolderImageDialogs {
    private FolderImageDialogs() { }

    static void chooseDestinationFolder(MainActivity host, final String str, final Consumer<Store.Topic> consumer) {
        ArrayList arrayList = new ArrayList();
        for (Store.Topic topic : host.store.topics) {
            arrayList.add(topic.name + "  (" + topic.images.size() + " imagens)");
        }
        final int size = host.store.topics.size();
        boolean z = (str == null || str.trim().isEmpty()) ? false : true;
        if (z) {
            arrayList.add("＋ Nova pasta: " + str.trim());
        }
        arrayList.add("＋ Nova pasta com outro nome…");
        NotesDialog.showSmooth(host.themedDialog().setTitle("Colocar as imagens em qual pasta?").setItems((CharSequence[]) arrayList.toArray(new String[0]), new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda239
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                m47x6b5f2e5e(host, size, consumer, z, str, dialogInterface, i);
            }
        }).create(), null);
    }

    static void m46xf71ff5ff(MainActivity host, Consumer consumer, String str) {
        consumer.accept(host.store.addTopic(str));
    }

    static void m47x6b5f2e5e(MainActivity host, int i, final Consumer consumer, boolean z, String str, DialogInterface dialogInterface, int i2) {
        if (i2 < i) {
            consumer.accept(host.store.topics.get(i2));
        } else if (z && i2 == i) {
            consumer.accept(host.store.addTopic(str.trim()));
        } else {
            host.promptName("Nova pasta", z ? str.trim() : "", new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda39
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    m46xf71ff5ff(host, consumer, (String) obj);
                }
            });
        }
    }

    static void confirmDeleteFolder(MainActivity host, final Store.Topic topic) {
        host.confirmDelete("Excluir pasta?", "\"" + topic.name + "\" e suas " + topic.images.size() + " imagens saem do app (inclusive da prancheta)." + host.trashNote() + " As fotos originais da galeria não são afetadas.", "Excluir", new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda131
            @Override // java.lang.Runnable
            public final void run() {
                m54lambda$confirmDeleteFolder$25$comvictorvictorcriaMainActivity(host, topic);
            }
        }, new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda132
            @Override // java.lang.Runnable
            public final void run() {
                m55lambda$confirmDeleteFolder$26$comvictorvictorcriaMainActivity(host, topic);
            }
        });
    }

    static void confirmDeleteImage(MainActivity host, final Store.Topic topic, final Store.ImageItem imageItem) {
        host.confirmDelete("Excluir imagem?", "Ela sai da pasta e da prancheta." + host.trashNote() + " A foto original da galeria não é afetada.", "Excluir", new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda207
            @Override // java.lang.Runnable
            public final void run() {
                m56lambda$confirmDeleteImage$67$comvictorvictorcriaMainActivity(host, topic, imageItem);
            }
        }, new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda208
            @Override // java.lang.Runnable
            public final void run() {
                m57lambda$confirmDeleteImage$68$comvictorvictorcriaMainActivity(host, imageItem, topic);
            }
        });
    }

    static void m54lambda$confirmDeleteFolder$25$comvictorvictorcriaMainActivity(MainActivity host, Store.Topic topic) {
        host.store.trashTopic(topic);
        if (host.currentTopic == topic) {
            host.currentTopic = null;
        }
        host.render();
        host.toast("Pasta movida para a lixeira (30 dias).");
    }

    static void m55lambda$confirmDeleteFolder$26$comvictorvictorcriaMainActivity(MainActivity host, Store.Topic topic) {
        host.store.deleteTopic(topic);
        if (host.currentTopic == topic) {
            host.currentTopic = null;
        }
        host.render();
        host.toast("Pasta excluída.");
    }

    static void m56lambda$confirmDeleteImage$67$comvictorvictorcriaMainActivity(MainActivity host, Store.Topic topic, Store.ImageItem imageItem) {
        host.store.trashImage(topic, imageItem);
        host.viewerController.dismissOverlay();
        host.render();
        host.toast("Imagem movida para a lixeira (30 dias).");
    }

    static void m57lambda$confirmDeleteImage$68$comvictorvictorcriaMainActivity(MainActivity host, Store.ImageItem imageItem, Store.Topic topic) {
        host.thumbLoader.invalidateImage(imageItem);
        host.store.deleteImage(topic, imageItem);
        host.viewerController.dismissOverlay();
        host.render();
        host.toast("Imagem excluída.");
    }

    static void folderOptions(MainActivity host, final Store.Topic topic) {
        NotesDialog.showSmooth(host.themedDialog().setTitle(topic.name).setItems(new String[]{"Abrir pasta", "Adicionar à prancheta", "Renomear", "Reorganizar", "Apagar"}, new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda287
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                m83lambda$folderOptions$20$comvictorvictorcriaMainActivity(host, topic, dialogInterface, i);
            }
        }).create(), null);
    }

    static void m82lambda$folderOptions$19$comvictorvictorcriaMainActivity(MainActivity host, Store.Topic topic, String str) {
        topic.name = str;
        host.store.save();
        host.render();
    }

    static void m83lambda$folderOptions$20$comvictorvictorcriaMainActivity(MainActivity host, final Store.Topic topic, DialogInterface dialogInterface, int i) {
        if (i == 0) {
            host.currentTopic = topic;
            host.exitSelection();
            host.render();
        } else {
            if (i == 1) {
                host.chooseFolderImagesForBoard(topic);
                return;
            }
            if (i == 2) {
                host.promptName("Renomear pasta", topic.name, new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda2
                    @Override // java.util.function.Consumer
                    public final void accept(Object obj) {
                        m82lambda$folderOptions$19$comvictorvictorcriaMainActivity(host, topic, (String) obj);
                    }
                });
            } else if (i == 3) {
                host.enterFolderReorder();
            } else {
                confirmDeleteFolder(host, topic);
            }
        }
    }

    static void imageOptions(MainActivity host, final Store.Topic topic, final Store.ImageItem imageItem, boolean z) {
        AlertDialog.Builder title = host.themedDialog().setTitle(imageItem.hasTitle() ? imageItem.title.trim() : "Imagem");
        String[] strArr = new String[7];
        strArr[0] = "Ver em tela cheia";
        strArr[1] = "Adicionar à prancheta";
        strArr[2] = "Renomear";
        strArr[3] = z ? "Reorganizar" : "Reorganizar na pasta";
        strArr[MainActivity.TAB_LESSONS] = imageItem.hasNote() ? "Ver / editar notas ✎" : "Adicionar notas";
        strArr[5] = "Mover para outra pasta";
        strArr[MainActivity.TAB_PROFILE] = "Apagar";
        NotesDialog.showSmooth(title.setItems(strArr, new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda312
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                m88lambda$imageOptions$63$comvictorvictorcriaMainActivity(host, topic, imageItem, dialogInterface, i);
            }
        }).create(), null);
    }

    static void m87lambda$imageOptions$62$comvictorvictorcriaMainActivity(MainActivity host, Store.ImageItem imageItem, String str) {
        String str2 = null;
        imageItem.title = str;
        host.store.save();
        host.render();
        if (str.isEmpty()) {
            str2 = "Título removido.";
        } else {
            str2 = "Imagem renomeada para \"" + str + "\".";
        }
        host.toast(str2);
    }

    static void m88lambda$imageOptions$63$comvictorvictorcriaMainActivity(MainActivity host, Store.Topic topic, final Store.ImageItem imageItem, DialogInterface dialogInterface, int i) {
        if (i == 0) {
            host.openViewer(topic, imageItem);
            return;
        }
        if (i == 1) {
            host.chooseBoardForImage(imageItem);
            return;
        }
        if (i == 2) {
            host.promptName("Renomear imagem", imageItem.title == null ? "" : imageItem.title, true, new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda55
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    m87lambda$imageOptions$62$comvictorvictorcriaMainActivity(host, imageItem, (String) obj);
                }
            });
            return;
        }
        if (i == 3) {
            host.enterImageReorder(topic);
            return;
        }
        if (i == MainActivity.TAB_LESSONS) {
            host.openNotes(imageItem, new MainActivity$$ExternalSyntheticLambda56(host));
        } else if (i == 5) {
            moveImage(host, topic, imageItem);
        } else {
            confirmDeleteImage(host, topic, imageItem);
        }
    }

    static void moveImage(MainActivity host, final Store.Topic topic, final Store.ImageItem imageItem) {
        ArrayList arrayList = new ArrayList();
        for (Store.Topic topic2 : host.store.topics) {
            if (topic2 != topic) {
                arrayList.add(topic2);
            }
        }
        if (arrayList.isEmpty()) {
            host.toast("Crie outra pasta primeiro para mover a imagem.");
            return;
        }
        String[] strArr = new String[arrayList.size()];
        for (int i = 0; i < arrayList.size(); i++) {
            strArr[i] = ((Store.Topic) arrayList.get(i)).name;
        }
        NotesDialog.showSmooth(host.themedDialog().setTitle("Mover para…").setItems(strArr, new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda1
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i2) {
                m110lambda$moveImage$66$comvictorvictorcriaMainActivity(host, topic, imageItem, arrayList, dialogInterface, i2);
            }
        }).create(), null);
    }

    static void m110lambda$moveImage$66$comvictorvictorcriaMainActivity(MainActivity host, Store.Topic topic, Store.ImageItem imageItem, List list, DialogInterface dialogInterface, int i) {
        topic.images.remove(imageItem);
        topic.touch();
        ((Store.Topic) list.get(i)).images.add(imageItem);
        ((Store.Topic) list.get(i)).touch();
        host.store.save();
        host.render();
        host.toast("Imagem movida para \"" + ((Store.Topic) list.get(i)).name + "\".");
    }

    static void pickFolderThenImages(MainActivity host) {
        if (host.store.topics.isEmpty()) {
            host.promptName("Nova pasta", "", new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda171
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    m117xbf131f4b(host, (String) obj);
                }
            });
            return;
        }
        String[] strArr = new String[host.store.topics.size()];
        for (int i = 0; i < host.store.topics.size(); i++) {
            strArr[i] = host.store.topics.get(i).name;
        }
        NotesDialog.showSmooth(host.themedDialog().setTitle("Adicionar em qual pasta?").setItems(strArr, new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda172
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i2) {
                m118xbc81f775(host, dialogInterface, i2);
            }
        }).create(), null);
    }

    static void m117xbf131f4b(MainActivity host, String str) {
        host.pickImagesFor(host.store.addTopic(str));
    }

    static void m118xbc81f775(MainActivity host, DialogInterface dialogInterface, int i) {
        host.pickImagesFor(host.store.topics.get(i));
    }
}
