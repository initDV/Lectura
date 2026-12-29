package io.github.initdv.lectura;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.media.PlaybackParams;
import android.os.Handler;
import android.os.Looper;
import java.io.IOException;

/**
 * Lecture d’un WAV complet par AudioTrack en mode statique. La position est la tête de lecture de la sortie audio
 * elle-même : elle avance avec la voix, s’arrête avec elle, et ne change qu’après un seek de Lectura.
 * Elle remplace MediaPlayer.getCurrentPosition(), qui a reculé de 0,8 à 1,3 s en cours d’enregistrement sans seek.
 */
final class PcmPlayback implements AutoCloseable {
    /** Plafond de mémoire : au-delà, la lecture directe n’est pas tentée (environ 12 min en 22 050 Hz mono ; au-delà, la lecture directe est refusée). */
    static final long MAX_SAMPLES = 16_000_000L;
    private final long frames;
    private final int rate;
    private final AudioTrack track;
    private boolean closed;
    private float applied = 1;

    PcmPlayback(Pcm pcm, Runnable finished) throws IOException {
        if (pcm.frames <= 0 || pcm.channels < 1 || pcm.channels > 2 || pcm.rate <= 0)
            throw new IOException("Format PCM inattendu.");
        if (pcm.frames * pcm.channels > MAX_SAMPLES) throw new IOException("Audio trop long pour la lecture directe.");
        frames = pcm.frames;
        rate = pcm.rate;
        int count = (int) (frames * pcm.channels);
        short[] samples = new short[count];
        if (pcm.read(0, samples, (int) frames) != frames) throw new IOException("Lecture PCM incomplète.");
        track = new AudioTrack.Builder()
            .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setAudioFormat(new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(pcm.channels == 1 ? AudioFormat.CHANNEL_OUT_MONO : AudioFormat.CHANNEL_OUT_STEREO)
                .setSampleRate(rate).build())
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(count * 2)
            .build();
        try {
            // AudioTrack statique : STATE_NO_STATIC_DATA jusqu’à la première écriture, puis STATE_INITIALIZED.
            if (track.getState() != AudioTrack.STATE_NO_STATIC_DATA) throw new IOException("Sortie PCM non initialisée.");
            if (track.write(samples, 0, count) != count) throw new IOException("Écriture PCM incomplète.");
            if (track.getState() != AudioTrack.STATE_INITIALIZED) throw new IOException("Données PCM non chargées.");
        } catch (IOException | RuntimeException e) {
            track.release();
            throw e;
        }
        track.setPlaybackPositionUpdateListener(new AudioTrack.OnPlaybackPositionUpdateListener() {
            @Override public void onMarkerReached(AudioTrack t) { finished.run(); }
            @Override public void onPeriodicNotification(AudioTrack t) { }
        }, new Handler(Looper.getMainLooper()));
        track.setNotificationMarkerPosition((int) frames);
    }

    /** Position de lecture en ms : frames jouées par la sortie audio. Ne recule que par un seek. */
    double ms() {
        return head() * 1000.0 / rate;
    }

    /** Vrai quand la sortie audio a joué le WAV jusqu’au bout. */
    boolean finished() {
        return head() >= frames;
    }

    private long head() {
        return Math.min(frames, Integer.toUnsignedLong(track.getPlaybackHeadPosition()));
    }

    private void setHead(long position) {
        int status = track.setPlaybackHeadPosition((int) position);
        if (status != AudioTrack.SUCCESS) throw new IllegalStateException("Position audio refusée : " + status);
        track.setNotificationMarkerPosition((int) frames);
    }

    void play() {
        if (closed) return;
        if (head() >= frames) setHead(0);
        track.play();
    }

    void pause() {
        if (!closed && track.getPlayState() == AudioTrack.PLAYSTATE_PLAYING) track.pause();
    }

    /** Seek : la sortie est mise en pause, repositionnée, puis reprend seulement si elle jouait. */
    void seek(double ms) {
        if (closed) return;
        boolean was = track.getPlayState() == AudioTrack.PLAYSTATE_PLAYING;
        if (was) track.pause();
        setHead(Math.max(0, Math.min(frames - 1, Math.round(ms * rate / 1000.0))));
        if (was) track.play();
    }

    void volume(float gain) {
        if (!closed) track.setVolume(Math.max(0f, Math.min(1f, gain)));
    }

    /** Vitesse : comme avant, le chemin 1× reste celui de la sortie par défaut, sans PlaybackParams. */
    void speed(float factor) {
        if (closed || !(factor > 0) || factor == applied) return;
        track.setPlaybackParams(new PlaybackParams().allowDefaults().setSpeed(factor).setPitch(1));
        applied = factor;
    }

    @Override public void close() {
        if (closed) return;
        closed = true;
        track.release();
    }
}
