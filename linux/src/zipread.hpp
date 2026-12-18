#pragma once

// Lecture minimale d’un ZIP (méthodes 0 stockée et 8 deflate, sans zip64) : les packs de l’Atlas HOLO.
// Pur calcul : aucun widget. Les entrées sont vérifiées (bornes, taille annoncée) avant d’être renvoyées.

#include <QByteArray>
#include <QString>
#include <QStringList>

#include <vector>

namespace lectura::zip {

class Archive {
public:
    /** Ouvre le ZIP et lit le répertoire central. Un fichier illisible donne une archive vide (ok() faux). */
    explicit Archive(const QString &file);
    bool ok() const { return valid; }
    /** Noms de toutes les entrées, dans l’ordre du répertoire central. */
    QStringList names() const;
    /** Contenu d’une entrée, si elle existe, ne dépasse pas maxBytes et taille décompressée exacte. */
    QByteArray entry(const QString &name, qint64 maxBytes) const;

private:
    struct Item {
        QString name;
        quint16 method = 0;
        quint32 compressed = 0, size = 0, local = 0;
    };
    QByteArray data;
    std::vector<Item> items;
    bool valid = false;
};

}  // namespace lectura::zip
