package io.github.initdv.lectura;

/** Bouchon de test (contrôles hôte) : la vraie classe Pcm dépend d’android.media. Même signature seulement. */
final class Pcm {
    private Pcm() {}

    static void interrupted() {
        if (Thread.currentThread().isInterrupted()) throw new java.util.concurrent.CancellationException();
    }
}
