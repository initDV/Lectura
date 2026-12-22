package io.github.initdv.lectura;

import java.io.File;
import java.io.IOException;

/**
 * Modèle de phrases du Processeur : paraphrase-multilingual-MiniLM-L12-v2 (Apache-2.0), export ONNX ARM64 int8 et
 * tokenizer épinglés par SHA-256 (même révision que la référence Python de la parité).
 *
 * Source : miroir sur la Release GitHub de Lectura (tag modele-minilm-e8f8c211), publié par le workflow
 * android-modele-processeur à partir de Hugging Face. Les hôtes autorisés restent ceux de Cerveau (GitHub).
 * Téléchargement explicite seulement, après confirmation ; rien n’est envoyé pendant l’analyse.
 */
final class ProcesseurModele {
    static final String REVISION = "e8f8c211226b894fcb81acc59f3b34ba3efd5f42";
    static final String MODEL_SHA256 = "783fea82d71a58179b830a4dbd2d58447e640609e98eedf9ffa12622d375a672";
    static final String TOKENIZER_SHA256 = "2c3387be76557bd40970cec13153b3bbf80407865484b209e655e5e4729076b8";
    static final long MODEL_BYTES = 118412398L;
    static final long TOKENIZER_BYTES = 9081518L;
    static final String MIROIR = "https://github.com/initDV/Lectura/releases/download/modele-minilm-e8f8c211/";
    static final String MODEL_URL = MIROIR + "model_qint8_arm64.onnx";
    static final String TOKENIZER_URL = MIROIR + "tokenizer.json";
    static final String DOSSIER = "cerveau-processeur";

    private final File dir;

    ProcesseurModele(File filesDir) {
        this.dir = new File(filesDir, DOSSIER);
    }

    File model() {
        return new File(dir, "model.onnx");
    }

    File tokenizer() {
        return new File(dir, "tokenizer.json");
    }

    /** Vecteurs des 100 fiches, recalculés si le modèle, le tokenizer ou le paquet changent. */
    File cache() {
        return new File(dir, "vecteurs-processeur.bin");
    }

    /** Présence et taille seulement (rapide). L’empreinte est vérifiée à l’ouverture. */
    boolean installe() {
        return model().length() == MODEL_BYTES && tokenizer().length() == TOKENIZER_BYTES;
    }

    /** Télécharge les deux fichiers ; chacun n’est installé qu’après vérification SHA-256. Reprise possible. */
    void telecharger(Cerveau.Progress progress) throws IOException {
        Cerveau c = new Cerveau(dir);
        c.fetch(MODEL_URL, MODEL_SHA256, model(), progress);
        c.fetch(TOKENIZER_URL, TOKENIZER_SHA256, tokenizer(), progress);
    }

    /** Refuse tout fichier dont l’empreinte diffère. */
    void verifier() throws IOException {
        if (!MODEL_SHA256.equals(Cerveau.sha256(model()))) throw new IOException("modèle : empreinte inattendue, télécharge-le à nouveau");
        if (!TOKENIZER_SHA256.equals(Cerveau.sha256(tokenizer()))) throw new IOException("tokenizer : empreinte inattendue, télécharge-le à nouveau");
    }

    /** Supprime le modèle, le tokenizer, les téléchargements partiels et le cache des vecteurs. Le carnet est conservé. */
    void supprimer() {
        model().delete();
        tokenizer().delete();
        new File(model().getPath() + ".part").delete();
        new File(tokenizer().getPath() + ".part").delete();
        cache().delete();
    }
}
