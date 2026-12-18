package com.victor.victorcria;

/** Conversão aula encontrada <-> aula favorita salva. */
public final class LessonConvert {
    private LessonConvert() { }

    public static Store.FavoriteLesson favoriteFromVideo(NetUtil.Video video) {

        Store.FavoriteLesson favoriteLesson = new Store.FavoriteLesson(video.id);

        favoriteLesson.title = video.title;

        favoriteLesson.channel = video.channel;

        favoriteLesson.durationText = video.durationText;

        favoriteLesson.viewsText = video.viewsText;

        favoriteLesson.thumbUrl = video.thumbUrl;

        favoriteLesson.lang = video.lang;

        return favoriteLesson;

    }

    public static NetUtil.Video videoFromFavorite(Store.FavoriteLesson favoriteLesson) {

        NetUtil.Video video = new NetUtil.Video();

        video.id = favoriteLesson.videoId;

        video.title = favoriteLesson.title;

        video.channel = favoriteLesson.channel;

        video.durationText = favoriteLesson.durationText;

        video.viewsText = favoriteLesson.viewsText;

        video.thumbUrl = favoriteLesson.thumbUrl;

        video.lang = favoriteLesson.lang;

        return video;

    }
}
