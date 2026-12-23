package com.victor.victorcria;


/** Referência a uma imagem dentro de uma pasta. */
final class ImageRef {
    final Store.ImageItem item;
    final Store.Topic topic;

    ImageRef(Store.Topic topic, Store.ImageItem imageItem) {
        this.topic = topic;
        this.item = imageItem;
    }
}
