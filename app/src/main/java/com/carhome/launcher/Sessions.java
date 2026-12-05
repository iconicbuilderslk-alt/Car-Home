package com.carhome.launcher;

import android.annotation.TargetApi;
import android.content.ComponentName;
import android.content.Context;
import android.graphics.Bitmap;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.SystemClock;

import java.util.List;

/**
 * Android 5.0+ only. Watches the media sessions of all apps (ZLink, G Connect, Spotify,
 * the head unit's own players...) and copies what is playing into {@link MediaState}.
 */
@TargetApi(21)
final class Sessions {

    private static MediaSessionManager manager;
    private static MediaSessionManager.OnActiveSessionsChangedListener sessionsListener;
    private static MediaController current;
    private static Context appContext;

    private static final MediaController.Callback CALLBACK = new MediaController.Callback() {
        @Override
        public void onPlaybackStateChanged(PlaybackState state) {
            if (state != null && state.getState() != PlaybackState.STATE_PLAYING && manager != null) {
                // Another app may have taken over: look again.
                refresh();
            } else {
                read();
            }
        }

        @Override
        public void onMetadataChanged(MediaMetadata metadata) {
            read();
        }

        @Override
        public void onSessionDestroyed() {
            refresh();
        }
    };

    private Sessions() {
    }

    static void start(Context c) {
        appContext = c.getApplicationContext();
        try {
            manager = (MediaSessionManager) appContext.getSystemService(Context.MEDIA_SESSION_SERVICE);
            if (manager == null) return;
            sessionsListener = new MediaSessionManager.OnActiveSessionsChangedListener() {
                @Override
                public void onActiveSessionsChanged(List<MediaController> controllers) {
                    pick(controllers);
                }
            };
            ComponentName me = new ComponentName(appContext, MediaControl.LISTENER_CLASS);
            manager.addOnActiveSessionsChangedListener(sessionsListener, me);
            pick(manager.getActiveSessions(me));
        } catch (SecurityException e) {
            // Notification access not allowed (yet)
            manager = null;
        }
    }

    static void stop() {
        if (manager != null && sessionsListener != null) {
            try {
                manager.removeOnActiveSessionsChangedListener(sessionsListener);
            } catch (Exception ignored) {
            }
        }
        if (current != null) current.unregisterCallback(CALLBACK);
        current = null;
        manager = null;
        MediaState.clear();
        MediaState.changed();
    }

    private static void refresh() {
        if (manager == null || appContext == null) return;
        try {
            pick(manager.getActiveSessions(new ComponentName(appContext, MediaControl.LISTENER_CLASS)));
        } catch (SecurityException e) {
            read();
        }
    }

    /** Prefers the app that is playing; otherwise the most recent one. */
    private static void pick(List<MediaController> list) {
        MediaController best = null;
        if (list != null) {
            for (MediaController m : list) {
                PlaybackState s = m.getPlaybackState();
                if (s != null && s.getState() == PlaybackState.STATE_PLAYING) {
                    best = m;
                    break;
                }
            }
            if (best == null && appContext != null) {
                // Nothing playing: show the player the user chose, if it has a session
                String chosen = Prefs.get(appContext, Prefs.PLAYER);
                for (MediaController m : list) {
                    if (m.getPackageName().equals(chosen)) {
                        best = m;
                        break;
                    }
                }
            }
            if (best == null && !list.isEmpty()) {
                best = list.get(0);
            }
        }
        if (best != null && current != null && best.getSessionToken().equals(current.getSessionToken())) {
            read();
            return;
        }
        if (current != null) current.unregisterCallback(CALLBACK);
        current = best;
        if (current != null) current.registerCallback(CALLBACK);
        read();
    }

    private static void read() {
        MediaController m = current;
        if (m == null) {
            MediaState.clear();
            MediaState.changed();
            return;
        }
        MediaState.active = true;
        MediaState.sourcePackage = m.getPackageName();
        String name = appContext == null ? null : AppRepository.appName(appContext, m.getPackageName());
        MediaState.source = name != null ? name : m.getPackageName();

        MediaMetadata md = m.getMetadata();
        if (md != null) {
            MediaState.title = firstText(md, MediaMetadata.METADATA_KEY_TITLE, MediaMetadata.METADATA_KEY_DISPLAY_TITLE);
            MediaState.artist = firstText(md, MediaMetadata.METADATA_KEY_ARTIST,
                    MediaMetadata.METADATA_KEY_ALBUM_ARTIST, MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE);
            Bitmap b = md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
            if (b == null) b = md.getBitmap(MediaMetadata.METADATA_KEY_ART);
            if (b == null) b = md.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON);
            MediaState.art = b;
            MediaState.duration = md.getLong(MediaMetadata.METADATA_KEY_DURATION);
        } else {
            MediaState.title = null;
            MediaState.artist = null;
            MediaState.art = null;
            MediaState.duration = -1;
        }

        PlaybackState s = m.getPlaybackState();
        if (s != null) {
            MediaState.playing = s.getState() == PlaybackState.STATE_PLAYING;
            MediaState.position = s.getPosition();
            long updated = android.os.Build.VERSION.SDK_INT >= 22 ? s.getLastPositionUpdateTime() : 0;
            MediaState.positionTime = updated > 0 ? updated : SystemClock.elapsedRealtime();
            MediaState.speed = s.getPlaybackSpeed() == 0 ? 1f : s.getPlaybackSpeed();
        } else {
            MediaState.playing = false;
            MediaState.position = -1;
        }
        MediaState.changed();
    }

    private static String firstText(MediaMetadata md, String... keys) {
        for (String k : keys) {
            CharSequence t = md.getText(k);
            if (t != null && t.length() > 0) return t.toString();
        }
        return null;
    }

    // ------------------------------------------------------------------ controls

    static boolean playPause() {
        MediaController m = current;
        if (m == null) return false;
        PlaybackState s = m.getPlaybackState();
        if (s != null && s.getState() == PlaybackState.STATE_PLAYING) {
            m.getTransportControls().pause();
        } else {
            m.getTransportControls().play();
        }
        return true;
    }

    /** The package of the app shown in the panel, or null. */
    static String currentPackage() {
        return current == null ? null : current.getPackageName();
    }

    static boolean isPlaying() {
        MediaController m = current;
        PlaybackState s = m == null ? null : m.getPlaybackState();
        return s != null && s.getState() == PlaybackState.STATE_PLAYING;
    }

    /** Plays the given app through its media session, if it has one. */
    static boolean play(String pkg) {
        if (manager == null || appContext == null || pkg == null) return false;
        try {
            for (MediaController m : manager.getActiveSessions(new ComponentName(appContext, MediaControl.LISTENER_CLASS))) {
                if (pkg.equals(m.getPackageName())) {
                    m.getTransportControls().play();
                    return true;
                }
            }
        } catch (SecurityException ignored) {
        }
        return false;
    }

    /** Pauses every app that is playing, except the given one. */
    static void pauseOthers(String pkg) {
        if (manager == null || appContext == null) return;
        try {
            for (MediaController m : manager.getActiveSessions(new ComponentName(appContext, MediaControl.LISTENER_CLASS))) {
                PlaybackState s = m.getPlaybackState();
                if (!m.getPackageName().equals(pkg) && s != null && s.getState() == PlaybackState.STATE_PLAYING) {
                    m.getTransportControls().pause();
                }
            }
        } catch (SecurityException ignored) {
        }
    }

    static boolean next() {
        if (current == null) return false;
        current.getTransportControls().skipToNext();
        return true;
    }

    static boolean previous() {
        if (current == null) return false;
        current.getTransportControls().skipToPrevious();
        return true;
    }
}
