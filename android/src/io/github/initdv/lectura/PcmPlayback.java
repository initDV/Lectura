package io.github.initdv.lectura;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.media.PlaybackParams;
import android.os.Handler;
import android.os.Looper;
import java.io.IOException;

/**
 * Lecture d’un WAV complet par AudioTrack en mode statique. Pendant la lecture, la position est la tête de la sortie
 * audio elle-même ; hors lecture, elle reste figée à la dernière valeur. Une piste statique arrivée à la fin n’est pas
 * rembobinée sur place : elle est reconstruite à partir des mêmes échantillons (état propre garanti).
 * Elle remplace MediaPlayer.getCurrentPosition(), qui a reculé de 0,8 à 1,3 s en cours d’enregistrement sans seek.
 */
final class PcmPlayback implements AutoCloseable {
    /** Plafond de mémoire : au-delà, la lecture directe est refusée (environ 12 min en 22 050 Hz mono). */
    static final long MAX_SAMPLES = 16_000_000L;
    private final long frames;
    private final int rate, channels;
    private final short[] samples;
    private final Runnable done;
    private AudioTrack track;
    private boolean closed;
    private float gain = 1, speed = 1;
    /** Position (en images) figée hors lecture ; la tête de la sortie fait foi pendant la lecture. */
    private long anchor;

    PcmPlayback(Pcm pcm, Runnable done) throws IOException {
        if (pcm.frames <= 0 || pcm.channels < 1 || pcm.channels > 2 || pcm.rate <= 0)
            throw new IOException("Format PCM inattendu.");
        if (pcm.frames * pcm.channels > MAX_SAMPLES) throw new IOException("Audio trop long pour la lecture directe.");
        frames = pcm.frames;
        rate = pcm.rate;
        channels = pcm.channels;
        this.done = done;
        samples = new short[(int) (frames * channels)];
        if (pcm.read(0, samples, (int) frames) != frames) throw new IOException("Lecture PCM incomplète.");
        track = build();
    }

    /** Piste statique neuve : chargée une fois, à la tête 0, avec le marqueur de fin. */
    private AudioTrack build() throws IOException {
        AudioTrack t = new AudioTrack.Builder()
            .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setAudioFormat(new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(channels == 1 ? AudioFormat.CHANNEL_OUT_MONO : AudioFormat.CHANNEL_OUT_STEREO)
                .setSampleRate(rate).build())
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(samples.length * 2)
            .build();
        try {
            // AudioTrack statique : STATE_NO_STATIC_DATA jusqu’à la première écriture, puis STATE_INITIALIZED.
            if (t.getState() != AudioTrack.STATE_NO_STATIC_DATA) throw new IOException("Sortie PCM non initialisée.");
            if (t.write(samples, 0, samples.length) != samples.length) throw new IOException("Écriture PCM incomplète.");
            if (t.getState() != AudioTrack.STATE_INITIALIZED) throw new IOException("Données PCM non chargées.");
            t.setPlaybackPositionUpdateListener(new AudioTrack.OnPlaybackPositionUpdateListener() {
                // Un marqueur d’une piste remplacée, ou notifié après un rembobinage, est ignoré : seule la fin compte.
                @Override public void onMarkerReached(AudioTrack notified) {
                    if (notified == track && head() >= frames) done.run();
                }
                @Override public void onPeriodicNotification(AudioTrack notified) { }
            }, new Handler(Looper.getMainLooper()));
            t.setNotificationMarkerPosition((int) frames);
            t.setVolume(gain);
            return t;
        } catch (IOException | RuntimeException e) {
            t.release();
            throw e;
        }
    }

    /** Remplace la piste par une neuve, positionnée en {@code position}, et la relance si {@code resume}. */
    private void rebuild(long position, boolean resume) {
        AudioTrack old = track;
        try {
            AudioTrack fresh = build();
            track = fresh;
            old.release();
            if (position > 0) setHead(position);
            anchor = position;
            if (speed != 1) fresh.setPlaybackParams(new PlaybackParams().allowDefaults().setSpeed(speed).setPitch(1));
            if (resume) fresh.play();
        } catch (IOException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }

    /** Position de lecture en ms (horloge unique de la voix, aperçu comme export). */
    double ms() {
        return position() * 1000.0 / rate;
    }

    /** Vrai quand la sortie audio a joué le WAV jusqu’au bout (tête à la fin). */
    boolean finished() {
        return atEnd();
    }

    /** Diagnostic seulement : état de la sortie audio, tête et ancre. Sans effet de bord. */
    String diagnostic() {
        return "sortie " + track.getPlayState() + ", tête " + head() + "/" + frames + ", ancre " + anchor;
    }

    private boolean playing() {
        return track.getPlayState() == AudioTrack.PLAYSTATE_PLAYING;
    }

    private boolean atEnd() {
        return head() >= frames;
    }

    private long head() {
        return Math.min(frames, Integer.toUnsignedLong(track.getPlaybackHeadPosition()));
    }

    private long position() {
        if (atEnd()) return frames;
        return playing() ? head() : anchor;
    }

    private void setHead(long position) {
        // setPlaybackHeadPosition n’est accepté que hors lecture (AOSP : ERROR_INVALID_OPERATION sinon).
        int status = track.setPlaybackHeadPosition((int) position);
        if (status != AudioTrack.SUCCESS) throw new IllegalStateException("Position audio refusée : " + status);
        anchor = position;
    }

    void play() {
        if (closed) return;
        if (atEnd()) {
            rebuild(0, true);
            return;
        }
        if (playing()) return;
        anchor = head();
        track.play();
    }

    void pause() {
        if (closed || !playing()) return;
        anchor = position();
        track.pause();
    }

    /**
     * Seek : hors fin de piste, la même piste est repositionnée ; en fin de piste, une piste neuve la remplace.
     * {@code resume} vient du lecteur (lecture logique) : la sortie ne repart jamais seule.
     */
    void seek(double ms, boolean resume) {
        if (closed) return;
        long target = Math.max(0, Math.min(frames - 1, Math.round(ms * rate / 1000.0)));
        if (atEnd()) {
            rebuild(target, resume);
            return;
        }
        if (playing()) track.pause();
        setHead(target);
        if (resume) track.play();
    }

    void volume(float value) {
        gain = Math.max(0f, Math.min(1f, value));
        if (!closed) track.setVolume(gain);
    }

    /** Vitesse : comme avant, le chemin 1× reste celui de la sortie par défaut, sans PlaybackParams. */
    void speed(float factor) {
        if (closed || !(factor > 0) || factor == speed) return;
        track.setPlaybackParams(new PlaybackParams().allowDefaults().setSpeed(factor).setPitch(1));
        speed = factor;
    }

    @Override public void close() {
        if (closed) return;
        closed = true;
        track.release();
    }
}
