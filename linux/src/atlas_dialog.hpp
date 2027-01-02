#pragma once

#include "atlas_packs.hpp"

#include <QDialog>
#include <QVector>

class QFile;
class QFrame;
class QLabel;
class QNetworkAccessManager;
class QNetworkReply;
class QPushButton;

namespace lectura {
/** Dossier local des packs de l’Atlas (données de l’application, hors du paquet .deb). */
QString atlasRoot();

/**
 * Fenêtre Atlas : rien ne se télécharge à l’ouverture. Seul le bouton « Vérifier les mises à jour » lit
 * l’index publié. Chaque pack plus récent (ou absent) est proposé : « Installer » ou « Plus tard ».
 */
class AtlasDialog final : public QDialog {
public:
    explicit AtlasDialog(const QString &root, QWidget *parent = nullptr);
    /** Propositions encore visibles (ni installées, ni reportées). */
    int proposals() const;
    /** Affiche les propositions d’un index déjà lu. Un index invalide ne propose rien. */
    void showIndex(const QByteArray &bytes);
    /** Lit l’index publié. À n’appeler qu’après l’accord de l’utilisateur. */
    void check();

private:
    void refreshInstalled();
    void install(int index);
    void say(const QString &text, bool error = false);

    QString root;
    QVector<AtlasPack> packs;
    QByteArray indexBytes;  // index dont viennent les packs affichés
    QVector<QFrame *> rows;
    QVector<bool> pending;
    QLabel *installed = nullptr, *status = nullptr;
    QPushButton *checkButton = nullptr;
    QFrame *proposalBox = nullptr;
    QNetworkAccessManager *network = nullptr;
    bool busy = false;
};
}
